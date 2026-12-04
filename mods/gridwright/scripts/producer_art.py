"""Native 128px materials for the compact mills and collectors, in model UV space."""

from math import cos, pi, sin
from random import Random

from PIL import Image, ImageDraw


def canvas(colour):
    image = Image.new('RGBA', (128, 128), colour)
    return image, ImageDraw.Draw(image)


def bevel(d, box, body, light, shade, width=1):
    x, y, r, b = box
    d.rectangle(box, body)
    for i in range(width):
        d.line([(x+i, b-i), (x+i, y+i), (r-i, y+i)], light)
        d.line([(x+i+1, b-i), (r-i, b-i), (r-i, y+i+1)], shade)


def octagon(d, x, y, radius, colour):
    a, b = radius, round(radius * 0.42)
    d.polygon([(x+dx, y+dy) for dx, dy in
               [(-b, -a), (b, -a), (a, -b), (a, b), (b, a), (-b, a), (-a, b), (-a, -b)]], colour)


def bolt(d, x, y):
    octagon(d, x, y+1, 4, '#343a3c')
    octagon(d, x, y, 3, '#d5d6bb')
    octagon(d, x, y+1, 3, '#7c8987')
    d.line((x-1, y+1, x+1, y-1), '#343a3c', 2)
    d.point((x-2, y-1), '#f0ecd2')


def timber():
    """Long fibres bend around knots. Short split highlights leave quiet areas between them."""
    image, d = canvas('#96754b')
    rng = Random(1842)
    for i, (kx, ky) in enumerate([(29, 16), (96, 20), (57, 13), (18, 18)]):
        y = i*32
        bevel(d, (0, y, 127, y+31), ['#99764b', '#aa8151', '#987044', '#a87c4f'][i],
              '#c0a16b', '#594332')
        d.line((0, y+30, 127, y+30), '#745437')
        for j in range(38):
            start = rng.randrange(-24, 122)
            h = rng.randrange(4, 28)
            phase = rng.uniform(0, 2*pi)
            points = []
            for x in range(start, min(128, start+rng.randrange(7, 49))):
                bend = max(0, 1-abs(x-kx)/24) * max(0, 7-abs(h-ky))
                height = h + (bend if h >= ky else -bend) + 1.2*sin(x/11+phase)
                points.append((x, y+round(height)))
            d.line(points, rng.choice(['#795634', '#89623d', '#b28b56', '#c39a62']), rng.choice([1, 1, 2]))
        for w, h, colour in [(13, 6, '#bc925a'), (12, 5, '#795634'), (9, 4, '#aa8151'),
                              (6, 3, '#68482e'), (3, 1, '#493627')]:
            d.ellipse((kx-w, y+ky-h, kx+w, y+ky+h), colour)
        d.line([(kx, y+ky), (kx+9, y+ky+1), (kx+17, y+ky-1)], '#594332')
    return image


