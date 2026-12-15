#!/usr/bin/env python3
"""Validate the built Thermal Series jar."""
from pathlib import Path
import json
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'thermal-fabric-1.19.2-{version}.jar'

NESTED = checks.included_libraries(MOD / 'fabric')
NOTICE = 'META-INF/Thermal-NOTICE.md'
MIXINS = {'cofh_core.mixins.json': 'cofh.core.mixin', 'thermal.mixins.json': 'cofh.thermal.core.mixin',
          'ensorcellation.mixins.json': 'cofh.ensorcellation.mixin'}
PROVIDES = {'cofh_core', 'thermal_foundation', 'thermal_expansion', 'thermal_innovation',
            'thermal_cultivation', 'thermal_locomotion'}
PROVIDES |= {'tools_complement'}
PROVIDES |= {'thermal_integration'}
PROVIDES |= {'archers_paradox'}
PROVIDES |= {'ensorcellation'}
PROVIDES |= {'redstone_arsenal'}
MIXINS |= {'redstone_arsenal.mixins.json': 'cofh.redstonearsenal.mixin'}
MIXINS |= {'cofh_reach.mixins.json': 'cofh.core.reach.mixin'}
PROVIDES |= {'thermaldynamics'}
PROVIDES |= {'thermalfoundation', 'thermalexpansion'}
PROVIDES |= {'omgourd', 'uneffectual', 'no_nv_flash'}
MIXINS |= {'uneffectual.mixins.json': 'cofh.uneffectual.mixin'}
MIXINS |= {'nonvflash.mixins.json': 'cofh.nonvflash.mixin'}

GAMETEST_SOURCES = [MOD / 'src' / name / 'java' for name in ('gametestCommon', 'gametestFabric')]


checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    checks.require(jar.testzip() is None, 'Corrupt artifact')
    names = set(jar.namelist())
    fabric_mod = checks.check_descriptor(
        jar, mod_id=metadata['mod_id'], version=version,
        description=metadata['mod_description'], license_id=metadata['mod_license'])
    checks.require('LICENSE' in names and jar.read('LICENSE') == (MOD / 'LICENSE').read_bytes(),
                   'Upstream license missing or different')
    checks.require(NOTICE in names and jar.read(NOTICE) == (MOD / 'NOTICE.md').read_bytes(),
                   'Permission notice missing or different')
    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=NESTED, label='thermal')
    checks.check_no_forge(jar)
    checks.check_gametests((jar,), *GAMETEST_SOURCES, entry_prefixes=('data/thermal_gametest/',))
    tests = checks.check_registered_gametests(MOD)

    checks.require(set(fabric_mod.get('provides', [])) == PROVIDES,
                   f'fabric.mod.json must provide {sorted(PROVIDES)}')
    checks.require(fabric_mod.get('mixins') == list(MIXINS), f'fabric.mod.json must name {list(MIXINS)}')
    for config, package in MIXINS.items():
        mixins = json.loads(jar.read(config))
        checks.require(mixins.get('package') == package, f'{config} must use package {package}')
        listed = set(mixins.get('mixins', [])) | set(mixins.get('client', []))
        prefix = package.replace('.', '/') + '/'
        shipped = {name[len(prefix):-len('.class')].replace('/', '.') for name in names
                   if name.startswith(prefix) and name.endswith('.class') and '$' not in name}
        checks.require(shipped == listed, f'{config} lists {sorted(listed ^ shipped)} inconsistently with the jar')

    # Forge data the port replaced must not ship.
    checks.require(not any(name.startswith('data/thermal/forge/') for name in names),
                   'Forge biome modifiers must not ship')
    forge_conditions = [name for name in names if name.startswith('data/') and name.endswith('.json')
                        and b'"conditions"' in jar.read(name) and b'"type": "thermal:flag"' in jar.read(name)]
    checks.require(not forge_conditions, f'Forge recipe conditions left: {forge_conditions[:5]}')
    checks.require('assets/cofh_core/render_layers.json' in names, 'Render layer table missing')
    checks.require('data/forge/tags/items/ingots/iron.json' in names, 'Fabric forge: tag bridges missing')

    # Optional Trinkets support replaces upstream's Curios slots: the same items, in the equivalent Trinkets slots.
    for curio, slot in {'back': 'chest/back', 'belt': 'legs/belt', 'charm': 'chest/charm'}.items():
        curios_tag = set(json.loads(jar.read(f'data/curios/tags/items/{curio}.json'))['values'])
        trinkets_tag = set(json.loads(jar.read(f'data/trinkets/tags/items/{slot}.json'))['values'])
        checks.require(curios_tag == trinkets_tag, f'Trinkets {slot} tag differs from the Curios {curio} tag')
    trinket_slots = json.loads(jar.read('data/trinkets/entities/thermal.json'))
    checks.require(set(trinket_slots.get('slots', [])) == {'chest/back', 'legs/belt', 'chest/charm'}
                   and trinket_slots.get('entities') == ['player'], 'Trinkets player slots incomplete')
    checks.require('data/trinkets/slots/chest/charm.json' in names, 'Trinkets charm slot missing')

    resources = len([n for n in checks.gameplay_paths(jar) if not n.endswith('/')])
    print(f'PASS: {resources} gameplay resources; {checks.summary(counts)}; {tests} GameTests registered; '
          'metadata, permission notice, mixins, nested libraries and GameTest exclusion valid.')
checks.print_hashes(fabric)
