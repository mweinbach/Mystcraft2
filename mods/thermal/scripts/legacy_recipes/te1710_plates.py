"""Thermal Expansion 1.7.10 Plates (``BlockPlate#postInit``).

Substitutions: 1.7.10's Hardened Glass (``blockGlassHardened``) is modern Thermal's Hardened Glass
(``thermal:obsidian_glass``); the Redstone Reception and Transmission Coils (``powerCoilSilver``/``powerCoilGold``) are
both modern Thermal's Redstone Flux Coil (``thermal:rf_coil``); the Hardened Energy Cell is the classic Energy Cell at
level 1 (``thermalexpansion:cell`` with ``Level: 1``, a Fabric NBT ingredient). The Fluid Transposer fills become
Fluid Encapsulator (``thermal:bottler``) recipes with modern Thermal's Destabilized Redstone, Energized Glowstone and
Resonant Ender. 1.7.10's ``RecipeUpgrade`` kept nothing from the plate in the middle, so these are plain shaped
recipes.
"""
from generate_legacy_recipes import tag, item, stack


def generate(r):
    r.shaped('thermalexpansion', 'plate_frame', stack('plate_frame'), ['SGS', 'I I', 'SIS'],
             {'S': tag('ingots/signalum'), 'G': item('thermal:obsidian_glass'), 'I': tag('ingots/invar')})
    for plate, fluid in (('plate_signal', 'thermal:redstone'), ('plate_impulse', 'thermal:glowstone'), ('plate_translocate', 'thermal:ender')):
        r.bottler('thermalexpansion', plate, item('plate_frame'), fluid, 1000, stack(plate), 2000)
    r.shaped('thermalexpansion', 'plate_charge', stack('plate_charge'), ['EGE', 'IPI', 'ECE'],
             {'E': tag('ingots/electrum'), 'G': item('minecraft:diamond'), 'I': item('thermal:rf_coil'), 'P': item('plate_signal'), 'C': item('thermal:rf_coil')})
    r.shaped('thermalexpansion', 'plate_excursion', stack('plate_excursion'), ['EGE', 'GPG', 'ECE'],
             {'E': tag('ingots/signalum'), 'G': item('minecraft:quartz_block'), 'P': item('plate_impulse'), 'C': item('thermal:rf_coil')})
    hardened_cell = {'fabric:type': 'fabric:nbt', 'base': item('cell'), 'nbt': '{Level:1b}', 'strict': False}
    r.shaped('thermalexpansion', 'plate_teleport', stack('plate_teleport'), ['EIE', 'IPI', 'ECE'],
             {'E': tag('ingots/enderium'), 'I': tag('ingots/bronze'), 'P': item('plate_translocate'), 'C': hardened_cell})
