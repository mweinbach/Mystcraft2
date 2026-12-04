"""Gridwright's 128px machine materials and vanilla atlas animation frames."""
from math import atan2, cos, hypot, pi, sin

from PIL import ImageDraw

from surfaces import chamfer, draw, finish, screw
from texture_study_assets import blank, diamond, line, metal, rect, stone


def pipe():
    # The baked core samples only the centre 32x32 pixels. Arms use each strip leading
    # from it to the edge, with the same UVs on the straight inventory model.
    im = blank('steel_dark')
    d = draw(im)
    for i, shade in enumerate(('recess', 'steel_light', 'steel', 'steel', 'steel',
                               'steel_dark', 'steel_dark', 'ink')):
        line(d, [(12+i, 0), (12+i, 31)], shade)
        line(d, [(0, 12+i), (31, 12+i)], shade)
    for n in (1, 9, 21, 29):
        for i, shade in enumerate(('copper_light', 'copper_dark')):
            line(d, [(n+i, 12), (n+i, 19)], shade)
            line(d, [(12, n+i), (19, n+i)], shade)
    rect(d, (12, 12, 19, 19), 'steel', 'ink')
    line(d, [(13, 18), (13, 13), (18, 13)], 'steel_light')
    rect(d, (15, 15, 17, 17), 'recess')
    rect(d, (15, 15, 16, 16), 'copper_light')
    return im


def rainbow(top):
    im = metal('front')
    d = draw(im)
    rect(d, (6, 7, 25, 24), 'ink')
    for i, shade in enumerate(('red', 'copper', 'energy', 'leaf', 'fluid', 'violet', 'pink')):
        if top:
            line(d, [(8, 10+i), (15, 17+i), (23, 9+i)], shade)
        else:
            x = 9+i*2
            line(d, [(x, 10+abs(i-3)), (x, 21)], shade, 2)
    if top:
        diamond(d, (13, 9, 18, 15), 'gp_light')
    return im


def fire(d, frame, furnace):
    """Layer separate tongues of amber and white heat behind the iron grate."""
    d.rectangle((35, 34, 92, 96), '#32282a')
    for y, shade in [(63, '#643323'), (73, '#a14122'), (83, '#df5a24'), (90, '#ffba4e')]:
        d.rectangle((36, y, 91, 95), shade)
    for i, x in enumerate((43, 52, 61, 70, 79, 86)):
        a = (frame+3*i)*pi/4
        tip = round(61+12*sin(a)+4*cos(2*a))
        sway = round(4*cos(a))
        d.polygon([(x-6, 92), (x-4, 78), (x+sway, tip), (x+2, tip+12),
                   (x+6, 79), (x+6, 93)], '#ff912e')
        d.polygon([(x-4, 93), (x-sway, tip+15), (x+4, 93)], '#ffcd55')
        d.polygon([(x-2, 94), (x+1, tip+25), (x+3, 94)], '#fff3ac')
        y = 69-(frame*5+i*13) % 32
        d.rectangle((x+sway, y, x+sway+1, y+2), '#ffbd51')
    if furnace:
        for x in (41, 61, 81):
            d.rectangle((x, 34, x+6, 96), '#3d4544')
            d.line([(x, 34), (x, 96)], '#acb7a9', 2)
            d.line([(x+6, 68), (x+6, 96)], '#b97541')
        d.rectangle((35, 53, 92, 57), '#414446')
        d.line([(35, 53), (92, 53)], '#989e92')
    else:
        for x in (44, 63, 80):
            d.ellipse((x-7, 87, x+8, 95), '#493228', '#ac5430')


def generator_frames(kind, face):
    for frame in range(8):
        im = face.copy()
        d = ImageDraw.Draw(im)
        for i in range(8):
            x = 33+i*8
            shade = ('#fff2ac', '#ffb441', '#b3793d', '#684633')[min(3, (frame-i) % 8)]
            d.rectangle((x, 108, x+5, 111), shade)
        if kind in ('furnace', 'survivalist'):
            fire(d, frame, kind == 'furnace')
        elif kind in ('potion', 'halitosis', 'lava'):
            hot = kind == 'lava'
            for i, x in enumerate((56, 63, 69)):
                y = (58 if kind == 'halitosis' else 86)-(frame*2+5*i) % 15
                x += round(2*sin((frame+i)*pi/4))
                d.ellipse((x-2, y-2, x+2, y+2), outline='#fff2aa' if hot else '#f3dafa')
                d.point((x-1, y-1), '#fff9ec')
        yield im


def portal_frame(top, frame):
    """Curved filaments feed a bright core inside a stationary engraved stone ring."""
    im = stone()
    d = ImageDraw.Draw(im)
    chamfer(d, (8, 8, 119, 119), '#24202f', '#32363b', '#a5a38c', 17)
    for x, y in [(11, 11), (116, 11), (11, 116), (116, 116)]:
        screw(d, x, y, True)
    for radius, shade in [(54, '#595267'), (52, '#24232c'), (49, '#987fab'), (47, '#181327')]:
        d.ellipse((64-radius, 64-radius, 64+radius, 64+radius), shade)
    for i in range(32):
        angle = i*pi/16
        x, y = round(64+51*cos(angle)), round(64+51*sin(angle))
        d.ellipse((x-1, y-1, x+1, y+1), '#bf98cc' if i % 4 == 0 else '#645572')
    im = finish(im)
    pixels = im.load()
    t = frame*2*pi/24
    ramp = [(20, 16, 36), (34, 27, 54), (55, 37, 84), (78, 52, 116),
            (111, 73, 149), (148, 102, 182), (186, 138, 213), (219, 179, 233),
            (240, 208, 246), (255, 241, 255)]
    for y in range(18, 110):
        for x in range(18, 110):
            dx, dy = x-63.5, y-63.5
            radius = hypot(dx, dy)
            if radius > 46:
                continue
            angle = atan2(dy, dx)
            phase = 2*angle+radius/6+t+0.27*sin(3*angle+radius/10-t)
            strand = (0.5+0.5*cos(phase))**5
            fringe = (0.5+0.5*cos(phase*3+0.3*sin(radius/3+t)))**7
            light = (0.59*strand + 0.17*fringe + 0.24*(1-radius/46))
            light *= min(1, (46-radius)/(7 if top else 15))
            light += 1.1*max(0, 1-radius/13)**2
            pixels[x, y] = ramp[min(9, int(10*light))]+(255,)
    d = ImageDraw.Draw(im)
    for i in range(20):
        r = 9+(i*17 % 34)
        a = i*2.4+t
        x, y = round(64+r*cos(a)), round(64+r*sin(a))
        d.point((x, y), '#efdafa')
        if i % 5 == 0:
            d.line([(x-1, y), (x+1, y)], '#d2b9e8')
            d.line([(x, y-1), (x, y+1)], '#d2b9e8')
    return im
