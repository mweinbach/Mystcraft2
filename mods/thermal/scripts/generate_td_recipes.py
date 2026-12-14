#!/usr/bin/env python3
"""Write the crafting and machine recipes of Thermal Dynamics 1.12 (``TDCrafting`` and the attachment items).

1.12 ore dictionary names become forge: tags; Fluid Transposer fills become Thermal Expansion Fluid Encapsulator
(``thermal:bottler``) recipes with the same fluid amounts and energy where 1.19's Thermal has the fluid, and crafting
recipes where it does not (cryotheum, aerotheum). PARITY.md lists every substitution.

    python3 mods/thermal/scripts/generate_td_recipes.py          # write
    python3 mods/thermal/scripts/generate_td_recipes.py --check  # verify the committed files are current
"""
from pathlib import Path
import json
import sys

MOD = Path(__file__).resolve().parents[1]
OUT = MOD / 'src/main/resources/data/thermaldynamics/recipes'
TD = 'thermaldynamics:'

GLASS = {'tag': 'forge:glass'}
GLASS_HARDENED = {'tag': 'thermal:glass/hardened'}
REDSTONE = {'tag': 'forge:dusts/redstone'}


def tag(name):
    return {'tag': 'forge:' + name}


def item(name):
    return {'item': name if ':' in name else TD + name}


def stack(name, count=1, nbt=None):
    out = {'item': name if ':' in name else TD + name}
    if count != 1:
        out['count'] = count
    if nbt:
        out['nbt'] = nbt
    return out


RECIPES = {}


def shaped(name, result, pattern, key):
    RECIPES[name] = {'type': 'minecraft:crafting_shaped', 'pattern': pattern, 'key': key, 'result': result}


def shapeless(name, result, *ingredients):
    RECIPES[name] = {'type': 'minecraft:crafting_shapeless', 'ingredients': list(ingredients), 'result': result}


def bottler(name, ingredient, fluid, amount, result, energy):
    RECIPES[name] = {'type': 'thermal:bottler', 'ingredients': [ingredient, {'fluid': fluid, 'amount': amount}],
                     'result': [result], 'energy': energy}


def energy():
    shaped('energy_duct_leadstone', stack('energy_duct_leadstone', 6), ['RRR', 'IGI', 'RRR'],
           {'I': tag('ingots/lead'), 'G': GLASS, 'R': REDSTONE})
    upgrades = [('energy_duct_hardened', 'energy_duct_leadstone', 'invar'),
                ('energy_duct_signalum', 'energy_duct_reinforced', 'signalum'),
                ('energy_duct_resonant', 'energy_duct_signalum', 'enderium'),
                ('energy_duct_signalum_empty', 'energy_duct_reinforced_empty', 'signalum'),
                ('energy_duct_resonant_empty', 'energy_duct_signalum_empty', 'enderium')]
    for out, base, metal in upgrades:
        shapeless(out, stack(out), item(base), REDSTONE, *[tag('nuggets/' + metal)] * 3)
        shapeless(out + '_3', stack(out, 3), *[item(base)] * 3, *[REDSTONE] * 3, tag('ingots/' + metal))
    shaped('energy_duct_reinforced_empty', stack('energy_duct_reinforced_empty', 6), ['IGI'],
           {'I': tag('ingots/electrum'), 'G': GLASS_HARDENED})
    shaped('energy_duct_super_empty', stack('energy_duct_super_empty'), ['IGI', 'GEG', 'IGI'],
           {'I': tag('ingots/electrum'), 'G': GLASS_HARDENED, 'E': item('energy_duct_resonant')})
    for tier in ('reinforced', 'signalum', 'resonant'):
        bottler(f'energy_duct_{tier}', item(f'energy_duct_{tier}_empty'), 'thermal:redstone', 200,
                stack(f'energy_duct_{tier}'), 800)
    # 1.19's Thermal has no cryotheum fluid: 500 mB of cryotheum was two cryotheum dust, made from blizz powder,
    # a snowball and redstone.
    shapeless('energy_duct_super', stack('energy_duct_super'), item('energy_duct_super_empty'),
              item('thermal:blizz_powder'), item('thermal:blizz_powder'), item('minecraft:snowball'), REDSTONE)


