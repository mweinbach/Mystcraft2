from array import array
import json
from pathlib import Path
import shutil
import subprocess
import sys
import unittest


ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/icbm_port"
MIXES = {"cloud.rumble": "rumble", "cloud.rumble.middle": "middle",
         "cloud.rumble.distant": "distant"}
RATE = 48000


class CloudAudioTests(unittest.TestCase):
    def test_each_range_has_one_preloaded_positional_mix_and_a_subtitle(self):
        events = json.loads((ASSETS / "sounds.json").read_text())
        translations = json.loads((ASSETS / "lang/en_us.json").read_text())
        for name, stem in MIXES.items():
            with self.subTest(event=name):
                event = events[name]
                self.assertTrue(translations[event["subtitle"]].strip())
                sample, = event["sounds"]
                self.assertEqual(sample["name"], "icbm_port:cloud/" + stem)
                self.assertIs(sample["preload"], True)
                self.assertFalse(sample.get("stream", False))
                # Keep a little gain at the outermost visible crossing, 320 blocks away.
                self.assertEqual(sample["attenuation_distance"], 420)

    def test_installed_vorbis_tracks_are_mono_and_complete(self):
        for stem in MIXES.values():
            with self.subTest(stem=stem):
                audio = (ASSETS / "sounds/cloud" / (stem + ".ogg")).read_bytes()
                # The first page's segment table precedes the identification packet.
                packet = 27 + audio[26]
                self.assertEqual(audio[packet:packet + 7], b"\x01vorbis")
                self.assertEqual(audio[packet + 11], 1)
                self.assertEqual(int.from_bytes(audio[packet + 12:packet + 16], "little"), RATE)
                page = 0
                while page < len(audio):
                    self.assertEqual(audio[page:page + 4], b"OggS")
                    flags = audio[page + 5]
                    samples = int.from_bytes(audio[page + 6:page + 14], "little")
                    table = page + 27
                    data = table + audio[page + 26]
                    page = data + sum(audio[table:data])
                self.assertEqual(page, len(audio))
                self.assertTrue(flags & 4)
                self.assertEqual(samples, 18 * RATE)

    @unittest.skipUnless(shutil.which("ffmpeg"), "decoding the installed audio requires FFmpeg")
    def test_impact_softens_with_distance_and_echoes_fade(self):
        def power(samples):
            return sum(x * x for x in samples) / len(samples)

        previous_edge = float("inf")
        for stem in MIXES.values():
            path = ASSETS / "sounds/cloud" / (stem + ".ogg")
            audio = array("f", subprocess.check_output([
                "ffmpeg", "-v", "error", "-nostdin", "-i", str(path), "-f", "f32le", "pipe:1"]))
            if sys.byteorder != "little":
                audio.byteswap()
            attack = audio[:RATE // 10]
            self.assertGreater(power(audio[:RATE // 100]), .001)
            self.assertLess(max(map(abs, audio)), .75)
            # Neighboring samples differ less as the upper frequencies roll off.
            edge = power([a - b for a, b in zip(attack, attack[1:])])
            self.assertLess(edge, previous_edge)
            previous_edge = edge
            self.assertGreater(power(attack), power(audio[4 * RATE:7 * RATE]))
            self.assertGreater(power(audio[4 * RATE:7 * RATE]), power(audio[13 * RATE:16 * RATE]))
            self.assertGreater(power(audio[13 * RATE:16 * RATE]), .000001)
            self.assertLess(max(map(abs, audio[-RATE // 20:])), .001)
