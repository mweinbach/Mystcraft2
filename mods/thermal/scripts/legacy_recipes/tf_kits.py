"""Thermal Foundation 1.12 Upgrade and Conversion Kits (``ItemUpgrade#initialize``).

Substitutions: 1.12's Cryotheum and Pyrotheum dusts do not exist in modern Thermal; until the classic elemental
dusts are ported, the Signalum kit uses Blizz Powder and the Resonant kit Blaze Powder. ``blockGlassHardened`` is
``#thermal:glass/hardened``.
"""
from generate_legacy_recipes import tag, item, stack

TF = 'thermalfoundation'
TIERS = ['basic', 'hardened', 'reinforced', 'signalum', 'resonant']


def kit(level):
    return item(f'{TIERS[level]}_upgrade_kit', TF)


def conversion(level):
    return item(f'{TIERS[level]}_conversion_kit', TF)


def generate(r):
    pattern = [' I ', 'IGI', 'DID']
    inputs = {
        1: {'D': tag('dusts/redstone'), 'G': tag('gears/bronze'), 'I': tag('ingots/invar')},
        2: {'D': {'tag': 'thermal:glass/hardened'}, 'G': tag('gears/silver'), 'I': tag('ingots/electrum')},
        3: {'D': item('thermal:blizz_powder'), 'G': tag('gears/electrum'), 'I': tag('ingots/signalum')},
        4: {'D': item('minecraft:blaze_powder'), 'G': tag('gears/lumium'), 'I': tag('ingots/enderium')},
    }
    for level, key in inputs.items():
        r.shaped(TF, f'{TIERS[level]}_upgrade_kit', stack(f'{TIERS[level]}_upgrade_kit', namespace=TF), pattern, key)
    r.shapeless(TF, 'reinforced_conversion_kit', stack('reinforced_conversion_kit', namespace=TF), kit(1), kit(2))
    r.shapeless(TF, 'signalum_conversion_kit', stack('signalum_conversion_kit', namespace=TF), conversion(2), kit(3))
    r.shapeless(TF, 'signalum_conversion_kit_from_kits', stack('signalum_conversion_kit', namespace=TF), kit(1), kit(2), kit(3))
    r.shapeless(TF, 'resonant_conversion_kit', stack('resonant_conversion_kit', namespace=TF), conversion(3), kit(4))
    r.shapeless(TF, 'resonant_conversion_kit_from_reinforced', stack('resonant_conversion_kit', namespace=TF), conversion(2), kit(3), kit(4))
    r.shapeless(TF, 'resonant_conversion_kit_from_kits', stack('resonant_conversion_kit', namespace=TF), kit(1), kit(2), kit(3), kit(4))
    # Upgrading in a crafting grid (1.12 addShapelessUpgradeKitRecipe), for every block kind that allows it.
    r.raw(TF, 'upgrade_kit_crafting', {'type': 'thermalfoundation:upgrade_kit_crafting'})
