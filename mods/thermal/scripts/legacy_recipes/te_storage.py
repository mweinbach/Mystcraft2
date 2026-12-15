"""Thermal Expansion 1.12 tiered storage (``BlockTank``, ``BlockCache``, ``BlockStrongbox`` ``addRecipes`` and
``addClassicRecipes``; ``ItemCapacitor``, ``ItemReservoir`` and ``ItemSatchel`` ``initialize``).

Substitutions: 1.12's Redstone Servo is modern Thermal's ``thermal:redstone_servo``; ``blockGlassHardened`` is
``#thermal:glass/hardened``; ``blockRockwool`` is ``#thermal:rockwool``; ``chestWood`` is ``#forge:chests/wooden``;
until the classic elemental dusts exist, Cryotheum dust is Blizz Powder and Pyrotheum dust is Blaze Powder (as for
the Upgrade Kits). Higher levels of the tools are crafted around the lower level (``thermalfoundation:shaped_upgrade``,
1.12 ``addShapedUpgradeRecipe``, keeping charge, fluid, contents, colour and enchantments); the blocks are raised with
Upgrade/Conversion Kits, or with the ``ClassicCrafting`` option by 1.12's classic recipes.
"""
from generate_legacy_recipes import tag, item, stack, config

TE = 'thermalexpansion'
SERVO = item('thermal:redstone_servo')
HARDENED_GLASS = {'tag': 'thermal:glass/hardened'}
CRYOTHEUM = item('thermal:blizz_powder')
PYROTHEUM = item('minecraft:blaze_powder')
TIERS = ['basic', 'hardened', 'reinforced', 'signalum', 'resonant']


def leveled(name, level, block=False):
    """The leveled ingredient, with its level as NBT for recipe viewers (the recipe checks it with ``from``)."""
    nbt = f'{{Level:{level}b,BlockEntityTag:{{Level:{level}b}}}}' if block else f'{{Level:{level}b}}'
    return {'item': f'{TE}:{name}', 'nbt': nbt}


def upgrade(r, name, result, level, pattern, key, source=None, conditions=None):
    recipe = {'type': 'thermalfoundation:shaped_upgrade', 'pattern': pattern, 'key': key, 'result': stack(result), 'level': level}
    if source is not None:
        recipe['from'] = source
    r.raw(TE, name, recipe, conditions=conditions)


def classic_blocks(r, name, base_key, base_pattern):
    """1.12 ``addClassicRecipes`` of the tank, cache and strongbox (with ``<Kind>ClassicCrafting``)."""
    classic = [config(name.capitalize() + 'ClassicCrafting')]
    ring = [' I ', 'ICI', ' I ']
    upgrade(r, f'{name}_hardened_classic', name, 1, base_pattern, base_key, conditions=classic)
    upgrade(r, f'{name}_upgrade_hardened', name, 1, ring, {'C': leveled(name, 0, True), 'I': tag('ingots/invar')}, 0, classic)
    upgrade(r, f'{name}_upgrade_reinforced', name, 2, ['YIY', 'ICI', 'YIY'],
            {'C': leveled(name, 1, True), 'I': tag('ingots/electrum'), 'Y': HARDENED_GLASS}, 1, classic)
    upgrade(r, f'{name}_upgrade_signalum', name, 3, ring, {'C': leveled(name, 2, True), 'I': tag('ingots/signalum')}, 2, classic)
    upgrade(r, f'{name}_upgrade_resonant', name, 4, ring, {'C': leveled(name, 3, True), 'I': tag('ingots/enderium')}, 3, classic)


