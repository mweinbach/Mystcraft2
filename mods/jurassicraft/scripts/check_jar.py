#!/usr/bin/env python3
"""Validate the built JurassiCraft jar."""
from pathlib import Path
import json
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'jurassicraft-fabric-1.19.2-{version}.jar'

MACHINE_MODELS = {f'assets/jurassicraft/models/block/{name}.json' for name in (
    'cleaning_station', 'dna_combinator_hybridizer', 'dna_extractor', 'dna_sequencer', 'dna_synthesizer',
    'embryo_calcification_machine', 'embryonic_machine', 'feeder', 'incubator')}
GAMETEST_SOURCES = [MOD / 'src' / name / 'java' for name in ('gametestCommon', 'gametestFabric')]
# Upstream JurassiCraft has no license (recorded in UPSTREAM.md); fabric.mod.json needs an SPDX-style id.
LICENSE = 'LicenseRef-Unknown'


checks.assert_built(fabric)
with zipfile.ZipFile(fabric) as jar:
    checks.require(jar.testzip() is None, 'Corrupt artifact')
    fabric_mod = checks.check_descriptor(jar, mod_id='jurassicraft', version=version,
                                         description=metadata['mod_description'], license_id=LICENSE)
    counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=MOD / 'src',
                                     nested=checks.included_libraries(MOD / 'fabric'), label='jurassicraft')
    checks.check_no_forge(jar)
    checks.check_gametests((jar,), *GAMETEST_SOURCES,
                           entry_suffixes=('_test.nbt', '_test.snbt'),
                           entry_prefixes=('data/jurassicraft_gametest/', 'assets/jurassicraft/test/'))
    tests = checks.check_registered_gametests(MOD)

    paths = checks.gameplay_paths(jar)
    for name in MACHINE_MODELS:
        model = json.loads(jar.read(name))
        checks.require('loader' not in model and 'jurassicraft_obj' in model, f'Machine model loader: {name}')

    mixin = json.loads(jar.read('jurassicraft.mixins.json'))
    checks.require(mixin.get('required') is True, 'Mixins must be required')
    package = mixin['package'].replace('.', '/') + '/'
    declared = {package + name.replace('.', '/') for name in mixin.get('mixins', []) + mixin.get('client', [])}
    # Mixin refuses to load any other class from its package, so such a class crashes at startup.
    for name in jar.namelist():
        if name.startswith(package) and name.endswith('.class'):
            checks.require(checks.outer_class(name) in declared, f'Non-mixin class in the mixin package: {name}')
    mappings = json.loads(jar.read(mixin['refmap']))['mappings']
    for name, side in (('EntityPersistentDataMixin', 'mixins'), ('FenceClimbMixin', 'mixins'),
                       ('VillageAssemblyMixin', 'mixins'), ('ParkEdgePostProcessMixin', 'mixins'),
                       ('client.VehicleCameraMixin', 'client'), ('client.KeyBindConflictMixin', 'client'),
                       ('client.VehicleKeyDispatchMixin', 'client')):
        checks.require(name in mixin.get(side, []), f'Missing {side} hook: {name}')
        checks.require('method_' in json.dumps(mappings.get('ports/jurassicraft/fabric/mixin/' + name.replace('.', '/'), {})),
                       f'Missing production mixin mapping: {name}')
    print(f'PASS: {len(paths)} gameplay resources; {checks.summary(counts)}; {tests} GameTests registered; '
          'metadata, GameTest exclusion, access entries and mixin refmap valid.')
checks.print_hashes(fabric)
