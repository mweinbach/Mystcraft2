#!/usr/bin/env python3
"""Generate the block render layer table from the models' Forge ``render_type`` fields.

Forge reads ``"render_type"`` from block models; Fabric ignores it and takes render layers from
``BlockRenderLayerMap``. This walks every blockstate to its models and their parents and writes
``assets/cofh_core/render_layers.json``, which ``RenderLayers`` registers on the client.

    python3 mods/thermal/scripts/generate_render_layers.py          # write
    python3 mods/thermal/scripts/generate_render_layers.py --check  # fail if out of date
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

RESOURCES = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = RESOURCES / 'assets'
OUTPUT = ASSETS / 'cofh_core/render_layers.json'
LAYERS = {'cutout', 'cutout_mipped', 'translucent', 'solid', 'tripwire'}


def split(location: str, default_ns: str = 'minecraft') -> tuple[str, str]:
    namespace, _, path = location.partition(':') if ':' in location else (default_ns, '', location)
    return namespace, path


def render_type(model: str, seen: set[str] | None = None) -> str | None:
    seen = seen or set()
    if model in seen:
        return None
    seen.add(model)
    namespace, path = split(model)
    file = ASSETS / namespace / 'models' / f'{path}.json'
    if not file.is_file():
        return None
    data = json.loads(file.read_text(encoding='utf-8'))
    if 'render_type' in data:
        layer = split(data['render_type'])[1]
        if layer not in LAYERS:
            raise SystemExit(f'{file}: unknown render_type {data["render_type"]!r}')
        return layer
    parent = data.get('parent')
    return render_type(parent, seen) if parent else None


def models_of(blockstate: dict) -> set[str]:
    found = set()

    def visit(value):
        if isinstance(value, dict):
            if isinstance(value.get('model'), str):
                found.add(value['model'])
            for child in value.values():
                visit(child)
        elif isinstance(value, list):
            for child in value:
                visit(child)

    visit(blockstate)
    return found


def generate() -> str:
    table = {}
    for blockstate in sorted(ASSETS.glob('*/blockstates/*.json')):
        namespace = blockstate.parent.parent.name
        layers = {render_type(m) for m in models_of(json.loads(blockstate.read_text(encoding='utf-8')))} - {None}
        if len(layers) > 1:
            raise SystemExit(f'{blockstate}: models disagree on render_type {sorted(layers)}')
        if layers:
            table[f'{namespace}:{blockstate.stem}'] = layers.pop()
    return json.dumps(table, indent=2, sort_keys=True) + '\n'


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    text = generate()
    if args.check:
        if not OUTPUT.is_file() or OUTPUT.read_text(encoding='utf-8') != text:
            print(f'{OUTPUT.relative_to(RESOURCES.parents[2])} is out of date; run {Path(__file__).name}', file=sys.stderr)
            return 1
        print(f'render layers up to date ({len(json.loads(text))} blocks)')
        return 0
    OUTPUT.write_text(text, encoding='utf-8')
    print(f'wrote {len(json.loads(text))} blocks to {OUTPUT.relative_to(RESOURCES.parents[2])}')
    return 0


if __name__ == '__main__':
    sys.exit(main())
