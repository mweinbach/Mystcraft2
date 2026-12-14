"""Shared artifact checks for the per-mod jar gates.

Each port keeps ``mods/<mod>/scripts/check_jar.py`` for the assertions that are
specific to it.  The checks every gate repeats live here, so a fix (GameTest
exclusion, nested libraries, mixin refmaps, ...) lands once instead of drifting
between per-port hand-written copies.

Every gate calls, for each built jar it owns (Mekanism's module jars included):

* ``assert_built`` before opening anything;
* ``check_descriptor`` with ``license_id`` (``fabric.mod.json`` identity and license);
* ``check_fabric_jar``, which runs:
  ``check_mixin_refmaps`` - every mixin config the jar declares exists, its classes
  are in the jar and the refmap it names is in *the same jar* and maps something;
  ``check_entrypoints`` - every ``fabric.mod.json`` entrypoint class is in the jar;
  ``check_depends_floor`` - ``fabric.mod.json`` minimum versions match the build;
  ``check_access_widener`` - a shipped widener widens at least one member;
  ``check_nested_libraries`` - the ``include(...)`` jars and nothing else;
  ``check_gametest_fixtures`` - no file from a GameTest resource root ships;
* ``check_no_forge`` - no class references Forge;
* ``check_gametests`` - no GameTest classes or fixtures ship;
* ``check_registered_gametests`` - the GameTest mod registers tests, and every
  ``@GameTest`` in ``src/gametestCommon`` is among them.

The per-mod scripts add this directory to ``sys.path`` from their own location, so the
gates run from any working directory.  They run on Python 3.9+.
"""

from __future__ import annotations

import hashlib
import json
import re
import zipfile
from pathlib import Path
from typing import Iterable

ROOT = Path(__file__).resolve().parents[1]
MODS = ROOT / 'mods'

# Fabric mods published by this repository's own included builds: coordinate -> mods/<dir>.
INCLUDED_BUILDS = {'ports.fluidphysics:fluidphysics-fabric': 'fluidphysics'}
# fabric.mod.json dependency id -> the Gradle coordinate whose version is its floor.
DEPENDENCY_COORDINATES = {
    'fabricloader': 'net.fabricmc:fabric-loader',
    'fabric-api': 'net.fabricmc.fabric-api:fabric-api',
    'minecraft': 'com.mojang:minecraft',
    'team_reborn_energy': 'teamreborn:energy',
    'fabric-permissions-api-v0': 'me.lucko:fabric-permissions-api',
    'fluidphysics': 'ports.fluidphysics:fluidphysics-fabric',
    'resourcefulconfig': 'com.teamresourceful.resourcefulconfig:resourcefulconfig-fabric-1.19.2',
}
# Every Fabric descriptor must pin these, at the versions the build compiles against.
REQUIRED_DEPENDENCIES = ('fabricloader', 'fabric-api', 'minecraft', 'java')
# A production refmap maps to intermediary names.
FABRIC_REFMAP_MARKERS = ('method_', 'field_', 'class_')


def require(condition: object, message: str) -> None:
    """Abort the gate with ``message`` when ``condition`` is false."""
    if not condition:
        raise SystemExit(message)


def read_properties(path: Path) -> dict[str, str]:
    """Parse a ``port.properties`` or ``gradle.properties`` file into a dictionary."""
    return dict((key.strip(), value.strip()) for key, value in
                (line.split('=', 1) for line in path.read_text().splitlines()
                 if '=' in line and not line.lstrip().startswith('#')))


def outer_class(name: str) -> str:
    """``a/b/C$Inner.class`` -> ``a/b/C``; strips only the class suffix and inner name."""
    if name.endswith('.class'):
        name = name[:-len('.class')]
    return name.split('$', 1)[0]


def class_entry(name: str) -> str:
    """``a.b.C`` (or ``a.b.C::member``) -> ``a/b/C.class``."""
    return name.split('::', 1)[0].replace('.', '/') + '.class'


