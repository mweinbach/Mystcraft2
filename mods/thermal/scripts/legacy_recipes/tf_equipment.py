"""Thermal Foundation 1.12 equipment (``TFEquipment#initialize``).

1.12 ore dictionary names become forge: tags: ``ingot<Metal>`` is ``forge:ingots/<metal>``, ``gemDiamond``
``forge:gems/diamond``, ``stickWood`` ``forge:rods/wooden``, ``string`` ``forge:string`` and ``blockWool``
``#minecraft:wool``. No Thermal module provides aluminum, platinum, iridium or mithril ingots: those recipes load only
when another mod fills ``forge:ingots/<metal>`` (bridged to ``c:<metal>_ingots``). Iridium and mithril (commented out
in 1.12) are finished by the port with 1.12's patterns.
Tools Complement already makes the other metals' tools and armor; only the items ``TFEquipment`` registers get recipes.
``TFCrafting``'s iron, gold and diamond horse armor recipes are not ported: ProjectE and Item Alchemy value vanilla
horse armor above those ingredients, so the recipes would gain EMC.
"""
from generate_legacy_recipes import tag, item, stack

TF = 'thermalfoundation'
METALS = ['copper', 'tin', 'silver', 'lead', 'aluminum', 'nickel', 'platinum', 'iridium', 'mithril', 'steel', 'electrum', 'invar', 'bronze', 'constantan']
FULL_SETS = ['aluminum', 'platinum', 'iridium', 'mithril', 'steel']
OPTIONAL = ['aluminum', 'platinum', 'iridium', 'mithril']
VANILLA = ['iron', 'gold', 'diamond']

STICK = tag('rods/wooden')
STRING = tag('string')

TOOLS = {
    'sword': ['I', 'I', 'S'],
    'shovel': ['I', 'S', 'S'],
    'pickaxe': ['III', ' S ', ' S '],
    'axe': ['II', 'IS', ' S'],
    'hoe': ['II', ' S', ' S'],
    'sickle': [' I ', '  I', 'SI '],
    'hammer': ['III', 'ISI', ' S '],
    'excavator': [' I ', 'ISI', ' S '],
}
ARMOR = {
    'helmet': ['III', 'I I'],
    'chestplate': ['I I', 'III', 'III'],
    'leggings': ['III', 'I I', 'I I'],
    'boots': ['I I', 'I I'],
}
HORSE_ARMOR = ['I I', 'LCL', 'I I']


def ingot(metal):
    return tag('gems/diamond' if metal == 'diamond' else f'ingots/{metal}')


def conditions(metal):
    if metal in OPTIONAL:
        return [{'condition': 'fabric:tags_populated', 'values': [f'forge:ingots/{metal}']}]
    return None


def generate(r):
    def shaped(name, pattern, key, metal):
        r.shaped(TF, name, stack(name, namespace=TF), pattern, key, conditions(metal))

    for metal in FULL_SETS:
        for kind, pattern in TOOLS.items():
            key = {'I': ingot(metal)}
            if 'S' in ''.join(pattern):
                key['S'] = STICK
            shaped(f'{metal}_{kind}', pattern, key, metal)
        for kind, pattern in ARMOR.items():
            shaped(f'{metal}_{kind}', pattern, {'I': ingot(metal)}, metal)
    for metal in METALS + VANILLA:
        shaped(f'{metal}_bow', [' I#', 'S #', ' I#'], {'I': ingot(metal), 'S': STICK, '#': STRING}, metal)
        shaped(f'{metal}_fishing_rod', ['  I', ' I#', 'S #'], {'I': ingot(metal), 'S': STICK, '#': STRING}, metal)
        if metal != 'iron':
            shaped(f'{metal}_shears', [' I', 'I '], {'I': ingot(metal)}, metal)
        shaped(f'{metal}_shield', ['III', 'ISI', ' I '], {'I': ingot(metal), 'S': item('minecraft:shield')}, metal)
    horse_key = {'C': {'tag': 'minecraft:wool'}, 'L': item('minecraft:leather')}
    for metal in METALS:
        shaped(f'{metal}_horse_armor', HORSE_ARMOR, {'I': ingot(metal), **horse_key}, metal)
