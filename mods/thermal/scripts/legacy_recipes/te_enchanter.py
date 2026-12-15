"""Thermal Expansion 1.12 Arcane Ensorcellator (``BlockMachine#addRecipes``, ``EnchanterManager#addEnchantmentBooks``).

Every 1.12 default recipe: a book and a reagent, with 1.12's tier costs (energy 4,000/12,000/24,000/40,000/60,000 RF and
500/1,500/3,000/5,000/7,500 mB of Liquid Experience), make a level I enchanted book. 1.12 names map to 1.19.2 items
(raw puffer and tropical fish, popped chorus fruit, sugar cane, rose bush, wither skeleton skull). CoFH Core 1.12's
enchantments map to the port's: ``cofhcore:holding`` is ``cofh_core:holding``; ``insight``, ``leech``, ``multishot``,
``soulbound`` and ``vorpal`` are Ensorcellation's ``xp_boost``, ``leech``, ``volley``, ``soulbound`` and ``vorpal``;
``smashing`` and ``smelting`` have no 1.19 enchantment and are left out.

Finished by the port: 1.12's empowered recipes (commented out in ``addDefaultEnchantmentRecipe``, with an undefined
``ITEM_BOOK2``) are ``thermalexpansion:enchanter_empowered`` recipes with the same book and reagent that write the
enchantment at its maximum level, for three times the next tier's energy and the next tier's experience, as the
comment had it; they run only with the Recombinant Focus augment (1.12's commented-out ``machineEnchanterEmpowered``),
crafted like 1.12's other machine specialization augments.

Substitutions: ``ItemFrame.frameMachine`` is ``thermal:machine_frame``, ``powerCoilGold`` / ``powerCoilElectrum`` are
``thermal:rf_coil``, ``blockLapis`` is ``#forge:storage_blocks/lapis``.
"""
from generate_legacy_recipes import tag, item, stack

TE = 'thermalexpansion'
ENERGY = [4000, 12000, 24000, 40000, 60000]
EXPERIENCE = [500, 1500, 3000, 5000, 7500]

# (reagent, enchantment, 1.12 tier, maximum level)
ENCHANTMENTS = [
    ('minecraft:obsidian', 'minecraft:unbreaking', 1, 3),
    ('minecraft:nether_star', 'minecraft:mending', 3, 1),
    ('minecraft:popped_chorus_fruit', 'minecraft:binding_curse', 3, 1),
    ('minecraft:iron_ingot', 'minecraft:protection', 0, 4),
    ('minecraft:magma_cream', 'minecraft:fire_protection', 1, 4),
    ('minecraft:feather', 'minecraft:feather_falling', 1, 4),
    ('minecraft:gunpowder', 'minecraft:blast_protection', 1, 4),
    ('minecraft:shield', 'minecraft:projectile_protection', 1, 4),
    ('minecraft:pufferfish', 'minecraft:respiration', 2, 3),
    ('minecraft:prismarine_crystals', 'minecraft:aqua_affinity', 2, 1),
    ('minecraft:prismarine_shard', 'minecraft:depth_strider', 2, 3),
    ('minecraft:rose_bush', 'minecraft:thorns', 3, 3),
    ('minecraft:ice', 'minecraft:frost_walker', 3, 2),
    ('minecraft:ghast_tear', 'minecraft:vanishing_curse', 3, 1),
    ('minecraft:quartz', 'minecraft:sharpness', 0, 5),
    ('minecraft:rotten_flesh', 'minecraft:smite', 1, 5),
    ('minecraft:spider_eye', 'minecraft:bane_of_arthropods', 1, 5),
    ('minecraft:piston', 'minecraft:knockback', 1, 2),
    ('minecraft:blaze_rod', 'minecraft:fire_aspect', 2, 2),
    ('minecraft:gold_ingot', 'minecraft:looting', 2, 3),
    ('minecraft:sugar_cane', 'minecraft:sweeping', 2, 3),
    ('minecraft:redstone', 'minecraft:efficiency', 0, 5),
    ('minecraft:emerald', 'minecraft:fortune', 2, 3),
    ('minecraft:glowstone_dust', 'minecraft:silk_touch', 3, 1),
    ('minecraft:flint', 'minecraft:power', 0, 5),
    ('minecraft:string', 'minecraft:punch', 2, 2),
    ('minecraft:blaze_powder', 'minecraft:flame', 2, 1),
    ('minecraft:ender_eye', 'minecraft:infinity', 3, 1),
    ('minecraft:tropical_fish', 'minecraft:luck_of_the_sea', 2, 3),
    ('minecraft:carrot_on_a_stick', 'minecraft:lure', 2, 3),
    ('minecraft:chest', 'cofh_core:holding', 0, 4),
    ('minecraft:experience_bottle', 'ensorcellation:xp_boost', 1, 3),
    ('minecraft:nether_wart', 'ensorcellation:leech', 1, 4),
    ('minecraft:arrow', 'ensorcellation:volley', 2, 1),
    ('minecraft:soul_sand', 'ensorcellation:soulbound', 1, 3),
    ('minecraft:wither_skeleton_skull', 'ensorcellation:vorpal', 3, 3),
]


def book(enchantment, level):
    return {'item': 'minecraft:enchanted_book', 'nbt': '{StoredEnchantments:[{id:"%s",lvl:%ds}]}' % (enchantment, level)}


def generate(r):
    r.shaped(TE, 'machine_enchanter', stack('machine_enchanter'), [' X ', 'YCY', 'IPI'],
             {'C': item('thermal:machine_frame'), 'I': tag('gears/constantan'), 'P': item('thermal:rf_coil'),
              'X': item('minecraft:enchanting_table'), 'Y': tag('storage_blocks/lapis')})
    r.shaped(TE, 'machine_enchanter_empowered_augment', stack('machine_enchanter_empowered_augment'), [' G ', 'ICI', ' X '],
             {'C': item('thermal:rf_coil'), 'G': tag('gears/enderium'), 'I': tag('gems/lapis'), 'X': item('minecraft:book')})
    for reagent, enchantment, tier, max_level in ENCHANTMENTS:
        name = enchantment.split(':')[1]
        inputs = [item('minecraft:book'), item(reagent)]
        r.raw(TE, f'enchanter_{name}', {'type': f'{TE}:enchanter',
                                         'ingredients': inputs + [{'fluid': 'cofh_core:experience', 'amount': EXPERIENCE[tier]}],
                                         'result': [book(enchantment, 1)], 'energy': ENERGY[tier]})
        if max_level > 1:
            up = min(tier + 1, 4)
            r.raw(TE, f'enchanter_empowered_{name}', {'type': f'{TE}:enchanter_empowered',
                                                      'ingredients': inputs + [{'fluid': 'cofh_core:experience', 'amount': EXPERIENCE[up]}],
                                                      'result': [book(enchantment, max_level)], 'energy': ENERGY[up] * 3})
