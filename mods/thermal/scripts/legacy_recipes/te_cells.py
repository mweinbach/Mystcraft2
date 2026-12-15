"""Thermal Expansion 1.12 Energy Cells (``BlockCell#addRecipes``/``addClassicRecipes``, ``ItemFrame#initialize``,
``TransposerManager`` frame fills).

Substitutions: 1.12's Electrum Flux Transmission Coil (``ItemMaterial.powerCoilElectrum``) is modern Thermal's
Redstone Flux Coil (``thermal:rf_coil``); the Fluid Transposer's frame fills are Fluid Encapsulator recipes with
4,000 mB of ``thermal:redstone`` and 1.12's 16,000 RF. Higher tiers come from Upgrade/Conversion Kits; with the
``ClassicCrafting`` option on, 1.12's classic frames and cell recipes load instead of in-world kits.
"""
from generate_legacy_recipes import tag, item, stack, config

CLASSIC = [config('CellClassicCrafting')]


def generate(r):
    te = 'thermalexpansion'
    r.shaped(te, 'frame_cell', stack('frame_cell'), ['IGI', 'GCG', 'IGI'],
             {'C': tag('gears/lead'), 'G': tag('glass'), 'I': tag('ingots/iron')})
    coil, redstone_block = item('thermal:rf_coil'), item('minecraft:redstone_block')
    r.shaped(te, 'cell', stack('cell'), [' X ', 'ICI', ' P '],
             {'C': item('frame_cell'), 'I': tag('ingots/lead'), 'P': coil, 'X': redstone_block})

    # Classic crafting (1.12 BlockCell.enableClassicRecipes).
    ring = [' I ', 'ICI', ' I ']
    r.shaped(te, 'frame_cell_hardened', stack('frame_cell_hardened'), ring, {'C': item('frame_cell'), 'I': tag('ingots/invar')}, conditions=CLASSIC)
    r.shaped(te, 'frame_cell_reinforced', stack('frame_cell_reinforced'), ['IGI', 'GCG', 'IGI'],
             {'C': tag('gems/diamond'), 'G': {'tag': 'thermal:glass/hardened'}, 'I': tag('ingots/electrum')}, conditions=CLASSIC)
    r.shaped(te, 'frame_cell_signalum', stack('frame_cell_signalum'), ring, {'C': item('frame_cell_reinforced'), 'I': tag('ingots/signalum')}, conditions=CLASSIC)
    r.shaped(te, 'frame_cell_signalum_filled', stack('frame_cell_signalum_filled'), ring, {'C': item('frame_cell_reinforced_filled'), 'I': tag('ingots/signalum')}, conditions=CLASSIC)
    r.shaped(te, 'frame_cell_resonant', stack('frame_cell_resonant'), ring, {'C': item('frame_cell_signalum'), 'I': tag('ingots/enderium')}, conditions=CLASSIC)
    r.shaped(te, 'frame_cell_resonant_filled', stack('frame_cell_resonant_filled'), ring, {'C': item('frame_cell_signalum_filled'), 'I': tag('ingots/enderium')}, conditions=CLASSIC)
    for tier in ('reinforced', 'signalum', 'resonant'):
        r.bottler(te, f'frame_cell_{tier}_filled_fill', item(f'frame_cell_{tier}'), 'thermal:redstone', 4000,
                  stack(f'frame_cell_{tier}_filled'), 16000, conditions=CLASSIC)

    def classic_cell(name, level, pattern, key, source=None):
        recipe = {'type': 'thermalfoundation:shaped_upgrade', 'pattern': pattern, 'key': key, 'result': stack('cell'), 'level': level}
        if source is not None:
            recipe['from'] = source
        r.raw(te, name, recipe, conditions=CLASSIC)

    classic_cell('cell_hardened_classic', 1, ['YXY', 'ICI', 'YPY'], {'C': item('frame_cell'), 'I': tag('ingots/lead'), 'P': coil, 'X': redstone_block, 'Y': tag('ingots/invar')})
    classic_cell('cell_hardened_from_frame', 1, [' X ', 'ICI', ' P '], {'C': item('frame_cell_hardened'), 'I': tag('ingots/lead'), 'P': coil, 'X': redstone_block})
    for level, tier in ((2, 'reinforced'), (3, 'signalum'), (4, 'resonant')):
        classic_cell(f'cell_{tier}_from_frame', level, [' X ', 'ICI', ' P '],
                     {'C': item(f'frame_cell_{tier}_filled'), 'I': tag('ingots/lead'), 'P': coil, 'X': tag('ingots/silver')})
    classic_cell('cell_upgrade_hardened', 1, ring, {'C': item('cell'), 'I': tag('ingots/invar')}, source=0)
    classic_cell('cell_upgrade_signalum', 3, ring, {'C': item('cell'), 'I': tag('ingots/signalum')}, source=2)
    classic_cell('cell_upgrade_resonant', 4, ring, {'C': item('cell'), 'I': tag('ingots/enderium')}, source=3)
