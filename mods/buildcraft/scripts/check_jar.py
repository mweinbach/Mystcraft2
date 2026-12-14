#!/usr/bin/env python3
"""Validate the built BuildCraft jar."""
from pathlib import Path
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'buildcraft-fabric-1.19.2-{version}.jar'
MIXIN_CONFIG = 'buildcraft.mixins.json'
MIXIN_REFMAP = 'buildcraft.refmap.json'
GAMETEST_SOURCES = [MOD / 'src' / name / 'java' for name in ('gametestCommon', 'gametestFabric')]


def require(condition, message):
    if not condition:
        raise SystemExit(f'FAIL: {message}')


checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    require(jar.testzip() is None, 'corrupt artifact')
    fabric_mod = checks.check_descriptor(jar, mod_id='buildcraft', version=version,
                                         license_id=metadata['mod_license'], fail=require)
    require(fabric_mod['depends'].get('team_reborn_energy'), 'BuildCraft must depend on Team Reborn Energy')
    nested = checks.included_libraries(MOD / 'fabric')
    require(any(name.startswith('META-INF/jars/energy-') for name in nested),
            'fabric/build.gradle must include Team Reborn Energy')
    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=nested, label='buildcraft', fail=require)

    checks.check_no_forge(jar, fail=require)
    require(MIXIN_CONFIG in jar.namelist() and MIXIN_REFMAP in jar.namelist(), 'missing the mixin config or its refmap')
    require(MIXIN_CONFIG in fabric_mod.get('mixins', []), 'fabric.mod.json must list the mixin config')
    require(any(n.startswith('ports/buildcraft/fabric/') for n in jar.namelist()), 'Fabric adapters are missing')

    checks.check_gametests((jar,), *GAMETEST_SOURCES, entry_substrings=('gametest',),
                           entry_suffixes=(), entry_prefixes=(), fail=require)
    tests = checks.check_registered_gametests(MOD, fail=require)

    paths = checks.gameplay_paths(jar)
    for name in ('data/buildcraft/pe_custom_conversions/buildcraft.json', 'data/buildcraft/default_emcs/buildcraft.json'):
        require(name in paths, f'missing EMC data {name}')
    require('META-INF/BuildCraft-UPSTREAM.md' in jar.namelist(), 'missing upstream attribution')
    require(any(n.startswith('META-INF/licenses/buildcraft/') for n in jar.namelist()), 'missing upstream licenses')
    print(f'PASS: {len(paths)} gameplay resources; {checks.summary(counts)}; {tests} GameTests registered; '
          'metadata, attribution and bundled Team Reborn Energy valid.')
checks.print_hashes(fabric)