def conversions(pairs, glass):
    """1.12's CONVERSIONS: six opaque ducts and glass make six windowed ones, six windowed and lead six opaque."""
    for windowed, opaque in pairs:
        shapeless(windowed + '_conversion', stack(windowed, 6), *[item(opaque)] * 6, glass)
        shapeless(opaque + '_conversion', stack(opaque, 6), *[item(windowed)] * 6, tag('ingots/lead'))


def fluid():
    shaped('fluid_duct_basic', stack('fluid_duct_basic', 6), ['IGI'], {'I': tag('ingots/copper'), 'G': GLASS})
    shaped('fluid_duct_basic_opaque', stack('fluid_duct_basic_opaque', 6), ['IGI'],
           {'I': tag('ingots/copper'), 'G': tag('ingots/lead')})
    shaped('fluid_duct_hardened', stack('fluid_duct_hardened', 6), ['IGI'], {'I': tag('ingots/invar'), 'G': GLASS_HARDENED})
    shaped('fluid_duct_hardened_opaque', stack('fluid_duct_hardened_opaque', 6), ['IGI'],
           {'I': tag('ingots/invar'), 'G': tag('ingots/lead')})
    for suffix in ('', '_opaque'):
        hardened = 'fluid_duct_hardened' + suffix
        energy_duct = 'fluid_duct_energy' + suffix
        shapeless(energy_duct, stack(energy_duct), item(hardened), *[tag('nuggets/signalum')] * 3,
                  *[tag('nuggets/electrum')] * 3)
        shapeless(energy_duct + '_3', stack(energy_duct, 3), *[item(hardened)] * 3, tag('ingots/signalum'),
                  tag('ingots/electrum'))
        shaped('fluid_duct_super' + suffix, stack('fluid_duct_super' + suffix), ['IGI', 'GEG', 'IGI'],
               {'I': tag('ingots/bronze'), 'G': GLASS_HARDENED, 'E': item(hardened)})
    conversions([('fluid_duct_hardened', 'fluid_duct_hardened_opaque'), ('fluid_duct_energy', 'fluid_duct_energy_opaque'),
                 ('fluid_duct_super', 'fluid_duct_super_opaque')], GLASS_HARDENED)
    conversions([('fluid_duct_basic', 'fluid_duct_basic_opaque')], GLASS)


def shapeless_nbt(name, result, *ingredients):
    RECIPES[name] = {'type': 'thermaldynamics:crafting_shapeless_nbt', 'ingredients': list(ingredients), 'result': result}


ITEM_DUCTS = ['item_duct_basic', 'item_duct_basic_opaque', 'item_duct_fast', 'item_duct_fast_opaque', 'item_duct_energy',
              'item_duct_energy_opaque', 'item_duct_energy_fast', 'item_duct_energy_fast_opaque']


def items():
    shaped('item_duct_basic', stack('item_duct_basic', 6), ['IGI'], {'I': tag('ingots/tin'), 'G': GLASS_HARDENED})
    shaped('item_duct_basic_opaque', stack('item_duct_basic_opaque', 6), ['IGI'],
           {'I': tag('ingots/tin'), 'G': tag('ingots/lead')})
    for base, plated in (('item_duct_basic', 'item_duct_energy'), ('item_duct_fast', 'item_duct_energy_fast')):
        for suffix in ('', '_opaque'):
            b, p = base + suffix, plated + suffix
            shapeless(p, stack(p), item(b), *[tag('nuggets/signalum')] * 3, *[tag('nuggets/electrum')] * 3)
            shapeless(p + '_3', stack(p, 3), *[item(b)] * 3, tag('ingots/signalum'), tag('ingots/electrum'))
    # Impulse: 1.12 filled with 200 mB of energized glowstone in the Fluid Transposer.
    for base, fast in (('item_duct_basic', 'item_duct_fast'), ('item_duct_energy', 'item_duct_energy_fast')):
        for suffix in ('', '_opaque'):
            bottler(fast + suffix, item(base + suffix), 'thermal:glowstone', 200, stack(fast + suffix), 800)
    conversions([('item_duct_basic', 'item_duct_basic_opaque'), ('item_duct_fast', 'item_duct_fast_opaque'),
                 ('item_duct_energy', 'item_duct_energy_opaque'), ('item_duct_energy_fast', 'item_duct_energy_fast_opaque')],
                GLASS_HARDENED)
    # Dense (lead) and vacuum (silver) itemducts keep 1.12's DenseType tag on the item.
    for duct in ITEM_DUCTS:
        shapeless_nbt(duct + '_dense', stack(duct, nbt='{DenseType:1b}'), item(duct), *[tag('nuggets/lead')] * 3)
        shapeless_nbt(duct + '_vacuum', stack(duct, nbt='{DenseType:2b}'), item(duct), *[tag('nuggets/silver')] * 3)