def assert_built(*paths: Path) -> None:
    """Require each expected artifact to exist before opening it."""
    for path in paths:
        require(path.is_file(), f'missing {path.name}; build the port first')


def check_descriptor(jar: zipfile.ZipFile, *, mod_id: str, version: str, description: str | None = None,
                     license_id: str | None = None, fail=require) -> dict:
    """Check ``fabric.mod.json`` identity and license, and that no Forge descriptor ships; return it.

    ``description`` is optional because the ports historically checked different subsets.
    """
    names = jar.namelist()
    fail('fabric.mod.json' in names, 'fabric.mod.json is missing')
    fail('META-INF/mods.toml' not in names, 'a Forge mods.toml ships in the jar')
    fabric_mod = json.loads(jar.read('fabric.mod.json'))
    fail(fabric_mod.get('id') == mod_id, f'Mod ID mismatch: {fabric_mod.get("id")!r}, expected {mod_id!r}')
    fail(fabric_mod.get('version') == version,
         f'Version mismatch: {fabric_mod.get("version")!r}, expected {version!r}')
    if description is not None:
        fail(fabric_mod.get('description') == description, 'Description mismatch')
    if license_id is not None:
        fail(fabric_mod.get('license') == license_id,
             f'License mismatch: fabric.mod.json {fabric_mod.get("license")!r}, expected {license_id!r}')
    return fabric_mod


def check_no_forge(jar: zipfile.ZipFile, *, forbidden: tuple[bytes, ...] = (b'net/minecraftforge/',),
                   fail=require) -> None:
    """Reject class bytes that reference Forge."""
    for name in jar.namelist():
        if not name.endswith('.class'):
            continue
        body = jar.read(name)
        for marker in forbidden:
            fail(marker not in body, f'class references {marker.decode()} in {name}')


def gameplay_paths(jar: zipfile.ZipFile, *,
                   roots: tuple[str, ...] = ('assets/', 'data/'),
                   extra: tuple[str, ...] = ()) -> set[str]:
    """The non-directory gameplay entries a jar ships."""
    return {name for name in jar.namelist()
            if not name.endswith('/') and (name.startswith(roots) or name in extra)}


# --- Mixins -------------------------------------------------------------------------


def declared_mixin_configs(fabric_mod: dict | None) -> list[str]:
    """Mixin configs ``fabric.mod.json`` asks the loader to apply."""
    configs = [entry['config'] if isinstance(entry, dict) else entry
               for entry in (fabric_mod or {}).get('mixins', [])]
    return list(dict.fromkeys(configs))


