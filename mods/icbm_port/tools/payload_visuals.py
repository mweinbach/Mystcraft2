from functools import lru_cache

import industrial_art as art

GLYPH_UV = [0, 0, 16, 16]


class Profile:
    def __init__(self, id, rgb, mark, body, shape, particle, sound):
        self.id = id
        self.rgb = rgb
        self.mark = mark
        self.body = body
        self.shape = shape
        self.particle = particle
        self.sound = sound


def _mark(text):
    rows = text.strip("\n").split("\n")
    if len(rows) != 8 or any(len(row) != 8 for row in rows):
        raise ValueError("mark must be 8x8:\n" + text)
    return tuple(rows)


PROFILES = [
    Profile("condensed", (255, 168, 32), _mark("""
########
..####..
...##...
...##...
...##...
...##...
.######.
########
"""), "rocket", "burst", "flame", "explode"),
    Profile("shrapnel", (214, 220, 230), _mark("""
#..##..#
.#.##.#.
..#..#..
##....##
##....##
..#..#..
.#.##.#.
#..##..#
"""), "rocket", "burst", "flame", "explode"),
    Profile("incendiary", (255, 72, 0), _mark("""
....#...
...##...
..###.#.
.##+#.##
.##++###
##++++##
.##++##.
..####..
"""), "flame", "column", "flame", "firecharge"),
    Profile("debilitation", (186, 72, 255), _mark("""
...##...
..####..
.######.
.######.
.######.
..####..
...##...
....#...
"""), "canister", "cloud", "sneeze", "explode"),
    Profile("chemical", (130, 255, 48), _mark("""
..####..
.######.
##.##.##
#..##..#
.##..##.
..####..
..#..#..
..####..
"""), "canister", "cloud", "sneeze", "explode"),
    Profile("anvil", (96, 108, 128), _mark("""
########
.######.
..####..
..####..
.######.
########
########
.######.
"""), "rocket", "burst", "flame", "explode"),
    Profile("repulsive", (0, 112, 255), _mark("""
#......#
##....##
.#....#.
..#..#..
..#..#..
.#....#.
##....##
#......#
"""), "rocket", "ring", "end_rod", "explode"),
    Profile("attractive", (255, 32, 144), _mark("""
..#..#..
.#.##.#.
#..##..#
...##...
...##...
#..##..#
.#.##.#.
..#..#..
"""), "rocket", "vortex", "portal", "explode"),
    Profile("fragmentation", (255, 208, 64), _mark("""
.######.
##.##.##
#..##..#
###..###
###..###
#..##..#
##.##.##
.######.
"""), "rocket", "burst", "flame", "explode"),
    Profile("contagious", (0, 176, 96), _mark("""
.##..##.
#..##..#
.##..##.
...##...
.##..##.
#..##..#
.##..##.
........
"""), "canister", "cloud", "sneeze", "explode"),
    Profile("sonic", (0, 255, 214), _mark("""
#......#
.#....#.
..#..#..
...##...
...##...
..#..#..
.#....#.
#......#
"""), "coil", "spark", "electric_spark", "sonic_boom"),
    Profile("breaching", (196, 112, 48), _mark("""
...##...
...##...
..####..
.######.
..####..
...##...
...##...
...##...
"""), "rocket", "column", "flame", "explode"),
    Profile("thermobaric", (176, 32, 0), _mark("""
...#..#.
.#.#.#..
..####.#
###++##.
.##++###
#.####..
..#.#.#.
.#..#...
"""), "warhead", "column", "flame", "explode"),
    Profile("nuclear", (196, 255, 48), _mark("""
.#....#.
###..###
###..###
...##...
...##...
........
..####..
..####..
"""), "warhead", "mushroom", "flame", "explode"),
    Profile("emp", (96, 196, 255), _mark("""
....##..
...##...
..##....
.#####..
...##...
..##....
.##.....
##......
"""), "coil", "spark", "electric_spark", "sonic_boom"),
    Profile("exothermic", (255, 128, 64), _mark("""
##....##
.######.
##.##.##
.######.
##.##.##
.######.
##....##
........
"""), "flame", "column", "flame", "firecharge"),
    Profile("endothermic", (168, 232, 255), _mark("""
#..##..#
.#.##.#.
########
#..##..#
########
.#.##.#.
#..##..#
...##...
"""), "rocket", "snow", "snowflake", "glass"),
    Profile("antigravitational", (80, 48, 255), _mark("""
...##...
..####..
.######.
...##...
...##...
...##...
...##...
..####..
"""), "rocket", "column", "end_rod", "anchor"),
    Profile("ender", (112, 0, 224), _mark("""
.######.
##....##
#..##..#
#.####.#
#.####.#
#..##..#
##....##
.######.
"""), "core", "portal", "reverse_portal", "teleport"),
    Profile("antimatter", (96, 32, 160), _mark("""
########
##....##
#.####.#
#.#..#.#
#.#..#.#
#.####.#
##....##
########
"""), "core", "portal", "reverse_portal", "explode"),
    Profile("redmatter", (255, 16, 48), _mark("""
######..
#....#..
#.#####.
#.#...#.
#.#.#.#.
#.#.#.#.
#.###.#.
#.....#.
"""), "core", "vortex", "reverse_portal", "anchor"),
    Profile("colors", (255, 96, 196), _mark("""
########
########
########
########
########
########
########
########
"""), "canister", "prismatic", "flame", "twinkle"),
    Profile("smoke", (144, 148, 156), _mark("""
.######.
########
##.##.##
########
.######.
..####..
...##...
...##...
"""), "canister", "cloud", "smoke", "explode"),
]

