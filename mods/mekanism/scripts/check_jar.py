#!/usr/bin/env python3
"""Validate the built Mekanism jars: the main mod and its generators, tools and additions modules.

Shared classes keep upstream's `mekanism` package and are compiled as checked in: the port has no Forge API layer
(`ports.mekanism.lib`) and no build-time source rewrite. Fabric tag bridges replace some shared data files; everything else under assets/ and data/ is the
bytes of src/main.
"""
from pathlib import Path
import json
import zipfile

import sys
sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'mekanism-fabric-1.19.2-{version}.jar'

MIXIN_CONFIG = 'mekanism.mixins.json'
MIXIN_REFMAP = 'mekanism.refmap.json'
fluid_physics = checks.read_properties(MOD.parent / 'fluidphysics/port.properties')
NESTED = (
    'META-INF/jars/energy-2.3.0.jar',
    'META-INF/jars/fabric-permissions-api-0.3.1.jar',
    'META-INF/jars/core-3.6.6.jar',
    'META-INF/jars/toml-3.6.6.jar',
    'META-INF/jars/maven-artifact-3.8.5.jar',
    f"META-INF/jars/fluidphysics-fabric-1.19.2-{fluid_physics['mod_version']}.jar",
)
EMC = (
    'data/mekanism/pe_custom_conversions/mekanism.json',
    'data/mekanism/default_emcs/mekanism.json',
)
# The build expands tokens in these.
EXPANDED = {'pack.mcmeta'}
ATTRIBUTION = 'META-INF/Mekanism-UPSTREAM.md'
GAMETEST_ROOTS = (
    MOD / 'src/gametestCommon/java',
    MOD / 'src/gametestFabric/java',
)
# Upstream integrations with mods that have no Fabric 1.19.2 build: The One Probe, Curios, the ProjectE mappers (the
# ProjectE port reads Mekanism's EMC data instead), Flux Networks' long energy capability, Recipe Stages, and the
# CraftTweaker fluid stack API (parity/19-crafttweaker.md). Their upstream sources stay in src/main but are not built.
_CRT = 'mekanism/common/integration/crafttweaker/'
UNBUILT = (
    'mekanism/common/integration/lookingat/theoneprobe/',
    'mekanism/common/integration/curios/ForgeCurios',
    'mekanism/client/render/MekanismCurioRenderer',
    'mekanism/common/integration/projecte/',
    'mekanism/common/integration/energy/fluxnetworks/',
    'mekanism/common/integration/recipestages/RecipeStagesBridge',
    _CRT + 'projecte/',
    _CRT + 'content/ForgeCrTContentRegistration',
    _CRT + 'CrTIngredientExpansion$IFluidStackExpansion',
    _CRT + 'CrTIngredientExpansion$CTFluidIngredientExpansion',
    _CRT + 'recipe/CrTFluidToFluidRecipe',
    _CRT + 'recipe/CrTRotaryRecipe',
    _CRT + 'recipe/handler/FluidToFluidRecipeHandler',
    _CRT + 'recipe/handler/FluidSlurryToSlurryRecipeHandler',
    _CRT + 'recipe/handler/PressurizedReactionRecipeHandler',
    _CRT + 'recipe/handler/RotaryRecipeHandler',
    _CRT + 'recipe/handler/ElectrolysisRecipeHandler',
    _CRT + 'recipe/manager/FluidToFluidRecipeManager',
)
# Integrations that must be in the jar.
REQUIRED_CLASSES = (
    'mekanism/common/integration/lookingat/wthit/',
    'mekanism/common/integration/lookingat/jade/',
    'mekanism/common/integration/computer/computercraft/FabricPeripheralProvider',
    'mekanism/common/integration/computer/computercraft/MekanismPeripheral',
    'mekanism/common/integration/curios/FabricTrinkets',
    'mekanism/common/integration/curios/CuriosIntegration',
    'mekanism/common/network/to_server/PacketModeChangeCurios',
    'mekanism/common/integration/gender/GenderArmorCapability',
    'mekanism/common/integration/recipestages/RecipeStagesCompat',
    'ports/mekanism/fabric/',
)


def require(condition, message):
    if not condition:
        raise SystemExit(f'FAIL: {message}')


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
    """The gameplay paths a built jar or a source tree ships."""
    return checks.gameplay_paths(entries, extra=('pack.mcmeta', 'logo.png'))


main = files_under(MOD / 'src/main/resources')
fabric_src = files_under(MOD / 'src/fabric/resources')

checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    require(jar.testzip() is None, 'corrupt artifact')
    names = set(jar.namelist())

    fabric_mod = checks.check_descriptor(jar, mod_id=metadata['mod_id'], version=version,
                                         license_id=metadata['mod_license'], fail=require)
    require(fabric_mod['depends'].get('team_reborn_energy'), 'Mekanism must depend on Team Reborn Energy')
    require(fabric_mod['depends'].get('fluidphysics'), 'Mekanism must depend on Fluid Physics')
    require(fabric_mod.get('mixins') == [MIXIN_CONFIG], 'fabric.mod.json must list the mixin config')
    require(fabric_mod.get('accessWidener') == 'mekanism.accesswidener', 'missing access widener')

    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=NESTED, label='mekanism', fail=require)
    checks.check_no_forge(jar, fail=require)
    checks.check_gametests((jar,), *GAMETEST_ROOTS, class_substrings=('gametest',), fail=require)
    # One GameTest mod covers Mekanism and its modules.
    tests = checks.check_registered_gametests(MOD, fail=require)

    classes = {name for name in names if name.endswith('.class') and name.startswith('mekanism/')}
    require(not any(name.startswith(UNBUILT) for name in names), 'an integration without a Fabric mod is built')
    for prefix in REQUIRED_CLASSES:
        require(any(name.startswith(prefix) for name in names), f'the jar is missing {prefix}')
    require(not any(name.startswith('ports/mekanism/lib/') for name in names), 'the removed Forge API layer shipped')
    require(not any(b'net/minecraftforge/' in jar.read(name) for name in names if name.endswith('.class')),
            'a class still references net.minecraftforge')

    config = json.loads(jar.read(MIXIN_CONFIG))
    require(config.get('required') is True, 'mixin config must be required')
    require(config.get('package') == 'ports.mekanism.fabric.mixin', 'mixin package changed')
    require(config.get('refmap') == MIXIN_REFMAP, 'mixin refmap name changed')
    mixin_names = config.get('mixins', []) + config.get('client', [])
    package = config['package'].replace('.', '/') + '/'
    declared_classes = {package + name.replace('.', '/') for name in mixin_names}
    for name in names:
        if name.startswith(package) and name.endswith('.class'):
            require(checks.outer_class(name) in declared_classes, f'non-mixin class in the mixin package: {name}')
    for name in declared_classes:
        require(name + '.class' in names, f'declared mixin missing: {name}')
    # Interface mixins only add an interface, so they have no member to remap.
    # Injected members must be intermediary names; an empty entry is not a dev-named mapping.
    mappings = json.loads(jar.read(MIXIN_REFMAP))['mappings']
    require(any('method_' in json.dumps(entry) or 'field_' in json.dumps(entry) for entry in mappings.values()),
            'mixin refmap has no production mappings')
    for name in declared_classes:
        mapped = json.dumps(mappings.get(name, {}))
        if mapped not in ('{}', 'null'):
            require(any(prefix in mapped for prefix in ('method_', 'field_', 'class_')),
                    f'mixin mapping is not intermediary: {name}')

    # A Fabric file at the same path replaces the shared one.
    expected = (gameplay(main) - set(fabric_src)) | gameplay(fabric_src)
    paths = gameplay(jar)
    require(paths == expected, 'gameplay paths differ from sources: ' + ', '.join(sorted(paths ^ expected)[:8]))
    overrides = set(main) & set(fabric_src)
    for name in sorted(paths):
        source = fabric_src if name in fabric_src else main
        if name not in EXPANDED:
            require(jar.read(name) == source[name], f'resource does not match its source: {name}')
    for name in EMC:
        require(name in paths and name not in fabric_src, f'EMC data must come from src/main: {name}')

    require(ATTRIBUTION in names, 'missing upstream attribution')
    require(jar.read(ATTRIBUTION) == (MOD / 'UPSTREAM.md').read_bytes(), 'UPSTREAM.md in the jar does not match')
    require('LICENSE' in names and jar.read('LICENSE') == (MOD / 'LICENSE').read_bytes(), 'LICENSE mismatch')
    for name in ('Mekanism-LICENSE.txt', 'PORT-LICENSE.txt', 'Forge-LICENSE.txt'):
        entry = f'META-INF/licenses/mekanism/{name}'
        require(jar.read(entry) == (MOD / 'licenses' / name).read_bytes(), f'license mismatch: {name}')

    print(f'PASS: {len(classes)} Mekanism classes, {len(paths)} gameplay resources, '
          f'{len(overrides)} Fabric tag-bridge overrides; {checks.summary(counts)}; {tests} GameTests registered; '
          'mixins, nested libraries, EMC data and attribution valid.')