def check_mixin_refmaps(jar: zipfile.ZipFile, *, label: str, fabric_mod: dict | None = None,
                        markers: tuple[str, ...] = FABRIC_REFMAP_MARKERS, fail=require) -> int:
    """Check every mixin config in ``jar`` against that jar alone; return how many.

    The configs are the ones ``fabric.mod.json`` declares plus any ``*mixins.json``
    at the jar root.  Each must
    parse, list only classes the jar contains and, when it lists any mixin, name a
    refmap that is in this same jar, parses and maps at least one member of a class in
    the config's package.  Mixin resolves the refmap from the config's own jar at
    runtime, so a refmap in a sibling jar (Mekanism's main jar, for its modules) does
    not count - that is how MEK-1 crashed while every gate passed.  ``markers`` (e.g.
    ``FABRIC_REFMAP_MARKERS``) must appear in the mappings: a refmap that still holds
    development names is as broken as a missing one.
    """
    names = set(jar.namelist())
    declared = declared_mixin_configs(fabric_mod)
    for config_name in declared:
        fail(config_name in names, f'{label}: declared mixin config {config_name} is not in the jar')
    root_configs = [name for name in names if '/' not in name and name.endswith('mixins.json')]
    configs = list(dict.fromkeys(declared + sorted(root_configs)))
    for config_name in configs:
        if config_name not in names:
            continue
        fail(config_name in declared, f'{label}: {config_name} ships but no descriptor applies it')
        try:
            config = json.loads(jar.read(config_name))
        except ValueError as error:
            fail(False, f'{label}: {config_name} is not valid JSON: {error}')
            continue
        package = config.get('package', '').replace('.', '/')
        mixins = [name for side in ('mixins', 'client', 'server') for name in config.get(side, [])]
        for mixin in mixins:
            entry = f'{package}/{mixin.replace(".", "/")}.class'
            fail(entry in names, f'{label}: {config_name} lists {mixin}, which is not in the jar')
        if config.get('plugin'):
            fail(class_entry(config['plugin']) in names,
                 f'{label}: {config_name} plugin {config["plugin"]} is not in the jar')
        if not mixins:
            continue
        refmap_name = config.get('refmap')
        fail(refmap_name, f'{label}: {config_name} lists mixins but names no refmap')
        if not refmap_name:
            continue
        fail(refmap_name in names, f'{label}: {config_name} names refmap {refmap_name}, '
                                   'which is not in the same jar')
        if refmap_name not in names:
            continue
        try:
            mappings = json.loads(jar.read(refmap_name)).get('mappings')
        except ValueError as error:
            fail(False, f'{label}: refmap {refmap_name} is not valid JSON: {error}')
            continue
        fail(isinstance(mappings, dict) and any(mappings.values()),
             f'{label}: refmap {refmap_name} for {config_name} is empty')
        if not isinstance(mappings, dict):
            continue
        own = {key: value for key, value in mappings.items()
               if value and key.startswith(package + '/')}
        fail(own, f'{label}: refmap {refmap_name} maps no mixin in {config_name}\'s package '
                  f'{config.get("package")}')
        if markers and own:
            text = json.dumps(own)
            fail(any(marker in text for marker in markers),
                 f'{label}: refmap {refmap_name} has no production ({"/".join(markers)}) names')
    return len(configs)


# --- fabric.mod.json -----------------------------------------------------------------


def check_entrypoints(jar: zipfile.ZipFile, fabric_mod: dict, *, label: str = 'Fabric',
                      fail=require) -> int:
    """Require the class behind every ``fabric.mod.json`` entrypoint in the jar; return how many."""
    names = set(jar.namelist())
    count = 0
    for key, entries in fabric_mod.get('entrypoints', {}).items():
        for entry in entries:
            value = entry['value'] if isinstance(entry, dict) else entry
            count += 1
            fail(class_entry(value) in names, f'{label}: {key} entrypoint {value} is not in the jar')
    return count


def gradle_versions(build_dir: Path) -> dict[str, str]:
    """Versions a Loom build resolves: ``group:artifact`` -> version, plus ``java``.

    Reads ``build.gradle`` literal coordinates and resolves ``${project.x}`` / ``${x}``
    from ``gradle.properties``; this repository's included builds (Fluid Physics) take
    their ``mod_version`` from their ``port.properties``.
    """
    text = (build_dir / 'build.gradle').read_text()
    properties = read_properties(build_dir / 'gradle.properties') \
        if (build_dir / 'gradle.properties').is_file() else {}
    versions = {}
    for group, artifact, version in re.findall(r"['\"]([\w.\-]+):([\w.\-]+):([^'\":@]+)['\"]", text):
        coordinate = f'{group}:{artifact}'
        variable = re.fullmatch(r'\$\{?(?:project\.)?(\w+)\}?', version)
        if variable:
            if variable.group(1) in properties:
                version = properties[variable.group(1)]
            elif coordinate in INCLUDED_BUILDS:
                version = read_properties(MODS / INCLUDED_BUILDS[coordinate] / 'port.properties')['mod_version']
            else:
                continue
        versions.setdefault(coordinate, version)
    java = re.search(r'JavaLanguageVersion\.of\((\d+)\)', text)
    if java:
        versions['java'] = java.group(1)
    return versions