def sail():
    """The sail faces sample small patches, so the weave and stitched hems repeat across the tile."""
    image, d = canvas('#d5d6bb')
    pixels = image.load()
    for y in range(128):
        for x in range(128):
            fold = round(9*sin((x+y*0.45)*pi/17) + 5*cos(y*pi/13))
            weave = (6 if (x//3+y//3) % 2 else -4) if x % 3 and y % 3 else -7
            pixels[x, y] = tuple(c+fold+weave for c in (215, 213, 180)) + (255,)
    for x in range(29, 128, 32):
        d.line((x, 0, x, 127), '#a79b73', 2)
        d.line((x+2, 0, x+2, 127), '#ebe5c3')
        for y in range(1, 128, 6):
            d.line((x-2, y, x-2, y+2), '#82795b')
            d.line((x-1, y, x-1, y+2), '#fff3cc')
    return image


def trim():
    image, d = canvas('#555f61')
    for y in range(0, 128, 32):
        bevel(d, (0, y, 127, y+31), '#778482', '#aeb9ad', '#343a3c', 2)
        d.rectangle((1, y+3, 126, y+7), '#929f97')
        d.rectangle((1, y+21, 126, y+28), '#606d6c')
        d.line((7, y+4, 37, y+4), '#c9d0b8')
        d.line((67, y+18, 77, y+16), '#555f61')
        d.line((69, y+19, 77, y+17), '#aeb9ad')
        for x in (26, 64, 102):
            bolt(d, x, y+10)
    return image


def copper():
    # The hub's narrow side faces sample the top-left 24px square.
    image, d = canvas('#725040')
    bevel(d, (1, 1, 126, 126), '#b37b50', '#dfab69', '#614333', 4)
    bevel(d, (7, 7, 120, 120), '#ac7146', '#86543a', '#d69a5f', 2)
    for x, y, w in [(11, 12, 10), (30, 18, 9), (8, 71, 12), (93, 106, 6), (86, 10, 16), (35, 115, 7)]:
        d.line((x, y+2, x+w, y), '#895333', 2)
        d.line((x, y+3, x+w, y+1), '#d69a5f')
    for x in (26, 101):
        for y in (26, 101):
            bolt(d, x, y)
    for radius, dy, colour in [(45, 2, '#67442e'), (44, -1, '#f2c47d'), (43, 1, '#975f3b'),
                               (37, 0, '#533d32'), (33, 0, '#343a3c'), (30, -1, '#aeb9ad'),
                               (28, 2, '#555f61'), (23, 0, '#24292d'), (20, -1, '#efc27e'),
                               (18, 1, '#b37b50')]:
        octagon(d, 64, 64+dy, radius, colour)
    d.line((54, 76, 76, 54), '#e8b272', 7)
    d.line((53, 74, 75, 52), '#47352d', 7)
    return image


def panel_rim():
    # All four thin edges sample only the first sixteen rows.
    image, d = canvas('#24292d')
    for y in range(0, 128, 16):
        bevel(d, (0, y, 127, y+15), '#657271', '#aeb9ad', '#343a3c', 2)
        bevel(d, (18, y+5, 109, y+10), '#b37b50', '#343a3c', '#89938b')
        d.line((20, y+6, 106, y+6), '#dfab69')
        for x in (9, 118):
            bolt(d, x, y+7)
    return image


def housing():
    image, d = canvas('#24292d')
    bevel(d, (1, 1, 126, 126), '#7c8987', '#aeb9ad', '#465052', 3)
    for x in (7, 120):
        for y in (7, 120):
            bolt(d, x, y)
    for x, y, width in [(20, 5, 14), (50, 7, 4), (88, 121, 9), (91, 5, 19)]:
        d.line((x, y, x+width, y), '#b9c1b0')
        d.line((x+2, y+1, x+width, y+1), '#606763')
    return image, d


def underside():
    image, d = housing()
    bevel(d, (12, 12, 115, 115), '#626f6f', '#343a3c', '#aeb9ad', 2)
    bevel(d, (41, 17, 86, 110), '#7c8987', '#aeb9ad', '#343a3c', 2)
    for y in (24, 104):
        bolt(d, 64, y)
    for y in (34, 43, 79, 88):
        bevel(d, (48, y, 79, y+5), '#343a3c', '#495052', '#aeb9ad')
    bevel(d, (52, 54, 75, 73), '#b37b50', '#dfab69', '#725040', 2)
    bolt(d, 64, 63)
    return image


def collector(lunar):
    image, d = housing()
    bevel(d, (10, 10, 117, 117), '#24292d', '#343a3c', '#d5d6bb', 2)
    glass, shade, glint, trace = (('#473e65', '#272339', '#8b80b4', '#675c86') if lunar else
                                 ('#234d70', '#142c44', '#78b9cf', '#3e7499'))
    for x in (13, 48, 83):
        for y in (13, 48, 83):
            bevel(d, (x, y, x+31, y+31), glass, glint, shade, 2)
            for v in range(y+5, y+29, 4):
                d.line((x+3, v, x+28, v), trace)
            for u in (x+9, x+22):
                d.line((u, y+2, u, y+29), shade, 2)
                d.line((u, y+2, u, y+29), glint)
            # Two narrow diagonal reflections continue across cell boundaries.
            for u in range(x+2, x+30):
                for v in range(y+2, y+30):
                    if (u+v) % 86 in (1, 2, 6, 7, 8, 9, 10):
                        d.point((u, v), glint if (u+v) % 86 < 3 else trace)
    for radius, colour in [(23, '#24292d'), (21, '#dfab69'), (19, '#925d3c'), (17, shade)]:
        octagon(d, 64, 64, radius, colour)
    if lunar:
        d.ellipse((52, 51, 76, 76), '#e0c8e6')
        d.ellipse((60, 48, 78, 69), shade)
        d.polygon([(71, 53), (72, 57), (75, 58), (72, 59), (71, 63), (70, 59), (67, 58), (70, 57)], '#f4eaf6')
    else:
        for i in range(8):
            a = i*pi/4
            d.line([(64+round(r*cos(a)), 64+round(r*sin(a))) for r in (11, 15)], '#e6a448', 3)
        octagon(d, 64, 64, 8, '#e6a448')
        octagon(d, 63, 63, 6, '#ffe1a1')
    return image


def textures():
    return {f'block/{name}.png': image for name, image in {
        'timber': timber(), 'sail': sail(), 'trim': trim(), 'copper': copper(),
        'panel_side': panel_rim(), 'panel_bottom': underside(),
        'solar_panel_top': collector(False), 'lunar_panel_top': collector(True),
    }.items()}
