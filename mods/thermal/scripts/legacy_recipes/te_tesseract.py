"""Thermal Expansion 4 (1.7.10) Tesseract (``BlockEnder#postInit``, ``BlockFrame#postInit``); 1.12 had no Tesseract.

Substitutions: 1.7.10's Hardened Glass (``blockGlassHardened``) is ``#thermal:glass/hardened``; the Fluid Transposer
fill of the Tesseract Frame (16,000 RF, 1,000 mB of Resonant Ender) is a Fluid Encapsulator (``thermal:bottler``)
recipe with modern Thermal's Resonant Ender (``thermal:ender``). Making a Tesseract secure (1.7.10
``TECraftingHandler.addSecureRecipe``) is cofh_core's lock recipe (``#cofh_core:crafting/securable``) or a Lock used on
the placed block.
"""
from generate_legacy_recipes import tag, item, stack


def generate(r):
    r.shaped('thermalexpansion', 'frame_tesseract_empty', stack('frame_tesseract_empty'), ['IGI', 'GXG', 'IGI'],
             {'G': tag('thermal:glass/hardened'), 'I': tag('ingots/enderium'), 'X': tag('gems/diamond')})
    r.bottler('thermalexpansion', 'frame_tesseract_full', item('frame_tesseract_empty'), 'thermal:ender', 1000,
              stack('frame_tesseract_full'), 16000)
    r.shaped('thermalexpansion', 'tesseract', stack('tesseract'), ['BIB', 'ICI', 'BIB'],
             {'B': tag('ingots/bronze'), 'C': item('frame_tesseract_full'), 'I': tag('ingots/silver')})