def version_floor(constraint: str) -> str | None:
    """The minimum version a Fabric dependency constraint admits, or None for ``*``."""
    constraint = constraint.strip()
    if constraint in ('*', ''):
        return None
    return re.sub(r'^(>=|=|\^|~)', '', constraint).strip()


def check_depends_floor(fabric_mod: dict, build_dir: Path, *, label: str = 'Fabric',
                        required: tuple[str, ...] = REQUIRED_DEPENDENCIES,
                        extra: dict[str, str] | None = None, fail=require) -> int:
    """``fabric.mod.json`` ``depends`` floors must equal the versions ``build_dir`` builds with.

    ``required`` ids must be declared with a floor.  Any other declared dependency with a
    known coordinate (``DEPENDENCY_COORDINATES``) or listed in ``extra`` (id -> version)
    is compared when it has a floor.  Fabric API's ``+1.19.2`` build suffix is ignored.
    Returns how many floors were compared.
    """
    built = gradle_versions(build_dir)
    expected = {'java': built.get('java')}
    for dependency, coordinate in DEPENDENCY_COORDINATES.items():
        if coordinate in built:
            expected[dependency] = built[coordinate].split('+', 1)[0]
    expected.update(extra or {})
    depends = fabric_mod.get('depends', {})
    compared = 0
    for dependency in required:
        fail(expected.get(dependency), f'{label}: cannot find the {dependency} version in {build_dir}')
        fail(dependency in depends, f'{label}: fabric.mod.json does not depend on {dependency}')
        fail(dependency not in depends or version_floor(depends[dependency]),
             f'{label}: fabric.mod.json {dependency} has no minimum version')
    for dependency, constraint in depends.items():
        floor = version_floor(constraint)
        if floor is None or not expected.get(dependency):
            continue
        compared += 1
        fail(floor == expected[dependency],
             f'{label}: fabric.mod.json depends on {dependency} {constraint}, '
             f'but the build uses {expected[dependency]}')
    return compared


def check_access_widener(fabric_jar: zipfile.ZipFile, fabric_mod: dict, *,
                         label: str = 'Fabric', fail=require) -> int:
    """A widener that ships must be declared, valid and widen something; return its entries.

    A header-only widener passes a "not empty" check but widens nothing, so it hides a
    missing access entry instead of documenting one.  Ship none instead.
    """
    declared = fabric_mod.get('accessWidener')
    shipped = {name for name in fabric_jar.namelist() if name.endswith('.accesswidener')}
    fail(shipped <= ({declared} if declared else set()),
         f'{label}: undeclared access widener in the jar: {sorted(shipped - {declared})}')
    if not declared:
        return 0
    fail(declared in shipped, f'{label}: fabric.mod.json names {declared}, which is not in the jar')
    if declared not in shipped:
        return 0
    lines = [line.split('#', 1)[0].strip()
             for line in fabric_jar.read(declared).decode().splitlines()]
    lines = [line for line in lines if line]
    header = lines[0].split() if lines else []
    fail(len(header) == 3 and header[0] == 'accessWidener' and header[1] in ('v1', 'v2'),
         f'{label}: {declared} has no accessWidener header')
    entries = lines[1:]
    fail(entries, f'{label}: {declared} widens nothing; delete it and its references instead')
    return len(entries)


def check_nested_libraries(fabric_jar: zipfile.ZipFile, fabric_mod: dict, expected: tuple[str, ...], *,
                           fail=require) -> int:
    """Verify the ``include(...)`` libraries: in the jar, in ``fabric.mod.json`` and nothing else."""
    nested = {name for name in fabric_jar.namelist()
              if name.startswith('META-INF/jars/') and name.endswith('.jar')}
    declared = {entry.get('file') for entry in fabric_mod.get('jars', [])}
    for library in expected:
        fail(library in nested, f'Missing bundled library in the JAR: {library}')
        fail({'file': library} in fabric_mod.get('jars', []),
             f'Missing bundled library in fabric.mod.json jars: {library}')
    fail(nested == declared == set(expected),
         f'Bundled libraries differ: JAR {sorted(nested)}, descriptor {sorted(declared)}, '
         f'expected {sorted(expected)}')
    return len(expected)


