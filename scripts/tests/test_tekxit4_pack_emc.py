"""Checks the ProjectE port's generated corrections to Tekxit 4's EMC table (scripts/tekxit4_pack_emc.py)."""
import importlib.util
import io
import json
import sys
import unittest
from contextlib import redirect_stdout
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("tekxit4_pack_emc", ROOT / "scripts" / "tekxit4_pack_emc.py")
tool = importlib.util.module_from_spec(SPEC)
sys.modules["tekxit4_pack_emc"] = tool
SPEC.loader.exec_module(tool)


class Tekxit4PackEmcTest(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.document, cls.values, cls.recipes, cls.tags, cls.table = tool.build()

    def test_shipped_file_is_current(self):
        with redirect_stdout(io.StringIO()):
            self.assertEqual(tool.main(["--check"]), 0)

    def test_corrections_are_well_formed(self):
        manual = json.loads(tool.MANUAL.read_text(encoding="utf-8"))
        for item, entry in manual.items():
            self.assertFalse(item.startswith(tool.NEVER), item)
            self.assertTrue(entry["why"].strip(), item)
            self.assertIsInstance(entry["emc"], int, item)
        for item, entry in self.document["values"].items():
            self.assertFalse(item.startswith(tool.NEVER), item)
            self.assertGreaterEqual(entry["emc"], 0, item)
            self.assertTrue(entry["why"], item)

    def test_no_recipe_through_a_table_value_gains(self):
        # Gains that remain must exist without any table value: their outputs ProjectE prices itself (vanilla items,
        # metals) or the manual file anchors (gems) are already worth more than the inputs, so no table value can close
        # them. They are machine byproduct chains such as Tech Reborn's centrifuge, which ProjectE does not map.
        table, _, tags, manual, vanilla = tool.load()
        fixed, _ = tool.fixed_values(table, tags, manual, vanilla)
        for recipe_id, cost, made in tool.remaining_gains(self.recipes, self.tags, self.values, self.table):
            recipe = next(r for r in self.recipes if r["id"] == recipe_id)
            own = sum(self.values.get(item, 0) * amount for item, amount in tool.outputs(recipe) if item not in self.table or fixed.get(item, 0) > 0)
            self.assertGreaterEqual(own + tool.rounding(recipe), cost, f"{recipe_id} costs {cost} and makes {made}")

    def test_hand_checked_values(self):
        corrected = self.document["values"]
        self.assertEqual(corrected["create:zinc_ingot"]["emc"], 256)
        self.assertEqual(corrected["create:brass_ingot"]["emc"], 168)
        self.assertEqual(corrected["techreborn:diamond_dust"]["emc"], 8192)
        # Tekxit's coal quirk (3,904) does not leak into Tech Reborn's coal dust.
        self.assertEqual(corrected["techreborn:coal_dust"]["emc"], 128)


if __name__ == "__main__":
    unittest.main()
