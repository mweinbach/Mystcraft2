"""Thermal Expansion 1.7.10 lights (``BlockLight#postInit``, ``BlockLight#addRecipes``, ``BlockFrame``'s Illuminator
Frame) and their styles (``RecipeStyle``).

Substitutions: Hardened Glass is modern Thermal's ``thermal:obsidian_glass``; the Fluid Transposer fill is a Fluid
Encapsulator (``thermal:bottler``) recipe with Energized Glowstone. Styles are Fabric NBT ingredients on the ``Style``
tag; a style-0 (block) light is any light of that kind without another style (a ``fabric:difference``), so lights made
before they had a tag still work. Results use ``thermalexpansion:crafting_shaped_nbt`` (a shaped recipe whose result
keeps its ``Style`` tag).
"""
from generate_legacy_recipes import tag, item, stack

LIGHTS = ('illuminator', 'lumium_lamp', 'radiant_lamp')
# 1.7.10 addRecipes: (style, width, height, input style, count)
STYLES = ((1, 2, 1, 0, 2), (2, 1, 1, 0, 2), (3, 1, 2, 2, 2), (4, 3, 1, 7, 3), (5, 1, 2, 0, 4), (6, 2, 1, 2, 2), (7, 1, 3, 0, 3), (8, 3, 1, 0, 6))


def styled(light, style):
    if style == 0:
        return {'fabric:type': 'fabric:difference', 'base': item(light),
                'subtracted': {'fabric:type': 'fabric:any', 'ingredients': [styled(light, s) for s in range(1, 9)]}}
    return {'fabric:type': 'fabric:nbt', 'base': item(light), 'nbt': '{Style:%db}' % style, 'strict': False}


def generate(r):
    r.shaped('thermalexpansion', 'frame_illuminator', stack('frame_illuminator', 2), [' Q ', 'G G', ' S '],
             {'Q': item('minecraft:quartz'), 'G': item('thermal:obsidian_glass'), 'S': tag('ingots/signalum')})
    r.bottler('thermalexpansion', 'illuminator', item('frame_illuminator'), 'thermal:glowstone', 500, stack('illuminator'), 2000)
    for light, lumium in (('radiant_lamp', tag('ingots/lumium')), ('lumium_lamp', tag('dusts/lumium'))):
        r.shaped('thermalexpansion', light, stack(light, 4), [' L ', 'GLG', ' S '],
                 {'L': lumium, 'G': item('thermal:obsidian_glass'), 'S': tag('ingots/signalum')})
    for light in LIGHTS:
        for style, width, height, source, count in STYLES:
            r.raw('thermalexpansion', f'{light}_style_{style}', {
                'type': 'thermalexpansion:crafting_shaped_nbt',
                'pattern': ['L' * width] * height,
                'key': {'L': styled(light, source)},
                'result': stack(light, count, nbt='{Style:%db}' % style),
            })