def included_libraries(build_dir: Path) -> tuple[str, ...]:
    """The ``META-INF/jars`` names Loom gives the ``include(...)`` dependencies of a build.

    A Maven dependency keeps its artifact file name (``energy-2.3.0.jar``).  An included
    build's jar is named after its ``base.archivesName`` and ``port.properties`` version.
    Resolved rather than restated so a version bump cannot skip the check.
    """
    text = (build_dir / 'build.gradle').read_text()
    versions = gradle_versions(build_dir)
    libraries = []
    for coordinate in re.findall(r"include\(\s*\w+\(\s*['\"]([^'\"]+)['\"]", text):
        group, artifact, _ = coordinate.split(':', 2)
        key = f'{group}:{artifact}'
        if key in INCLUDED_BUILDS:
            project = MODS / INCLUDED_BUILDS[key]
            archive = re.search(r"base\.archivesName\s*=\s*['\"]([^'\"]+)['\"]",
                                (project / 'build.gradle').read_text()).group(1)
            libraries.append(f'{archive}-{versions[key]}.jar')
        else:
            libraries.append(f'{artifact}-{versions[key]}.jar')
    return tuple(f'META-INF/jars/{name}' for name in libraries)


# --- GameTests ----------------------------------------------------------------------


def gametest_class_set(*roots: Path) -> set[str]:
    """The relative class paths a GameTest source set would compile to."""
    return {path.relative_to(root).with_suffix('').as_posix()
            for root in roots if root.is_dir() for path in root.rglob('*.java')}


def check_gametests(jars: tuple[zipfile.ZipFile, ...], *roots: Path,
                    class_substrings: tuple[str, ...] = (),
                    entry_substrings: tuple[str, ...] = ('/gametest/',),
                    entry_suffixes: tuple[str, ...] = ('.snbt',),
                    entry_prefixes: tuple[str, ...] = (),
                    fail=require) -> None:
    """Reject compiled GameTest classes and their package-relative fixtures.

    ``class_substrings`` catches classes that are not in the known source roots but
    still advertise themselves as GameTests (the pre-helper gates used this broad
    marker); ``roots`` catches the normally compiled ones.
    """
    classes = gametest_class_set(*roots)
    for jar in jars:
        for name in jar.namelist():
            if name.endswith('.class'):
                fail(outer_class(name) not in classes, f'GameTest class shipped: {name}')
                fail(not any(part in name.lower() for part in class_substrings),
                     f'GameTest class shipped: {name}')
            fail(not any(part in name for part in entry_substrings)
                 and not any(name.endswith(suffix) for suffix in entry_suffixes)
                 and not any(name.startswith(prefix) for prefix in entry_prefixes),
                 f'GameTest fixture shipped: {name}')


def resource_files(root: Path) -> set[str]:
    return {path.relative_to(root).as_posix() for path in root.rglob('*') if path.is_file()} \
        if root.is_dir() else set()


def check_gametest_fixtures(jars: tuple[zipfile.ZipFile, ...], src: Path, *, fail=require) -> int:
    """No file from a GameTest resource root may ship, by path; return how many were checked.

    Generalises BuildCraft's arena check: its fixture is ``data/buildcraft/structures/arena.nbt``,
    which no name-based rule (``/gametest/``, ``.snbt``) recognises.  GameTest resource
    roots are ``src/gametest*/resources``; paths that a production root also provides
    (each GameTest mod's own ``fabric.mod.json``, for example) are not fixtures.
    """
    gametest, production = set(), set()
    for root in src.glob('**/resources'):
        parts = root.relative_to(src).parts
        (gametest if any(part.startswith('gametest') for part in parts) else production) \
            .update(resource_files(root))
    fixtures = gametest - production
    for jar in jars:
        for name in sorted(fixtures & set(jar.namelist())):
            fail(False, f'GameTest fixture shipped: {name}')
    return len(fixtures)


