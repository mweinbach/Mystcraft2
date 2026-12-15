"""Thermal Expansion 1.7.10 Sponges (``BlockSponge#postInit``).

Substitutions: 1.7.10's ``dustWood`` is ``forge:sawdust`` (modern Thermal's Sawdust); ``slimeball`` is vanilla's slime
ball. The Creative Sponge has no recipe, as in 1.7.10.
"""
from generate_legacy_recipes import tag, item, stack


def generate(r):
    for name, core in (('sponge_basic', item('minecraft:slime_ball')), ('sponge_magmatic', item('minecraft:magma_cream'))):
        r.shaped('thermalexpansion', name, stack(name), ['SWS', 'WBW', 'SWS'],
                 {'S': item('minecraft:string'), 'W': tag('sawdust'), 'B': core})
