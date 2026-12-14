#!/usr/bin/env python3
"""Generate the composited duct textures of Thermal Dynamics 1.12.

Thermal Dynamics 1.12 built some duct sprites at runtime (``TextureOverlay#generateBaseTexture``): a base texture,
the "trans" window mask for transparent ducts (opaque mask pixels clear the base pixel), and the "dense" / "vacuum"
overlay of item ducts. Minecraft 1.19.2 has no runtime sprite generation hook on Fabric, so this script produces the
same images from the 1.12 textures in ``textures/block/duct/base`` and writes them to
``textures/block/duct/generated``.

    python3 mods/thermal/scripts/generate_duct_textures.py          # write
    python3 mods/thermal/scripts/generate_duct_textures.py --check  # verify the committed files are current
"""
from pathlib import Path
import struct
import sys
import zlib

MOD = Path(__file__).resolve().parents[1]
TEXTURES = MOD / 'src/main/resources/assets/thermaldynamics/textures/block/duct'
BASE = TEXTURES / 'base'
OUT = TEXTURES / 'generated'

# (base texture, overlays) for every sprite the ducts use; see Duct#getBaseTextureLocation.
OPAQUE_BASES = ['structure', 'copper', 'invar', 'invar_signalum', 'tin', 'tin_alt', 'tin_signalum', 'tin_alt_signalum',
                'enderium', 'lumium']
TRANSPARENT_BASES = ['lead', 'invar', 'electrum', 'signalum', 'enderium', 'copper', 'invar_signalum', 'tin',
                     'tin_signalum', 'structure']
ITEM_BASES = [('tin', True), ('tin', False), ('tin_alt', True), ('tin_signalum', True), ('tin_signalum', False),
              ('tin_alt_signalum', True), ('enderium', True), ('enderium', False)]


def sprites():
    out = {}
    for base in OPAQUE_BASES:
        out[base] = (base, [])
    for base in TRANSPARENT_BASES:
        out[base + '_trans'] = (base, ['trans'])
    for base, opaque in ITEM_BASES:
        layers = [] if opaque else ['trans']
        name = base if opaque else base + '_trans'
        for variant in ('dense', 'vacuum'):
            out[name + '_' + variant] = (base, layers + [variant])
    return out


# region PNG
def read_png(path):
    data = path.read_bytes()
    if data[:8] != b'\x89PNG\r\n\x1a\n':
        raise ValueError(f'{path} is not a PNG')
    pos = 8
    width = height = None
    color_type = bit_depth = None
    palette = None
    trns = None
    idat = b''
    while pos < len(data):
        length, kind = struct.unpack('>I4s', data[pos:pos + 8])
        chunk = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b'IHDR':
            width, height, bit_depth, color_type, _, _, interlace = struct.unpack('>IIBBBBB', chunk)
            if bit_depth != 8 or interlace != 0:
                raise ValueError(f'{path}: unsupported PNG format')
        elif kind == b'PLTE':
            palette = [tuple(chunk[i:i + 3]) for i in range(0, len(chunk), 3)]
        elif kind == b'tRNS':
            trns = chunk
        elif kind == b'IDAT':
            idat += chunk
        elif kind == b'IEND':
            break
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[color_type]
    raw = zlib.decompress(idat)
    stride = width * channels
    rows = []
    prev = bytearray(stride)
    i = 0
    for _ in range(height):
        filter_type = raw[i]
        row = bytearray(raw[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = row[x - channels] if x >= channels else 0
            b = prev[x]
            c = prev[x - channels] if x >= channels else 0
            if filter_type == 1:
                row[x] = (row[x] + a) & 0xFF
            elif filter_type == 2:
                row[x] = (row[x] + b) & 0xFF
            elif filter_type == 3:
                row[x] = (row[x] + ((a + b) >> 1)) & 0xFF
            elif filter_type == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pred = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                row[x] = (row[x] + pred) & 0xFF
        rows.append(row)
        prev = row
    pixels = []
    for row in rows:
        for x in range(width):
            px = row[x * channels:(x + 1) * channels]
            if color_type == 6:
                pixels.append(tuple(px))
            elif color_type == 2:
                pixels.append((px[0], px[1], px[2], 255))
            elif color_type == 0:
                pixels.append((px[0], px[0], px[0], 255))
            elif color_type == 4:
                pixels.append((px[0], px[0], px[0], px[1]))
            else:
                r, g, b = palette[px[0]]
                alpha = trns[px[0]] if trns is not None and px[0] < len(trns) else 255
                pixels.append((r, g, b, alpha))
    return width, height, pixels


def write_png(width, height, pixels):
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            raw.extend(pixels[y * width + x])

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)

    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b''))
# endregion


def inc_size(image, new_width):
    """TextureOverlay#incSize: nearest-neighbour upscale by an integer factor."""
    width, height, pixels = image
    n = new_width // width
    out = [None] * (new_width * height * n)
    for x in range(width):
        for y in range(height):
            col = pixels[x + y * width]
            for dx in range(n):
                for dy in range(n):
                    out[(x * n + dx) + (y * n + dy) * new_width] = col
    return new_width, height * n, out


def composite(base, layers):
    image = read_png(BASE / f'{base}.png')
    for layer in layers:
        overlay = read_png(BASE / f'{layer}.png')
        if image[0] != overlay[0]:
            if image[0] < overlay[0]:
                image = inc_size(image, overlay[0])
            else:
                overlay = inc_size(overlay, image[0])
        width, height, pixels = image
        pixels = list(pixels)
        for j, colour in enumerate(overlay[2]):
            if j >= len(pixels):
                break
            if colour[3] != 0:
                pixels[j] = (0, 0, 0, 0) if layer == 'trans' else colour
        image = (width, height, pixels)
    return write_png(*image)


def main():
    check = '--check' in sys.argv
    expected = {name + '.png': composite(base, layers) for name, (base, layers) in sorted(sprites().items())}
    stale = []
    for name, data in expected.items():
        path = OUT / name
        if not path.exists() or path.read_bytes() != data:
            stale.append(name)
            if not check:
                OUT.mkdir(parents=True, exist_ok=True)
                path.write_bytes(data)
    extra = sorted(p.name for p in OUT.glob('*.png') if p.name not in expected) if OUT.exists() else []
    if check:
        if stale or extra:
            print(f'Duct textures out of date: {stale + extra}. Run {Path(__file__).name}.', file=sys.stderr)
            return 1
        print(f'PASS: {len(expected)} generated duct textures current.')
        return 0
    for name in extra:
        (OUT / name).unlink()
    print(f'Wrote {len(stale)} of {len(expected)} duct textures; removed {len(extra)}.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
