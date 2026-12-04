"""Original 128 px industrial surfaces, painted offline with the standard library."""
from functools import lru_cache
from math import atan2, cos, exp, hypot, pi, sin, tau
from random import Random

SIZE = 128
BLACK = (7, 10, 14)
DARK = (22, 27, 34)
METAL = (64, 74, 84)
SILVER = (154, 173, 182)
GOLD = (245, 165, 28)
WHITE = (255, 247, 202)
CLEAR = (0, 0, 0, 0)


def byte(v):
    return max(0, min(255, int(v)))


def shade(c, n):
    return tuple(byte(v + n) for v in c)


def mix(a, b, f):
    f = max(0, min(1, f))
    return tuple(int(i + (j - i) * f) for i, j in zip(a, b))


def grain(x, y):
    # Stable across runs, Python versions and drawing order.
    n = (x * 73856093 ^ y * 19349663) & 0xffffffff
    n = ((n ^ (n >> 16)) * 0x45d9f3b) & 0xffffffff
    return ((n ^ (n >> 16)) & 255) / 255


@lru_cache(None)
def patina():
    # Directional brushed grain, chipped paint and a few longer scratches.
    wear = [int((grain(x, y) - .5) * 13 + (grain(x // 11, y) - .5) * 7
                + (grain(x // 6, y // 6) - .5) * 5)
            for y in range(SIZE) for x in range(SIZE)]
    rng = Random(125)
    for _ in range(130):
        x, y = rng.randrange(SIZE), rng.randrange(SIZE)
        slope = rng.choice([-.7, -.25, .25, 1.3])
        for step in range(rng.choice([2, 3, 4, 9, 17])):
            xx, yy = x + step, y + round(slope * step)
            if xx < SIZE and 0 < yy < SIZE and rng.random() > .18:
                wear[yy * SIZE + xx] -= 25
                wear[(yy - 1) * SIZE + xx] += 32
    return wear


class Plate:
    def __init__(self, fill=BLACK):
        self.p = [fill] * (SIZE * SIZE)

    def put(self, x, y, color):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            self.p[y * SIZE + x] = color

    def box(self, x, y, w, h, c, cut=0):
        """Plate with clipped corners, coordinates in native texels."""
        for j in range(max(0, y), min(SIZE, y + h)):
            inset = max(0, cut - min(j - y, y + h - 1 - j))
            lo, hi = max(0, x + inset), min(SIZE, x + w - inset)
            if lo < hi:
                self.p[j * SIZE + lo:j * SIZE + hi] = [c] * (hi - lo)

    def panel(self, x, y, w, h, c, cut=3, inset=False):
        sign = -1 if inset else 1
        self.box(x, y, w, h, BLACK, cut)
        self.box(x + 1, y + 1, w - 2, h - 2, shade(c, 47 * sign), cut)
        self.box(x + 2, y + 3, w - 3, h - 4, shade(c, -41 * sign), cut)
        self.box(x + 3, y + 3, w - 6, h - 6, c, max(0, cut - 1))

    def disc(self, cx, cy, r, c):
        for y in range(cy - r, cy + r + 1):
            dx = int((r * r - (y - cy) ** 2) ** .5)
            self.box(cx - dx, y, dx * 2 + 1, 1, c)

    def bolt(self, x, y):
        self.disc(x, y, 5, BLACK)
        self.disc(x, y, 4, (37, 43, 48))
        self.disc(x, y - 1, 3, SILVER)
        self.disc(x, y, 3, (91, 105, 114))
        for t in range(-2, 3):
            self.put(x + t, y - t, BLACK)
            self.put(x + t, y - t + 1, DARK)

    def stripes(self, x, y, w, h):
        for j in range(y, y + h):
            for i in range(x, x + w):
                ink = GOLD if (i + j) % 24 < 13 else DARK
                if grain(i // 2, j // 2) < .025 or grain(i, j) < .013:
                    ink = METAL
                self.put(i, j, shade(ink, 23 if j == y else -33 if j == y + h - 1 else 0))

    def light(self, x, y, w, h, c):
        self.box(x - 3, y - 3, w + 6, h + 6, BLACK, 2)
        self.box(x - 1, y - 1, w + 2, h + 2, mix(BLACK, c, .55))
        self.box(x, y, w, h, c)
        self.box(x + 1, y + 1, w - 2, h - 2, mix(c, WHITE, .65))

    def finish(self):
        return tuple(CLEAR if c == CLEAR else (*shade(c, n), 255)
                     for c, n in zip(self.p, patina()))


def ink(profile):
    lift = max(0, 150 - sum(profile.rgb) // 3)
    return shade(profile.rgb, lift + 22)


def glyph(profile, x, y):
    """Return light colour inside the emblem, or None off the painted stencil."""
    dx, dy = x - 31.5, y - 31.5
    r = hypot(dx, dy)
    c = ink(profile)
    if profile.id == 'nuclear':
        blade = abs(dx) * 1.732 >= -dy if dy < 0 else abs(dx) * 1.732 <= dy
        return c if r < 7 or (12 <= r <= 32 and blade) else None
    if profile.id == 'redmatter':
        swirl = sin(3 * atan2(dy, dx) + r * .23)
        return c if 7 < r < 32 and swirl > (r - 20) / 17 else None
    if profile.id == 'antimatter':
        return c if 24 < r < 31 or 9 < r < 16 or abs(dx) + abs(dy) < 6 else None
    if profile.id == 'colors':
        rainbow = ((255, 67, 53), GOLD, (255, 231, 63), (48, 226, 112),
                   (48, 154, 255), (186, 106, 255))
        return rainbow[x // 10] if x < 60 and 6 <= y < 58 else None
    cell = profile.mark[y // 8][x // 8]
    return WHITE if cell == '+' else c if cell == '#' else None


def emblem(a, profile):
    # Two separable passes spread the light only a few texels past the stencil.
    # Thin bright rims keep the silhouette crisp through mipmapping.
    mask = {(x, y): glyph(profile, x - 32, y - 32)
            for y in range(32, 96) for x in range(32, 96)}
    hot = ink(profile)
    rows = {(x, y): sum(bool(mask.get((x + k, y))) for k in range(-5, 6))
            for y in range(32, 96) for x in range(27, 101)}
    for y in range(27, 101):
        for x in range(27, 101):
            c = mask.get((x, y))
            if c:
                edge = not mask.get((x, y - 1)) or not mask.get((x - 1, y))
                a.put(x, y, mix(c, WHITE, .78 if edge else .26 * (96 - y) / 64))
            else:
                halo = sum(rows.get((x, y + k), 0) for k in range(-5, 6)) / 121
                if halo:
                    a.put(x, y, mix(a.p[y * SIZE + x], hot, halo * .48))


def vents(a, x, y, w, count):
    for j in range(count):
        a.box(x, y + j * 6, w, 5, (101, 111, 115), 1)
        a.box(x, y + j * 6, w, 4, BLACK, 1)


def face(profile, label=False):
    a = Plate()
    c = ink(profile)
    a.panel(0, 0, 128, 128, METAL, 4)
    for y in (3, 110):
        a.panel(1, y, 126, 15, DARK, 2, True)
        a.stripes(4, y + 3, 120, 9)
    # Heavy shoulder plates frame a recessed enamel sign. Narrow illuminated
    # strips remain visible on models with short, wide label faces.
    for x in (2, 101):
        a.panel(x, 18, 25, 92, METAL, 4)
        for y in (28, 99):
            a.bolt(x + 12, y)
        if label:
            a.light(x + 7, 41, 11, 46, c)
            for y in (54, 70):
                a.box(x + 6, y, 13, 3, BLACK)
        else:
            vents(a, x + 5, 38, 15, 3)
            vents(a, x + 5, 74, 15, 3)
            a.light(x + 5, 60, 15, 7, c)
    a.panel(20, 9, 88, 110, DARK, 13)
    a.panel(23, 19, 82, 89, BLACK, 9, True)
    for y in (14, 111):
        a.box(41, y, 46, 3, profile.rgb)
        for x in range(43, 86, 7):
            a.box(x, y, 2, 3, DARK)
    for x in (27, 96):
        for y in (25, 99):
            a.box(x, y, 5, 4, GOLD, 1)
    emblem(a, profile)
    return a.finish()


def top(profile):
    a = Plate()
    a.panel(0, 0, 128, 128, METAL, 3)
    c = ink(profile)
    for x in (11, 116):
        for y in (11, 116):
            a.bolt(x, y)
    for y in range(SIZE):
        for x in range(SIZE):
            dx, dy = x - 63.5, y - 63.5
            r = hypot(dx, dy)
            t = atan2(dy, dx)
            if r < 46:
                color = BLACK
            elif r < 49 or 57 < r < 60:
                color = shade(METAL, -int(58 * (dx + dy) / r))
            elif r < 57:
                if abs(sin(2 * t)) < .29:
                    color = DARK
                elif r < 51 or r > 55:
                    color = mix(c, DARK, .45)
                else:
                    color = mix(c, WHITE, .38) if r < 53 else c
            elif r < 62:
                color = BLACK
            elif 63 < r < 82 and min(x, y, 127 - x, 127 - y) > 4:
                color = GOLD if (x + y) % 18 < 9 else DARK
            else:
                continue
            a.put(x, y, color)
    for x, y in ((11, 64), (116, 64), (64, 11), (64, 116)):
        a.bolt(x, y)
    emblem(a, profile)
    return a.finish()


def bottom():
    a = Plate()
    a.panel(0, 0, 128, 128, METAL)
    a.panel(15, 15, 98, 98, DARK, 12, True)
    vents(a, 25, 30, 78, 12)
    for x in (10, 117):
        for y in (10, 117):
            a.bolt(x, y)
    for y in (6, 116):
        a.stripes(27, y, 74, 6)
    return a.finish()


def machine(name, frame=0):
    a = Plate()
    a.panel(0, 0, 128, 128, METAL)
    if name == 'casing':
        a.panel(12, 12, 104, 104, (55, 66, 79), 12)
        a.panel(29, 34, 70, 60, METAL, 7, True)
        vents(a, 39, 46, 50, 6)
        for x in (12, 115):
            for y in (12, 115):
                a.bolt(x, y)
        a.stripes(42, 103, 44, 5)
    elif name == 'alloy':
        a.panel(0, 0, 128, 128, SILVER, 2)
        for x in (10, 117):
            for y in (10, 117):
                a.bolt(x, y)
        for x in range(84, 111, 6):
            a.box(x, 99, 3, 8, METAL)
    elif name == 'grille':
        a.panel(7, 6, 114, 116, DARK, 7, True)
        vents(a, 14, 12, 100, 18)
        a.panel(57, 8, 14, 112, METAL)
    elif name == 'hazard':
        a.stripes(0, 0, 128, 128)
    elif name == 'carbon':
        for y in range(SIZE):
            for x in range(SIZE):
                strand = (x + y) % 16 if ((x + y) // 16 + (x - y) // 16) % 2 else (x - y) % 16
                a.put(x, y, shade(DARK, 13 - abs(strand - 7) * 3))
    elif name == 'coil':
        for y in range(SIZE):
            for x in range(SIZE):
                v = (y + x // 16) % 16
                copper = (170, 84, 40)
                c = BLACK if v < 3 else shade(copper, int(69 * cos((v - 7) * .37) + 24 * sin(x * .17)))
                a.put(x, y, c)
    elif name == 'warning':
        a.panel(6, 6, 116, 116, DARK, 12, True)
        amber = (255, (77, 124, 181, 220, 162, 105)[frame], 24)
        for y in range(16, 108):
            half = int((y - 16) * .54)
            a.box(64 - half, y, 2 * half + 1, 1, amber)
            if 28 < y < 102:
                a.box(71 - half, y, max(0, 2 * half - 13), 1, BLACK)
        a.box(58, 47, 13, 32, mix(amber, WHITE, .35), 2)
        a.disc(64, 90, 6, amber)
    elif name == 'panel':
        a.panel(5, 5, 118, 118, BLACK, 8, True)
        trace = (59, 59, 59, 54, 64, 23, 89, 48, 59, 59, 59, 59, 59)
        for x in range(16, 112):
            i, t = divmod(x - 16, 8)
            center = trace[i] + (trace[i + 1] - trace[i]) * t / 8
            age = (frame * 8 - (x - 16)) % 96
            for y in range(16, 96):
                base = (10, 53, 53) if x % 12 == 4 or y % 12 == 4 else (5, 27, 30)
                f = .4 + .6 * exp(-age / 22)
                v = max(0, 1 - abs(y - center) / 5)
                c = mix(base, (57, 255, 201), f * v + .22 * exp(-age / 4))
                a.put(x, y, mix(c, WHITE, v * exp(-age / 8)))
        for x in range(18, 75, 9):
            a.box(x, 103, 6, 5, (36, 194, 145))
        a.light(97, 103, 11, 5, GOLD)
    elif name in ('exhaust', 'optic'):
        for y in range(SIZE):
            for x in range(SIZE):
                dx, dy = x - 63.5, y - 63.5
                r, t = hypot(dx, dy), atan2(dy, dx)
                if r >= 59:
                    continue
                if r >= 49:
                    c = BLACK if r > 56 or cos(t * 16) > .86 else shade(METAL, int(-45 * sin(t + .8)))
                elif name == 'optic':
                    c = mix((2, 48, 60), (41, 238, 203), 1 - r / 48)
                    if 36 <= r <= 38 or (r < 24 and min(abs(dx), abs(dy)) < 1.5):
                        c = (122, 255, 218)
                    if hypot(dx + 18, dy + 18) < 6:
                        c = WHITE
                else:
                    phase = frame * tau / 4
                    turbulence = 4 * sin(6 * t + phase + r * .13) + 3 * cos(11 * t - phase) + grain(x, y) * 4
                    heat = 1 - (r + turbulence) / 50
                    c = mix((97, 21, 9), (255, 104, 12), heat * 2.7)
                    c = mix(c, WHITE, (heat - .3) * 2.9)
                a.put(x, y, c)
    else:
        raise ValueError(name)
    return a.finish()


def redmatter(disc):
    # The renderer wraps U around the sphere and rings. Integer wave counts
    # meet across that seam. V runs outward on the rings and pole to pole on the core.
    pixels = []
    for y in range(SIZE):
        v = y / (SIZE - 1)
        for x in range(SIZE):
            t = tau * x / SIZE
            wave = sin(3 * t + 5 * v) + .4 * sin(11 * t - 13 * v) + .15 * sin(23 * t + 19 * v)
            if disc:
                lane = v + .042 * wave
                light = (.55 + .45 * cos(3 * t + 29 * v)) * (.5 + .5 * sin(lane * 95)) ** 4
                heat = exp(-8 * v) + light * (1 - v)
                c = mix((187, 10, 32), (255, 247, 228), heat * 1.6)
                pixels.append((*c, byte(285 * heat + 38 * (1 - v))))
            else:
                fissure = max(0, cos(28 * v + 2 * wave)) ** 18
                hot = fissure * sin(pi * v) ** 2 * (.5 + .5 * sin(7 * t - 14 * v))
                pixels.append((*mix((5, 0, 5), (220, 12, 34), hot), 255))
    return pixels


def component(name):
    """Transparent inventory silhouettes. Keep broad shapes legible at 16 px."""
    a = Plate(CLEAR)
    if name.endswith('_circuit'):
        tier = ('basic', 'advanced', 'elite').index(name.split('_')[0])
        board = ((25, 89, 71), (25, 73, 120), (82, 40, 109))[tier]
        trace = mix(board, (155, 237, 218), .65)
        for i in range(28, 105, 14):
            a.panel(8, i, 112, 9, GOLD, 1)
            a.panel(i, 8, 9, 112, GOLD, 1)
        a.panel(19, 19, 90, 90, board, 8)
        for i in range(29, 103, 8):
            a.box(i, 29, 2, 70, trace)
            a.box(29, i, 70, 2, trace)
        for i in range(37, 95, 6):
            a.box(i, 33, 3, 62, GOLD)
            a.box(33, i, 62, 3, GOLD)
        a.panel(38, 38, 52, 52, DARK, 4)
        a.panel(47, 47, 34, 34, METAL)
        for i in range(tier + 1):
            a.light(53 + i * 9, 57, 5, 15, trace)
    elif name.endswith('_wire'):
        wire = (204, 96, 41) if name.startswith('copper') else GOLD
        a.panel(15, 26, 98, 77, DARK)
        for y in range(30, 98, 8):
            a.box(27, y, 74, 7, wire)
            a.box(27, y + 1, 74, 2, mix(wire, WHITE, .6))
            a.box(44, y, 10, 5, mix(wire, WHITE, .48))
            a.box(84, y, 9, 7, mix(wire, BLACK, .28))
        for x in (10, 99):
            a.panel(x, 18, 19, 93, SILVER, 4)
        a.box(74, 93, 8, 20, wire)
        a.box(74, 109, 37, 7, wire)
    elif name.endswith('_plate') or name == 'steel_ingot':
        metal = (186, 199, 203) if name == 'iron_plate' else (109, 138, 159)
        if name == 'steel_ingot':
            a.panel(10, 47, 108, 50, METAL, 9)
            a.panel(17, 34, 94, 40, metal, 11)
            a.box(33, 40, 60, 4, SILVER)
            a.box(42, 80, 44, 5, DARK)
        else:
            a.panel(13, 31, 95, 76, METAL, 6)
            a.panel(21, 21, 95, 76, metal, 6)
            for x in (31, 105):
                for y in (31, 86):
                    a.bolt(x, y)
            for x in (47, 58, 69, 80):
                a.box(x, 57, 6, 12, METAL)
    elif name in ('steel_clump', 'saltpeter_ball'):
        stone = SILVER if name == 'steel_clump' else (205, 220, 194)
        clusters = [(40, 63), (65, 42), (86, 67), (61, 88)] if name == 'steel_clump' else [(64, 64)]
        r = 26 if len(clusters) > 1 else 43
        for cx, cy in clusters:
            a.disc(cx, cy, r + 2, DARK)
            for y in range(cy - r, cy + r):
                for x in range(cx - r, cx + r):
                    if hypot(x - cx, y - cy) < r:
                        facet = int((cx + cy - x - y) * 2 / r) * 28
                        a.put(x, y, shade(stone, facet + int(grain(x // 5, y // 6) * 35) - 27))
    else:
        a.panel(39, 10, 50, 26, SILVER)
        a.panel(25, 29, 78, 86, METAL, 13)
        a.panel(34, 39, 60, 64, BLACK, 7, True)
        if name == 'empty_bomblet':
            a.stripes(37, 50, 54, 12)
            vents(a, 44, 72, 40, 4)
        else:
            powder = {'sulfur_dust': GOLD, 'saltpeter_dust': (220, 237, 214),
                      'poison_powder': (145, 215, 79)}[name]
            for x in range(39, 89):
                for y in range(58 + round(5 * sin(x * .15)), 96):
                    a.put(x, y, shade(powder, int(grain(x // 2, y // 2) * 66) - 30))
            a.box(42, 45, 4, 36, WHITE)
            a.box(42, 46, 12, 3, WHITE)
            for i in range(8):
                a.disc(22 + i * 11, 118 - i % 3 * 2, 2 + i % 2, powder)
    return a.finish()
