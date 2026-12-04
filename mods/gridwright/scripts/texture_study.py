#!/usr/bin/env python3
"""Render the installed 128px art and export the optional 32px study into docs.

Requires Pillow >= 10.1. Run: python3 mods/gridwright/scripts/texture_study.py
"""
import argparse
import base64
import html
import json
import math
from io import BytesIO
from pathlib import Path
import zipfile

from PIL import Image, ImageDraw, ImageFont
from texture_study_assets import GENS, PREFIXES, samples, proposed_models

MOD = Path(__file__).resolve().parents[1]
ASSETS = MOD / 'src/main/resources/assets/gridwright'
OUT = MOD / 'docs/texture-study'
PACK = OUT / 'preview-pack'
TEXTURES = PACK / 'assets/gridwright/textures'


def font(size):
    # Bundle no font. Pillow's own embedded font keeps the export portable.
    return ImageFont.load_default(size=size)


def label(d, xy, text, size=16, fill='#343a3c'):
    d.text(xy, text, font=font(size), fill=fill)


def tile(canvas, im, xy, size=96):
    x, y = xy
    d = ImageDraw.Draw(canvas)
    for yy in range(0, size, 8):
        for xx in range(0, size, 8):
            c = '#deded3' if (xx//8+yy//8) % 2 else '#e9e8df'
            d.rectangle((x+xx, y+yy, x+xx+7, y+yy+7), fill=c)
    canvas.paste(im.resize((size, size), Image.Resampling.NEAREST), xy, im.resize((size, size), Image.Resampling.NEAREST))


def live_tile(path, frame=0):
    """Read one square atlas frame. Stretching the whole strip misrepresents animated blocks."""
    with Image.open(ASSETS/'textures'/path) as im:
        y = (frame % (im.height // im.width)) * im.width
        return im.crop((0, y, im.width, y+im.width)).convert('RGBA')


def installed_sheet():
    names = ['water_mill', 'wind_mill', 'solar_panel', 'lunar_panel',
             'survivalist_generator_on', 'furnace_generator_on', 'potion_generator_on', 'resonator',
             'fluid_retrieval_node', 'mechanical_crafter', 'reinforced_drum', 'deep_dark_portal']
    im = Image.new('RGB', (1920, 1848), '#f2f0e7')
    d = ImageDraw.Draw(im)
    label(d, (64, 34), 'Gridwright', 58)
    label(d, (64, 112), 'Installed models and 128px sprites   /   Offline render with fixed lighting', 29)
    for i, name in enumerate(names):
        x, y = 40+(i % 4)*464, 158+(i//4)*470
        block = render_model(name, {}, scale=2)
        im.paste(block, (x, y), block)
        title = name.removesuffix('_on').replace('_', ' ').capitalize()
        d.text((x+224, y+425), title, font=font(28), fill='#343a3c', anchor='mt')
    d.line([(64, 1580), (1856, 1580)], fill='#b5b5a6', width=2)
    for i, name in enumerate(['grid_crystal', 'angel_ring', 'golden_lasso', 'builders_wand',
                              'destruction_wand', 'watering_can', 'bag_of_holding', 'biome_marker',
                              'speed_upgrade', 'silk_touch_upgrade']):
        sprite = live_tile(f'item/{name}.png')
        im.paste(sprite, (68+i*184, 1618), sprite)
    label(d, (64, 1780), 'The generators and portal show one frame. The wheels and sails are static.', 25)
    return im


def family_sheet(art):
    im = Image.new('RGB', (1200, 1150), '#f2f0e7'); d = ImageDraw.Draw(im)
    label(d, (36, 22), '32 pixels, with a different symbol for every fuel', 27)
    label(d, (36, 64), 'Idle above, active below. Extra resolution adds plate seams, rivets and material detail.', 18)
    for i, kind in enumerate(GENS):
        x, y = 36+(i % 8)*144, (i // 8)*320
        label(d, (x, 108+y), 'TNT' if kind == 'tnt' else kind.replace('_', ' ').capitalize(), 16)
        for active in (False, True):
            key = f'block/{kind}_generator_front'+('_on' if active else '')+'.png'
            tile(im, art[key], (x, 140+y+int(active)*140), 96)
            label(d, (x, 256+y+int(active)*140), 'Active' if active else 'Idle', 14)
    top = 744
    label(d, (36, top), 'Compressed cobblestone / count the tier pips', 23)
    for i, prefix in enumerate(PREFIXES):
        x = 36+i*144
        tile(im, art[f'block/{prefix}compressed_cobblestone.png'], (x, top+46), 96)
        label(d, (x, top+154), f'Tier {i+1}', 16)
    label(d, (36, top+211), 'Inventory / transparent sprites at 2x', 23)
    for i, name in enumerate(['grid_crystal', 'machine_frame', 'angel_ring', 'speed_upgrade', 'stack_upgrade', 'world_interaction_upgrade', 'overclock_upgrade']):
        x = 36+i*164
        tile(im, art[f'item/{name}.png'], (x, top+262), 64)
        label(d, (x, top+341), name.replace('_', '\n'), 13)
    im.save(OUT/'families.png')


def model_data(name, proposed=False):
    model = proposed_models().get(name) if proposed else None
    model = model or json.loads((ASSETS/'models/block'/f'{name}.json').read_text())
    textures = model['textures']
    if 'elements' in model:
        return model['elements'], textures
    parent = model['parent'].split('/')[-1]
    if parent == 'cube_bottom_top':
        refs = dict(north='side', east='side', up='top')
    elif parent == 'cube_column':
        refs = dict(north='side', east='side', up='end')
    elif parent == 'cube_all':
        refs = dict(north='all', east='all', up='all')
    elif parent == 'orientable_with_bottom':
        refs = dict(north='front', east='side', up='top')
    else:
        raise ValueError(f'Unreviewed model parent: {parent}')
    return [dict(**{'from': [0, 0, 0], 'to': [16, 16, 16]},
                 faces={k: {'texture': '#'+v} for k, v in refs.items()})], textures


def resolve_texture(ref, textures, art):
    while ref.startswith('#'):
        ref = textures[ref[1:]]
    key = ref.removeprefix('gridwright:')+'.png'
    if key in art:
        return art[key]
    return live_tile(key)


def render_model(name, art, proposed=False, scale=1):
    """Orthographic north/east/up preview, sampling the model's actual cuboid UVs.

    No invented mesh, animation, AO, biome tint or emissive light. NOT a game screenshot.
    Default UVs follow BlockElement. The selected models use only unrotated cuboids.
    """
    elements, textures = model_data(name, proposed)
    size = 224*scale
    im = Image.new('RGBA', (size, size))
    pixels = im.load()
    depths = [[float('-inf')]*size for _ in range(size)]
    def project(x, y, z):
        return ((112+(16-x-z)*6)*scale, (160+(x-z)*3-y*6)*scale)
    for el in elements:
        if 'rotation' in el:
            raise ValueError('Rotated elements need an in-game review')
        x0, y0, z0 = el['from']; x1, y1, z1 = el['to']
        for face in ('north', 'east', 'up'):
            if face not in el['faces']:
                continue
            data = el['faces'][face]
            rotation = data.get('rotation', 0)
            if face == 'north':
                uv = [16-x1, 16-y1, 16-x0, 16-y0]
                point = lambda u, v: (x1-u*(x1-x0), y1-v*(y1-y0), z0)
            elif face == 'east':
                uv = [16-z1, 16-y1, 16-z0, 16-y0]
                point = lambda u, v: (x1, y1-v*(y1-y0), z1-u*(z1-z0))
            else:
                uv = [x0, z0, x1, z1]
                point = lambda u, v: (x0+u*(x1-x0), y1, z0+v*(z1-z0))
            u0, v0, u1, v1 = data.get('uv', uv)
            tex = resolve_texture(data['texture'], textures, art)
            origin = project(*point(0, 0))
            pu, pv = project(*point(1, 0)), project(*point(0, 1))
            ax, ay = pu[0]-origin[0], pu[1]-origin[1]
            bx, by = pv[0]-origin[0], pv[1]-origin[1]
            determinant = ax*by-ay*bx
            if abs(determinant) < .0001:
                continue
            corners = [project(*point(u, v)) for u, v in [(0, 0), (1, 0), (1, 1), (0, 1)]]
            xlo, xhi = max(0, int(min(p[0] for p in corners))), min(size, int(max(p[0] for p in corners))+1)
            ylo, yhi = max(0, int(min(p[1] for p in corners))), min(size, int(max(p[1] for p in corners))+1)
            shade = {'up': 1, 'north': .85, 'east': .7}[face]
            for y in range(ylo, yhi):
                for x in range(xlo, xhi):
                    dx, dy = x+.5-origin[0], y+.5-origin[1]
                    u, v = (dx*by-dy*bx)/determinant, (ax*dy-ay*dx)/determinant
                    if not (0 <= u <= 1 and 0 <= v <= 1):
                        continue
                    xx, yy, zz = point(u, v)
                    depth = xx+yy-zz
                    if depth < depths[y][x]:
                        continue
                    # Minecraft rotates the texture clockwise on the face.
                    if rotation == 90:
                        u, v = v, 1-u
                    elif rotation == 180:
                        u, v = 1-u, 1-v
                    elif rotation == 270:
                        u, v = 1-v, u
                    tx = min(tex.width-1, max(0, int((u0+u*(u1-u0))*tex.width/16)))
                    ty = min(tex.height-1, max(0, int((v0+v*(v1-v0))*tex.height/16)))
                    r, g, b, a = tex.getpixel((tx, ty))
                    if a:
                        pixels[x, y] = (int(r*shade), int(g*shade), int(b*shade), a)
                        depths[y][x] = depth
    return im


def installed_animation(path):
    """Render a full loop using the lengths and timing of the installed atlas strips."""
    models = {
        'furnace_generator_on': ['furnace_generator_front_on'],
        'potion_generator_on': ['potion_generator_front_on'],
        'deep_dark_portal': ['deep_dark_portal_side', 'deep_dark_portal_top'],
    }
    frames = {}
    ticks = set()
    for name, faces in models.items():
        strips = {}
        for face in faces:
            key = f'block/{face}.png'
            meta = json.loads((ASSETS/'textures'/(key+'.mcmeta')).read_text())['animation']
            if set(meta) != {'frametime'}:
                raise ValueError(f'{key} needs custom frame ordering or interpolation')
            ticks.add(meta['frametime'])
            with Image.open(ASSETS/'textures'/key) as im:
                strips[key] = im.height // im.width
        frames[name] = [
            render_model(name, {key: live_tile(key, i) for key in strips}, scale=2)
            for i in range(math.lcm(*strips.values()))
        ]
    if len(ticks) != 1:
        raise ValueError('The preview expects all strips to advance together')
    base = Image.new('RGB', (1440, 624), '#f2f0e7')
    d = ImageDraw.Draw(base)
    label(d, (48, 28), 'Gridwright    /    Installed animations', 38)
    label(d, (48, 82), '128px frames rendered offline at 20 game ticks per second', 23)
    for n, name in enumerate(models):
        title = name.removesuffix('_on').replace('_', ' ').capitalize()
        d.text((256+n*464, 566), title, font=font(28), fill='#343a3c', anchor='mt')
    images = []
    for i in range(math.lcm(*(len(loop) for loop in frames.values()))):
        image = base.copy()
        for n, loop in enumerate(frames.values()):
            block = loop[i % len(loop)]
            image.paste(block, (32+n*464, 120), block)
        # All three effects are visible on the first frame. Reuse its palette so static metal
        # and labels stay exactly the same color as the bright pixels move.
        if not images:
            palette = image.quantize(colors=256)
        images.append(image.quantize(palette=palette, dither=Image.Dither.NONE))
    path.parent.mkdir(parents=True, exist_ok=True)
    images[0].save(path, save_all=True, append_images=images[1:], duration=ticks.pop()*50, loop=0)


def block_sheet(art):
    names = ['resonator', 'furnace_generator_on', 'culinary_generator_on', 'potion_generator_on',
             'solar_panel', 'water_mill', 'wind_mill', 'manual_mill', 'transfer_node', 'power_converter_to_grid',
             'quantum_quarry', 'iron_drum', 'deep_dark_portal', 'octuple_compressed_cobblestone']
    im = Image.new('RGB', (1400, 1390), '#f2f0e7'); d = ImageDraw.Draw(im)
    label(d, (36, 22), 'Smaller machines, visible mechanisms', 32)
    label(d, (36, 65), 'Installed 128px art on the left, optional 32px study on the right. Offline renders show the first animation frame.', 18)
    for i, name in enumerate(names):
        x, y = 24+(i%3)*462, 112+(i//3)*246
        label(d, (x+12, y), name.replace('_', ' ').replace(' on', ' / active'), 17)
        for j, source in enumerate([{}, art]):
            block = render_model(name, source, proposed=j == 1)
            im.paste(block, (x+j*224, y+16), block)
    label(d, (36, 1350), 'The study pack replaces models and textures only. Its shapes can differ from the installed collision and selection boxes.', 16)
    im.save(OUT/'blocks.png')


def review_page(art):
    cards = []
    for path in sorted(art):
        baseline = ASSETS/'textures'/path
        current = ''
        if baseline.is_file():
            buffer = BytesIO()
            live_tile(path).save(buffer, format='PNG')
            encoded = base64.b64encode(buffer.getvalue()).decode()
            current = f'<figure><img alt="Installed" src="data:image/png;base64,{encoded}"><figcaption>Installed · 128px</figcaption></figure>'
        proposed = base64.b64encode((TEXTURES/path).read_bytes()).decode()
        cards.append(f'<article data-name="{html.escape(path)}"><h3>{html.escape(path.removesuffix(".png"))}</h3>'
                     f'<div class="pair">{current}'
                     f'<figure><img alt="Study" src="data:image/png;base64,{proposed}"><figcaption>Study · 32px</figcaption></figure></div></article>')
    page = '''<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Gridwright texture study</title><style>
*{box-sizing:border-box}body{margin:0;background:#f2f0e7;color:#24292d;font:16px/1.5 system-ui,sans-serif}
main{max-width:1400px;padding:32px;margin:auto}h1{font-size:clamp(30px,5vw,54px);letter-spacing:-.04em;margin:12px 0}
p{max-width:780px}a{color:#28565b}nav{display:flex;gap:24px;flex-wrap:wrap;margin:24px 0}h2{margin-top:48px}
.board{width:100%;height:auto}input{font:inherit;padding:12px;width:min(100%,540px);border:1px solid #7c8987;background:#fffdf5}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(310px,100%),1fr));gap:16px;margin-top:24px}
article{padding:16px;border:1px solid #cccbbd;background:#faf8ef}article[hidden]{display:none}h3{font-size:13px;overflow-wrap:anywhere;margin-top:0}
.pair{display:flex;flex-wrap:wrap;gap:20px}figure{margin:0}figure img{width:128px;height:128px;image-rendering:pixelated;background:repeating-conic-gradient(#deded3 0% 25%,#e9e8df 0% 50%) 0/16px 16px}
figcaption{font-size:13px;margin-top:4px}.note{border-left:3px solid #b37b50;padding-left:16px}footer{margin:48px 0}
</style><main><p>GRIDWRIGHT / ART DIRECTION 01</p><h1>A workshop built into Minecraft.</h1>
<p>Stone for the first generator. Riveted iron for machines. Copper joints and small crystal accents.
Gridwright ships 128x128 textures. The optional 32x32 study explores inset machine bodies, open rotors and a low portal basin.</p>
<p class="note">These offline renders show the first frame of each installed animation. The optional study replaces some models and textures with static alternatives. Hitboxes and occlusion follow the installed mod.</p>
<nav><a href="#comparison">Installed art</a><a href="#models">Block models</a><a href="#families">Families</a><a href="#assets">All candidates</a></nav>
'''
    for name, title in [('comparison', 'Installed art'), ('blocks', 'Installed and study models'), ('families', 'Fuel, tier and inventory recognition')]:
        b64 = base64.b64encode((OUT/f'{name}.png').read_bytes()).decode()
        anchor = 'models' if name == 'blocks' else name
        page += f'<section id="{anchor}"><h2>{title}</h2><img class="board" alt="{title}" src="data:image/png;base64,{b64}"></section>'
    page += '<section id="assets"><h2>Installed sprites at native size and study sprites at 4x</h2><label for="filter">Filter by filename</label><br><input id="filter" type="search" placeholder="Try generator, mill, upgrade..."><div class="grid">'+''.join(cards)+'</div></section>'
    page += '''<footer><p>Optional preview pack: copy the <code>preview-pack</code> folder into the Minecraft 1.19.2 resourcepacks directory,
then select it above other packs. Requires Gridwright. Disable it to return to the shipped art. Static model and texture changes only. Runtime collision and placement do not change.</p>
<p>Original art, MIT. See <a href="../texture-plan.md">the texture plan</a> for scope, model limitations and rollout.</p></footer></main>
<script>document.getElementById('filter').addEventListener('input',e=>{const q=e.target.value.toLowerCase();document.querySelectorAll('article').forEach(a=>a.hidden=!a.dataset.name.includes(q));});</script></html>'''
    (OUT/'review.html').write_text(page)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--animation', type=Path, metavar='GIF', help='also export a looping offline animation')
    args = parser.parse_args()
    art = samples()
    for key, image in art.items():
        original = ASSETS/'textures'/key
        # The original flat mill faces remain available only in the optional study.
        if not original.is_file() and not Path(key).stem.startswith(('study_', 'water_mill_', 'wind_mill_')):
            raise ValueError(f'No shipped replacement target: {key}')
        assert image.size == (32, 32) and image.mode == 'RGBA', key
        assert set(image.getchannel('A').tobytes()) <= {0, 255}, key
        dest = TEXTURES/key
        dest.parent.mkdir(parents=True, exist_ok=True)
        image.save(dest, optimize=True)
    models = proposed_models()
    for name, data in models.items():
        dest = PACK/'assets/gridwright/models/block'/f'{name}.json'
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(json.dumps(data, indent=2)+'\n')
    (PACK/'pack.mcmeta').write_text(json.dumps({'pack': {'pack_format': 9,
        'description': 'Gridwright texture study: partial original 32px art and 3D models, MIT'}}, indent=2)+'\n')
    (PACK/'LICENSE').write_text((MOD/'LICENSE').read_text())
    manifest = {'size': 32, 'scope': 'partial static texture and model review pack', 'models': sorted(models),
                'textures': sorted(art), 'unchanged_shipped_texture_count':
                sum(p.relative_to(ASSETS/'textures').as_posix() not in art for p in (ASSETS/'textures').rglob('*.png'))}
    (OUT/'manifest.json').write_text(json.dumps(manifest, indent=2)+'\n')
    installed_sheet().save(OUT/'comparison.png')
    family_sheet(art)
    block_sheet(art)
    review_page(art)
    if args.animation:
        installed_animation(args.animation)
    # Disposable installable ZIP. Do not duplicate committed pack source in Git.
    archive = MOD/'build/texture-study/gridwright-texture-study.zip'
    archive.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(archive, 'w', zipfile.ZIP_DEFLATED) as z:
        for path in sorted(PACK.rglob('*')):
            if path.is_file():
                info = zipfile.ZipInfo(path.relative_to(PACK).as_posix(), (2026, 1, 1, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(info, path.read_bytes())
    print(f'Wrote {len(art)} original 32px textures, {len(models)} models, three review sheets, review.html and {archive}')


if __name__ == '__main__':
    main()
