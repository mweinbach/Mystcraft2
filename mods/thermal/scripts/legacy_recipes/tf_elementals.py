"""Thermal Foundation 1.12 elemental dusts and fluids (``TFFluids``, ``ItemMaterial`` 1024-1028).

1.12 crafted two of each dust from two blaze/blizz/blitz/basalz powder, redstone and sulfur / a snowball / saltpeter /
obsidian dust (``assets/thermalfoundation/recipes/dust_*.json``); the Magma Crucible melted one dust into 250 mB of
its fluid for 8,000 RF (``crucible_tf.json``), now the Magma Crucible (``thermal:crucible``); the Centrifugal Separator
split two dust back into their parts (``CentrifugeManager``), now ``thermal:centrifuge``; and Pyrotheum fuelled the
Magmatic Dynamo at 2,000,000 RF per bucket (``dynamo/magmatic.json``), now ``thermal:magmatic_fuel``.

Thermal Expansion 1.12's Fluid Transposer used Gelid Cryotheum to freeze (``TransposerManager``, "CRYOTHEUM"): ice and
200 mB to packed ice, and one Cryotheum Dust freezing a bucket of water, Destabilized Redstone, Energized Glowstone or
Resonant Ender back into ice, ten redstone, four glowstone dust or four ender pearls; these are Fluid Encapsulator
(``thermal:bottler``) recipes under ``thermalexpansion``. (Its crystal fills use 1.12 crystals modern Thermal lacks.)

Substitutions: modern Thermal has no obsidian dust, so the Petrotheum recipe takes ``#forge:dusts/obsidian`` (Mekanism),
``#c:obsidian_dusts`` or, failing those, an obsidian block, and the Petrotheum separation returns no obsidian dust.
Finished by the port: 1.12 registered Mana Dust and Primal Mana but gave them no recipe. Mana Dust is crafted from one
of each elemental dust bound with lapis lazuli, and the Magma Crucible melts it into 250 mB of Primal Mana like the
other dusts.
"""
from generate_legacy_recipes import tag, item, stack

TF = 'thermalfoundation'
REDSTONE = tag('dusts/redstone')
OBSIDIAN_DUST = [tag('dusts/obsidian'), {'tag': 'c:obsidian_dusts'}, item('minecraft:obsidian')]

# name: (powder, extra ingredient, centrifuge extra output)
DUSTS = {
    'pyrotheum': (item('minecraft:blaze_powder'), tag('dusts/sulfur'), stack('thermal:sulfur_dust')),
    'cryotheum': (item('thermal:blizz_powder'), item('minecraft:snowball'), stack('minecraft:snowball')),
    'aerotheum': (item('thermal:blitz_powder'), tag('dusts/niter'), stack('thermal:niter_dust')),
    'petrotheum': (item('thermal:basalz_powder'), OBSIDIAN_DUST, None),
}


def generate(r):
    for name, (powder, extra, separated) in DUSTS.items():
        dust = f'dust_{name}'
        r.shapeless(TF, dust, stack(dust, 2, namespace=TF), powder, powder, REDSTONE, extra)
        r.raw(TF, f'crucible_{dust}', {'type': 'thermal:crucible', 'ingredient': tag(f'dusts/{name}'),
                                         'result': [{'fluid': f'{TF}:{name}', 'amount': 250}], 'energy': 8000})
        result = [dict(stack(powder['item'], 2)), stack('minecraft:redstone')]
        if separated:
            result.insert(1, separated)
        r.raw(TF, f'centrifuge_{dust}', {'type': 'thermal:centrifuge', 'ingredient': {**tag(f'dusts/{name}'), 'count': 2},
                                           'result': result, 'energy': 2000})
    r.shapeless(TF, 'dust_mana', stack('dust_mana', namespace=TF), *[tag(f'dusts/{name}') for name in DUSTS], tag('gems/lapis'))
    r.raw(TF, 'crucible_dust_mana', {'type': 'thermal:crucible', 'ingredient': tag('dusts/mana'),
                                       'result': [{'fluid': f'{TF}:mana', 'amount': 250}], 'energy': 8000})
    r.raw(TF, 'magmatic_pyrotheum', {'type': 'thermal:magmatic_fuel',
                                       'ingredient': {'fluid': f'{TF}:pyrotheum', 'amount': 1000}, 'energy': 2000000})
    te = 'thermalexpansion'
    r.bottler(te, 'transposer_packed_ice', item('minecraft:ice'), f'{TF}:cryotheum', 200, stack('minecraft:packed_ice'), 400)
    frozen = {'water': ('minecraft:water', stack('minecraft:ice')), 'redstone': ('thermal:redstone', stack('minecraft:redstone', 10)),
              'glowstone': ('thermal:glowstone', stack('minecraft:glowstone_dust', 4)),
              'ender': ('thermal:ender', stack('minecraft:ender_pearl', 4))}
    for name, (fluid, result) in frozen.items():
        r.bottler(te, f'transposer_cryotheum_{name}', tag('dusts/cryotheum'), fluid, 1000, result, 400)