_JAVA_TOKEN = re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'', re.S)
_ANNOTATION_ARGS = r'(?:\s*\((?:[^()]|\([^()]*\))*\))?'
_GAMETEST_METHOD = re.compile(
    r'@GameTest\b' + _ANNOTATION_ARGS + r'(?:\s*@\w+(?:\.\w+)*' + _ANNOTATION_ARGS +
    r'|\s*(?:public|protected|private|static|final|synchronized))*\s+void\s+(\w+)\s*\(')
_GENERATOR = re.compile(r'@GameTestGenerator\b')


def java_code(path: Path) -> str:
    """A Java source with comments removed and string literals emptied."""
    def replace(match):
        token = match.group(0)
        return ' ' if token.startswith('/') else token[0] * 2
    return _JAVA_TOKEN.sub(replace, path.read_text(encoding='utf-8'))


def gametest_identity(simple: str, method: str) -> str:
    """A test's runtime name: ``<simple class>.<method>`` in lower case.

    Vanilla, Fabric and the ports' generators all name a test this way, so two classes
    declaring the same method (Mekanism's fission and fusion
    ``reactorContentsSurviveSaveAndLoad``) are two tests.
    """
    return f'{simple}.{method}'.lower()


def gametest_methods(path: Path) -> set[str]:
    """Names of the ``@GameTest`` methods a Java source declares (static or instance)."""
    return set(_GAMETEST_METHOD.findall(java_code(path)))


class GameTestSources:
    """The Java sources a GameTest source set compiles, indexed by class."""

    def __init__(self, *roots: Path):
        self.files = {}
        for root in roots:
            for path in sorted(root.rglob('*.java')) if root.is_dir() else ():
                self.files[path.relative_to(root).with_suffix('').as_posix().replace('/', '.')] = path

    def resolve(self, simple: str, near: str) -> str | None:
        """The class a simple name refers to from ``near``: same package first, else unique."""
        package = near.rpartition('.')[0]
        if f'{package}.{simple}' in self.files:
            return f'{package}.{simple}'
        matches = [name for name in self.files if name.rpartition('.')[2] == simple]
        return matches[0] if len(matches) == 1 else None

    def tests(self, entry_classes: Iterable[str]) -> dict[str, str]:
        """``{gametest_identity: "Class.method"}`` for the classes the GameTest mod registers.

        A registered class contributes its ``@GameTest`` methods.  A
        ``@GameTestGenerator`` in it contributes, in this order of evidence: the tests
        of every GameTest class it names as ``X.class``; the generators of classes it
        calls (``Shared.sharedTests()``); or, when it scans its package at runtime
        (``Class.forName``/``getResource``), every GameTest class in that package.  A
        generator none of these explain raises, so a new pattern is taught here instead
        of silently counting no tests.  Two tests with one identity fail: the runtime
        would register the same name twice.
        """
        found: dict[str, str] = {}
        owners: dict[str, str] = {}
        seen: set[str] = set()

        def visit(name: str) -> None:
            if name in seen:
                return
            seen.add(name)
            path = self.files.get(name)
            require(path is not None, f'FAIL: GameTest class {name} has no source')
            simple = name.rpartition('.')[2]
            for method in sorted(gametest_methods(path)):
                identity, display = gametest_identity(simple, method), f'{simple}.{method}'
                require(owners.get(identity, name) == name,
                        f'FAIL: GameTests in {owners.get(identity)} and {name} share the runtime name {identity}')
                found[identity], owners[identity] = display, name
            code = java_code(path)
            if not _GENERATOR.search(code):
                return
            targets = {self.resolve(ref, name) for ref in re.findall(r'\b([A-Z]\w*)\.class\b', code)
                       if ref != simple}
            targets = {target for target in targets
                       if target and gametest_methods(self.files[target])}
            callees = {self.resolve(ref, name) for ref in re.findall(r'\b([A-Z]\w*)\.\w+\s*\(', code)
                       if ref != simple}
            callees = {callee for callee in callees
                       if callee and _GENERATOR.search(java_code(self.files[callee]))}
            if not targets and not callees and re.search(r'Class\.forName|getResource', code):
                package = name.rpartition('.')[0]
                targets = {other for other in self.files
                           if other.rpartition('.')[0] == package and gametest_methods(self.files[other])}
            require(targets or callees, f'FAIL: cannot tell which tests the generator in {name} registers')
            for target in sorted(targets | callees):
                visit(target)

        for entry in entry_classes:
            visit(entry)
        return found