def generate(r):
    # Portable Tank
    r.shaped(TE, 'tank', stack('tank'), [' I ', 'ICI', ' P '], {'C': tag('ingots/copper'), 'I': tag('glass'), 'P': SERVO})
    classic_blocks(r, 'tank', {'C': tag('ingots/copper'), 'I': tag('glass'), 'P': SERVO, 'Y': tag('ingots/invar')}, ['YIY', 'ICI', 'YPY'])
    # Cache
    r.shaped(TE, 'cache', stack('cache'), [' I ', 'ICI', ' P '], {'C': tag('chests/wooden'), 'I': tag('ingots/tin'), 'P': SERVO})
    classic_blocks(r, 'cache', {'C': tag('chests/wooden'), 'I': tag('ingots/tin'), 'P': SERVO, 'Y': tag('ingots/invar')}, ['YIY', 'ICI', 'YPY'])
    # Strongbox
    r.shaped(TE, 'strongbox', stack('strongbox'), [' I ', 'ICI', ' I '], {'C': tag('chests/wooden'), 'I': tag('ingots/tin')})
    classic_blocks(r, 'strongbox', {'C': tag('chests/wooden'), 'I': tag('ingots/tin'), 'Y': tag('ingots/invar')}, ['YIY', 'ICI', 'YIY'])

    # Flux Capacitor
    cap = [' R ', 'IXI', 'RYR']
    r.shaped(TE, 'capacitor', stack('capacitor'), cap,
             {'I': tag('ingots/lead'), 'R': tag('dusts/redstone'), 'X': tag('ingots/copper'), 'Y': tag('dusts/sulfur')})
    for level, (ingot, y) in enumerate([('invar', tag('ingots/tin')), ('electrum', HARDENED_GLASS), ('signalum', CRYOTHEUM), ('enderium', PYROTHEUM)], start=1):
        upgrade(r, f'capacitor_{TIERS[level]}', 'capacitor', level, cap,
                {'I': tag(f'ingots/{ingot}'), 'R': tag('dusts/redstone'), 'X': leveled('capacitor', level - 1), 'Y': y}, level - 1)

    # Reservoir
    res = [' R ', 'IXI', ' Y ']
    r.shaped(TE, 'reservoir', stack('reservoir'), res,
             {'I': tag('ingots/copper'), 'R': tag('ingots/tin'), 'X': item('minecraft:bucket'), 'Y': SERVO})
    for level, (ingot, top, bottom) in enumerate([('invar', tag('glass'), tag('ingots/copper')), ('electrum', HARDENED_GLASS, tag('ingots/invar')),
                                                  ('signalum', CRYOTHEUM, tag('ingots/electrum')), ('enderium', PYROTHEUM, tag('ingots/signalum'))], start=1):
        upgrade(r, f'reservoir_{TIERS[level]}', 'reservoir', level, res,
                {'I': tag(f'ingots/{ingot}'), 'R': top, 'X': leveled('reservoir', level - 1), 'Y': bottom}, level - 1)

    # Satchel
    sat = [' R ', 'IXI', 'R R']
    r.shaped(TE, 'satchel', stack('satchel'), sat, {'I': tag('ingots/tin'), 'R': tag('leather'), 'X': {'tag': 'minecraft:wool'}})
    r.shaped(TE, 'satchel_rockwool', stack('satchel'), sat, {'I': tag('ingots/tin'), 'R': {'tag': 'thermal:rockwool'}, 'X': {'tag': 'minecraft:wool'}})
    for level, (ingot, nugget) in enumerate([('invar', 'tin'), ('electrum', 'invar'), ('signalum', 'electrum'), ('enderium', 'signalum')], start=1):
        upgrade(r, f'satchel_{TIERS[level]}', 'satchel', level, sat,
                {'I': tag(f'ingots/{ingot}'), 'R': tag(f'nuggets/{nugget}'), 'X': leveled('satchel', level - 1)}, level - 1)
    void = stack('satchel', nbt='{Level:4b,Void:1b}')
    r.raw(TE, 'satchel_void', {'type': 'thermalfoundation:shaped_upgrade', 'pattern': sat, 'level': 4, 'result': void,
                               'key': {'I': tag('cobblestone'), 'R': tag('leather'), 'X': item('minecraft:lava_bucket')}})
    r.raw(TE, 'satchel_void_rockwool', {'type': 'thermalfoundation:shaped_upgrade', 'pattern': sat, 'level': 4, 'result': void,
                                        'key': {'I': tag('cobblestone'), 'R': {'tag': 'thermal:rockwool'}, 'X': item('minecraft:lava_bucket')}})

    # Dyeing and washing the tools (1.12 addColorRecipe / addColorRemoveRecipe).
    r.raw(TE, 'color', {'type': 'thermalexpansion:color'})
