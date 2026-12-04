"""Machinery and utility block symbol paths for the shared assets."""
from surfaces import draw

from texture_study_assets import PREFIXES, blank, c, diamond, line, metal, poly, rect, rivet, stone, tier_bands

# The two dark binding strips and their countable pips are common to every material.
MATERIALS = {
    'dirt': (4, '#57382b', '#885a3d', '#b68254'),
    'gravel': (2, '#544f56', '#858080', '#b5aaa7'),
    'sand': (2, '#a48759', '#d7bb84', '#f4dfa3'),
    'netherrack': (6, '#491f29', '#7b3335', '#a95148'),
}


def compressed(kind):
    _, dark, base, light = MATERIALS[kind]
    im = blank(base)
    d = draw(im)
    # Stagger irregular grains, broad gravel chips, or cracks in the pressed nether rock.
    for i, (x, y) in enumerate([(1, 10), (9, 9), (19, 12), (26, 8), (5, 18),
                                (15, 17), (26, 18), (10, 24), (22, 24)]):
        if kind == 'gravel':
            poly(d, [(x-2, y), (x, y-3), (x+4, y-2), (x+3, y+2), (x, y+2)], dark)
            line(d, [(x-1, y), (x, y-2), (x+3, y-2)], light)
        elif kind == 'netherrack':
            line(d, [(x-2, y-2), (x+1, y), (x, y+2), (x+4, y+3)], dark, 2)
            line(d, [(x+1, y-2), (x+3, y-1)], light)
        else:
            width = 3 if kind == 'sand' else i % 3 + 1
            rect(d, (x, y, x+width, y+(kind == 'dirt')), dark)
            line(d, [(x+1, y-1), (x+width, y-1)], light)
            rect(d, (x+4, y+2, x+4, y+2), light)
    return im


DRUMS = {
    'stone': ('stone_dark', 'stone', 'stone_light', 'steel'),
    'iron': ('steel_dark', 'steel', 'steel_light', 'copper'),
    'reinforced': ('recess', 'steel_dark', 'steel', 'energy'),
    'gargantuan': ('#322736', 'violet_dark', '#655675', 'violet_light'),
}


def drum(kind, tier, top):
    dark, base, light, band = DRUMS[kind]
    im = blank(dark)
    d = draw(im)
    if top:
        rect(d, (1, 1, 30, 30), base, band)
        rect(d, (4, 4, 27, 27), dark, 'ink')
        rect(d, (6, 6, 25, 25), base, light)
        d.ellipse((16, 8, 24, 16), fill=c('ink'), outline=c(band), width=2)
        line(d, [(19, 11), (21, 13)], 'steel_light')
        for n in range(tier):
            x = 9 + n*4
            rect(d, (x, 20, x+1, 22), band)
        return im
    rect(d, (2, 0, 28, 31), base)
    rect(d, (5, 0, 9, 31), light)
    line(d, [(10, 0), (10, 31)], 'edge')
    if kind == 'stone':
        line(d, [(2, 15), (28, 15)], dark)
        line(d, [(10, 16), (10, 27)], dark)
    for y in (3, 25):
        rect(d, (0, y, 31, y+4), 'ink')
        rect(d, (0, y+1, 31, y+3), dark)
        line(d, [(0, y+1), (31, y+1)], band)
        for x in (4, 24):
            rivet(d, x, y+1)
    # Capacity is a fixed tier stamp, never a pretend level gauge.
    rect(d, (13, 11, 27, 20), 'ink', band)
    for n in range(tier):
        x = 15+n*3
        rect(d, (x, 14, x+1, 17), 'edge')
    return im


SPIKES = {
    'wooden': ('wood_dark', 'wood', 'wood_light'),
    'iron': ('steel_dark', 'steel_light', 'edge'),
    'golden': ('energy_dark', 'energy', 'energy_light'),
    'diamond': ('gp_dark', 'gp', 'gp_light'),
}


def spike(kind, top):
    dark, base, light = SPIKES[kind]
    im = blank('recess')
    d = draw(im)
    for x in range(0, 32, 8):
        if top:
            for y in range(0, 32, 8):
                rect(d, (x, y, x+7, y+7), dark, 'ink')
                poly(d, [(x+1, y+1), (x+6, y+1), (x+3, y+4), (x+1, y+6)], base)
                rect(d, (x+3, y+3, x+4, y+4), light)
        else:
            poly(d, [(x, 27), (x+3, 4), (x+4, 4), (x+7, 27)], dark)
            poly(d, [(x+1, 26), (x+3, 5), (x+3, 26)], base)
            line(d, [(x+3, 4), (x+3, 13)], light)
            rect(d, (x, 27, x+7, 31), 'steel_dark', 'ink')
            line(d, [(x+1, 28), (x+6, 28)], 'steel_light')
    return im


def trash(kind, top):
    accent = {'trash_can': 'copper_light', 'fluid_trash_can': 'fluid', 'energy_trash_can': 'energy'}[kind]
    im = metal('front')
    d = draw(im)
    if top:
        rect(d, (4, 4, 27, 27), 'ink', accent)
        for y in (8, 14, 20):
            rect(d, (5, y, 26, y+2), 'steel_dark')
            line(d, [(5, y), (26, y)], 'steel_light')
        return im
    for x in (5, 10, 15, 20, 25):
        line(d, [(x, 7), (x, 24)], 'steel_dark', 2)
    rect(d, (1, 2, 30, 5), 'recess')
    line(d, [(1, 3), (30, 3)], accent)
    rect(d, (8, 8, 23, 24), 'ink', 'steel_dark')
    if kind == 'trash_can':
        rect(d, (11, 11, 20, 20), 'copper_dark', accent, 2)
        line(d, [(12, 12), (19, 19)], accent, 2)
    elif kind == 'fluid_trash_can':
        poly(d, [(16, 10), (21, 17), (19, 21), (13, 21), (11, 17)], accent)
        line(d, [(13, 17), (14, 15)], 'fluid_light')
    else:
        poly(d, [(17, 10), (11, 17), (16, 17), (13, 22), (21, 14), (16, 14)], accent)
    return im


