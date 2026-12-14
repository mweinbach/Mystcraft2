#!/usr/bin/env python3
"""Validate the built Mystcraft jar."""
from pathlib import Path
import json
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'mystcraft-fabric-1.19.2-{version}.jar'

GAMETEST_SOURCES = [MOD / 'src' / name / 'java' for name in ('gametestCommon', 'gametestFabric')]
fluid_physics = checks.read_properties(MOD.parent / 'fluidphysics/port.properties')
NESTED = (
    'META-INF/jars/mixinextras-fabric-0.4.1.jar',
    f"META-INF/jars/fluidphysics-fabric-1.19.2-{fluid_physics['mod_version']}.jar",
)
ICON = 'assets/mystcraft/icon.png'
REPOSITORY = 'https://github.com/mweinbach/Mystcraft2'
BIOME_TAG = 'data/mystcraft/tags/worldgen/biome/has_exploration.json'
MIXINS = 'mystcraft.fabric.mixins.json'
NAMESPACE = 'net/mystcraft/fabric/mixin/'
COMMON_HOOKS = ('AgePvpMixin', 'AgeChunkTickMixin', 'AgeWeatherTemperatureMixin', 'AgeWeatherChunkMixin',
                'ServerPlayerDimensionIdentityMixin', 'VillageHousePoolMixin', 'DeferredCrystalChunkSaveMixin',
                'ArchivistCareerMixin', 'HopperBookPickupMixin', 'BookAttackPacketMixin')
VISUAL_HOOKS = ('AgeWaterColorMixin', 'AgeSkyColorMixin', 'AgeLightmapMixin', 'AgeBiomeTemperatureMixin',
                'AgeCelestialTimeMixin', 'AgeCloudHeightMixin', 'AgeClientWeatherMixin', 'DynamicPageItemMixin',
                'DynamicPageDisconnectMixin', 'AgeCelestialSkyMixin', 'InkFogMixin', 'InkCameraMixin')


checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    checks.require(jar.testzip() is None, 'Corrupt artifact')
    fabric_mod = checks.check_descriptor(jar, mod_id='mystcraft', version=version,
                                         description=metadata['mod_description'],
                                         license_id=metadata['mod_license'])
    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=NESTED, label='mystcraft')
    checks.require(fabric_mod['depends'].get('fluidphysics'), 'Mystcraft must depend on Fluid Physics')
    checks.require(fabric_mod.get('icon') == ICON and ICON in jar.namelist(), 'Icon missing')
    for key in ('homepage', 'sources', 'issues'):
        checks.require(fabric_mod.get('contact', {}).get(key, '').startswith(REPOSITORY), f'contact.{key} missing')
    checks.require(BIOME_TAG in jar.namelist(), 'Exploration biome tag missing')
    checks.check_no_forge(jar)
    checks.check_gametests((jar,), *GAMETEST_SOURCES)
    tests = checks.check_registered_gametests(MOD)

    settings = json.loads(jar.read(MIXINS))
    checks.require(settings.get('required') is True, f'{MIXINS} must be required')
    mappings = json.loads(jar.read(settings['refmap']))['mappings']
    dropped_book = mappings[NAMESPACE + 'ServerLevelMixin']['addFreshEntity']
    checks.require('method_8649' in dropped_book and 'class_3218' in dropped_book, 'Missing production mixin mapping')
    for name in COMMON_HOOKS:
        checks.require(name in settings.get('mixins', []), f'Missing common hook: {name}')
        checks.require('method_' in json.dumps(mappings.get(NAMESPACE + name, {})), f'Missing production mapping: {name}')
    # The legacy treasure tables are edited through LootTableEvents.MODIFY, not a mixin.
    checks.require('LegacyTreasureLootMixin' not in settings.get('mixins', []), 'Use LootTableEvents, not a loot mixin')
    # Black ink's entity, boat and path-type physics come from the bundled Fluid Physics library.
    for name in ('InkEntityPhysicsMixin', 'InkBoatPhysicsMixin'):
        checks.require(name not in settings.get('mixins', []) + settings.get('client', []),
                       f'Hand-rolled ink physics mixin is back; register ink with Fluid Physics instead: {name}')
        checks.require(f'{NAMESPACE}{name}.class' not in jar.namelist(), f'Stale ink physics mixin shipped: {name}')
    accessor = 'WorldGenRegionBoundsMixin'
    checks.require(accessor in settings.get('mixins', []), 'Missing bounds accessor')
    checks.require('field_' in json.dumps(mappings.get(NAMESPACE + accessor, {})), 'Missing production field mapping')
    for name in VISUAL_HOOKS:
        checks.require(name in settings.get('client', []), f'Missing client-only visual hook: {name}')
        checks.require(name not in settings.get('mixins', []), f'Client visual hook loaded on server: {name}')
        checks.require('method_' in json.dumps(mappings.get(NAMESPACE + name, {})), f'Missing production mapping: {name}')
    paths = checks.gameplay_paths(jar)
    print(f'PASS: {len(paths)} gameplay resources; {checks.summary(counts)}; {tests} GameTests registered; '
          'metadata and production refmap valid.')
checks.print_hashes(fabric)
