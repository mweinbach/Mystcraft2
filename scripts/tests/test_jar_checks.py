"""Exercise the shared jar-check helpers with synthetic artifacts."""

import importlib.util
import json
import tempfile
import textwrap
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('jar_checks', ROOT / 'scripts' / 'jar_checks.py')
checks = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(checks)

# Ports with a gate of their own.
GATED_PORTS = sorted(path.parents[1].name for path in (ROOT / 'mods').glob('*/scripts/check_jar.py'))


def write_jar(path, entries):
    with zipfile.ZipFile(path, 'w') as jar:
        for name, data in entries.items():
            jar.writestr(name, data)
    return path


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(textwrap.dedent(text))
    return path


class Failures(list):
    """A ``fail=`` collector: records each message instead of exiting."""

    def __call__(self, condition, message):
        if not condition:
            self.append(message)


FABRIC_JSON = json.dumps({'id': 'demo', 'version': '1.0',
                          'description': 'Demo description', 'license': 'MIT'})

MIXIN_CONFIG = {'required': True, 'package': 'demo.mixin', 'refmap': 'demo.refmap.json',
                'mixins': ['LevelMixin'], 'client': ['client.ScreenMixin']}
REFMAP = {'mappings': {'demo/mixin/LevelMixin': {'tick': 'Lnet/minecraft/class_1937;method_8441()V'},
                       'demo/mixin/client/ScreenMixin': {'init': 'Lnet/minecraft/class_437;method_25426()V'}}}


def mixin_jar(path, config=None, refmap=None, *, config_name='demo.mixins.json', extra=None):
    config = MIXIN_CONFIG if config is None else config
    entries = {
        'fabric.mod.json': json.dumps({'id': 'demo', 'mixins': [config_name]}),
        config_name: json.dumps(config),
        'demo/mixin/LevelMixin.class': b'x',
        'demo/mixin/client/ScreenMixin.class': b'x',
    }
    if refmap is not False:
        entries[config.get('refmap', 'demo.refmap.json')] = json.dumps(REFMAP if refmap is None else refmap)
    entries.update(extra or {})
    return write_jar(path, entries)


class JarCheckTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.dir = Path(self.tmp.name)

    def tearDown(self):
        self.tmp.cleanup()

    def open(self, path):
        jar = zipfile.ZipFile(path)
        self.addCleanup(jar.close)
        return jar

    # --- existing helpers -------------------------------------------------------------

    def test_outer_class_strips_nested_class(self):
        self.assertEqual(checks.outer_class('a/b/C$Inner.class'), 'a/b/C')
        self.assertEqual(checks.outer_class('a/b/C.class'), 'a/b/C')

    def test_read_properties_ignores_comments_and_blank_values(self):
        path = self.dir / 'port.properties'
        path.write_text('# c\nmod_id=demo\nmod_version=1.0\nempty=\n')
        self.assertEqual(checks.read_properties(path),
                         {'mod_id': 'demo', 'mod_version': '1.0', 'empty': ''})

    def test_descriptor_identity_license_and_no_forge_descriptor(self):
        jar = self.open(write_jar(self.dir / 'fabric.jar', {'fabric.mod.json': FABRIC_JSON}))
        mod = checks.check_descriptor(jar, mod_id='demo', version='1.0', description='Demo description',
                                      license_id='MIT')
        self.assertEqual(mod['id'], 'demo')
        for kwargs, message in (({'mod_id': 'other'}, 'Mod ID mismatch'), ({'version': '2.0'}, 'Version mismatch'),
                                ({'license_id': 'LGPL-3.0-only'}, 'License mismatch'),
                                ({'description': 'Other'}, 'Description mismatch')):
            with self.subTest(message):
                failures = Failures()
                checks.check_descriptor(jar, **{'mod_id': 'demo', 'version': '1.0', **kwargs}, fail=failures)
                self.assertTrue(any(message in f for f in failures), failures)
        leaked = self.open(write_jar(self.dir / 'leaked.jar',
                                     {'META-INF/mods.toml': 'modId="demo"', 'fabric.mod.json': FABRIC_JSON}))
        with self.assertRaises(SystemExit):
            checks.check_descriptor(leaked, mod_id='demo', version='1.0')

    def test_forge_reference_scan(self):
        jar = self.open(write_jar(self.dir / 'b.jar', {'demo/A.class': b'net/minecraftforge/Mod'}))
        with self.assertRaises(SystemExit):
            checks.check_no_forge(jar)
        checks.check_no_forge(jar, forbidden=())
        checks.check_no_forge(self.open(write_jar(self.dir / 'c.jar', {'demo/A.class': b'net/fabricmc/Loader'})))

    def test_gameplay_paths(self):
        jar = self.open(write_jar(self.dir / 'g.jar', {
            'assets/demo/x.json': b'{}',
            'data/demo/y.json': b'{}',
            'pack.mcmeta': b'{}',
            'demo/A.class': b'x',
        }))
        self.assertEqual(checks.gameplay_paths(jar), {'assets/demo/x.json', 'data/demo/y.json'})
        self.assertIn('pack.mcmeta', checks.gameplay_paths(jar, extra=('pack.mcmeta',)))

    def test_gametest_exclusion_rejects_classes_and_fixtures(self):
        root = self.dir / 'gametest'
        (root / 'demo').mkdir(parents=True)
        (root / 'demo' / 'DemoTest.java').write_text('class DemoTest {}')
        clean = write_jar(self.dir / 'clean.jar', {'demo/A.class': b'x'})
        dirty = write_jar(self.dir / 'dirty.jar', {'demo/DemoTest.class': b'x'})
        fixture = write_jar(self.dir / 'fixture.jar', {'data/demo/gametest/structures/x.snbt': b'x'})
        checks.check_gametests((self.open(clean),), root)
        for path in (dirty, fixture):
            with self.assertRaises(SystemExit):
                checks.check_gametests((self.open(path),), root)

    def test_gametest_class_marker_catches_unknown_source_sets(self):
        jar = self.open(write_jar(self.dir / 'marker.jar', {'demo/SomeGametestThing.class': b'x'}))
        with self.assertRaises(SystemExit):
            checks.check_gametests((jar,), class_substrings=('gametest',))

    def test_nested_libraries(self):
        library = 'META-INF/jars/energy-2.3.0.jar'
        fabric = self.open(write_jar(self.dir / 'fabric.jar', {
            'fabric.mod.json': json.dumps({'jars': [{'file': library}]}),
            library: b'jar',
        }))
        mod = json.loads(fabric.read('fabric.mod.json'))
        self.assertEqual(checks.check_nested_libraries(fabric, mod, (library,)), 1)
        with self.assertRaises(SystemExit):
            checks.check_nested_libraries(fabric, mod, (library, 'META-INF/jars/core.jar'))
        # A module jar that should nest nothing.
        with self.assertRaises(SystemExit):
            checks.check_nested_libraries(fabric, mod, ())

    def test_assert_built(self):
        with self.assertRaises(SystemExit):
            checks.assert_built(self.dir / 'nope.jar')
        checks.assert_built(Path(__file__))

    # --- mixin refmaps ----------------------------------------------------------------

    def test_mixin_refmap_in_its_own_jar_passes(self):
        jar = self.open(mixin_jar(self.dir / 'demo.jar'))
        mod = json.loads(jar.read('fabric.mod.json'))
        self.assertEqual(checks.check_mixin_refmaps(jar, label='demo', fabric_mod=mod,
                                                    markers=checks.FABRIC_REFMAP_MARKERS), 1)

    def test_mek1_refmap_only_in_a_sibling_jar_fails(self):
        """MEK-1: mekanismadditions.mixins.json named a refmap that only the main mekanism jar had."""
        refmap = {'mappings': {'ports/mekanism/additions/fabric/mixin/BalloonMixin': {'x': 'method_1'},
                               'ports/mekanism/fabric/mixin/LevelMixin': {'y': 'method_2'}}}
        main = self.open(write_jar(self.dir / 'mekanism.jar', {
            'fabric.mod.json': json.dumps({'id': 'mekanism', 'mixins': ['mekanism.mixins.json']}),
            'mekanism.mixins.json': json.dumps({'package': 'ports.mekanism.fabric.mixin',
                                                'refmap': 'mekanism.refmap.json', 'mixins': ['LevelMixin']}),
            'ports/mekanism/fabric/mixin/LevelMixin.class': b'x',
            'mekanism.refmap.json': json.dumps(refmap),
            'mekanismadditions.refmap.json': json.dumps(refmap),  # shipped in the wrong jar
        }))
        additions = self.open(write_jar(self.dir / 'mekanismadditions.jar', {
            'fabric.mod.json': json.dumps({'id': 'mekanismadditions', 'mixins': ['mekanismadditions.mixins.json']}),
            'mekanismadditions.mixins.json': json.dumps({
                'package': 'ports.mekanism.additions.fabric.mixin', 'refmap': 'mekanismadditions.refmap.json',
                'mixins': ['BalloonMixin']}),
            'ports/mekanism/additions/fabric/mixin/BalloonMixin.class': b'x',
        }))
        checks.check_mixin_refmaps(main, label='mekanism', fabric_mod=json.loads(main.read('fabric.mod.json')))
        with self.assertRaises(SystemExit) as caught:
            checks.check_mixin_refmaps(additions, label='mekanismadditions',
                                       fabric_mod=json.loads(additions.read('fabric.mod.json')))
        self.assertIn('mekanismadditions.refmap.json, which is not in the same jar', str(caught.exception))

    def test_refmap_pointing_at_another_modules_mappings_fails(self):
        config = dict(MIXIN_CONFIG, refmap='other.refmap.json')
        other = {'mappings': {'other/mixin/Thing': {'x': 'method_1'}}}
        jar = self.open(mixin_jar(self.dir / 'demo.jar', config, other))
        failures = Failures()
        checks.check_mixin_refmaps(jar, label='demo', fabric_mod=json.loads(jar.read('fabric.mod.json')),
                                   fail=failures)
        self.assertTrue(any("maps no mixin in demo.mixins.json's package" in f for f in failures), failures)

    def test_empty_missing_and_dev_named_refmaps_fail(self):
        cases = {
            'empty': (MIXIN_CONFIG, {'mappings': {}}, 'is empty'),
            'missing key': ({k: v for k, v in MIXIN_CONFIG.items() if k != 'refmap'}, False, 'names no refmap'),
            'dev names': (MIXIN_CONFIG, {'mappings': {'demo/mixin/LevelMixin': {'tick': 'Lnet/minecraft/Level;tick()V'}}},
                          'no production'),
        }
        for label, (config, refmap, message) in cases.items():
            with self.subTest(label):
                jar = self.open(mixin_jar(self.dir / f'{label}.jar', config, refmap))
                failures = Failures()
                checks.check_mixin_refmaps(jar, label='demo', fabric_mod=json.loads(jar.read('fabric.mod.json')),
                                           markers=checks.FABRIC_REFMAP_MARKERS, fail=failures)
                self.assertTrue(any(message in f for f in failures), failures)

    def test_mixin_config_classes_and_declaration(self):
        config = dict(MIXIN_CONFIG, mixins=['LevelMixin', 'GoneMixin'], plugin='demo.mixin.Plugin')
        jar = self.open(mixin_jar(self.dir / 'demo.jar', config,
                                  extra={'stray.mixins.json': json.dumps({'package': 'x', 'mixins': []})}))
        failures = Failures()
        checks.check_mixin_refmaps(jar, label='demo', fabric_mod=json.loads(jar.read('fabric.mod.json')),
                                   fail=failures)
        text = '\n'.join(failures)
        self.assertIn('GoneMixin, which is not in the jar', text)
        self.assertIn('plugin demo.mixin.Plugin', text)
        self.assertIn('stray.mixins.json ships but no descriptor applies it', text)

    # --- entrypoints ------------------------------------------------------------------

    def test_entrypoints(self):
        mod = {'entrypoints': {'main': ['demo.Main'],
                               'client': [{'adapter': 'default', 'value': 'demo.Client'}],
                               'emi': ['demo.compat.Plugin::INSTANCE']}}
        jar = self.open(write_jar(self.dir / 'e.jar', {'demo/Main.class': b'x', 'demo/Client.class': b'x',
                                                        'demo/compat/Plugin.class': b'x'}))
        self.assertEqual(checks.check_entrypoints(jar, mod), 3)
        mod['entrypoints']['jei_mod_plugin'] = ['demo.compat.Missing']
        with self.assertRaises(SystemExit) as caught:
            checks.check_entrypoints(jar, mod)
        self.assertIn('jei_mod_plugin entrypoint demo.compat.Missing', str(caught.exception))

    # --- depends floors ---------------------------------------------------------------

    def build_dir(self, gradle_properties=True):
        build = self.dir / 'fabric'
        write(build / 'build.gradle', """\
            dependencies {
                minecraft "com.mojang:minecraft:${project.minecraft_version}"
                modImplementation "net.fabricmc:fabric-loader:${project.loader_version}"
                modImplementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_version}"
                include(modApi("teamreborn:energy:${project.energy_version}") { transitive = false })
                include(implementation('com.electronwill.night-config:core:3.6.4'))
                include(modImplementation("ports.fluidphysics:fluidphysics-fabric:${fluidPhysicsVersion}"))
            }
            java { toolchain.languageVersion = JavaLanguageVersion.of(17) }
            """)
        if gradle_properties:
            write(build / 'gradle.properties', """\
                org.gradle.daemon=false
                minecraft_version=1.19.2
                loader_version=0.16.14
                fabric_version=0.77.0+1.19.2
                energy_version=2.3.0
                """)
        return build

    def test_gradle_versions_resolve_properties_and_included_builds(self):
        versions = checks.gradle_versions(self.build_dir())
        self.assertEqual(versions['net.fabricmc:fabric-loader'], '0.16.14')
        self.assertEqual(versions['net.fabricmc.fabric-api:fabric-api'], '0.77.0+1.19.2')
        self.assertEqual(versions['teamreborn:energy'], '2.3.0')
        self.assertEqual(versions['java'], '17')
        fluid = checks.read_properties(ROOT / 'mods/fluidphysics/port.properties')['mod_version']
        self.assertEqual(versions['ports.fluidphysics:fluidphysics-fabric'], fluid)

    def test_depends_floor_matches_the_build(self):
        build = self.build_dir()
        depends = {'fabricloader': '>=0.16.14', 'fabric-api': '>=0.77.0', 'minecraft': '1.19.2',
                   'java': '>=17', 'team_reborn_energy': '>=2.3.0', 'fabric-permissions-api-v0': '*'}
        self.assertEqual(checks.check_depends_floor({'depends': depends}, build), 5)
        for dependency, constraint, message in (
                ('fabricloader', '>=0.14.0', 'fabricloader >=0.14.0, but the build uses 0.16.14'),
                ('fabric-api', '>=0.76.0', 'fabric-api >=0.76.0, but the build uses 0.77.0'),
                ('team_reborn_energy', '>=2.2.0', 'team_reborn_energy >=2.2.0, but the build uses 2.3.0'),
                ('minecraft', '*', 'minecraft has no minimum version')):
            with self.subTest(dependency):
                failures = Failures()
                checks.check_depends_floor({'depends': dict(depends, **{dependency: constraint})}, build,
                                           fail=failures)
                self.assertTrue(any(message in f for f in failures), failures)
        failures = Failures()
        checks.check_depends_floor({'depends': {k: v for k, v in depends.items() if k != 'java'}}, build,
                                   fail=failures)
        self.assertTrue(any('does not depend on java' in f for f in failures), failures)
        failures = Failures()
        checks.check_depends_floor({'depends': dict(depends, mekanism='1.0')}, build,
                                   extra={'mekanism': '1.1'}, fail=failures)
        self.assertTrue(any('mekanism 1.0, but the build uses 1.1' in f for f in failures), failures)

    def test_depends_floor_reads_literal_coordinates(self):
        build = self.dir / 'literal'
        write(build / 'build.gradle', """\
            minecraft 'com.mojang:minecraft:1.19.2'
            modImplementation 'net.fabricmc:fabric-loader:0.16.14'
            modImplementation 'net.fabricmc.fabric-api:fabric-api:0.77.0+1.19.2'
            java { toolchain.languageVersion = JavaLanguageVersion.of(17) }
            """)
        depends = {'fabricloader': '>=0.16.14', 'fabric-api': '>=0.77.0', 'minecraft': '1.19.2', 'java': '>=17'}
        self.assertEqual(checks.check_depends_floor({'depends': depends}, build), 4)

    def test_included_libraries(self):
        build = self.build_dir()
        fluid = checks.read_properties(ROOT / 'mods/fluidphysics/port.properties')['mod_version']
        self.assertEqual(checks.included_libraries(build), (
            'META-INF/jars/energy-2.3.0.jar', 'META-INF/jars/core-3.6.4.jar',
            f'META-INF/jars/fluidphysics-fabric-1.19.2-{fluid}.jar'))

    # --- access widener ---------------------------------------------------------------

    def test_access_widener(self):
        header = 'accessWidener\tv2\tintermediary\n'
        entry = 'accessible\tfield\tnet/minecraft/class_1\tfield_1\tI\n'
        declared = {'accessWidener': 'demo.accesswidener'}
        good = self.open(write_jar(self.dir / 'good.jar', {'demo.accesswidener': header + '# why\n' + entry}))
        self.assertEqual(checks.check_access_widener(good, declared), 1)
        self.assertEqual(checks.check_access_widener(self.open(write_jar(self.dir / 'none.jar', {})), {}), 0)
        cases = {
            'header only (ER-6)': (good, {'demo.accesswidener': header + '# nothing yet\n'}, declared, 'widens nothing'),
            'undeclared': (good, {'demo.accesswidener': header + entry}, {}, 'undeclared access widener'),
            'declared but absent': (good, {}, declared, 'which is not in the jar'),
            'no header': (good, {'demo.accesswidener': entry}, declared, 'no accessWidener header'),
        }
        for label, (_, entries, mod, message) in cases.items():
            with self.subTest(label):
                fabric = self.open(write_jar(self.dir / f'{len(label)}.jar', entries))
                failures = Failures()
                checks.check_access_widener(fabric, mod, fail=failures)
                self.assertTrue(any(message in f for f in failures), failures)

    # --- GameTest fixtures ------------------------------------------------------------

    def test_gametest_fixture_paths(self):
        src = self.dir / 'src'
        write(src / 'gametestCommon/resources/data/demo/structures/arena.nbt', 'nbt')
        write(src / 'gametestFabric/resources/fabric.mod.json', '{}')
        write(src / 'fabric/resources/fabric.mod.json', '{}')
        write(src / 'main/resources/data/demo/recipes/a.json', '{}')
        clean = self.open(write_jar(self.dir / 'clean.jar', {'fabric.mod.json': '{}', 'data/demo/recipes/a.json': '{}'}))
        self.assertEqual(checks.check_gametest_fixtures((clean,), src), 1)
        leaked = self.open(write_jar(self.dir / 'leak.jar', {'data/demo/structures/arena.nbt': 'nbt'}))
        with self.assertRaises(SystemExit) as caught:
            checks.check_gametest_fixtures((clean, leaked), src)
        self.assertIn('data/demo/structures/arena.nbt', str(caught.exception))


class GameTestDiscoveryTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.mod = Path(self.tmp.name)
        self.common = self.mod / 'src/gametestCommon/java'
        self.fabric = self.mod / 'src/gametestFabric/java'

    def tearDown(self):
        self.tmp.cleanup()

    def java(self, root, name, body):
        return write(root / (name.replace('.', '/') + '.java'), body)

    def descriptor(self, *entries):
        write(self.mod / 'src/gametestFabric/resources/fabric.mod.json',
              json.dumps({'entrypoints': {'fabric-gametest': list(entries)}}))

    def test_methods_ignore_comments_and_accept_instance_tests(self):
        path = self.java(self.common, 'demo.Tests', """\
            class Tests implements FabricGameTest {
                // @GameTest public void commented(GameTestHelper helper) {}
                /* @GameTest public static void blockComment(GameTestHelper helper) {} */
                String text = "@GameTest public void inString(";
                @GameTest(template = "demo:arena", timeoutTicks = Ticks.of(20))
                @SuppressWarnings("unused")
                public static void staticTest(GameTestHelper helper) {}
                @GameTest(template = EMPTY_STRUCTURE)
                public void instanceTest(GameTestHelper helper) {}
                public void helper(GameTestHelper helper) {}
            }
            """)
        self.assertEqual(checks.gametest_methods(path), {'staticTest', 'instanceTest'})

    def test_entrypoints_and_generators(self):
        self.java(self.common, 'demo.SharedTests', """\
            public class SharedTests { @GameTest public static void shared(GameTestHelper h) {} }""")
        self.java(self.common, 'demo.Support', 'public class Support { static void help() {} }')
        self.java(self.fabric, 'demo.FabricTests', """\
            public class FabricTests implements FabricGameTest {
                private static final List<Class<?>> SHARED = List.of(SharedTests.class);
                @GameTestGenerator public List<TestFunction> all() { Support.help(); return null; }
                @GameTest public void fabricAdapter(GameTestHelper h) {}
            }""")
        self.descriptor('demo.FabricTests')
        self.assertEqual(checks.registered_gametests(self.mod),
                         {'sharedtests.shared': 'SharedTests.shared',
                          'fabrictests.fabricadapter': 'FabricTests.fabricAdapter'})
        self.assertEqual(checks.check_registered_gametests(self.mod), 2)

    def test_package_scanning_generator_and_delegation(self):
        # Mekanism: an entrypoint delegates to a shared generator that scans its own package at runtime.
        self.java(self.common, 'demo.Scanner', """\
            public class Scanner {
                @GameTestGenerator public static List<TestFunction> sharedTests() {
                    URL url = Scanner.class.getResource("Scanner.class"); return null; }
            }""")
        self.java(self.common, 'demo.MachineTests', 'class MachineTests { @GameTest public static void machine(GameTestHelper h) {} }')
        self.java(self.fabric, 'demo.fabric.FabricTests', """\
            public class FabricTests {
                @GameTestGenerator public static List<TestFunction> sharedTests() { return Scanner.sharedTests(); }
            }""")
        self.descriptor('demo.fabric.FabricTests')
        self.assertEqual(set(checks.registered_gametests(self.mod)), {'machinetests.machine'})

    def test_unexplained_generator_fails_loudly(self):
        self.java(self.fabric, 'demo.FabricTests', """\
            public class FabricTests {
                @GameTestGenerator public static List<TestFunction> recipes() { return List.of(); }
            }""")
        self.descriptor('demo.FabricTests')
        with self.assertRaises(SystemExit):
            checks.registered_gametests(self.mod)

    def test_shared_tests_must_be_registered(self):
        # Mekanism's FissionReactorGameTests and FusionReactorGameTests both declare
        # reactorContentsSurviveSaveAndLoad: matching by bare method name let one stand in for the other.
        for simple in ('FissionTests', 'FusionTests'):
            self.java(self.common, f'demo.{simple}', f"""\
                public class {simple} {{
                    @GameTest public static void reactorContentsSurviveSaveAndLoad(GameTestHelper h) {{}}
                }}""")
        self.descriptor('demo.FissionTests')
        failures = Failures()
        checks.check_registered_gametests(self.mod, fail=failures)
        self.assertTrue(any('FusionTests.reactorContentsSurviveSaveAndLoad in src/gametestCommon is not registered'
                            in f for f in failures), failures)
        self.descriptor('demo.FissionTests', 'demo.FusionTests')
        self.assertEqual(checks.check_registered_gametests(self.mod), 2)
        self.descriptor()
        with self.assertRaises(SystemExit):
            checks.check_registered_gametests(self.mod)

    def test_two_tests_with_one_runtime_name_fail(self):
        for package in ('demo.a', 'demo.b'):
            self.java(self.common, f'{package}.MachineTests', """\
                public class MachineTests { @GameTest public static void runs(GameTestHelper h) {} }""")
        self.descriptor('demo.a.MachineTests', 'demo.b.MachineTests')
        with self.assertRaises(SystemExit):
            checks.registered_gametests(self.mod)


