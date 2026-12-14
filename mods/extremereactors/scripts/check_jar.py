#!/usr/bin/env python3
"""Validate the built Extreme Reactors jar.

Checks the jar (descriptor, metadata, the shared jar_checks artifact checks - mixin refmaps, entrypoints, dependency
floors, bundled libraries, no access widener - no Forge references and the production refmap) and the sources
(registered game tests, the forge: tags the shared code and recipes rely on, and c:steel_ingots in the steel gates).
"""
from pathlib import Path
import json
import re
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'scripts'))
import jar_checks as checks

MOD = Path(__file__).resolve().parents[1]
SRC = MOD / 'src'
MOD_ID = 'bigreactors'
GAMETEST_ROOTS = tuple(SRC / name / 'java' for name in ('gametestCommon', 'gametestFabric'))

metadata = checks.read_properties(MOD / 'port.properties')
version = metadata['mod_version']
fabric = MOD / 'fabric/build/libs' / f'extremereactors-fabric-1.19.2-{version}.jar'

NESTED = checks.included_libraries(MOD / 'fabric')

# Referenced by upstream with a typo (storage_block, not storage_blocks): they never matched on Forge either.
UPSTREAM_UNDEFINED_TAGS = {('blocks', 'storage_block/apatite'), ('blocks', 'storage_block/cinnabar')}

failures = []


def require(condition, message):
    if not condition:
        failures.append(message)


def check_artifact():
    checks.assert_built(fabric)
    with zipfile.ZipFile(fabric) as jar:
        require(jar.testzip() is None, 'corrupt artifact')
        fabric_mod = checks.check_descriptor(
            jar, mod_id=MOD_ID, version=version, description=metadata['mod_description'],
            license_id=metadata['mod_license'], fail=require)
        require(NESTED, 'fabric/build.gradle bundles no include(...) libraries')
        # Extreme Reactors needs no access widening; check_access_widener rejects a widener that widens nothing.
        counts = checks.check_fabric_jar(jar, fabric_mod, build_dir=MOD / 'fabric', src=SRC, nested=NESTED,
                                         label='extremereactors', fail=require)
        require(not fabric_mod.get('accessWidener'), 'Extreme Reactors declares an access widener again')

        checks.check_no_forge(jar, fail=require)
        checks.check_gametests((jar,), *GAMETEST_ROOTS, class_substrings=('gametest',), fail=require)

        mixins = json.loads(jar.read('extremereactors.fabric.mixins.json'))
        require(mixins.get('required') is True, 'the mixins must be required')
        refmap = json.loads(jar.read(mixins['refmap']))['mappings'] if 'refmap' in mixins else {}
        for name in mixins.get('mixins', []) + mixins.get('client', []):
            mapping = json.dumps(refmap.get('ports/extremereactors/fabric/mixin/' + name, {}))
            require('method_' in mapping or 'field_' in mapping, f'missing production mapping for mixin {name}')

        return len(checks.gameplay_paths(jar)), counts


def defined_forge_tags(resources):
    tags = set()
    base = resources / 'data/forge/tags'
    for path in base.rglob('*.json'):
        kind, *rest = path.relative_to(base).with_suffix('').parts
        tags.add((kind, '/'.join(rest)))
    return tags


def referenced_forge_tags():
    references = set()
    calls = {'CoilMaterialRegistry.register': 'blocks', 'ModeratorsRegistry.registerSolid': 'blocks',
             'registerIngotReactantMapping': 'items'}
    for path in (SRC / 'main/java').rglob('*.java'):
        for call, kind in calls.items():
            for tag in re.findall(re.escape(call) + r'\((?:[^,()]+,\s*)?"forge:([a-z0-9_/]+)"', path.read_text()):
                references.add((kind, tag))

    def walk(node):
        if isinstance(node, dict):
            for key, value in node.items():
                if key in ('conditions', 'fabric:load_conditions'):
                    continue
                if key == 'tag' and isinstance(value, str) and value.startswith('forge:'):
                    references.add(('items', value.removeprefix('forge:')))
                walk(value)
        elif isinstance(node, list):
            for value in node:
                walk(value)

    for path in (SRC / 'main/resources/data').glob('*/recipes/**/*.json'):
        walk(json.loads(path.read_text()))
    return references


def check_forge_tags_on_fabric():
    available = defined_forge_tags(SRC / 'main/resources') | defined_forge_tags(SRC / 'fabric/resources')
    references = referenced_forge_tags()
    for kind, tag in sorted(references - available - UPSTREAM_UNDEFINED_TAGS):
        require(False, f'forge:{tag} ({kind}) is used by shared code or recipes but not defined on Fabric')
    for kind, tag in sorted(UPSTREAM_UNDEFINED_TAGS - references):
        require(False, f'forge:{tag} ({kind}) is no longer referenced; drop it from UPSTREAM_UNDEFINED_TAGS')
    return len(references)


def tag_names(node):
    return set(re.findall(r'"((?:forge|c):[a-z0-9_/]+)"', json.dumps(node)))


def check_steel_recipes():
    """Fabric steel mods tag c:steel_ingots, so the Fabric load conditions and the ingredients must name it."""
    gated = 0
    for path in (SRC / 'main/resources/data').glob('*/recipes/**/*.json'):
        recipe = json.loads(path.read_text())
        name = path.relative_to(SRC / 'main/resources/data')
        fabric_tags = tag_names(recipe.get('fabric:load_conditions', []))
        require(not any(tag.startswith('forge:') for tag in fabric_tags),
                f'{name}: Fabric load conditions name a forge: tag')
        if 'forge:ingots/steel' not in tag_names(recipe.get('conditions', [])):
            continue
        gated += 1
        require(fabric_tags == {'c:steel_ingots'}, f'{name}: the Fabric steel gate does not test c:steel_ingots')
        steel = [value for value in recipe.get('key', {}).values() if 'forge:ingots/steel' in tag_names(value)]
        require(steel or 'alt' in path.stem, f'{name}: gated on steel but no ingredient uses it')
        for value in steel:
            require(isinstance(value, list) and {'tag': 'c:steel_ingots'} in value,
                    f'{name}: a steel ingredient does not accept c:steel_ingots')
    return gated


resources, counts = check_artifact()
tests = checks.check_registered_gametests(MOD, fail=require)
tags = check_forge_tags_on_fabric()
steel = check_steel_recipes()

if failures:
    raise SystemExit('FAIL:\n  ' + '\n  '.join(failures))

print(f'PASS: {resources} gameplay resources, {tests} game tests registered, {checks.summary(counts)}, '
      f'{tags} forge: tags resolvable, {steel} steel-gated recipes testing c:steel_ingots.')
checks.print_hashes(fabric)