MODULES = (
    ('generators', 'mekanismgenerators', True),
    ('tools', 'mekanismtools', True),
    ('additions', 'mekanismadditions', True),
)


def check_module(name, mod_id, expect_emc):
    """One extra mod id in its own jar, with the module's classes and resources."""
    path = MOD / 'fabric/build/libs' / f'{mod_id}-fabric-1.19.2-{version}.jar'
    checks.assert_built(path)
    shared = files_under(MOD / 'src' / name / 'resources')
    prefix = f'mekanism/{name}/'
    entry = f'ports/mekanism/{name}/fabric/'
    emc_names = (
        f'data/{mod_id}/pe_custom_conversions/{mod_id}.json',
        f'data/{mod_id}/default_emcs/{mod_id}.json',
    )
    with zipfile.ZipFile(path) as jar:
        require(jar.testzip() is None, f'{mod_id}: corrupt artifact')
        names = set(jar.namelist())

        fabric_mod = checks.check_descriptor(jar, mod_id=mod_id, version=version,
                                             license_id=metadata['mod_license'], fail=require)
        require(fabric_mod['depends'].get('mekanism'), f'{mod_id}: must depend on mekanism')
        # Each module jar must carry its own mixin config's refmap (MEK-1) and nests nothing.
        counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src', nested=(),
                                         label=mod_id, extra_depends={'mekanism': version}, fail=require)
        checks.check_no_forge(jar, fail=require)
        checks.check_gametests((jar,), *GAMETEST_ROOTS, class_substrings=('gametest',), fail=require)
        classes = {entry_name for entry_name in names if entry_name.endswith('.class') and entry_name.startswith(prefix)}
        require(classes, f'{mod_id}: no module classes')
        require(any(entry_name.startswith(entry) and entry_name.endswith('.class') for entry_name in names),
                f'{mod_id}: missing entrypoint under {entry}')
        paths = gameplay(jar)
        expected = gameplay(shared) | {'logo.png'}
        # generate_fabric_tags.py writes the module's c: tags into its Fabric resources. They are new paths, never
        # replacements: Loom fails on a path the module's Fabric and shared folders both have.
        bridges = files_under(MOD / 'src' / name / 'fabric/resources')
        bridge_paths = gameplay(bridges)
        outside = sorted(path for path in bridge_paths if not path.startswith(('data/c/tags/', 'data/forge/tags/')))
        require(not outside, f'{mod_id}: Fabric-only resources outside the tag bridges: ' + ', '.join(outside[:8]))
        require(not bridge_paths & expected, f'{mod_id}: Fabric tag bridge replaces a shared file: '
                + ', '.join(sorted(bridge_paths & expected)[:8]))
        require(paths == expected | bridge_paths,
                f'{mod_id}: gameplay paths differ: ' + ', '.join(sorted(paths ^ (expected | bridge_paths))[:8]))
        for entry_name in sorted(bridge_paths):
            require(jar.read(entry_name) == bridges[entry_name], f'{mod_id}: Fabric tag bridge differs: {entry_name}')
        for entry_name in sorted(expected - {'logo.png'}):
            require(jar.read(entry_name) == shared[entry_name], f'{mod_id}: resource differs: {entry_name}')
        require(jar.read('logo.png') == (MOD / 'src/main/resources/logo.png').read_bytes(), f'{mod_id}: logo mismatch')
        for entry_name in emc_names:
            require((entry_name in paths) == expect_emc,
                    f'{mod_id}: EMC data {"missing" if expect_emc else "unexpected"}: {entry_name}')
        require(ATTRIBUTION in names, f'{mod_id}: missing upstream attribution')
        require(jar.read(ATTRIBUTION) == (MOD / 'UPSTREAM.md').read_bytes(), f'{mod_id}: UPSTREAM.md mismatch')
        require('LICENSE' in names and jar.read('LICENSE') == (MOD / 'LICENSE').read_bytes(), f'{mod_id}: LICENSE mismatch')
    print(f'PASS: {mod_id} {len(classes)} classes, {len(expected)} gameplay resources, '
          f'{len(bridge_paths)} Fabric tag bridges; {checks.summary(counts)}.')
    checks.print_hashes(path)


for module_name, module_id, module_emc in MODULES:
    check_module(module_name, module_id, module_emc)

checks.print_hashes(fabric)
