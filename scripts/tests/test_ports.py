import importlib.util
import json
from pathlib import Path
import shutil
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("ports", Path(__file__).resolve().parents[1] / "ports.py")
ports = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ports)

checks_spec = importlib.util.spec_from_file_location("jar_checks", Path(__file__).resolve().parents[1] / "jar_checks.py")
checks = importlib.util.module_from_spec(checks_spec)
checks_spec.loader.exec_module(checks)


class PortManagementTests(unittest.TestCase):
    def setUp(self):
        self.sandbox = tempfile.TemporaryDirectory()
        self.addCleanup(self.sandbox.cleanup)
        self.root = Path(self.sandbox.name)
        (self.root / "mods").mkdir()
        shutil.copytree(ports.ROOT / "templates", self.root / "templates")

    def create(self, mod_id="examplemod", **overrides):
        values = dict(name="Example mod", upstream="https://github.com/example/mod", license_name="MIT")
        values.update(overrides)
        return ports.create_port(self.root, mod_id, **values)

    def test_default_generated_port_is_fabric_and_pins_versions(self):
        result = self.create()
        entry = ports.ports(self.root)[0]
        self.assertEqual(entry["mod_id"], "examplemod")
        self.assertEqual(entry["mod_loader"], "fabric")
        java = (result / "src/main/java/ports/examplemod/PortMod.java").read_text()
        self.assertIn("package ports.examplemod;", java)
        self.assertIn("implements ModInitializer", java)
        for path in result.rglob("*"):
            if path.is_file():
                self.assertNotIn("@@", path.read_text())
        fabric_mod = json.loads((result / "src/main/resources/fabric.mod.json").read_text())
        self.assertEqual(fabric_mod["id"], "examplemod")
        checks.check_depends_floor(fabric_mod, result)

    def test_second_port_is_independent(self):
        self.create()
        self.create("secondmod")
        self.assertEqual([p["mod_id"] for p in ports.ports(self.root)], ["examplemod", "secondmod"])

    def fabric(self, mod_id="fabricmod"):
        return self.create(mod_id)

    def test_fabric_requires_manifest_and_independent_settings(self):
        result = self.fabric()
        for relative in ("settings.gradle", "src/main/resources/fabric.mod.json"):
            path = result / relative
            original = path.read_text()
            path.unlink()
            with self.subTest(resource=relative), self.assertRaises(ValueError):
                ports.ports(self.root)
            path.write_text(original)

    def test_build_and_descriptor_may_live_in_the_fabric_overlay(self):
        """Ports that keep upstream's layout build from fabric/ and keep fabric.mod.json in src/fabric."""
        result = self.fabric()
        (result / "fabric").mkdir()
        for name in ("build.gradle", "settings.gradle", "gradle.properties"):
            (result / name).rename(result / "fabric" / name)
        descriptor = result / "src/main/resources/fabric.mod.json"
        overlay = result / "src/fabric/resources/fabric.mod.json"
        overlay.parent.mkdir(parents=True)
        descriptor.rename(overlay)
        self.assertEqual(ports.ports(self.root)[0]["mod_id"], "fabricmod")
        (result / "fabric/gradle.properties").write_text("mod_version=9.9.9\n")
        with self.assertRaises(ValueError):
            ports.ports(self.root)
        (result / "fabric/gradle.properties").unlink()
        (result / "fabric/settings.gradle").unlink()
        with self.assertRaises(ValueError):
            ports.ports(self.root)

    def test_existing_port_is_not_overwritten(self):
        result = self.create()
        sentinel = result / "local-work.txt"
        sentinel.write_text("keep this")
        with self.assertRaises(ValueError):
            self.create()
        self.assertEqual(sentinel.read_text(), "keep this")

    def test_invalid_input_leaves_no_partial_port(self):
        for mod_id, values in [("../escape", {}), ("BadId", {}),
                               ("badurl", {"upstream": "http://example.com"}),
                               ("badname", {"name": 'Broken"metadata'}),
                               ("badline", {"name": "Example\nmod"})]:
            with self.subTest(mod_id=mod_id):
                with self.assertRaises(ValueError):
                    self.create(mod_id, **values)
        self.assertEqual(list((self.root / "mods").iterdir()), [])

    def test_malformed_metadata_is_rejected(self):
        result = self.create()
        metadata = result / "port.properties"
        original = metadata.read_text()
        for changed in [original + "mod_id=duplicate\n",
                        original.replace("mod_id=examplemod", "mod_id=wrong"),
                        original.replace("port_status=scaffold", "port_status=done"),
                        original.replace("mod_loader=fabric", "mod_loader=forge"),
                        original.replace("mod_license=MIT\n", "")]:
            with self.subTest(metadata=changed):
                metadata.write_text(changed)
                with self.assertRaises(ValueError):
                    ports.ports(self.root)

    def test_fabric_gradle_properties_must_match_port_properties(self):
        result = self.fabric()
        (result / "gradle.properties").write_text("mod_version=0.1.0-dev\nmaven_group=ports.fabricmod\n")
        self.assertEqual(ports.ports(self.root)[0]["mod_id"], "fabricmod")
        (result / "gradle.properties").write_text("mod_version=9.9.9\nmaven_group=ports.fabricmod\n")
        with self.assertRaises(ValueError):
            ports.ports(self.root)
        (result / "gradle.properties").write_text("mod_version=0.1.0-dev\nmaven_group=wrong.group\n")
        with self.assertRaises(ValueError):
            ports.ports(self.root)


if __name__ == "__main__":
    unittest.main()
