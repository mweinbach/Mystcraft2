"""Thermal Expansion 1.12 Energy Cells (``BlockCell#addRecipes``, ``ItemFrame#initialize``).

Substitutions: 1.12's Electrum Flux Transmission Coil (``ItemMaterial.powerCoilElectrum``) is modern Thermal's
Redstone Flux Coil (``thermal:rf_coil``). Higher tiers come from Upgrade/Conversion Kits as in 1.12; the 1.12
"classic" frame recipes are not ported (see PARITY.md).
"""
from generate_legacy_recipes import tag, item, stack


def generate(r):
    r.shaped('thermalexpansion', 'frame_cell', stack('frame_cell'), ['IGI', 'GCG', 'IGI'],
             {'C': tag('gears/lead'), 'G': tag('glass'), 'I': tag('ingots/iron')})
    r.shaped('thermalexpansion', 'cell', stack('cell'), [' X ', 'ICI', ' P '],
             {'C': item('frame_cell'), 'I': tag('ingots/lead'), 'P': item('thermal:rf_coil'), 'X': item('minecraft:redstone_block')})
