#!/usr/bin/env python3
"""Generate EMI tag names for every item, block and fluid tag Thermal's data defines or adds to.

EMI (Tekxit 4's recipe viewer) shows tags by name and, in development, warns about every tag without a
``tag.<namespace>.<path>`` translation (``tag.fluid.<namespace>.<path>`` is asked first for fluid tags). Thermal ships some 700 tags (its own, the ``forge:`` tags of upstream and the
generated ``c:`` bridges). This writes English names for them to ``assets/thermal_emi/lang/en_us.json`` in
``src/fabric/resources`` (its own namespace, so upstream's lang files stay as they are). ``minecraft:`` tags are left
to EMI and vanilla. EMI falls back from ``forge:`` to the ``c:`` key with the same path, but the ``forge:`` keys are
written too so each name reads naturally.

    python3 mods/thermal/scripts/generate_tag_translations.py          # write
    python3 mods/thermal/scripts/generate_tag_translations.py --check  # fail if out of date
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / 'src'
DATA_ROOTS = [ROOT / 'main/resources/data', ROOT / 'fabric/resources/data']
OUTPUT = ROOT / 'fabric/resources/assets/thermal_emi/lang/en_us.json'
REGISTRIES = ('items', 'blocks', 'fluids')
SKIPPED_NAMESPACES = {'minecraft'}

# Words that do not title-case well.
WORDS = {
    'p2p': 'P2P', 'rf': 'RF', 'tnt': 'TNT', 'xp': 'XP', 'hdpe': 'HDPE', 'pvc': 'PVC',
}
# Second-level forge: categories, named "<material> <category>" unless listed here.
CATEGORY_FORMATS = {
    'raw_materials': 'Raw {material}',
    'storage_blocks': '{material} Storage Blocks',
    'armor': '{material} Armor',
    'tools': '{material} Tools',
}
# Whole names for tags the rules do not read well.
OVERRIDES = {
    'ae2:p2pattunements/energy': 'P2P Attunement: Energy',
    'ae2:p2pattunements/fluid': 'P2P Attunement: Fluid',
    'cofh_core:crafting/locks': 'Locks',
    'cofh_core:crafting/securable': 'Securable Items',
    'thermal:crafting/casts': 'Casts',
    'thermal:crafting/dies': 'Press Dies',
    'forge:tools/wrench': 'Wrenches',
    'forge:pumpkins/carved': 'Carved Pumpkins',
    'forge:storage_blocks/raw_lead': 'Raw Lead Blocks',
    'forge:storage_blocks/raw_nickel': 'Raw Nickel Blocks',
    'forge:storage_blocks/raw_silver': 'Raw Silver Blocks',
    'forge:storage_blocks/raw_tin': 'Raw Tin Blocks',
    'forge:storage_blocks/raw_copper': 'Raw Copper Blocks',
    'forge:storage_blocks/raw_iron': 'Raw Iron Blocks',
    'forge:storage_blocks/raw_gold': 'Raw Gold Blocks',
    'c:saw_dusts': 'Sawdust',
}
# Redstone Arsenal's materials are \"Flux-Infused\".
OVERRIDES.update({f'c:flux_infused_{form}': f'Flux-Infused {form.capitalize()}'
                  for form in ('blocks', 'dusts', 'gears', 'gems', 'ingots', 'nuggets')})


def words(text: str) -> str:
    return ' '.join(WORDS.get(word, word.capitalize()) for word in text.replace('/', '_').split('_') if word)


def name(namespace: str, path: str) -> str:
    key = f'{namespace}:{path}'
    if key in OVERRIDES:
        return OVERRIDES[key]
    parts = path.split('/')
    if namespace in ('trinkets', 'curios') and len(parts) == 2:
        return f'{words(parts[1])} ({words(parts[0])})'
    if namespace == 'forge' and len(parts) == 2:
        fmt = CATEGORY_FORMATS.get(parts[0], '{material} {category}')
        return fmt.format(material=words(parts[1]), category=words(parts[0]))
    if len(parts) >= 2:
        # forge:foods/meat/raw -> Raw Meat, thermal:glass/hardened -> Hardened Glass: specific words first.
        return ' '.join(words(part) for part in reversed(parts[1:] if len(parts) > 2 else parts))
    return words(path)


def fluid_names() -> dict[str, str]:
    """Thermal's fluid names (``fluid_type.<namespace>.<fluid>``), by fluid path."""
    names = {}
    for lang in sorted((ROOT / 'main/resources/assets').glob('*/lang/en_us.json')):
        for key, value in json.loads(lang.read_text(encoding='utf-8')).items():
            if key.startswith('fluid_type.'):
                names.setdefault(key.split('.')[-1], value)
    return names


def tags(registries=REGISTRIES) -> list[tuple[str, str]]:
    found = set()
    for data in DATA_ROOTS:
        if not data.is_dir():
            continue
        for namespace_dir in data.iterdir():
            for registry in registries:
                base = namespace_dir / 'tags' / registry
                if not base.is_dir():
                    continue
                for file in base.rglob('*.json'):
                    found.add((namespace_dir.name, file.relative_to(base).with_suffix('').as_posix()))
    return sorted(t for t in found if t[0] not in SKIPPED_NAMESPACES)


def generate() -> str:
    entries = {f'tag.{namespace}.{path.replace("/", ".")}': name(namespace, path) for namespace, path in tags()}
    # Fluid tags are named after the fluid (#forge:ender is "Resonant Ender"); EMI asks for tag.fluid.* first.
    fluids = fluid_names()
    for namespace, path in tags(('fluids',)):
        if path in fluids:
            entries[f'tag.fluid.{namespace}.{path.replace("/", ".")}'] = fluids[path]
    return json.dumps(dict(sorted(entries.items())), indent=2, ensure_ascii=False) + '\n'


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--check', action='store_true', help='fail if the file is out of date')
    args = parser.parse_args()
    text = generate()
    if args.check:
        if not OUTPUT.is_file() or OUTPUT.read_text(encoding='utf-8') != text:
            print(f'{OUTPUT} is out of date; run {Path(__file__).name}', file=sys.stderr)
            return 1
        print(f'{len(json.loads(text))} tag names up to date')
        return 0
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(text, encoding='utf-8')
    print(f'wrote {len(json.loads(text))} tag names to {OUTPUT}')
    return 0


if __name__ == '__main__':
    sys.exit(main())
