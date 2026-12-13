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
            "mods/icbm_port/tools/validate_resources.py",
            "-PwithItemAlchemy",
            'gradle_with_props "" runMaterialGametest',
            "mods/*/scripts/check_loader_parity.py",
            "runGameTestServer",
            "runGametest",
            "test_built_jar.py",
            "minecraft-1.19.2-ports",
            "tools/tekxit4-probe/mixin_audit.py --targets tools/tekxit4-probe/tekxit4-exclusive-mixins.json",
            "python3 scripts/check_unmapped_overrides.py collected-jars",
            "gametest-reports-",
            "cache-read-only:",
        ):
            self.assertIn(snippet, self.text)
        fluidphysics = matrix_entry(self.text, "fluidphysics")
        self.assertIn("kind: fabric", fluidphysics)
        self.assertNotIn("forge_props", fluidphysics)
        self.assertNotIn("fabric_props", fluidphysics)
        jurassicraft = matrix_entry(self.text, "jurassicraft")
        self.assertIn("forge_props: -PwithProjectE -PwithJade -PwithJei\n", jurassicraft)
        self.assertIn("fabric_props: -PwithJade -PwithEmi -PwithItemAlchemy -PwithProjectE\n", jurassicraft)
        for port in ("advancedgenetics", "mystcraft", "buildcraft", "extremereactors", "mekanism"):
            entry = matrix_entry(self.text, port)
            self.assertIn("forge_props: -PwithProjectE\n", entry)
            self.assertIn("fabric_props: -PwithItemAlchemy -PwithProjectE\n", entry)

    def test_optional_integrations_and_smoke_suite_run(self):
        """Optional integrations get their own GameTest runs, apart from the EMC runs; Mystcraft runs its smoke suite."""
        mekanism = matrix_entry(self.text, "mekanism")
        self.assertIn("forge_compat_props: -PwithJade -PwithTop -PwithComputerCraft -PwithJei -PwithCurios -PwithGender"
                      " -PwithFluxNetworks -PwithRecipeStages\n",
                      mekanism)
        self.assertIn("fabric_compat_props: -PwithJade -PwithWthit -PwithComputerCraft -PwithJei -PwithTrinkets -PwithGender"
                      " -PwithFluxNetworks\n",
                      mekanism)
        self.assertIn("fabric_portinglib_props: -PwithPortingLib -PwithCraftTweaker\n", mekanism)
        self.assertIn("name: Run Fabric GameTests beside Porting Lib\n"
                      "        if: ${{ matrix.loader == 'fabric' && matrix.fabric_portinglib_props }}\n", self.text)
        self.assertIn('gradle_with_props "$FABRIC_PORTINGLIB_PROPS" runGametest', self.text)
        extremereactors = matrix_entry(self.text, "extremereactors")
        self.assertIn("forge_compat_props: -PwithCompat\n", extremereactors)
        self.assertIn("fabric_compat_props: -PwithCompat -PwithMekanism\n", extremereactors)
        self.assertIn("fabric_compat_props: -PwithEmi -PwithJei -PwithRei\n", matrix_entry(self.text, "icbm_port"))
        projecte = matrix_entry(self.text, "projecte")
        self.assertIn("kind: dual", projecte)
        self.assertIn("fabric_compat_props: -PwithMekanism -PwithPortingLib -PwithTrinkets\n", projecte)
        gridwright = matrix_entry(self.text, "gridwright")
        self.assertIn("forge_compat_props: -PwithEmi -PwithJei -PwithRei\n", gridwright)
        self.assertIn("fabric_compat_props: -PwithEmi -PwithJei -PwithRei\n", gridwright)
        agricraft = matrix_entry(self.text, "agricraft")
        self.assertIn("forge_compat_props: -PwithEmi -PwithJei -PwithRei -PwithJade\n", agricraft)
        self.assertIn("fabric_compat_props: -PwithEmi -PwithJei -PwithRei -PwithJade -PwithWthit\n", agricraft)
        metalrender = matrix_entry(self.text, "metalrender")
        self.assertIn("kind: fabric\n", metalrender)
        self.assertIn("smoke: true\n", matrix_entry(self.text, "mystcraft"))
        self.assertIn("- name: Run GameTests with optional integrations\n        if: ${{ (matrix.loader == 'forge' && "
                      "matrix.forge_compat_props) || (matrix.loader == 'fabric' && matrix.fabric_compat_props) }}\n",
                      self.text)
        self.assertIn('gradle_with_props "$FORGE_COMPAT_PROPS" runGameTestServer', self.text)
        self.assertIn('gradle_with_props "$FABRIC_COMPAT_PROPS" checkFabricClashes', self.text)
        self.assertIn('gradle_with_props "$FABRIC_COMPAT_PROPS" runGametest', self.text)
        self.assertIn("gradle_with_props -PenableSmokeTests runSmokeGameTestServer", self.text)
        self.assertIn("log=mods/mystcraft/run/smokeGameTestServer/logs/latest.log", self.text)
        self.assertIn("gradle_with_props -PenableSmokeTests runSmokeGametest", self.text)
        self.assertIn("log=mods/mystcraft/fabric/build/smokegametest/logs/latest.log", self.text)
        self.assertIn("grep -F 'MYSTCRAFT_SMOKE_GAMETEST MYSTCRAFT_SMOKE_COMPLETE' \"$log\"", self.text)

    def test_crafttweaker_runs_on_its_own_on_both_loaders(self):
        """Mekanism's CraftTweaker scripts change recipes, so -PwithCraftTweaker gets a separate run on each loader."""
        mekanism = matrix_entry(self.text, "mekanism")
        self.assertIn("crafttweaker_props: -PwithCraftTweaker\n", mekanism)
        self.assertNotRegex(mekanism, r"_compat_props: [^\n]*-PwithCraftTweaker")
        self.assertNotRegex(mekanism, r"(forge|fabric)_props: [^\n]*-PwithCraftTweaker")
        self.assertIn("CRAFTTWEAKER_PROPS: ${{ matrix.crafttweaker_props }}\n", self.text)
        self.assertIn("- name: Run GameTests with CraftTweaker\n        if: ${{ matrix.crafttweaker_props }}\n", self.text)
        self.assertIn('gradle_with_props "$CRAFTTWEAKER_PROPS" runGameTestServer', self.text)
        self.assertIn('gradle_with_props "$CRAFTTWEAKER_PROPS" runGametest', self.text)

    def test_every_emc_port_compares_live_values_with_both_emc_mods(self):
        """Each port's GameTest EmcAudit compares the shipped values with the live EMC mods: ProjectE (published on Forge,
        this repository's port on Fabric) and Item Alchemy on Fabric."""
        dual = [path.parent.parent.name for path in (ROOT / "mods").glob("*/emc/policy.json")
                if (path.parent.parent / "fabric").is_dir()]
        self.assertTrue(dual)
        for port in dual:
            entry = matrix_entry(self.text, port)
            self.assertIn("kind: dual", entry, port)
            self.assertRegex(entry, r"forge_props: [^\n]*-PwithProjectE", port)
            self.assertRegex(entry, r"fabric_props: [^\n]*-PwithItemAlchemy", port)
            self.assertRegex(entry, r"fabric_props: [^\n]*-PwithProjectE", port)
        self.assertIn('forge/dual) gradle_with_props "$FORGE_PROPS" runGameTestServer', self.text)
        self.assertIn('fabric/dual) gradle_with_props "$FABRIC_PROPS" runGametest', self.text)
        self.assertIn('gradle_with_props "-PwithItemAlchemy -PwithProjectE" runGametest', self.text)

    def test_each_loader_of_a_dual_port_runs_in_its_own_job(self):
        """Dual ports get a Fabric and a Forge job; Fabric-only ports get only the Fabric one."""
        ports = sorted(path.parent.name for path in (ROOT / "mods").glob("*/port.properties"))
        axis = self.text.split("        id:\n", 1)[1].split("\n        loader:", 1)[0]
        self.assertEqual(sorted(re.findall(r"^          - ([a-z][a-z0-9_]{1,63})$", axis, re.M)), ports)
        self.assertIn("        loader: [fabric, forge]\n", self.text)
        exclude = self.text.split("        exclude:\n", 1)[1].split("\n        include:\n", 1)[0]
        excluded = re.findall(r"^          - id: ([a-z0-9_]+)\n            loader: forge$", exclude, re.M)
        for port in ports:
            dual = (ROOT / "mods" / port / "fabric").is_dir()
            self.assertEqual(port not in excluded, dual, port)
            kind = re.search(r"kind: (\w+)", matrix_entry(self.text, port)).group(1)
            self.assertEqual(kind == "dual", dual, port)
        self.assertIn("name: ${{ matrix.id }} (${{ matrix.loader }})", self.text)
        for dispatch in ('forge/dual) ./gradlew --no-daemon ":${PORT}:$2"',
                         'fabric/dual) ./gradlew --no-daemon -p "mods/${PORT}/fabric" "$2"',
                         'fabric/fabric | fabric/icbm) ./gradlew --no-daemon -p "mods/${PORT}" "$2"'):
            self.assertIn(dispatch, self.text)
        self.assertIn("name: port-jars-${{ matrix.id }}-${{ matrix.loader }}", self.text)
        self.assertIn("path: mods/${{ matrix.id }}/${{ matrix.kind == 'dual' && matrix.loader == 'fabric' && "
                      "'fabric/' || '' }}build/libs/*.jar", self.text)

    def test_build_job_checks_every_jar(self):
        """The parity gates see both loaders' JARs, and the audits see every port's JARs in one flat directory."""
        build = self.text.split("\n  build:\n", 1)[1]
        self.assertIn("for gate in mods/*/scripts/check_loader_parity.py; do", build)
        self.assertIn('cp port-jars/port-jars-"${port}"-forge/*.jar "mods/${port}/build/libs/"', build)
        self.assertIn('cp port-jars/port-jars-"${port}"-fabric/*.jar "mods/${port}/fabric/build/libs/"', build)
        self.assertIn('python3 "$gate"', build)
        # Merged downloads keep each artifact's subdirectories, which the audits (top-level *.jar only) would skip.
        self.assertNotIn("merge-multiple", build)
        self.assertIn("for jar in port-jars/*/*.jar; do", build)
        self.assertLess(build.index("for jar in port-jars/*/*.jar; do"), build.index("mixin_audit.py"))

    def test_port_jobs_use_the_gradle_build_cache(self):
        self.assertIn("run: echo 'org.gradle.caching=true' >> \"${GRADLE_USER_HOME:-$HOME/.gradle}/gradle.properties\"",
                      self.text)


if __name__ == "__main__":
    unittest.main()