TIERS = [('basic', 'iron'), ('hardened', 'invar'), ('reinforced', 'electrum'), ('signalum', 'signalum'),
         ('resonant', 'enderium')]


def attachments():
    cores = {'servo': REDSTONE, 'filter': item('minecraft:paper'), 'retriever': item('minecraft:ender_eye')}
    for kind, core in cores.items():
        for i, (tier, metal) in enumerate(TIERS):
            name = f'{kind}_{tier}'
            shaped(name, stack(name, 2), ['iGi', 'IRI'],
                   {'i': tag('nuggets/iron'), 'G': GLASS, 'I': tag('ingots/' + metal), 'R': core})
            for j in range(i):
                shapeless(f'{name}_from_{TIERS[j][0]}', stack(name), item(f'{kind}_{TIERS[j][0]}'), tag('ingots/' + metal))
    shaped('relay', stack('relay', 2), ['iGi', 'IRI'],
           {'i': tag('nuggets/signalum'), 'G': tag('gems/quartz'), 'I': tag('ingots/lead'), 'R': REDSTONE})


def structure():
    RECIPES['cover'] = {'type': 'thermaldynamics:cover'}
    shaped('structure_duct', stack('structure_duct', 6), ['iIi'], {'i': tag('nuggets/iron'), 'I': tag('ingots/lead')})


def transport():
    shaped('transport_duct_frame', stack('transport_duct_frame', 4), ['IGI', 'G G', 'IGI'],
           {'I': tag('ingots/bronze'), 'G': GLASS_HARDENED})
    shaped('transport_duct_long_range', stack('transport_duct_long_range', 8), ['IGI', 'G G', 'IGI'],
           {'I': tag('ingots/lead'), 'G': GLASS_HARDENED})
    # 1.19's Thermal has no aerotheum fluid: 100 mB of aerotheum (800 RF in the Fluid Transposer) becomes blitz powder,
    # aerotheum's main ingredient, in a crafting recipe.
    shapeless('transport_duct_basic', stack('transport_duct_basic'), item('transport_duct_frame'), item('thermal:blitz_powder'))
    bottler('transport_duct_linking', item('transport_duct_basic'), 'thermal:ender', 1000, stack('transport_duct_linking'), 8000)


GROUPS = [energy, fluid, items, attachments, structure, transport]


def main():
    check = '--check' in sys.argv
    for group in GROUPS:
        group()
    expected = {name + '.json': json.dumps(recipe, indent=2) + '\n' for name, recipe in sorted(RECIPES.items())}
    stale = [name for name, text in expected.items() if not (OUT / name).exists() or (OUT / name).read_text() != text]
    extra = sorted(p.name for p in OUT.glob('*.json') if p.name not in expected) if OUT.exists() else []
    if check:
        if stale or extra:
            print(f'Thermal Dynamics recipes out of date: {stale + extra}. Run {Path(__file__).name}.', file=sys.stderr)
            return 1
        print(f'PASS: {len(expected)} Thermal Dynamics recipes current.')
        return 0
    OUT.mkdir(parents=True, exist_ok=True)
    for name in stale:
        (OUT / name).write_text(expected[name])
    for name in extra:
        (OUT / name).unlink()
    print(f'Wrote {len(stale)} of {len(expected)} recipes; removed {len(extra)}.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
