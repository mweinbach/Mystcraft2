import json
import re
import struct
import unittest
import zlib
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from check_payload_visuals import ROOT, main, png_size
from cloud_noise import noise_pixels
import industrial_art as art
from payload_visuals import (
    FACE_SIZE,
    GLYPH_UV,
    PROFILES,
    explosive_bottom_pixels,
    paint_explosive_side,
    paint_explosive_top,
    paint_label,
    radiation_pixels,
    validate_profiles,
)


def raw_rows(path):
    # Compare pixels across zlib versions. The port's PNG writer emits RGBA
    # scanlines with filter 0, so these tests do not need an image library.
    data = path.read_bytes()
    compressed = bytearray()
    offset = 8
    while offset < len(data):
        length, chunk = struct.unpack_from(">I4s", data, offset)
        if chunk == b"IDAT":
            compressed.extend(data[offset + 8 : offset + 8 + length])
        offset += 12 + length
    return zlib.decompress(compressed)


class PayloadVisualTests(unittest.TestCase):
    def assert_packed_pixels(self, name, width, pixels, folder="block"):
        rows = [
            b"\0" + b"".join(bytes(pixel) for pixel in pixels[i : i + width])
            for i in range(0, len(pixels), width)
        ]
        path = ROOT / "textures" / folder / (name + ".png")
        self.assertEqual(png_size(path), (width, len(rows)))
        self.assertTrue(raw_rows(path) == b"".join(rows), name)

    def test_shipped_volume_lattice_matches_shader(self):
        pixels = noise_pixels()
        self.assert_packed_pixels("cloud_noise", 256, pixels, folder="effect")
        metadata = json.loads((ROOT / "textures/effect/cloud_noise.png.mcmeta").read_text())
        self.assertIs(metadata["texture"]["blur"], True)
        self.assertIs(metadata["texture"]["clamp"], False)
        self.assertNotIn("animation", metadata)

        # At the end of every Z cell, the green sample must equal the red
        # sample at the start of the next one, including both texture seams.
        for y in range(256):
            for x in range(256):
                following = ((y + 17) % 256) * 256 + (x + 37) % 256
                self.assertEqual(pixels[y * 256 + x][1], pixels[following][0])

        # Each 32x32 cellular slice has an extra row and column. Filtering
        # across either edge must sample that same slice's opposite edge.
        def sample(z, x, y):
            u, v = (z % 7) * 33 + x, (z // 7) * 33 + y
            return pixels[v * 256 + u][2:]

        for z in range(32):
            for y in range(33):
                for x in range(33):
                    pair = sample(z, x, y)
                    self.assertEqual(pair, sample(z, x % 32, y % 32))
                    self.assertEqual(pair[1], sample((z + 1) % 32, x, y)[0])

    def test_cloud_shader_bindings(self):
        self.assert_shader_bindings("cloud", "MushroomCloudRenderer", {"Noise", "SceneDepth"})

    def test_scene_shader_bindings(self):
        self.assert_shader_bindings("blast_scene", "BlastSceneRenderer", {"Scene", "Depth"})

    def assert_shader_bindings(self, stem, renderer_name, expected_samplers):
        shaders = ROOT / "shaders/core"
        program = json.loads((shaders / (stem + ".json")).read_text())
        self.assertEqual(program["vertex"], "icbm_port:" + stem)
        self.assertEqual(program["fragment"], "icbm_port:" + stem)
        self.assertEqual(program["attributes"], ["Position"])

        # Check both stages together. A shared uniform must have the same type
        # in each stage and appear exactly once in Minecraft's program JSON.
        types = {
            "float": ("float", 1), "int": ("int", 1), "vec2": ("float", 2),
            "vec3": ("float", 3), "vec4": ("float", 4), "mat4": ("matrix4x4", 16),
        }
        uniforms, samplers = {}, set()
        for suffix in ("vsh", "fsh"):
            source = (shaders / (stem + "." + suffix)).read_text()
            source = re.sub(r"/\*.*?\*/|//[^\n]*", "", source, flags=re.S)
            for kind, name in re.findall(r"\buniform\s+(\w+)\s+(\w+)\s*;", source):
                if kind == "sampler2D":
                    samplers.add(name)
                else:
                    self.assertEqual(uniforms.setdefault(name, types[kind]), types[kind], name)
        self.assertEqual(samplers, expected_samplers)
        if stem == "cloud":
            self.assertEqual(uniforms["Shape"], ("float", 3))  # Width, height and drift.
        self.assertCountEqual([entry["name"] for entry in program["samplers"]], samplers)
        self.assertCountEqual([entry["name"] for entry in program["uniforms"]], uniforms.keys())
        for entry in program["uniforms"]:
            name = entry["name"]
            self.assertEqual((entry["type"], entry["count"]), uniforms[name], name)
            self.assertIn(len(entry["values"]), (1, entry["count"]), name)

        # getUniformOrDefault silently accepts a misspelled binding in game.
        java = ROOT.parents[2] / "java/dev/icbm/port/client" / (renderer_name + ".java")
        renderer = java.read_text()
        self.assertEqual(set(re.findall(r'\baddSampler\(\s*"(\w+)"', renderer)), samplers)
        bound = set(re.findall(r'\bgetUniform(?:OrDefault)?\(\s*"(\w+)"', renderer))
        self.assertEqual(bound, set(uniforms))

    def test_profiles_reject_shared_identity(self):
        validate_profiles()
        self.assertEqual(len({profile.rgb for profile in PROFILES}), 23)
        images = {tuple(paint_label(profile)) for profile in PROFILES}
        self.assertEqual(len(images), 23)
        closest = min(
            sum((a - b) ** 2 for a, b in zip(left.rgb, right.rgb)) ** 0.5
            for index, left in enumerate(PROFILES)
            for right in PROFILES[index + 1 :]
        )
        self.assertGreater(closest, 40)

    def test_explosive_faces_are_detailed_and_distinct(self):
        self.assertEqual(FACE_SIZE, 128)
        sides = {tuple(paint_explosive_side(profile)) for profile in PROFILES}
        tops = {tuple(paint_explosive_top(profile)) for profile in PROFILES}
        self.assertEqual(len(sides), 23)
        self.assertEqual(len(tops), 23)
        for profile in PROFILES:
            side = paint_explosive_side(profile)
            label = paint_label(profile)
            for name, pixels in (
                (profile.id + "_explosive_side", side),
                (profile.id + "_explosive_top", paint_explosive_top(profile)),
                ("payload_" + profile.id, label),
            ):
                self.assertEqual(len(pixels), FACE_SIZE ** 2)
                self.assertTrue(all(px[3] == 255 for px in pixels))
                self.assert_packed_pixels(name, FACE_SIZE, pixels)
            # Keep the same 64 px sign on the block and the smaller vehicle sleeve.
            for y in range(32, 96):
                start = y * FACE_SIZE + 32
                self.assertEqual(side[start : start + 64], label[start : start + 64])
            # Native bevels and bolts should survive a check for repeated 4x4 texels.
            self.assertTrue(any(side[x] != side[x + 1] for x in range(0, len(side), 4)))
        self.assert_packed_pixels("explosive_bottom", FACE_SIZE, explosive_bottom_pixels())
        self.assert_packed_pixels("radiation", FACE_SIZE, radiation_pixels())

    def test_surfaces_ship_all_distinct_frames(self):
        counts = {"warning": 6, "exhaust": 4, "panel": 12}
        for name in ("warning", "exhaust", "panel", "casing", "alloy", "carbon", "coil", "grille", "hazard", "optic"):
            count = counts.get(name, 1)
            frames = [art.machine(name, frame) for frame in range(count)]
            self.assertEqual(len(set(frames)), count, name)
            self.assert_packed_pixels(name, FACE_SIZE, [pixel for frame in frames for pixel in frame])

    def test_component_cutouts_and_entity_art(self):
        icons = sorted((ROOT / "textures/item").glob("*.png"))
        self.assertEqual(len(icons), 14)
        for icon in icons:
            pixels = art.component(icon.stem)
            self.assertEqual({p[3] for p in pixels}, {0, 255}, icon.name)
            self.assert_packed_pixels(icon.stem, FACE_SIZE, pixels, folder="item")
        for part in ("core", "disc"):
            self.assert_packed_pixels("redmatter_" + part, FACE_SIZE, art.redmatter(part == "disc"), folder="entity")

    def test_small_displays_show_the_entire_sprite(self):
        for model in ("block/launcher_screen", "item/nuclear_missile", "item/nuclear_bomb_cart"):
            elements = json.loads((ROOT / "models" / (model + ".json")).read_text())["elements"]
            displays = [
                face for element in elements for side, face in element["faces"].items()
                if face["texture"] in ("#panel", "#warning")
                or (face["texture"] == "#exhaust" and side == "down")
            ]
            self.assertTrue(displays, model)
            self.assertTrue(all(face.get("uv") == GLYPH_UV for face in displays), model)

    def test_packed_resources_match_the_profile_table(self):
        main()


if __name__ == "__main__":
    unittest.main()
