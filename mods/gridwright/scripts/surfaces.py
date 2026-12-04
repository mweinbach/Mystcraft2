"""Native workshop materials. Shared symbol paths use a 32-unit design grid, just like model UVs.

Production rasterizes paths directly on 128px canvases. The original study uses its own 32px
canvas and palette. The bevels, tooling marks, joins and highlights below use physical pixels.
"""
from contextvars import ContextVar
from functools import lru_cache
from math import cos, pi, sin
from random import Random

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps

SIZE = 128
canvas_size = ContextVar('canvas_size', default=32)


class SymbolPen:
    """Map the shared icon paths to the installed canvas before rasterization."""

    def __init__(self, image):
        self.pen = ImageDraw.Draw(image)

    @staticmethod
    def bounds(box):
        x, y, u, v = box
        return (4*x, 4*y, 4*u+3, 4*v+3)

    def rectangle(self, box, fill=None, outline=None, width=1):
        bounds = self.bounds(box)
        radius = min(3, (bounds[2]-bounds[0])//6, (bounds[3]-bounds[1])//6)
        self.pen.rounded_rectangle(bounds, radius, fill, outline, max(1, 4*width-1))

    def ellipse(self, box, fill=None, outline=None, width=1):
        self.pen.ellipse(self.bounds(box), fill, outline, 4*width)

    def line(self, points, fill, width=1):
        path = [(4*x+2, 4*y+2) for x, y in points]
        self.pen.line(path, fill, 4*width-1, joint='curve')

    def polygon(self, points, fill):
        self.pen.polygon([(4*x+2, 4*y+2) for x, y in points], fill)


def draw(image):
    return SymbolPen(image) if image.width == SIZE else ImageDraw.Draw(image)


def screw(d, x, y, brass=False):
    """Slotted screw, countersunk into a chamfered washer."""
    mid, high = ('#c08850', '#ffda8d') if brass else ('#97a39e', '#e4e5cb')
    d.ellipse((x-6, y-6, x+6, y+7), '#383b3a')
    d.arc((x-6, y-5, x+6, y+7), 15, 148, '#abb3a7')
    d.ellipse((x-4, y-4, x+4, y+4), mid)
    d.arc((x-4, y-4, x+4, y+4), 170, 300, high, 2)
    d.line([(x-2, y+2), (x+2, y-2)], '#313638', 2)


def chamfer(d, box, fill, light, dark, cut=5):
    x, y, u, v = box
    upper = [(x, v-cut), (x, y+cut), (x+cut, y), (u-cut, y), (u, y+cut)]
    lower = [(u, y+cut), (u, v-cut), (u-cut, v), (x+cut, v), (x, v-cut)]
    d.polygon(upper+lower, fill)
    d.line(upper, light, 2)
    d.line(lower, dark, 2)


def metal(face):
    im = Image.new('RGBA', (SIZE, SIZE), '#21292b')
    d = ImageDraw.Draw(im)
    chamfer(d, (2, 2, 125, 125), '#4e5c5d', '#99a69f', '#1a2325', 9)
    chamfer(d, (6, 6, 121, 121), '#7b8985', '#b6c2b5', '#3c4546', 8)
    # Folded corner plates and registration notches leave the centre for the working part.
    for x, dx in [(7, 1), (120, -1)]:
        for y, dy in [(7, 1), (120, -1)]:
            d.line([(x+dx*26, y), (x+dx*26, y+dy*10), (x+dx*10, y+dy*26),
                    (x, y+dy*26)], '#495456', 2)
            screw(d, x+dx*11, y+dy*11)
    for x in (38, 75):
        d.line([(x, 10), (x+14, 10)], '#b0bcae')
        d.line([(x, 117), (x+14, 117)], '#56615e')
    for x in (11, 114):
        for y in (48, 55, 62, 69, 76):
            d.line([(x, y), (x+2, y-2)], '#566363', 2)
    if face == 'side':
        chamfer(d, (23, 25, 104, 102), '#4a5555', '#3d4948', '#abb3a3', 7)
        chamfer(d, (27, 29, 100, 98), '#222a2b', '#182122', '#788482', 5)
        for y in (38, 51, 64, 77):
            d.rectangle((33, y, 94, y+6), '#586662')
            d.line([(33, y), (94, y)], '#a8b6aa', 2)
            d.line([(36, y+6), (92, y+6)], '#354042')
        for x in (36, 88):
            d.rectangle((x, 88, x+4, 92), '#b37b50')
    elif face == 'top':
        chamfer(d, (24, 24, 103, 103), '#596564', '#364242', '#afb9ac', 9)
        chamfer(d, (29, 29, 98, 98), '#677471', '#93a094', '#364042', 7)
        d.line([(31, 64), (96, 64)], '#343c3e', 2)
        d.line([(31, 66), (96, 66)], '#99a59b')
        chamfer(d, (49, 53, 78, 75), '#533a2d', '#d5a167', '#382a25', 4)
        screw(d, 63, 64, True)
        for x in (40, 82):
            for y in (31, 92):
                d.rectangle((x, y, x+6, y+3), '#a9754c')
    return im


def stone():
    im = Image.new('RGBA', (SIZE, SIZE), '#434945')
    d = ImageDraw.Draw(im)
    rng = Random(144)
    for x, y, w, h in [(0, 0, 59, 39), (63, 0, 64, 39), (0, 43, 34, 38),
                       (38, 43, 89, 38), (0, 85, 73, 42), (77, 85, 50, 42)]:
        chamfer(d, (x, y, x+w, y+h), rng.choice(('#838577', '#888a7b', '#797e72')),
                '#acaf99', '#545b52', rng.randint(2, 5))
        for i in range(10):
            a, b = x+rng.randrange(5, w-10), y+rng.randrange(4, h-4)
            length = rng.randrange(2, 10)
            d.polygon([(a, b), (a+length, b-1), (a+length-2, b+2), (a+2, b+2)],
                      rng.choice(('#707568', '#909282', '#999b89')))
        a = x+w-11
        d.polygon([(a, y+h), (a+4, y+h-6), (a+8, y+h)], '#50564d')
        d.line([(a-1, y+h-1), (a+3, y+h-7)], '#b2b09a')
    for x, y in [(12, 1), (104, 44), (46, 86)]:
        d.line([(x, y), (x+4, y+5), (x+1, y+10), (x+7, y+15)], '#52574e', 2)
        d.line([(x+4, y+6), (x+11, y+3)], '#5e6155')
    return im


def wood():
    im = Image.new('RGBA', (SIZE, SIZE), '#493524')
    d = ImageDraw.Draw(im)
    for i, base in enumerate(('#997748', '#896540', '#a17b50', '#957049')):
        y = i*32
        d.rectangle((0, y+2, 127, y+30), base)
        d.line([(0, y+2), (127, y+2)], '#d6ad6c')
        d.line([(0, y+29), (127, y+29)], '#62452d', 2)
        knot = (23, 97, 55, 111)[i]
        for j in range(6):
            path = []
            for x in range(128):
                bend = 1/(1+((x-knot)/12)**2)
                path.append((x, y+round(5+j*4+(j-2.5)*1.3*bend+sin(x/11+j))))
            d.line(path[4+j*3:105+j*4], ('#775230', '#b7925a')[j%2])
        d.ellipse((knot-7, y+12, knot+7, y+19), outline='#69462f', width=2)
        d.ellipse((knot-3, y+14, knot+3, y+17), fill='#563a29')
    return im


@lru_cache(maxsize=1)
def patina():
    """Directional bands of reflected light and sparse paired file marks. Keep broad faces quiet."""
    layer = Image.new('L', (SIZE, SIZE))
    d = ImageDraw.Draw(layer)
    for x in range(-128, 256):
        value = 128 + round(5*cos(x/25)+8*max(0, 1-abs(x-48)/16))
        d.line([(x, 0), (x-52, 127)], value)
    rng = Random(327)
    for _ in range(90):
        x, y = rng.randrange(128), rng.randrange(128)
        d.line([(x, y), (x+rng.randrange(3, 21), y)], rng.choice((117, 122, 137, 142)))
    for x, y in [(9, 44), (109, 87), (39, 19), (87, 106), (52, 114)]:
        d.line([(x, y), (x+5, y-2)], 102)
        d.line([(x, y+1), (x+4, y)], 150)
    return layer


def finish(im):
    """Cut a narrow lit lip on changes of material, with a softer shadow just below it."""
    value = ImageOps.grayscale(im)
    edge = value.filter(ImageFilter.Kernel((3, 3), (0, 1, 1, -1, 0, 1, -1, -1, 0), 7, 128))
    relief = ImageChops.add(edge, patina(), offset=-128)
    return Image.merge('RGBA', [ImageChops.add(ch, relief, offset=-128) for ch in im.split()[:3]]
                       + [im.getchannel('A')])


def crystal(d, x, y, w, h):
    """Faceted GP inlay with a dark seat and a narrow reflection on its upper-left edge."""
    d.polygon([(x, y-h-2), (x+w+2, y), (x, y+h+2), (x-w-2, y)], '#152f35')
    d.polygon([(x, y-h), (x+w, y), (x, y+h), (x-w, y)], '#347274')
    d.polygon([(x, y-h), (x-2, y+2), (x-w, y)], '#8dd6c4')
    d.polygon([(x, y-h), (x+w, y), (x-2, y+2)], '#5fb9ac')
    d.polygon([(x-w, y), (x-2, y+2), (x, y+h)], '#4b9e9f')
    d.line([(x-w+2, y-1), (x, y-h+1), (x-2, y+2)], '#d4ffe4', 2)


def fittings(name, im):
    """Machine-specific details smaller than one unit of the shared design grid."""
    d = ImageDraw.Draw(im)
    if name.startswith('resonator_'):
        chamfer(d, (26, 26, 101, 101), '#1b2d31', '#48534e', '#c5c9ae', 9)
        for radius, shade in [(29, '#427d78'), (25, '#275050')]:
            for angle in (0, 90, 180, 270):
                d.arc((64-radius, 64-radius, 64+radius, 64+radius), angle+10, angle+80, shade, 3)
        for angle in range(0, 360, 45):
            a = angle*pi/180
            x, y = round(64+29*cos(a)), round(64+29*sin(a))
            d.ellipse((x-2, y-2, x+2, y+2), '#edb571')
        crystal(d, 64, 64, 14, 22)
    elif name.startswith('power_converter_'):
        crystal(d, 40, 63, 12, 16)
    elif '_generator_front' in name:
        # A recessed inspection window, four brass retaining pins and an inset running light.
        d.rounded_rectangle((24, 24, 103, 105), 8, outline='#3c4140', width=2)
        d.line([(35, 26), (92, 26)], '#b8aa88')
        for x in (27, 100):
            for y in (28, 101):
                d.ellipse((x-2, y-2, x+2, y+2), '#ca9461', '#60412a')
        d.rounded_rectangle((30, 105, 97, 115), 3, '#202829', '#58625e')
        d.rounded_rectangle((90, 10, 105, 20), 3, '#242b2c', '#4a5453')
        if name.endswith('_on'):
            d.rounded_rectangle((92, 12, 103, 18), 2, '#e59233')
            d.line([(94, 13), (101, 13)], '#ffedac', 2)
    elif '_drum_' in name:
        if name.endswith('_top'):
            screw(d, 82, 50, True)
            for x, y in [(26, 26), (101, 26), (26, 101), (101, 101)]:
                screw(d, x, y)
        else:
            for x in (12, 46, 115):
                d.line([(x, 33), (x, 98)], '#41494b')
                d.line([(x+1, 34), (x+1, 97)], '#a0a79d')
            for x in (56, 105):
                for y in (48, 78):
                    d.ellipse((x-2, y-2, x+2, y+2), '#d1a669')
    elif name.endswith('_ward') or name == 'sound_muffler':
        for x in (14, 113):
            for y in (14, 113):
                screw(d, x, y, True)
    elif 'compressed_' in name:
        for y in (0, 108):
            d.line([(0, y+1), (127, y+1)], '#697068')
            d.line([(0, y+18), (127, y+18)], '#1a2020')
            for x in (7, 120):
                screw(d, x, y+9)
    elif name == 'transfer_pipe':
        screw(d, 64, 64, True)
    elif name.endswith('_node_front'):
        d.rounded_rectangle((26, 26, 102, 102), 6, outline='#596361', width=2)
        if 'fluid' in name:
            d.line([(85, 46), (87, 40)], '#effbef', 2)
        elif 'energy' not in name:
            d.line([(83, 39), (92, 48)], '#ffe5a1', 2)
    return finish(im)
