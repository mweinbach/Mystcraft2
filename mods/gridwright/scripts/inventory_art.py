"""Original 128px inventory art. Draw directly on the item grid with hard, opaque edges."""
from math import cos, radians, sin

from PIL import Image, ImageDraw, ImageFilter

from texture_study_assets import c, line, poly, rect


def sprite(draw, *args):
    image = Image.new('RGBA', (128, 128))
    draw(ImageDraw.Draw(image), *args)
    # A common dark cut edge follows even the holes in handles, rings and the machine frame.
    edge = Image.new('RGBA', image.size, c('ink'))
    edge.putalpha(image.getchannel('A').filter(ImageFilter.MaxFilter(5)))
    return Image.alpha_composite(edge, image)


def plate(d, box, dark, mid, light, bevel=3, corner=4):
    x, y, r, b = box

    def rim(inset):
        l, t, u, v = x+inset, y+inset, r-inset, b-inset
        k = max(1, corner-inset//2)
        return [(l, v-k), (l, t+k), (l+k, t), (u-k, t),
                (u, t+k), (u, v-k), (u-k, v), (l+k, v)]

    poly(d, rim(0), dark)
    poly(d, rim(0)[:4]+rim(bevel)[:4][::-1], light)
    poly(d, rim(bevel), mid)


def screw(d, x, y):
    d.ellipse((x-5, y-5, x+5, y+5), fill=c('ink'))
    d.ellipse((x-4, y-4, x+3, y+3), fill=c('steel'))
    d.arc((x-4, y-4, x+3, y+3), 166, 288, fill=c('edge'), width=2)
    line(d, [(x-2, y+2), (x+2, y-2)], 'recess', 2)


def jewel(d, x, y, width, height, colors=('gp_dark', 'gp', 'gp_light')):
    dark, mid, pale = colors
    top, bottom = (x, y-height), (x, y+height)
    left, right = (x-width, y-height//8), (x+width, y-height//8)
    a, b = (x-width//2, y-height//4), (x+width//2, y-height//4)
    waist = (x-width//6, y+height//7)
    poly(d, [top, right, bottom, left], dark)
    for points, shade in [
        ([left, top, a], pale), ([top, a, b], mid), ([left, a, waist], mid),
        ([a, b, waist], pale), ([b, right, waist], mid), ([left, waist, bottom], mid),
        ([b, right, top], dark), ([waist, right, bottom], dark),
        ([waist, (x+width//3, y), bottom], mid),
    ]:
        poly(d, points, shade)
    line(d, [top, a, waist], '#f5fff1', max(1, width//15))
    line(d, [left, bottom], dark, max(1, width//12))
    line(d, [b, right], pale, max(1, width//18))


def crystal(d):
    jewel(d, 64, 64, 41, 57)
    poly(d, [(29, 62), (44, 52), (55, 74), (46, 83)], '#449391')
    poly(d, [(46, 83), (55, 74), (63, 112)], '#82d0bc')
    poly(d, [(86, 52), (67, 15), (96, 52)], '#357378')
    poly(d, [(86, 68), (99, 61), (71, 104)], '#18454e')
    line(d, [(36, 43), (43, 34)], '#f6fff6', 3)
    line(d, [(37, 74), (42, 80)], 'gp_light', 2)
    line(d, [(79, 84), (83, 77)], 'gp', 2)
    poly(d, [(47, 40), (49, 49), (58, 51), (49, 53), (47, 61), (45, 53), (38, 51), (45, 49)], '#ffffff')


def frame(d):
    for box in [(11, 12, 116, 30), (11, 97, 116, 115), (12, 12, 30, 115), (97, 12, 115, 115)]:
        plate(d, box, 'recess', 'steel', 'steel_light', 4)
    for n in range(39, 93, 17):
        for y in (18, 103):
            line(d, [(n, y), (n+5, y+6)], 'steel_dark', 2)
            line(d, [(n+2, y), (n+7, y+6)], 'steel_light')
        for x in (18, 103):
            line(d, [(x, n), (x+7, n)], 'steel_dark', 2)
            line(d, [(x, n+2), (x+7, n+2)], 'steel_light')
    for x, y in [(21, 21), (106, 21), (21, 106), (106, 106)]:
        plate(d, (x-13, y-13, x+13, y+13), 'copper_dark', 'copper', 'copper_light', 4)
        screw(d, x, y)


def ring(d):
    # Three separate flight feathers and a short folded cover on each wing.
    for side in (1, -1):
        def wing(points, shade):
            poly(d, [(x if side == 1 else 127-x, y) for x, y in points], shade)
        for x, y, end in [(18, 66, 90), (9, 47, 81), (5, 23, 70)]:
            wing([(43, y+16), (x, y), (x+3, y+18), (x+15, end), (39, end+5)], 'steel_dark')
            wing([(42, y+18), (x+2, y+3), (x+7, y+17), (x+18, end-3), (38, end+1)], 'steel_light')
            wing([(41, y+18), (x+3, y+4), (x+13, y+19), (38, end-5)], '#eeeecf')
            wing([(x+9, y+13), (x+14, y+15), (x+25, end-5)], '#ffffff')
    d.ellipse((30, 39, 97, 110), outline=c('energy_dark'), width=16)
    d.ellipse((32, 40, 95, 106), outline=c('energy'), width=10)
    for start, end in [(138, 235), (288, 322), (45, 79)]:
        d.arc((33, 41, 94, 105), start, end, fill=c('energy_light'), width=4)
    d.arc((41, 49, 86, 99), 12, 118, fill=c('copper_light'), width=2)
    plate(d, (50, 31, 77, 58), 'energy_dark', 'energy', 'energy_light', 3, 9)
    jewel(d, 64, 44, 10, 15)


def lasso(d, cursed):
    dark, mid, pale = ('violet_dark', 'violet', 'violet_light') if cursed else ('energy_dark', 'energy', 'energy_light')
    tail = [(42, 65), (27, 83), (27, 99), (42, 116)]
    line(d, tail, dark, 13)
    line(d, tail, mid, 8)
    d.ellipse((22, 8, 112, 82), outline=c(dark), width=15)
    d.ellipse((24, 9, 109, 79), outline=c(mid), width=10)
    # The slanted joins follow the changing angle around the rope.
    for angle in range(0, 360, 18):
        a, b = radians(angle), radians(angle+11)
        start = (round(67+44*cos(a)), round(45+36*sin(a)))
        end = (round(67+32*cos(b)), round(45+24*sin(b)))
        line(d, [start, end], dark, 2)
        line(d, [(start[0]+1, start[1]-1), ((start[0]+end[0])//2, (start[1]+end[1])//2)], pale, 2)
    for x, y in [(27, 81), (23, 90), (23, 99), (29, 107)]:
        line(d, [(x, y), (x+8, y+3)], dark, 2)
        line(d, [(x+1, y-2), (x+5, y-1)], pale, 2)
    plate(d, (32, 57, 57, 81), 'ink', dark, pale, 3)
    if cursed:
        poly(d, [(34, 67), (43, 60), (55, 67), (45, 77)], 'red')
        line(d, [(44, 63), (44, 73)], 'ink', 3)
        line(d, [(39, 66), (41, 65)], 'energy_light', 2)
    else:
        jewel(d, 45, 69, 9, 11)


def wand(d, build):
    shaft = [(13, 114), (91, 36)]
    line(d, shaft, 'wood_dark', 17)
    line(d, [(11, 112), (89, 34)], 'wood', 11)
    line(d, [(9, 110), (87, 32)], 'wood_light', 3)
    for n in (17, 25, 33, 41, 73):
        line(d, [(n-6, 124-n), (n+6, 130-n)], 'copper_dark', 6)
        line(d, [(n-7, 122-n), (n+5, 128-n)], 'copper_light', 3)
    line(d, [(48, 83), (58, 73)], 'wood_dark', 2)
    line(d, [(60, 68), (67, 61)], 'wood_light', 2)
    line(d, [(68, 39), (88, 59)], 'ink', 15)
    line(d, [(68, 39), (88, 59)], 'copper', 10)
    line(d, [(68, 38), (80, 50)], 'energy_light', 3)
    if build:
        plate(d, (73, 10, 116, 53), 'copper_dark', 'energy', 'energy_light', 5, 6)
        rect(d, (79, 16, 110, 45), 'edge', 'ink', 2)
        for box in [(81, 18, 92, 29), (95, 18, 108, 29), (81, 32, 100, 43), (103, 32, 108, 43)]:
            plate(d, box, '#81423e', 'red', '#ed9963', 2, 2)
    else:
        jewel(d, 95, 31, 25, 26)
        line(d, [(101, 11), (90, 31), (102, 30), (90, 51)], 'ink', 5)
        line(d, [(104, 32), (98, 42)], 'gp_light', 2)


def watering_can(d):
    d.ellipse((6, 28, 55, 94), outline=c('steel_dark'), width=13)
    d.arc((8, 29, 54, 92), 100, 278, fill=c('steel_light'), width=5)
    poly(d, [(68, 72), (108, 34), (115, 41), (75, 104)], 'steel_dark')
    poly(d, [(71, 74), (108, 35), (111, 38), (76, 92)], 'steel')
    line(d, [(78, 69), (108, 38)], 'steel_light', 3)
    line(d, [(99, 24), (118, 43)], 'copper_dark', 13)
    line(d, [(99, 22), (118, 41)], 'copper_light', 7)
    for i in (0, 6, 12, 18):
        line(d, [(100+i, 21+i), (102+i, 23+i)], 'recess', 2)
    plate(d, (27, 35, 83, 107), 'recess', 'steel', 'steel_light', 5, 8)
    rect(d, (70, 46, 78, 99), 'steel_dark')
    rect(d, (34, 46, 40, 99), 'steel_light')
    for y in (39, 98):
        plate(d, (25, y-3, 85, y+5), 'steel_dark', 'steel_light', 'edge', 2, 2)
    d.ellipse((25, 26, 85, 46), fill=c('steel_light'))
    d.ellipse((31, 30, 79, 42), fill=c('recess'), outline=c('ink'), width=2)
    poly(d, [(55, 52), (69, 74), (66, 85), (55, 91), (44, 85), (41, 74)], 'fluid_dark')
    poly(d, [(55, 57), (65, 74), (62, 82), (54, 85), (45, 78)], 'fluid')
    line(d, [(48, 76), (52, 67)], 'fluid_light', 3)


def satchel(d, bench):
    d.rounded_rectangle((41, 10, 86, 47), radius=10, outline=c('wood_dark'), width=12)
    d.rounded_rectangle((43, 11, 83, 46), radius=8, outline=c('wood_light'), width=4)
    plate(d, (13, 31, 114, 115), 'ink', 'wood_dark', 'wood_light', 4, 9)
    if bench:
        for x in (22, 51, 80):
            for y in (39, 61, 83):
                plate(d, (x, y, x+25, y+19), 'ink', 'wood', 'wood_light', 3, 2)
                offset = (x+y) % 8
                line(d, [(x+4, y+8), (x+10+offset, y+8)], 'wood_dark', 2)
                line(d, [(x+10, y+13), (x+20, y+13)], 'wood_light')
    else:
        plate(d, (20, 41, 107, 106), '#32273d', 'violet_dark', 'violet', 5)
        poly(d, [(17, 36), (109, 36), (109, 66), (64, 92), (17, 66)], 'ink')
        poly(d, [(18, 36), (108, 36), (108, 63), (64, 86), (18, 63)], 'violet')
        poly(d, [(18, 36), (108, 36), (105, 42), (24, 42)], 'violet_light')
        poly(d, [(70, 79), (103, 57), (108, 42), (108, 63)], '#665583')
        for x in range(25, 49, 7):
            y = 59+(x-25)//2
            for a, step in [(x, 3), (127-x, -3)]:
                line(d, [(a, y), (a+step, y+2)], 'violet_light', 2)
        plate(d, (50, 62, 77, 97), 'energy_dark', 'energy', 'energy_light', 4)
        jewel(d, 64, 78, 10, 13)
        for x in (34, 93):
            line(d, [(x, 87), (x-4, 99)], '#665583', 3)
    for x in (23, 104):
        plate(d, (x-8, 100, x+8, 113), 'copper_dark', 'copper', 'copper_light', 2)
        screw(d, x, 106)


def map_pin(d):
    # A folded parchment with an uninterrupted river across all three panels.
    for x, y, shade in [(10, 19, '#ebd9a1'), (46, 25, '#c7ac76'), (82, 19, '#ead197')]:
        other = 44-y
        poly(d, [(x, y), (x+35, other), (x+35, other+85), (x, y+85)], shade)
    poly(d, [(17, 31), (46, 36), (80, 31), (110, 36), (110, 89),
             (83, 84), (47, 95), (17, 87)], 'leaf')
    for x, y in [(20, 51), (29, 42), (40, 54), (78, 79), (91, 77), (101, 61)]:
        poly(d, [(x-5, y+6), (x, y-6), (x+5, y+6)], 'leaf_dark')
        line(d, [(x, y+4), (x, y+8)], 'wood_dark', 2)
    river = [(17, 61), (35, 65), (50, 80), (86, 49), (109, 45)]
    line(d, river, 'fluid_dark', 12)
    line(d, river, 'fluid', 9)
    line(d, river, 'fluid_light', 2)
    for x in (46, 82):
        line(d, [(x, 26), (x, 99)], 'wood_dark')
        line(d, [(x+1, 26), (x+1, 99)], 'edge')
    poly(d, [(46, 39), (80, 39), (64, 77)], 'ink')
    d.ellipse((44, 17, 82, 55), fill=c('ink'))
    poly(d, [(50, 41), (76, 41), (64, 69)], '#9b3c39')
    d.ellipse((47, 20, 79, 52), fill='#cf5545')
    d.ellipse((56, 29, 70, 43), fill=c('ink'), outline=c('energy_light'), width=3)
    d.arc((50, 23, 76, 49), 196, 265, fill='#ffcb87', width=3)
    line(d, [(22, 96), (38, 99)], 'wood_dark', 2)


def funnel(d):
    poly(d, [(13, 31), (114, 31), (76, 77), (76, 106), (51, 117), (51, 77)], 'steel_dark')
    poly(d, [(18, 34), (99, 34), (66, 76), (66, 107), (54, 112), (54, 76)], 'steel')
    poly(d, [(29, 36), (43, 36), (60, 76), (60, 110), (55, 112), (55, 76)], 'steel_light')
    d.ellipse((9, 11, 118, 51), fill=c('copper_dark'))
    d.ellipse((9, 8, 118, 46), fill=c('copper_light'))
    d.ellipse((15, 13, 112, 41), fill=c('ink'))
    for y, width in [(19, 31), (26, 43), (33, 36)]:
        line(d, [(64-width, y), (64+width, y)], 'steel', 2)
    for x in range(24, 108, 10):
        inset = abs(x-64)//6
        line(d, [(x, 15+inset), (x, 39-inset)], 'steel_light', 2)
    plate(d, (48, 81, 79, 94), 'copper_dark', 'copper', 'copper_light', 2)
    rect(d, (57, 83, 70, 91), 'red', 'ink', 2)


def upgrade(d, kind):
    # Every card uses the same recessed iron housing, contacts and etched copper traces.
    for x in (27, 57, 87):
        plate(d, (x, 94, x+13, 117), 'copper_dark', 'copper', 'copper_light', 3, 2)
        line(d, [(x+5, 103), (x+5, 113)], 'energy_light', 2)
    plate(d, (10, 14, 117, 101), 'recess', 'steel', 'steel_light', 5, 9)
    plate(d, (19, 23, 108, 92), 'steel_light', 'ink', 'steel_dark', 3, 6)
    for flip in (False, True):
        for i in range(3):
            points = [(25, 68+i*6), (32+i*4, 68+i*6), (42+i*4, 78+i*6)]
            if flip:
                points = [(127-x, 115-y) for x, y in points]
            line(d, points, 'copper_dark', 2)
            x, y = points[0]
            rect(d, (x-1, y-1, x+1, y+1), 'copper_light')
    screw(d, 24, 29)
    screw(d, 103, 86)
    line(d, [(40, 17), (57, 17)], 'edge', 2)
    line(d, [(82, 95), (91, 95)], 'steel_dark', 2)
    if kind == 'speed':
        for x in (34, 63):
            poly(d, [(x, 34), (x+16, 34), (x+39, 57), (x+16, 80), (x, 80), (x+21, 57)], 'energy')
            poly(d, [(x, 34), (x+16, 34), (x+39, 57), (x+21, 57)], 'energy_light')
            line(d, [(x+35, 58), (x+14, 78)], 'copper_dark', 3)
    elif kind == 'stack':
        for y in (35, 52, 69):
            plate(d, (36, y, 91, y+12), 'steel', 'steel_light', 'edge', 3, 3)
            line(d, [(42, y+3), (55, y+3)], '#ffffff')
    elif kind == 'fortune':
        jewel(d, 63, 58, 25, 27, ('fluid_dark', 'fluid', 'fluid_light'))
        poly(d, [(88, 31), (91, 38), (98, 41), (91, 44), (88, 51),
                 (85, 44), (78, 41), (85, 38)], 'energy_light')
    elif kind == 'silk_touch':
        for x in (39, 88):
            line(d, [(x, 35), (x, 79)], 'violet', 6)
        for y in (46, 60, 74):
            points = [(35, y), (51, y-7), (75, y-7), (92, y-14)]
            line(d, points, 'violet_light', 8)
            line(d, points, '#fff6e4', 2)
        line(d, [(47, 81), (77, 35)], 'steel_light', 3)
    elif kind == 'overclock':
        poly(d, [(71, 29), (37, 62), (60, 62), (44, 87), (92, 49), (68, 49)], 'energy')
        poly(d, [(71, 29), (37, 62), (46, 58), (68, 37)], 'energy_light')
        line(d, [(72, 51), (86, 51), (55, 77)], 'copper_light', 2)
    elif kind == 'world_interaction':
        line(d, [(41, 81), (78, 43)], 'wood', 12)
        line(d, [(38, 78), (75, 40)], 'wood_light', 3)
        poly(d, [(42, 35), (61, 32), (79, 39), (91, 54), (94, 76), (80, 55), (63, 42)], 'gp')
        line(d, [(43, 35), (61, 33), (78, 40), (90, 55)], 'gp_light', 3)
        line(d, [(68, 45), (76, 52)], 'copper_light', 5)


def textures():
    items = {
        'grid_crystal': sprite(crystal),
        'machine_frame': sprite(frame),
        'angel_ring': sprite(ring),
        'golden_lasso': sprite(lasso, False),
        'cursed_lasso': sprite(lasso, True),
        'builders_wand': sprite(wand, True),
        'destruction_wand': sprite(wand, False),
        'watering_can': sprite(watering_can),
        'pocket_workbench': sprite(satchel, True),
        'bag_of_holding': sprite(satchel, False),
        'biome_marker': sprite(map_pin),
        'item_filter': sprite(funnel),
    }
    for kind in ('speed', 'stack', 'fortune', 'silk_touch', 'overclock', 'world_interaction'):
        items[kind+'_upgrade'] = sprite(upgrade, kind)
    return {f'item/{name}.png': image for name, image in items.items()}
