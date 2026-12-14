#!/usr/bin/env python3
"""Validate the built ProjectE jar.

Classes keep upstream's `moze_intel.projecte` packages and are compiled as checked in: the port has no Forge API layer
(`ports.projecte.lib`) and no build-time source rewrite. Fabric tag bridges replace some shared `forge:` tag files and add the rest; everything else under
assets/ and data/ is the bytes of src/main. Adapted from the Mekanism port's gate (mods/mekanism/scripts/check_jar.py),
MIT.
"""
from pathlib import Path
import json
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'projecte-fabric-1.19.2-{version}.jar'

MIXIN_CONFIG = 'projecte.mixins.json'
MIXIN_REFMAP = 'projecte.refmap.json'
NESTED = checks.included_libraries(MOD / 'fabric')
NOTICE = 'META-INF/ProjectE-NOTICE.md'
ATTRIBUTION = 'META-INF/ProjectE-UPSTREAM.md'
LICENSES = 'META-INF/licenses/projecte/'
GAMETEST_ROOTS = (MOD / 'src/gametestCommon/java', MOD / 'src/gametestFabric/java')
# Upstream integrations whose mods have no Fabric 1.19.2 build (UPSTREAM.md); their sources stay in src/main but are
# not built. Upstream shaded Commons Math into its jar; this one nests it.
UNBUILT = (
    'moze_intel/projecte/integration/top/',
    'moze_intel/projecte/integration/crafttweaker/nss/ExpandCrTTypes$IFluidStackExpansion',
    'moze_intel/projecte/shaded/',
)
# Fabric-only data besides the tag bridges: the Trinkets slots, entity assignment and item tags that stand in for
# upstream's Curios IMC and data/curios tags, and the Klein Star slot's name for Trinkets' screen. Item Alchemy (a
# Fabric-only EMC mod Tekxit ships) has the same recipes as five of ProjectE's with its own outputs, and the crafting
# table gives only one of them. Those five load only without Item Alchemy, and recipes/itemalchemy/ holds
# rearranged ones (same ingredients, so the same EMC) that load only with it.
ITEM_ALCHEMY_RECIPES = tuple(f'data/projecte/recipes/{name}.json' for name in (
    'philosophers_stone', 'philosophers_stone_alt', 'collector_mk1', 'medium_covalence_dust', 'high_covalence_dust'))
FABRIC_ONLY_RESOURCES = ('data/trinkets/', 'assets/trinkets/lang/', 'data/projecte/recipes/itemalchemy/',
                         *ITEM_ALCHEMY_RECIPES)
require = checks.require


class SourceTree(dict):
    """A source tree's ``relative path -> bytes`` mapping, listable like a jar."""

    def namelist(self):
        return list(self)


def files_under(root):
    if not root.is_dir():
        return SourceTree()
    return SourceTree((path.relative_to(root).as_posix(), path.read_bytes())
                      for path in root.rglob('*') if path.is_file())


def gameplay(entries):
    return checks.gameplay_paths(entries, extra=('pack.mcmeta', 'logo.png'))


main = files_under(MOD / 'src/main/resources')
fabric_src = files_under(MOD / 'src/fabric/resources')

checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    require(jar.testzip() is None, 'corrupt artifact')
    names = set(jar.namelist())

    fabric_mod = checks.check_descriptor(jar, mod_id=metadata['mod_id'], version=version,
                                         license_id=metadata['mod_license'])
    require(fabric_mod.get('mixins') == [MIXIN_CONFIG], 'fabric.mod.json must list only the mixin config')
    require(fabric_mod.get('accessWidener') == 'projecte.accesswidener', 'missing access widener')

    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src', nested=NESTED,
                                     label='projecte')
    checks.check_no_forge(jar)
    checks.check_gametests((jar,), *GAMETEST_ROOTS, class_substrings=('gametest',))
    tests = checks.check_registered_gametests(MOD)

    classes = {name for name in names if name.endswith('.class') and name.startswith('moze_intel/')}
    for prefix in UNBUILT:
        require(not any(name.startswith(prefix) for name in names), f'unbuilt integration shipped: {prefix}')
    for name in ('CuriosIntegration',):
        entry = f'moze_intel/projecte/integration/curios/{name}.class'
        require(entry in names and b'dev/emi/trinkets' in jar.read(entry), f'{name} should use Trinkets')
    require(any(name.startswith('ports/projecte/fabric/') for name in names), 'missing ports/projecte/fabric/')
    require(not any(name.startswith('ports/projecte/lib/') for name in names), 'the removed Forge API layer shipped')

    config = json.loads(jar.read(MIXIN_CONFIG))
    require(config.get('required') is True, 'mixin config must be required')
    require(config.get('package') == 'ports.projecte.fabric.mixin', 'mixin package changed')
    require(config.get('refmap') == MIXIN_REFMAP, 'mixin refmap name changed')
    package = config['package'].replace('.', '/') + '/'
    declared_classes = {package + name.replace('.', '/') for name in config.get('mixins', []) + config.get('client', [])}
    for name in names:
        if name.startswith(package) and name.endswith('.class'):
            require(checks.outer_class(name) in declared_classes, f'non-mixin class in the mixin package: {name}')
    for name in declared_classes:
        require(name + '.class' in names, f'declared mixin missing: {name}')
    mappings = json.loads(jar.read(MIXIN_REFMAP))['mappings']
    for name in declared_classes:
        mapped = json.dumps(mappings.get(name, {}))
        if mapped not in ('{}', 'null'):
            require(any(prefix in mapped for prefix in ('method_', 'field_', 'class_')),
                    f'mixin mapping is not intermediary: {name}')

    # A Fabric file at the same path replaces the shared one.
    expected = (gameplay(main) - set(fabric_src)) | gameplay(fabric_src)
    paths = gameplay(jar)
    require(paths == expected, 'gameplay paths differ from sources: ' + ', '.join(sorted(paths ^ expected)[:8]))
    bridges = gameplay(fabric_src)
    outside = sorted(path for path in bridges
                     if not path.startswith(('data/c/tags/', 'data/forge/tags/') + FABRIC_ONLY_RESOURCES))
    require(not outside, 'Fabric-only resources outside the tag bridges: ' + ', '.join(outside[:8]))
    overrides = set(main) & set(fabric_src)
    for name in sorted(paths):
        source = fabric_src if name in fabric_src else main
        require(jar.read(name) == source[name], f'resource does not match its source: {name}')
    for name in ITEM_ALCHEMY_RECIPES:
        copy = json.loads(fabric_src[name])
        require(copy.pop('fabric:load_conditions', None) is not None, f'{name} lost its Item Alchemy condition')
        require(copy == json.loads(main[name]), f'{name} differs from the shared recipe beyond its load condition')

    require('LICENSE' in names and jar.read('LICENSE') == (MOD / 'LICENSE').read_bytes(), 'upstream LICENSE mismatch')
    require(NOTICE in names and jar.read(NOTICE) == (MOD / 'NOTICE.md').read_bytes(), 'NOTICE.md missing or different')
    require(ATTRIBUTION in names and jar.read(ATTRIBUTION) == (MOD / 'UPSTREAM.md').read_bytes(),
            'UPSTREAM.md missing or different')
    for path in sorted((MOD / 'licenses').iterdir()):
        require(jar.read(LICENSES + path.name) == path.read_bytes(), f'license mismatch: {path.name}')

    print(f'PASS: {len(classes)} ProjectE classes, {len(paths)} gameplay resources, '
          f'{len(overrides)} Fabric tag-bridge overrides, {len(bridges - overrides)} Fabric-only resources; '
          f'{checks.summary(counts)}; {tests} GameTests registered; mixins, nested libraries and attribution valid.')
checks.print_hashes(fabric)
