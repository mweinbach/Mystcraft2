"""Thermal Expansion 1.12 Reactant and Enervation Dynamos (``BlockDynamo#addRecipes``) and their fuels
(``assets/thermalexpansion/content/dynamo/reactant.json``, ``reactant_elemental.json``, ``enervation.json``).

Substitutions: 1.12's Redstone Reception Coil (``ItemMaterial.powerCoilSilver``) is modern Thermal's Redstone Flux Coil
(``thermal:rf_coil``); 1.12's Destabilized Redstone and Energized Glowstone are modern ``thermal:redstone`` and
``thermal:glowstone``; ``dustBlaze`` is ``minecraft:blaze_powder``. The elemental reactions (an elemental dust with
the opposite elemental fluid) load only once something provides ``#forge:dusts/<element>`` (the classic elemental
dusts and fluids are another part of the port).
"""
from generate_legacy_recipes import tag, item, stack

TE = 'thermalexpansion'


def generate(r):
    pattern = [' C ', 'IGI', 'YXY']
    r.shaped(TE, 'dynamo_reactant', stack('dynamo_reactant'), pattern,
             {'C': item('thermal:rf_coil'), 'G': tag('gears/lead'), 'I': tag('ingots/iron'), 'X': tag('dusts/redstone'), 'Y': tag('ingots/lead')})
    r.shaped(TE, 'dynamo_enervation', stack('dynamo_enervation'), pattern,
             {'C': item('thermal:rf_coil'), 'G': tag('gears/electrum'), 'I': tag('ingots/iron'), 'X': tag('dusts/redstone'), 'Y': tag('ingots/electrum')})

    reactants = [('sugar', item('minecraft:sugar'), 80000, 100000),
                 ('nether_wart', item('minecraft:nether_wart'), 100000, 125000),
                 ('gunpowder', item('minecraft:gunpowder'), 100000, 125000),
                 ('blaze_powder', item('minecraft:blaze_powder'), 150000, 200000),
                 ('ghast_tear', item('minecraft:ghast_tear'), 150000, 200000)]
    for name, ingredient, redstone, glowstone in reactants:
        for fluid, energy in (('redstone', redstone), ('glowstone', glowstone)):
            r.raw(TE, f'reactant_fuel_{name}_{fluid}', {'type': f'{TE}:reactant_fuel',
                                                         'ingredients': [ingredient, {'fluid': f'thermal:{fluid}', 'amount': 100}],
                                                         'energy': energy})
    for dust, fluid in (('pyrotheum', 'cryotheum'), ('cryotheum', 'pyrotheum'), ('aerotheum', 'petrotheum'), ('petrotheum', 'aerotheum')):
        r.raw(TE, f'reactant_fuel_{dust}_{fluid}', {'type': f'{TE}:reactant_fuel',
                                                    'ingredients': [tag(f'dusts/{dust}'), {'fluid_tag': f'forge:{fluid}', 'amount': 100}],
                                                    'energy': 400000},
              conditions=[{'condition': 'fabric:tags_populated', 'values': [f'forge:dusts/{dust}']}])

    r.raw(TE, 'enervation_fuel_redstone', {'type': f'{TE}:enervation_fuel', 'ingredient': tag('dusts/redstone'), 'energy': 64000})
    r.raw(TE, 'enervation_fuel_redstone_block', {'type': f'{TE}:enervation_fuel', 'ingredient': tag('storage_blocks/redstone'), 'energy': 640000})