GRENADE_IDS = frozenset({
    "condensed", "shrapnel", "incendiary", "debilitation", "chemical", "anvil",
    "repulsive", "attractive", "colors", "smoke",
})
BODIES = ("rocket", "flame", "canister", "warhead", "core", "coil")
SHAPES = ("ring", "burst", "column", "mushroom", "vortex", "snow", "spark", "cloud", "portal", "prismatic")
PARTICLES = ("flame", "smoke", "snowflake", "reverse_portal", "electric_spark", "sneeze", "end_rod", "portal")
SOUNDS = ("explode", "sonic_boom", "anchor", "teleport", "twinkle", "firecharge", "glass")


def validate_profiles():
    ids = [profile.id for profile in PROFILES]
    if len(ids) != 23 or len(set(ids)) != 23:
        raise ValueError("expected 23 distinct payload ids")
    unknown = GRENADE_IDS.difference(ids)
    if unknown:
        raise ValueError("grenade id is not a payload: " + ", ".join(sorted(unknown)))
    if len({profile.rgb for profile in PROFILES}) != 23:
        raise ValueError("payload colors must be unique")
    for profile in PROFILES:
        if profile.body not in BODIES or profile.shape not in SHAPES:
            raise ValueError("bad body or shape for " + profile.id)
        if profile.particle not in PARTICLES or profile.sound not in SOUNDS:
            raise ValueError("bad particle or sound for " + profile.id)
    focus = [profile.body for profile in PROFILES if profile.id in ("nuclear", "chemical", "incendiary", "redmatter")]
    if len(set(focus)) != 4:
        raise ValueError("nuclear, chemical, incendiary, and redmatter must use different bodies")


FACE_SIZE = art.SIZE


@lru_cache(None)
def paint_label(profile):
    return art.face(profile, label=True)


@lru_cache(None)
def paint_explosive_side(profile):
    return art.face(profile)


@lru_cache(None)
def paint_explosive_top(profile):
    return art.top(profile)


def explosive_bottom_pixels():
    return art.bottom()


def catalog():
    return {
        profile.id: {
            "rgb": list(profile.rgb),
            "shape": profile.shape,
            "particle": profile.particle,
            "sound": profile.sound,
        }
        for profile in PROFILES
    }


def radiation_pixels():
    nuclear = next(profile for profile in PROFILES if profile.id == "nuclear")
    tile = art.Plate()
    tile.panel(0, 0, 128, 128, art.DARK, 8)
    for y in (6, 110):
        tile.stripes(12, y, 104, 12)
    art.emblem(tile, nuclear)
    return tile.finish()


validate_profiles()
