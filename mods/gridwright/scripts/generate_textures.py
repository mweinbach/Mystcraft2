#!/usr/bin/env python3
"""Draw Gridwright's shared production assets. Use --check to compare pixels and atlas metadata."""
import argparse
import json
from pathlib import Path

from PIL import Image, ImageDraw

import inventory_art
import producer_art
import power_textures as power
import surfaces
import utility_textures
from texture_study_assets import GENS, shared_tiles
from surfaces import SIZE

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/gridwright'
TEXTURES = ROOT / 'textures'


def icon():
    image = surfaces.metal('front')
    d = ImageDraw.Draw(image)
    for radius, shade in [(46, '#283238'), (41, '#bb8552'), (38, '#21343b')]:
        d.ellipse((64-radius, 64-radius, 64+radius, 64+radius), shade)
    surfaces.crystal(d, 64, 64, 22, 32)
    return surfaces.finish(image)


def production():
    # The optional study can be rendered in the same process. Restore its original canvas on exit.
    token = surfaces.canvas_size.set(SIZE)
    try:
        return installed_tiles()
    finally:
        surfaces.canvas_size.reset(token)


def installed_tiles():
    tiles = shared_tiles()
    tiles.update(utility_textures.textures())
    tiles.update({
        'block/transfer_pipe.png': power.pipe(),
        'block/rainbow_generator_side.png': power.rainbow(False),
        'block/rainbow_generator_top.png': power.rainbow(True),
    })
    tiles = {path: surfaces.fittings(Path(path).stem, image) for path, image in tiles.items()}
    tiles.update(producer_art.textures())
    tiles.update(inventory_art.textures())
    metadata = {}

    def animate(path, frames, ticks):
        frames = list(frames)
        if len({frame.tobytes() for frame in frames}) != len(frames):
            raise ValueError(f'{path} has duplicate frames')
        sheet = Image.new('RGBA', (SIZE, SIZE*len(frames)))
        for index, frame in enumerate(frames):
            if frame.size != (SIZE, SIZE):
                raise ValueError(f'{path} frame {index} must be {SIZE}px')
            sheet.paste(frame, (0, SIZE*index))
        tiles[path] = sheet
        metadata[path+'.mcmeta'] = {'animation': {'frametime': ticks}}

    for kind in GENS:
        path = f'block/{kind}_generator_front_on.png'
        animate(path, power.generator_frames(kind, tiles[path]), 3)
    for face in ('side', 'top'):
        animate(f'block/deep_dark_portal_{face}.png',
                (power.portal_frame(face == 'top', frame) for frame in range(24)), 3)
    return tiles, metadata


def check_models(tiles):
    """Keep the model coordinate system independent of the installed sprite resolution."""
    models = {p.relative_to(ROOT/'models').with_suffix('').as_posix(): json.loads(p.read_text())
              for p in (ROOT/'models').rglob('*.json')}
    for name, model in models.items():
        parent = model.get('parent', '')
        if parent.startswith('gridwright:') and parent.split(':')[1] not in models:
            raise ValueError(f'{name} references missing parent {parent}')
        textures = model.get('textures', {})
        for ref in textures.values():
            if ref.startswith('gridwright:') and ref.split(':')[1]+'.png' not in tiles:
                raise ValueError(f'{name} references missing {ref}')
        for element in model.get('elements', []):
            for face in element['faces'].values():
                ref = face['texture']
                if ref.startswith('#') and ref[1:] not in textures:
                    raise ValueError(f'{name} has an undefined texture slot {ref}')
                if face.get('rotation', 0) not in (0, 90, 180, 270):
                    raise ValueError(f'{name} has an invalid face rotation')
                uv = face.get('uv')
                if uv is not None and (len(uv) != 4 or not all(0 <= v <= 16 for v in uv)
                                       or uv[0] == uv[2] or uv[1] == uv[3]):
                    raise ValueError(f'{name} has invalid 0..16 UV coordinates {uv}')
    for kind in GENS:
        name = kind+'_generator'
        variants = json.loads((ROOT/'blockstates'/f'{name}.json').read_text())['variants']
        for facing in ('north', 'east', 'south', 'west'):
            for lit, suffix in [('true', '_on'), ('false', '')]:
                ref = variants[f'facing={facing},lit={lit}']['model'].removeprefix('gridwright:')
                if models[ref]['textures']['front'] != f'gridwright:block/{name}_front{suffix}':
                    raise ValueError(f'{name} has wrong {facing} lit={lit} texture')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='validate installed resources without writing')
    args = parser.parse_args()
    tiles, metadata = production()
    if args.check:
        actual = {p.relative_to(TEXTURES).as_posix() for p in TEXTURES.rglob('*') if p.is_file()}
        expected = tiles.keys() | metadata.keys()
        if actual != expected:
            raise ValueError(f'Unexpected or missing texture files: {sorted(actual ^ expected)}')
        check_models(tiles)
    for name, image in tiles.items():
        animated = name+'.mcmeta' in metadata
        if image.width != SIZE or image.height % SIZE or animated != (image.height > SIZE):
            raise ValueError(f'{name} must have {SIZE}px frames with matching metadata')
        alpha = set(image.getchannel('A').tobytes())
        if alpha != ({255} if name.startswith('block/') else {0, 255}):
            raise ValueError(f'{name} has invalid alpha')
        # Catch accidentally exporting a nearest-neighbor enlargement of the old study.
        for y in range(0, image.height, SIZE):
            frame = image.crop((0, y, SIZE, y+SIZE))
            half = frame.resize((SIZE//2, SIZE//2), Image.Resampling.NEAREST)
            if half.resize(frame.size, Image.Resampling.NEAREST).tobytes() == frame.tobytes():
                raise ValueError(f'{name} frame {y//SIZE} has no native {SIZE}px detail')
    images = {TEXTURES/name: image for name, image in tiles.items()}
    images[ROOT/'icon.png'] = icon()
    for path, image in images.items():
        if args.check:
            with Image.open(path) as saved:
                if saved.mode != image.mode or saved.size != image.size or saved.tobytes() != image.tobytes():
                    raise ValueError(f'{path} differs from drawing source')
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            image.save(path, optimize=True)
    for name, data in metadata.items():
        path = TEXTURES/name
        if args.check:
            if json.loads(path.read_text()) != data:
                raise ValueError(f'{name} differs from drawing source')
        else:
            path.write_text(json.dumps(data, indent=2)+'\n')
    print(f'{"Checked" if args.check else "Wrote"} {len(tiles)} native {SIZE}px textures, '
          f'including {len(metadata)} animations, and the mod icon.')


if __name__ == '__main__':
    main()