class RepositoryGateTests(unittest.TestCase):
    """Source-only checks of every gated port: runnable in the tooling job before any build."""

    def test_every_upstream_layout_port_has_a_gate(self):
        self.assertEqual(GATED_PORTS, sorted(path.parents[1].name for path in (ROOT / 'mods').glob('*/fabric/build.gradle')))
        self.assertEqual(GATED_PORTS, ['advancedgenetics', 'agricraft', 'buildcraft', 'extremereactors', 'gridwright',
                                       'jurassicraft', 'mekanism', 'mystcraft', 'projecte', 'thermal'])

    def test_every_gate_calls_the_shared_checks(self):
        for port in GATED_PORTS:
            with self.subTest(port):
                gate = (ROOT / 'mods' / port / 'scripts/check_jar.py').read_text()
                for call in ('checks.assert_built(', 'license_id=', 'checks.check_fabric_jar(',
                             'checks.check_registered_gametests(', 'checks.check_gametests(', 'checks.check_no_forge('):
                    self.assertIn(call, gate)

    def test_registered_gametests_cover_the_shared_sources(self):
        for port in GATED_PORTS:
            with self.subTest(port):
                self.assertGreater(checks.check_registered_gametests(ROOT / 'mods' / port), 0)

    def test_fabric_descriptors_pin_the_build_versions(self):
        for port in GATED_PORTS:
            mod = ROOT / 'mods' / port
            for descriptor in sorted((mod / 'src').glob('**/fabric/resources/fabric.mod.json')):
                with self.subTest(str(descriptor.relative_to(ROOT))):
                    fabric_mod = json.loads(descriptor.read_text())
                    # ${version} is expanded at build time; the module pins to it.
                    fabric_mod['depends'] = {key: value for key, value in fabric_mod['depends'].items()
                                             if '${' not in value}
                    checks.check_depends_floor(fabric_mod, mod / 'fabric')
        for descriptor in sorted((ROOT / 'mods').glob('*/src/main/resources/fabric.mod.json')):
            mod = descriptor.parents[3]
            with self.subTest(str(descriptor.relative_to(ROOT))):
                fabric_mod = json.loads(descriptor.read_text())
                fabric_mod['depends'] = {key: value for key, value in fabric_mod['depends'].items()
                                         if '${' not in value}
                checks.check_depends_floor(fabric_mod, mod)

    def test_shipped_access_wideners_widen_something(self):
        for path in sorted((ROOT / 'mods').glob('*/src/*/resources/*.accesswidener')):
            with self.subTest(str(path.relative_to(ROOT))):
                entries = [line for line in path.read_text().splitlines()[1:]
                           if line.split('#', 1)[0].strip()]
                self.assertTrue(entries)


if __name__ == '__main__':
    unittest.main()
