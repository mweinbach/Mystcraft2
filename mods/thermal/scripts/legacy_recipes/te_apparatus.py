"""Thermal Expansion 1.12 apparatus (``block/apparatus``).

1.12 registered the apparatus without recipes (``BlockApparatus#addRecipes`` was empty), so the Acquisition Apparatus
recipe is designed by the port in the shape of the 1.12 machine and device recipes (``" X ", "YCY", "IPI"``): a powered,
levelled block on modern Thermal's Machine Frame with an RF coil (``thermal:machine_frame``, ``thermal:rf_coil``),
copper gears and tin ingots (the 1.12 Vacuumulator's metal), and a Hopper as the part that gathers items. The 1.12
Breaker is the 1.7.10 port's Terrain Smasher (``thermalexpansion:device_breaker``), whose recipe lives with that block.
"""
from generate_legacy_recipes import tag, item, stack


def generate(r):
    r.shaped('thermalexpansion', 'apparatus_collector', stack('apparatus_collector'), [' X ', 'YCY', 'IPI'],
             {'C': item('thermal:machine_frame'), 'I': tag('gears/copper'), 'P': item('thermal:rf_coil'),
              'X': item('minecraft:hopper'), 'Y': tag('ingots/tin')})
