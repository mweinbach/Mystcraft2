"""A periodic noise lattice for the volume shader. No cloud silhouettes are stored."""
from math import sqrt
from pathlib import Path
from random import Random

from visual_assets import png

SIZE = 256
PATH = "assets/icbm_port/textures/effect/cloud_noise.png"


def cell_volume():
    # Periodic distances to irregularly sized bubbles, sampled eight times
    # per cell. The nearest center is always in the surrounding 3x3x3 cells.
    rng = Random(293)
    centers = {(x, y, z): (rng.uniform(.18, .82), rng.uniform(.18, .82),
                            rng.uniform(.18, .82), rng.uniform(-.09, .09))
               for x in range(4) for y in range(4) for z in range(4)}
    volume = bytearray(32 ** 3)
    for x, y, z in centers:
        local = []
        for i in (-1, 0, 1):
            for j in (-1, 0, 1):
                for k in (-1, 0, 1):
                    a, b, c, radius = centers[(x+i) % 4, (y+j) % 4, (z+k) % 4]
                    local.append((i+a, j+b, k+c, radius))
        for dz in range(8):
            for dy in range(8):
                for dx in range(8):
                    u, v, w = dx / 8, dy / 8, dz / 8
                    d = min(sqrt((u-a)**2 + (v-b)**2 + (w-c)**2) - r
                            for a, b, c, r in local)
                    index = ((8*z+dz)*32 + 8*y+dy)*32 + 8*x+dx
                    volume[index] = max(0, min(255, round(255 * (.95-d))))
    return volume


def noise_pixels():
    # Advancing one Z cell shifts the XY lattice by (37, 17). Packing both
    # planes together gives trilinear value noise with one filtered lookup.
    rng = Random(80231)
    values = [rng.randrange(256) for _ in range(SIZE * SIZE)]
    cells = cell_volume()
    pixels = []
    for y in range(SIZE):
        for x in range(SIZE):
            # Blue and alpha store consecutive slices with a duplicate
            # edge row and column so bilinear filtering wraps inside each tile.
            z = (y // 33 * 7 + x // 33) % 32
            i = (y % 33 % 32) * 32 + (x % 33 % 32)
            pixels.append((values[y * SIZE + x],
                           values[((y + 17) % SIZE) * SIZE + (x + 37) % SIZE],
                           cells[z * 1024 + i], cells[((z+1) % 32) * 1024 + i]))
    return pixels


def generate(root):
    path = root / PATH
    png(path, SIZE, SIZE, noise_pixels())
    path.with_suffix(".png.mcmeta").write_text(
        '{"texture":{"blur":true,"clamp":false}}\n', encoding="utf-8")


if __name__ == "__main__":
    generate(Path(__file__).resolve().parents[1] / "src/main/resources")