def ward(kind):
    im = stone()
    d = draw(im)
    rect(d, (4, 4, 27, 27), 'copper_dark', 'copper')
    rect(d, (6, 6, 25, 25), 'recess')
    for x, y in [(2, 2), (27, 2), (2, 27), (27, 27)]:
        rivet(d, x, y)
    if kind == 'chunk_loading':
        for x in (7, 13, 19):
            for y in (7, 13, 19):
                rect(d, (x, y, x+4, y+4), 'stone_dark', 'steel_dark')
        diamond(d, (13, 12, 18, 19), 'gp')
        line(d, [(15, 13), (15, 15)], 'gp_light')
    elif kind == 'ender':
        diamond(d, (7, 9, 24, 22), 'violet')
        diamond(d, (9, 10, 22, 21), 'gp_light')
        rect(d, (15, 12, 16, 18), 'ink')
        line(d, [(10, 22), (21, 9)], 'violet_dark', 2)
    else:
        poly(d, [(9, 10), (15, 8), (22, 10), (22, 17), (15, 23), (9, 17)], 'energy')
        poly(d, [(11, 12), (15, 10), (20, 12), (20, 16), (15, 20), (11, 16)], 'energy_dark')
        if kind == 'greater_spawn':
            diamond(d, (12, 10, 19, 19), 'gp')
            line(d, [(15, 12), (15, 15)], 'gp_light')
            for x in (8, 23):
                line(d, [(x, 8), (x, 22)], 'gp')
        else:
            line(d, [(15, 12), (15, 17)], 'energy_light', 2)
            line(d, [(13, 14), (18, 14)], 'energy_light', 2)
    return im


def muffler():
    im = blank('steel_light')
    d = draw(im)
    rect(d, (1, 1, 30, 30), 'edge', 'stone')
    for n in range(4, 29, 4):
        for x, y in [(n, 3), (n, 27), (3, n), (27, n)]:
            line(d, [(x, y), (x+1, y+1)], 'steel_light')
    rect(d, (15, 8, 17, 20), 'ink')
    poly(d, [(17, 8), (23, 11), (23, 15), (17, 12)], 'ink')
    d.ellipse((8, 17, 17, 23), fill=c('ink'))
    line(d, [(6, 25), (25, 6)], 'red', 3)
    return im


def worker(user):
    im = stone()
    d = draw(im)
    rect(d, (4, 4, 27, 27), 'ink', 'steel_dark', 2)
    if user:
        rect(d, (10, 14, 20, 21), 'copper')
        for x, y in [(10, 11), (13, 9), (16, 8), (19, 10)]:
            rect(d, (x, y, x+1, 15), 'copper_light')
        line(d, [(20, 18), (24, 14)], 'copper_light', 3)
        rect(d, (11, 22, 20, 24), 'steel')
    else:
        line(d, [(9, 23), (19, 12)], 'wood', 4)
        line(d, [(8, 22), (18, 12)], 'wood_light')
        poly(d, [(9, 10), (14, 8), (20, 10), (23, 15), (23, 21), (17, 13)], 'steel')
        line(d, [(10, 10), (14, 9), (19, 11), (22, 15)], 'edge')
    return im


def actuator(top):
    im = metal('front')
    d = draw(im)
    rect(d, (7, 7, 24, 24), 'ink')
    if top:
        for inset in (9, 13):
            rect(d, (inset, inset, 31-inset, 31-inset), None, 'violet')
        rect(d, (15, 15, 16, 16), 'violet_light')
    else:
        rect(d, (9, 9, 22, 11), 'steel_light')
        poly(d, [(10, 12), (21, 12), (16, 23)], 'violet')
        line(d, [(12, 12), (15, 19)], 'violet_light')
    return im


def textures():
    blocks = {
        'sound_muffler': muffler(),
        'mechanical_side': stone(),
        'mechanical_user_front': worker(True),
        'mechanical_miner_front': worker(False),
        'quarry_actuator_side': actuator(False),
        'quarry_actuator_top': actuator(True),
    }
    for kind, (count, *_) in MATERIALS.items():
        material = compressed(kind)
        for tier in range(1, count+1):
            blocks[PREFIXES[tier-1]+'compressed_'+kind] = tier_bands(material.copy(), tier)
    for kind in ('spawn', 'greater_spawn', 'ender', 'chunk_loading'):
        blocks[kind+'_ward'] = ward(kind)
    for tier, kind in enumerate(DRUMS, 1):
        for top in (False, True):
            blocks[kind+'_drum_'+('top' if top else 'side')] = drum(kind, tier, top)
    for kind in SPIKES:
        for top in (False, True):
            blocks[kind+'_spike_'+('top' if top else 'side')] = spike(kind, top)
    for kind in ('trash_can', 'fluid_trash_can', 'energy_trash_can'):
        for top in (False, True):
            blocks[kind+'_'+('top' if top else 'side')] = trash(kind, top)
    return {f'block/{name}.png': image for name, image in blocks.items()}
