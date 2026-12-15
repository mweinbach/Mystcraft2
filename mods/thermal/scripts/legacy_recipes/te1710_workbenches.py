"""Thermal Expansion 1.7.10 Machinist's Workbenches (``BlockWorkbench#postInit``) and the Schematic
(``TEItems#postInit``).

The tier upgrades are 1.7.10's ``RecipeUpgrade`` (four ingots around the lower workbench), written as
``thermalexpansion:crafting_shaped_nbt`` recipes that copy the lower workbench's contents onto the new one. 1.7.10's
alternative Basic and Hardened recipes with a Basic Strongbox (``RecipeUpgrade(7, ...)``, the Strongbox's contents move
into the workbench) use the classic ``thermalexpansion:strongbox`` at Basic level; they match only while its stacks fit
the new workbench's inventory (18 / 27), and its level and Holding enchantments are not copied. ``dyeBlue`` is ``forge:dyes/blue``. The Creative Workbench has no
recipe, as in 1.7.10.
"""
from generate_legacy_recipes import tag, item, stack

UPGRADES = (('hardened', 'basic', 'ingots/invar'), ('reinforced', 'hardened', 'ingots/signalum'), ('resonant', 'reinforced', 'ingots/enderium'))


def generate(r):
    r.shaped('thermalexpansion', 'workbench_basic', stack('workbench_basic'), ['YXY', 'ICI', 'YPY'],
             {'Y': tag('ingots/tin'), 'X': item('minecraft:paper'), 'I': tag('ingots/copper'), 'C': item('minecraft:crafting_table'), 'P': tag('chests/wooden')})
    strongbox = {'copy_nbt': 'P', 'copy_max_level': 0, 'copy_strip': ['Level', 'Creative', 'Enchantments', 'RepairCost']}
    r.raw('thermalexpansion', 'workbench_basic_from_strongbox', {
        'type': 'thermalexpansion:crafting_shaped_nbt',
        'pattern': [' X ', 'ICI', ' P '],
        'key': {'X': item('minecraft:paper'), 'I': tag('ingots/copper'), 'C': item('minecraft:crafting_table'), 'P': item('strongbox')},
        'result': stack('workbench_basic'),
        **strongbox, 'copy_max_items': 18,
    })
    r.raw('thermalexpansion', 'workbench_hardened_from_strongbox', {
        'type': 'thermalexpansion:crafting_shaped_nbt',
        'pattern': ['IXI', 'CTC', 'IPI'],
        'key': {'I': tag('ingots/invar'), 'X': item('minecraft:paper'), 'C': tag('ingots/copper'), 'T': item('minecraft:crafting_table'), 'P': item('strongbox')},
        'result': stack('workbench_hardened'),
        **strongbox, 'copy_max_items': 27,
    })
    for tier, lower, ingot in UPGRADES:
        r.raw('thermalexpansion', f'workbench_{tier}', {
            'type': 'thermalexpansion:crafting_shaped_nbt',
            'pattern': [' I ', 'IXI', ' I '],
            'key': {'I': tag(ingot), 'X': item(f'workbench_{lower}')},
            'result': stack(f'workbench_{tier}'),
            'copy_nbt': 'X',
        })
    r.shapeless('thermalexpansion', 'schematic', stack('schematic'), item('minecraft:paper'), item('minecraft:paper'), tag('dyes/blue'))
