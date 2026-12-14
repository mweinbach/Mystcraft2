#!/usr/bin/env python3
"""Validate the built Gridwright jar."""
from pathlib import Path
import json
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'gridwright-fabric-1.19.2-{version}.jar'

# Team Reborn Energy carries generator output to other Fabric mods.
NESTED = ('META-INF/jars/energy-2.3.0.jar',)
NOTICE = 'META-INF/Gridwright-NOTICE.md'
MIXINS = 'gridwright.fabric.mixins.json'

GAMETEST_SOURCES = [MOD / 'src' / name / 'java' for name in ('gametestCommon', 'gametestFabric')]


checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    checks.require(jar.testzip() is None, 'Corrupt artifact')
    fabric_mod = checks.check_descriptor(
        jar, mod_id=metadata['mod_id'], version=version,
        description=metadata['mod_description'], license_id=metadata['mod_license'])
    checks.require('LICENSE' in jar.namelist() and jar.read('LICENSE') == (MOD / 'LICENSE').read_bytes(),
                   'License mismatch')
    checks.require(NOTICE in jar.namelist() and jar.read(NOTICE) == (MOD / 'NOTICE.md').read_bytes(),
                   'Clean-room notice missing or different')
    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=NESTED, label='gridwright')

    checks.check_no_forge(jar)
    checks.check_gametests((jar,), *GAMETEST_SOURCES, entry_prefixes=('data/gridwright_gametest/',))
    tests = checks.check_registered_gametests(MOD)

    # Loader hooks go through the Platform bridge. The exceptions are the Sound Muffler and Ward hooks, which have no
    # Fabric events.
    checks.require(fabric_mod.get('mixins') == [MIXINS], f'fabric.mod.json must name only {MIXINS}')
    mixins = json.loads(jar.read(MIXINS))
    checks.require(mixins.get('package') == 'ports.gridwright.fabric.mixin'
                   and mixins.get('mixins') == ['ServerLevelMixin', 'NaturalSpawnerMixin', 'EnderManMixin']
                   and not mixins.get('client') and not mixins.get('server'),
                   f'{MIXINS} may hold only the Sound Muffler and Ward hooks')

    resources = len([n for n in checks.gameplay_paths(jar, extra=('pack.mcmeta',)) if not n.endswith('/')])
    print(f'PASS: {resources} gameplay resources; {checks.summary(counts)}; {tests} GameTests registered; '
          'metadata, clean-room notice, nested libraries and GameTest exclusion valid.')
checks.print_hashes(fabric)
