"""Keep the port CI workflow covering every port and the required check name."""

from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]
WORKFLOW = ROOT / ".github" / "workflows" / "build.yml"


def matrix_entry(text, port):
    text = text.split("\n        include:\n", 1)[1]
    marker = f"- id: {port}\n"
    start = text.index(marker)
    rest = text[start + len(marker):]
    nxt = rest.find("\n          - id:")
    return rest if nxt == -1 else rest[:nxt]


class CiWorkflowTests(unittest.TestCase):
    def setUp(self):
        self.text = WORKFLOW.read_text(encoding="utf-8")

    def test_push_does_not_rebuild_pull_request_branches(self):
        head, _, _ = self.text.partition("\njobs:")
        self.assertRegex(head, r"push:\n\s+branches:\n\s+- main\n")
        self.assertIn("\n  pull_request:\n", head)
        self.assertIn("\n  workflow_dispatch:\n", head)

    def test_required_check_job_is_still_named_build(self):
        self.assertTrue(self.text.startswith("name: Build ports\n"))
        self.assertIn("\n  build:\n", self.text)
        self.assertIn("needs: [tooling, port]\n", self.text)
        for minutes in re.findall(r"timeout-minutes:\s*(\d+)", self.text):
            self.assertLessEqual(int(minutes), 40)

    def test_no_forge_job_remains(self):
        self.assertNotIn("runGameTestServer", self.text)
        self.assertNotIn("loader:", self.text)
        self.assertNotIn("forge", self.text.lower().replace("forge api layers", ""))

    def test_matrix_covers_every_port_and_preserves_each_check(self):
        ports = sorted(path.parent.name for path in (ROOT / "mods").glob("*/port.properties"))
        include = self.text.split("\n        include:\n", 1)[1]
        ids = re.findall(r"^          - id: ([a-z][a-z0-9_]{1,63})\s*$", include, re.M)
        self.assertEqual(sorted(ids), ports)
        for snippet in (
            "python3 scripts/ports.py check",
            "python3 -m unittest discover -s scripts/tests -v",
            "python3 scripts/emc.py check",
            "python3 -m unittest discover -s mods/icbm_port/tools/tests -v",
            "python3 -m unittest discover -s mods/jurassicraft/tools/tests -v",
            "python3 mods/mekanism/scripts/generate_fabric_tags.py --check",
            "python3 mods/projecte/scripts/generate_fabric_tags.py --check",
            "./gradlew --no-daemon listPorts",
            'gradle_with_props "" build',
            'python3 "mods/${PORT}/scripts/check_jar.py"',
            "mods/icbm_port/tools/validate_resources.py",
            "-PwithItemAlchemy",
            'gradle_with_props "" runMaterialGametest',
            "runGametest",
            "test_built_jar.py",
            "minecraft-1.19.2-ports",
            "tools/tekxit4-probe/mixin_audit.py --targets tools/tekxit4-probe/tekxit4-exclusive-mixins.json",
            "python3 scripts/check_unmapped_overrides.py collected-jars",
            "gametest-reports-",
            "cache-read-only:",
        ):
            self.assertIn(snippet, self.text)

    def test_each_port_kind_matches_its_build_layout(self):
        """Ports that keep upstream's layout build from fabric/ and have a jar gate; the others build in place."""
        ports = sorted(path.parent.name for path in (ROOT / "mods").glob("*/port.properties"))
        for port in ports:
            with self.subTest(port):
                kind = re.search(r"kind: (\w+)", matrix_entry(self.text, port)).group(1)
                split = (ROOT / "mods" / port / "fabric/build.gradle").is_file()
                self.assertEqual(kind == "split", split)
                self.assertEqual(split, (ROOT / "mods" / port / "scripts/check_jar.py").is_file())
                if not split:
                    self.assertIn(kind, ("standalone", "icbm"))
        for dispatch in ('split) ./gradlew --no-daemon -p "mods/${PORT}/fabric" "$2"',
                         'standalone | icbm) ./gradlew --no-daemon -p "mods/${PORT}" "$2"'):
            self.assertIn(dispatch, self.text)
        self.assertIn("name: port-jars-${{ matrix.id }}\n", self.text)
        self.assertIn("path: mods/${{ matrix.id }}/${{ matrix.kind == 'split' && 'fabric/' || '' }}build/libs/*.jar",
                      self.text)
        build = self.text.index("      - name: Build\n")
        gate = self.text.index("      - name: Check the built jars\n")
        tests = self.text.index("      - name: Run GameTests\n")
        self.assertLess(build, gate)
        self.assertLess(gate, tests)

    def test_optional_integrations_and_smoke_suite_run(self):
        """Optional integrations get their own GameTest runs, apart from the EMC runs; Mystcraft runs its smoke suite."""
        mekanism = matrix_entry(self.text, "mekanism")
        self.assertIn("compat_props: -PwithJade -PwithWthit -PwithComputerCraft -PwithJei -PwithTrinkets -PwithGender"
                      " -PwithFluxNetworks\n", mekanism)
        self.assertIn("portinglib_props: -PwithPortingLib -PwithCraftTweaker\n", mekanism)
        self.assertIn("name: Run GameTests beside Porting Lib\n"
                      "        if: ${{ matrix.portinglib_props }}\n", self.text)
        self.assertIn('gradle_with_props "$PORTINGLIB_PROPS" runGametest', self.text)
        self.assertIn("compat_props: -PwithCompat -PwithMekanism\n", matrix_entry(self.text, "extremereactors"))
        self.assertIn("compat_props: -PwithEmi -PwithJei -PwithRei\n", matrix_entry(self.text, "icbm_port"))
        self.assertIn("compat_props: -PwithMekanism -PwithPortingLib -PwithTrinkets\n", matrix_entry(self.text, "projecte"))
        self.assertIn("compat_props: -PwithEmi -PwithJei -PwithRei\n", matrix_entry(self.text, "gridwright"))
        self.assertIn("compat_props: -PwithEmi -PwithJei -PwithRei -PwithJade -PwithWthit\n",
                      matrix_entry(self.text, "agricraft"))
        self.assertIn("smoke: true\n", matrix_entry(self.text, "mystcraft"))
        self.assertIn("- name: Run GameTests with optional integrations\n        if: ${{ matrix.compat_props }}\n",
                      self.text)
        self.assertIn('gradle_with_props "$COMPAT_PROPS" checkFabricClashes', self.text)
        self.assertIn('gradle_with_props "$COMPAT_PROPS" runGametest', self.text)
        self.assertIn("gradle_with_props -PenableSmokeTests runSmokeGametest", self.text)
        self.assertIn("grep -F 'MYSTCRAFT_SMOKE_GAMETEST MYSTCRAFT_SMOKE_COMPLETE' "
                      "mods/mystcraft/fabric/build/smokegametest/logs/latest.log", self.text)

    def test_crafttweaker_runs_on_its_own(self):
        """Mekanism's CraftTweaker scripts change recipes, so -PwithCraftTweaker gets a separate run."""
        mekanism = matrix_entry(self.text, "mekanism")
        self.assertIn("crafttweaker_props: -PwithCraftTweaker\n", mekanism)
        self.assertNotRegex(mekanism, r"(compat|emc)_props: [^\n]*-PwithCraftTweaker")
        self.assertIn("CRAFTTWEAKER_PROPS: ${{ matrix.crafttweaker_props }}\n", self.text)
        self.assertIn("- name: Run GameTests with CraftTweaker\n        if: ${{ matrix.crafttweaker_props }}\n", self.text)
        self.assertIn('gradle_with_props "$CRAFTTWEAKER_PROPS" runGametest', self.text)

    def test_every_emc_port_compares_live_values_with_both_emc_mods(self):
        """Each port's GameTest EmcAudit compares the shipped values with the live EMC mods: this repository's ProjectE
        port and Item Alchemy."""
        ports = [path.parent.parent.name for path in (ROOT / "mods").glob("*/emc/policy.json")
                 if (path.parent.parent / "fabric").is_dir()]
        self.assertTrue(ports)
        for port in ports:
            entry = matrix_entry(self.text, port)
            self.assertRegex(entry, r"emc_props: [^\n]*-PwithItemAlchemy", port)
            self.assertRegex(entry, r"emc_props: [^\n]*-PwithProjectE", port)
        self.assertIn('split) gradle_with_props "$EMC_PROPS" runGametest', self.text)
        self.assertIn('gradle_with_props "-PwithItemAlchemy -PwithProjectE" runGametest', self.text)

    def test_build_job_audits_every_jar(self):
        """The audits see every port's JARs in one flat directory."""
        build = self.text.split("\n  build:\n", 1)[1]
        # Merged downloads keep each artifact's subdirectories, which the audits (top-level *.jar only) would skip.
        self.assertNotIn("merge-multiple", build)
        self.assertIn("for jar in port-jars/*/*.jar; do", build)
        self.assertLess(build.index("for jar in port-jars/*/*.jar; do"), build.index("mixin_audit.py"))

    def test_port_jobs_use_the_gradle_build_cache(self):
        self.assertIn("run: echo 'org.gradle.caching=true' >> \"${GRADLE_USER_HOME:-$HOME/.gradle}/gradle.properties\"",
                      self.text)


if __name__ == "__main__":
    unittest.main()
