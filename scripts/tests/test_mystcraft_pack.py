"""Standalone Fabric bundle checks run without Gradle, a pack download or a game launch."""

import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import call, patch
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import mystcraft_pack as pack


def jar(path, meta, files=None):
    path.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(path, "w") as archive:
        archive.writestr("fabric.mod.json", json.dumps(meta))
        for name, data in (files or {}).items():
            archive.writestr(name, data)


class PackTests(unittest.TestCase):
    def test_workspace_inventory_includes_every_gameplay_module(self):
        expected = {"advancedgenetics", "agricraft", "bigreactors", "buildcraft", "gridwright", "icbm_port",
                    "jurassicraft", "mekanism", "mekanismadditions", "mekanismgenerators", "mekanismtools",
                    "mystcraft", "projecte", "thermal"}
        entries = [json.loads(src.read_text())["id"] for port in pack.ports.all_ports()
                   for _, src, _ in pack.artifacts(port)]
        self.assertCountEqual(entries, expected)

    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.deps = self.root / "deps"
        self.output = self.root / "out/ports.zip"
        for mod_id, version in pack.EXTERNAL.items():
            jar(self.deps / f"{mod_id}.jar", {"id": mod_id, "version": version})
        project = self.root / "mods/example"
        build = project / "fabric"
        build.mkdir(parents=True)
        (project / "port.properties").write_text("mod_version=1.0-dev\n")
        (build / "build.gradle").write_text("""
            minecraft 'com.mojang:minecraft:1.19.2'
            modImplementation 'net.fabricmc:fabric-loader:0.16.14'
            modImplementation 'net.fabricmc.fabric-api:fabric-api:0.77.0+1.19.2'
            java.toolchain.languageVersion = JavaLanguageVersion.of(17)
        """)
        self.meta = {"id": "example", "version": "1.0-dev", "entrypoints": {"main": ["Example"]},
                     "depends": {"minecraft": "1.19.2", "java": ">=17", "fabricloader": ">=0.16.14",
                                 "fabric-api": ">=0.77.0", "resourcefulconfig": ">=1.0.20"}}
        self.src = project / "src/fabric/resources/fabric.mod.json"
        self.src.parent.mkdir(parents=True)
        self.src.write_text(json.dumps(self.meta))
        self.path = build / "build/libs/example-fabric-1.19.2-1.0-dev.jar"
        jar(self.path, self.meta, {"Example.class": b""})

    def stage(self, deps=True):
        with patch.object(pack, "ROOT", self.root), patch.object(pack.ports, "ROOT", self.root), \
                patch.object(pack.ports, "all_ports", return_value=["example"]):
            pack.stage(self.output, self.deps if deps else None)

    def test_builds_standalone_fabric_projects(self):
        with patch.object(sys, "argv", ["mystcraft_pack.py"]), \
                patch.object(pack.ports, "all_ports", return_value=["mystcraft", "icbm_port"]), \
                patch.object(pack.ports, "gradle") as gradle, patch.object(pack, "stage"):
            pack.main()
        self.assertEqual(gradle.call_args_list, [call("-p", "mods/mystcraft/fabric", "build"),
                                               call("-p", "mods/icbm_port", "build")])

    def test_only_current_gameplay_jar_and_required_libraries_ship_with_checksums(self):
        for name in ("other-fabric-1.19.2-1.0-dev", "example-fabric-1.19.2-0.9", "example-1.0-dev-sources",
                     "example-1.0-dev-tekxit-tests", "metalrender-1.0-dev"):
            jar(self.path.with_name(name + ".jar"), self.meta)
        self.stage()
        with zipfile.ZipFile(self.output) as archive:
            jars = [self.path] + [self.deps / f"{mod_id}.jar" for mod_id in pack.EXTERNAL]
            self.assertCountEqual(archive.namelist(), [p.name for p in jars] + ["README.txt", "SHA256SUMS"])
            for path in jars:
                self.assertEqual(archive.read(path.name), path.read_bytes())
            self.assertEqual(archive.read("SHA256SUMS").decode(),
                             "".join(f"{pack.ports.sha256(p)}  {p.name}\n" for p in jars))
            self.assertIn(b"Copyright (c) 2023 Team Resourceful", archive.read("README.txt"))

    def test_uses_workspace_cache_by_default(self):
        cache = self.root / ".local/gradle/caches/modules-2/files-2.1"
        for mod_id, version in pack.EXTERNAL.items():
            group, artifact = pack.checks.DEPENDENCY_COORDINATES[mod_id].split(":")
            jar(cache / group / artifact / version / "hash" / f"{artifact}-{version}.jar",
                {"id": mod_id, "version": version})
        self.stage(deps=False)
        self.assertTrue(self.output.is_file())

    def test_missing_sibling_module_preserves_previous_zip(self):
        self.stage()
        previous = self.output.read_bytes()
        sibling = self.src.parents[2] / "tools/fabric/resources/fabric.mod.json"
        sibling.parent.mkdir(parents=True)
        sibling.write_text(json.dumps(dict(self.meta, id="exampletools")))
        with self.assertRaisesRegex(SystemExit, "exampletools-fabric"):
            self.stage()
        self.assertEqual(self.output.read_bytes(), previous)

    def test_wrong_identity_missing_class_and_leaked_tests_fail(self):
        for meta, files, reason in [
                (dict(self.meta, version="0.9"), {}, "expected example"),
                (dict(self.meta, id="wrong"), {}, "expected example"),
                (self.meta, {}, "entrypoint Example"),
                (self.meta, {"Example.class": b"", "ExampleGameTests.class": b""}, "GameTest class")]:
            jar(self.path, meta, files)
            with self.subTest(reason=reason), self.assertRaisesRegex(SystemExit, reason):
                self.stage()
            self.assertFalse(self.output.exists())

    def test_missing_external_jar_fails(self):
        (self.deps / "resourcefulconfig.jar").unlink()
        with self.assertRaisesRegex(SystemExit, "Missing resourcefulconfig"):
            self.stage()
        self.assertFalse(self.output.exists())

    def test_same_version_old_art_fails_and_fabric_override_wins(self):
        name = "assets/example/textures/block/front.png"
        shared = self.src.parents[2] / "main/resources" / name
        fabric = self.src.parent / name
        for path, content in [(shared, b"shared"), (fabric, b"fabric")]:
            path.parent.mkdir(parents=True)
            path.write_bytes(content)
        jar(self.path, self.meta, {"Example.class": b"", name: b"shared"})
        with self.assertRaisesRegex(SystemExit, "stale asset"):
            self.stage()
        jar(self.path, self.meta, {"Example.class": b"", name: b"fabric"})
        self.stage()
        fabric.unlink()
        shared.unlink()
        with self.assertRaisesRegex(SystemExit, "unexpected assets"):
            self.stage()

    def test_missing_builtin_pack_fails_even_with_current_art(self):
        pack_meta = self.src.parent / "resourcepacks/compat/pack.mcmeta"
        pack_meta.parent.mkdir(parents=True)
        pack_meta.write_text("{}")
        with self.assertRaisesRegex(SystemExit, "resourcepacks/compat/pack.mcmeta"):
            self.stage()

    def test_checks_nested_dependencies_loader_version_and_breaks_between_jars(self):
        nested = self.root / "nested.jar"
        for changes, reason in [({"depends": {"missing": "*"}}, "needs missing"),
                                ({"depends": {"fabricloader": ">=0.18"}}, "needs fabricloader"),
                                ({"breaks": {"example": "*"}}, "breaks example")]:
            jar(nested, dict(id="library", version="1", **changes))
            jar(self.deps / "resourcefulconfig.jar",
                {"id": "resourcefulconfig", "version": "1.0.20", "jars": [{"file": "nested.jar"}]},
                {"nested.jar": nested.read_bytes()})
            with self.subTest(reason=reason), self.assertRaisesRegex(SystemExit, reason):
                self.stage()
            self.assertFalse(self.output.exists())


if __name__ == "__main__":
    unittest.main()
