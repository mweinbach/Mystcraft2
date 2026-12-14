#!/usr/bin/env python3
"""Rewrite Forge recipe ``conditions`` as Fabric ``fabric:load_conditions``.

Upstream's data uses Forge's condition format; Fabric API 0.77's resource conditions read
``fabric:load_conditions`` instead. This converts every data JSON in place:

* ``thermal:flag``, ``cofh_core:tag_exists`` and the add-ons' ``<modid>:flag`` keep their ids (the port registers them with Fabric);
* ``forge:not`` becomes ``fabric:not`` and ``forge:mod_loaded`` becomes ``fabric:all_mods_loaded``;
* ``quark:flag`` becomes ``fabric:all_mods_loaded`` for ``quark`` (Quark has no 1.19.2 Fabric release);
* ``forge:tag_empty`` becomes ``fabric:not`` of ``cofh_core:tag_exists`` (a negated one becomes ``cofh_core:tag_exists``).

    python3 mods/thermal/scripts/convert_conditions.py          # convert
    python3 mods/thermal/scripts/convert_conditions.py --check  # fail if any Forge condition is left
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

DATA = Path(__file__).resolve().parents[1] / 'src/main/resources/data'
OWN = {'thermal:flag', 'cofh_core:tag_exists', 'tools_complement:flag'}


def convert(condition: dict) -> dict:
    kind = condition['type']
    rest = {key: value for key, value in condition.items() if key != 'type'}
    if kind in OWN:
        return {'condition': kind, **rest}
    if kind == 'forge:not':
        if condition['value'].get('type') == 'forge:tag_empty':
            return {'condition': 'cofh_core:tag_exists', 'tag': condition['value']['tag']}
        return {'condition': 'fabric:not', 'value': convert(condition['value'])}
    if kind == 'forge:tag_empty':
        return {'condition': 'fabric:not', 'value': {'condition': 'cofh_core:tag_exists', 'tag': condition['tag']}}
    if kind == 'forge:mod_loaded':
        return {'condition': 'fabric:all_mods_loaded', 'values': [condition['modid']]}
    if kind == 'quark:flag':
        return {'condition': 'fabric:all_mods_loaded', 'values': ['quark']}
    raise SystemExit(f'unknown condition {kind!r}')


def forge_conditions(data: object) -> bool:
    return (isinstance(data, dict) and isinstance(data.get('conditions'), list) and bool(data['conditions'])
            and all(isinstance(c, dict) and 'type' in c and 'condition' not in c for c in data['conditions'])
            and not any(c['type'].startswith('minecraft:') for c in data['conditions']))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    left = []
    for path in sorted(DATA.rglob('*.json')):
        data = json.loads(path.read_text(encoding='utf-8'))
        if not forge_conditions(data):
            continue
        if args.check:
            left.append(path)
            continue
        converted = {'fabric:load_conditions': [convert(c) for c in data['conditions']]}
        converted.update((key, value) for key, value in data.items() if key != 'conditions')
        path.write_text(json.dumps(converted, indent=2) + '\n', encoding='utf-8')
        left.append(path)
    if args.check:
        for path in left:
            print(f'Forge conditions left: {path.relative_to(DATA)}', file=sys.stderr)
        if left:
            return 1
        print('no Forge recipe conditions left')
        return 0
    print(f'converted {len(left)} files')
    return 0


if __name__ == '__main__':
    sys.exit(main())