def fabric_gametest_entrypoints(descriptor: Path) -> list[str]:
    """Classes Fabric registers: the ``fabric-gametest`` entrypoints of the GameTest mod."""
    entries = json.loads(descriptor.read_text()).get('entrypoints', {}).get('fabric-gametest', [])
    return [entry['value'] if isinstance(entry, dict) else entry for entry in entries]


def registered_gametests(mod: Path) -> dict[str, str]:
    """The GameTests a port's GameTest mod registers.

    Fabric compiles ``src/gametestCommon`` + ``src/gametestFabric`` and registers the
    ``fabric-gametest`` entrypoints of ``src/gametestFabric/resources/fabric.mod.json``.
    """
    sources = GameTestSources(mod / 'src/gametestCommon/java', mod / 'src/gametestFabric/java')
    return sources.tests(fabric_gametest_entrypoints(mod / 'src/gametestFabric/resources/fabric.mod.json'))


def check_registered_gametests(mod: Path, *, fail=require) -> int:
    """The GameTest mod registers tests, and every shared ``@GameTest`` runs; return how many run.

    A ``@GameTest`` in ``src/gametestCommon`` that no entrypoint reaches compiles but never runs.
    """
    registered = registered_gametests(mod)
    fail(registered, f'no GameTests registered for {mod.name}')
    common = GameTestSources(mod / 'src/gametestCommon/java')
    for name, path in sorted(common.files.items()):
        simple = name.rpartition('.')[2]
        for method in sorted(gametest_methods(path)):
            fail(gametest_identity(simple, method) in registered,
                 f'GameTest {simple}.{method} in src/gametestCommon is not registered by any '
                 'fabric-gametest entrypoint')
    return len(registered)


def check_fabric_jar(jar: zipfile.ZipFile, fabric_mod: dict, *, build_dir: Path, src: Path,
                     nested: tuple[str, ...], label: str, extra_depends: dict[str, str] | None = None,
                     fail=require) -> dict[str, int]:
    """Run every shared jar check on one jar; return counts for the PASS line.

    Mixin configs and refmaps, entrypoints, ``depends`` floors against ``build_dir``,
    the access widener, nested libraries and GameTest resource fixtures.  The descriptor,
    Forge references and GameTest classes stay explicit in the gates because their
    options differ per port.
    """
    return {
        'mixin configs': check_mixin_refmaps(jar, label=label, fabric_mod=fabric_mod, fail=fail),
        'entrypoints': check_entrypoints(jar, fabric_mod, label=label, fail=fail),
        'dependency floors': check_depends_floor(fabric_mod, build_dir, label=label,
                                                 extra=extra_depends, fail=fail),
        'access entries': check_access_widener(jar, fabric_mod, label=label, fail=fail),
        'nested libraries': check_nested_libraries(jar, fabric_mod, nested, fail=fail),
        'fixture paths': check_gametest_fixtures((jar,), src, fail=fail),
    }


def summary(counts: dict[str, int]) -> str:
    return ', '.join(f'{value} {key}' for key, value in counts.items())


def print_hashes(*paths: Path) -> None:
    """Print the SHA-256 of each artifact, matching the existing gate output."""
    for path in paths:
        print(f'{hashlib.sha256(path.read_bytes()).hexdigest()}  {path.name}')
