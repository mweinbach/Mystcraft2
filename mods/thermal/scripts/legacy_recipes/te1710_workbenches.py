"""Thermal Expansion 1.7.10 Machinist's Workbenches (``BlockWorkbench#postInit``) and the Schematic
(``TEItems#postInit``).

The tier upgrades are 1.7.10's ``RecipeUpgrade`` (four ingots around the lower workbench), written as
``thermalexpansion:crafting_shaped_nbt`` recipes that copy the lower workbench's contents onto the new one. Substitution:
1.7.10's alternative recipes with a Basic Strongbox (``BlockStrongbox.strongboxBasic``) are not ported (no Strongbox in
this jar); the chest recipe of the Basic Workbench is. ``dyeBlue`` is ``forge:dyes/blue``. The Creative Workbench has no
recipe, as in 1.7.10.
"""
from generate_legacy_recipes import tag, item, stack

UPGRADES = (('hardened', 'basic', 'ingots/invar'), ('reinforced', 'hardened', 'ingots/signalum'), ('resonant', 'reinforced', 'ingots/enderium'))


def generate(r):
    r.shaped('thermalexpansion', 'workbench_basic', stack('workbench_basic'), ['YXY', 'ICI', 'YPY'],
             {'Y': tag('ingots/tin'), 'X': item('minecraft:paper'), 'I': tag('ingots/copper'), 'C': item('minecraft:crafting_table'), 'P': tag('chests/wooden')})
    for tier, lower, ingot in UPGRADES:
        r.raw('thermalexpansion', f'workbench_{tier}', {
            'type': 'thermalexpansion:crafting_shaped_nbt',
            'pattern': [' I ', 'IXI', ' I '],
            'key': {'I': tag(ingot), 'X': item(f'workbench_{lower}')},
            'result': stack(f'workbench_{tier}'),
            'copy_nbt': 'X',
        })
    r.shapeless('thermalexpansion', 'schematic', stack('schematic'), item('minecraft:paper'), item('minecraft:paper'), tag('dyes/blue'))
