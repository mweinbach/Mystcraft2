"""Thermal Expansion 1.12 devices, Florbs and Morbs, and Thermal Foundation 1.12's Forge Lexicon
(``BlockDevice#addRecipes``, ``ItemFrame#initialize``, ``ItemFlorb#initialize``, ``ItemMorb#initialize``,
``ItemTomeLexicon#initialize``).

Substitutions: 1.12's Redstone Servo, Crystal Slag, Rosin Glob and Sawdust are modern Thermal's ``thermal:redstone_servo``,
``thermal:slag``, ``thermal:rosin`` and ``#forge:dusts/wood``; 1.12 ore dictionary names are ``forge:`` tags (``chestWood``
``#forge:chests/wooden``, ``blockGlass`` ``#forge:glass``, ``workbench`` the vanilla Crafting Table). The Device Frame is
ported as ``thermalexpansion:frame_device`` (no modern counterpart). Florb fills are dynamic Fluid Encapsulator recipes
(see ``TEDevices``), not data files. The Stasis Morb recipe is designed by the port (1.12 had no Stasis Morb item).
"""
from generate_legacy_recipes import tag, item, stack, config

TF = 'thermalfoundation'

DEVICES = {
    'heat_sink': (tag('ingots/copper'), tag('ingots/invar')),
    'item_buffer': (tag('chests/wooden'), tag('ingots/tin')),
    'fluid_buffer': (tag('glass'), tag('ingots/copper')),
    'lexicon': (item('tome_lexicon', TF), tag('ingots/lead')),
    'factorizer': (item('minecraft:crafting_table'), tag('ingots/lead')),
    'mob_catcher': (item('minecraft:dispenser'), tag('ingots/constantan')),
}


def generate(r):
    r.shaped('thermalexpansion', 'frame_device', stack('frame_device'), ['IGI', 'GCG', 'IGI'],
             {'C': tag('gears/copper'), 'G': tag('glass'), 'I': tag('ingots/tin')})
    for device, (x, y) in DEVICES.items():
        r.shaped('thermalexpansion', f'device_{device}', stack(f'device_{device}'), [' X ', 'YCY', 'IPI'],
                 {'C': item('frame_device'), 'I': tag('gears/iron'), 'P': item('thermal:redstone_servo'), 'X': x, 'Y': y})

    florbs = [config('FlorbRecipes')]
    r.shapeless('thermalexpansion', 'florb', stack('florb', 4), tag('dusts/wood'), item('thermal:slag'), tag('slimeballs'), conditions=florbs)
    r.shapeless('thermalexpansion', 'florb_from_rosin', stack('florb', 4), tag('dusts/wood'), item('thermal:slag'), item('thermal:rosin'), conditions=florbs)
    r.shapeless('thermalexpansion', 'florb_magmatic', stack('florb_magmatic', 4), tag('dusts/wood'), item('thermal:slag'), tag('slimeballs'), item('minecraft:blaze_powder'), conditions=florbs)
    r.shapeless('thermalexpansion', 'florb_magmatic_from_magma_cream', stack('florb_magmatic', 4), tag('dusts/wood'), item('thermal:slag'), item('minecraft:magma_cream'), conditions=florbs)
    r.shapeless('thermalexpansion', 'florb_magmatic_from_rosin', stack('florb_magmatic', 4), tag('dusts/wood'), item('thermal:slag'), item('thermal:rosin'), item('minecraft:blaze_powder'), conditions=florbs)

    morbs = [config('MorbRecipes')]
    r.shapeless('thermalexpansion', 'morb', stack('morb', 8), item('minecraft:soul_sand'), item('thermal:slag'), tag('slimeballs'), tag('ender_pearls'), conditions=morbs)
    r.shapeless('thermalexpansion', 'morb_from_rosin', stack('morb', 8), item('minecraft:soul_sand'), item('thermal:slag'), item('thermal:rosin'), tag('ender_pearls'), conditions=morbs)
    r.shapeless('thermalexpansion', 'morb_reusable', stack('morb_reusable'), item('morb'), tag('nuggets/signalum'), tag('nuggets/signalum'), tag('nuggets/signalum'), conditions=morbs)
    # Finished by the port: the Stasis Morb (1.12 model variant and texture only) is a Reusable Morb frozen with Gelid
    # Cryotheum dust and packed ice.
    r.shapeless('thermalexpansion', 'morb_stasis', stack('morb_stasis'), item('morb_reusable'), tag('dusts/cryotheum'), tag('dusts/cryotheum'), item('minecraft:packed_ice'), conditions=morbs)

    r.shaped(TF, 'tome_lexicon', stack('tome_lexicon', namespace=TF), [' L ', 'GBI', ' R '],
             {'B': item('minecraft:book'), 'G': tag('ingots/gold'), 'I': tag('ingots/iron'), 'L': tag('gems/lapis'), 'R': tag('dusts/redstone')},
             conditions=[config('LexiconRecipe')])
