#!/usr/bin/env python3
"""Validate the built AgriCraft jar."""
from pathlib import Path
import json
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'agricraft-fabric-1.19.2-{version}.jar'

MIXINS = 'agricraft.fabric.mixins.json'
NESTED = ('META-INF/jars/mixinextras-fabric-0.4.1.jar',)
NOTICE = 'META-INF/AgriCraft-NOTICE.md'

GAMETEST_SOURCES = [MOD / 'src' / name / 'java' for name in ('gametestCommon', 'gametestFabric')]


def check_mixins(jar, config_name):
    config = json.loads(jar.read(config_name))
    checks.require(config.get('required') is True, f'{config_name} must be required')
    names = config.get('mixins', []) + config.get('client', [])
    package = config['package'].replace('.', '/') + '/'
    declared = {package + name.replace('.', '/') for name in names}
    # Mixin refuses to load any other class from its package, so such a class crashes at startup.
    for name in jar.namelist():
        if name.startswith(package) and name.endswith('.class'):
            checks.require(checks.outer_class(name) in declared, f'Non-mixin class in the mixin package: {name}')
    for name in declared:
        checks.require(name + '.class' in jar.namelist(), f'Declared mixin missing from {config_name}: {name}')
    mappings = json.loads(jar.read(config['refmap']))['mappings']
    for name in declared:
        mapped = json.dumps(mappings.get(name, {}))
        checks.require('method_' in mapped or 'field_' in mapped, f'Missing production mixin mapping: {name}')
    return names


checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    checks.require(jar.testzip() is None, 'Corrupt artifact')
    fabric_mod = checks.check_descriptor(
        jar, mod_id=metadata['mod_id'], version=version,
        description=metadata['mod_description'], license_id=metadata['mod_license'])
    checks.require('LICENSE' in jar.namelist() and jar.read('LICENSE') == (MOD / 'LICENSE').read_bytes(),
                   'License mismatch')
    checks.require(NOTICE in jar.namelist(), 'Upstream notice missing')
    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=NESTED, label='agricraft')

    checks.check_no_forge(jar)
    checks.check_gametests((jar,), *GAMETEST_SOURCES, entry_prefixes=('data/agricraft_gametest/',))
    tests = checks.check_registered_gametests(MOD)

    checks.require(fabric_mod['mixins'] == [MIXINS], 'fabric.mod.json does not name its mixin config')
    mixins = check_mixins(jar, MIXINS)

    resources = len(checks.gameplay_paths(jar, roots=('assets/', 'data/', 'datapacks/', 'resourcepacks/'),
                                          extra=('pack.mcmeta', 'logo.png')))
    print(f'PASS: {resources} gameplay resources, {len(mixins)} mixins; {checks.summary(counts)}; '
          f'{tests} GameTests registered; metadata, nested libraries, GameTest exclusion and refmap valid.')
checks.print_hashes(fabric)
