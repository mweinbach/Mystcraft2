"""Thermal Expansion 1.7.10 Autonomous Activator and Terrain Smasher (``BlockDevice#postInit``), and the Axial
Enhancement that finishes TE 1.12's apparatus depth augment.

1.7.10 recipes: Activator `` X `` / ``ICI`` / `` P `` with C piston, I ``thermalexpansion:machineTin`` (tin ingot), P the
Redstone Reception Coil (``powerCoilGold``), X chest; the Terrain Smasher the same with P the Pneumatic Servo and X
an Invar Pickaxe (a Diamond Pickaxe with the ``Recipe.RequireDiamondPickaxe`` option). Substitutions: tin ingot is
``forge:ingots/tin``; the reception coil is ``thermal:rf_coil``; the pneumatic servo is ``thermal:redstone_servo``; the
chest is ``forge:chests/wooden``; the Invar Pickaxe is Tools Complement's ``tools_complement:invar_pickaxe`` (in this
jar), with the diamond pickaxe option kept as ``DeviceBreakerRequireDiamondPickaxe``. 1.7.10's ``RecipeAugmentable``
(default augments on the result) has no counterpart: the devices take no 1.7.10 augments.

Axial Enhancement (``thermal:area_depth_augment``): 1.12 left ``apparatusDepth`` commented out with no recipe and
modern Thermal never registered the item, so the port designs one after the Radial Enhancement's (`` G `` / ``IXI`` /
`` G `` with iron gears, tin and a redstone servo): a piston replaces the top gear, for the push forward.
"""
from generate_legacy_recipes import tag, item, stack, config, negate

DIAMOND = 'DeviceBreakerRequireDiamondPickaxe'


def generate(r):
    r.shaped('thermalexpansion', 'device_activator', stack('device_activator'), [' X ', 'ICI', ' P '],
             {'C': item('minecraft:piston'), 'I': tag('ingots/tin'), 'P': item('thermal:rf_coil'), 'X': tag('chests/wooden')})
    for name, pickaxe, conditions in (('device_breaker', item('tools_complement:invar_pickaxe'), [negate(config(DIAMOND))]),
                                      ('device_breaker_diamond', item('minecraft:diamond_pickaxe'), [config(DIAMOND)])):
        r.shaped('thermalexpansion', name, stack('device_breaker'), [' X ', 'ICI', ' P '],
                 {'C': item('minecraft:piston'), 'I': tag('ingots/tin'), 'P': item('thermal:redstone_servo'), 'X': pickaxe}, conditions)
    r.shaped('thermalexpansion', 'area_depth_augment', stack('thermal:area_depth_augment'), [' P ', 'IXI', ' G '],
             {'P': item('minecraft:piston'), 'G': tag('gears/iron'), 'I': tag('ingots/tin'), 'X': item('thermal:redstone_servo')},
             [{'condition': 'thermal:flag', 'flag': 'area_augments'}])
