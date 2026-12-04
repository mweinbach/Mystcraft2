#!/usr/bin/env python3
"""Build and check the Mystcraft workspace gameplay ports for a plain Fabric installation."""

import argparse
import json
from pathlib import Path
import tempfile
import zipfile

import loader_parity as parity
import tekxit4 as ports

ROOT = Path(__file__).resolve().parents[1]
ENVIRONMENT = {"minecraft": "1.19.2", "java": "17", "fabricloader": "0.16.14"}
EXTERNAL = {"fabric-api": "0.77.0+1.19.2", "resourcefulconfig": "1.0.20"}


def artifacts(port):
    """Derive the entire required set from production sources, even if a module failed to build."""
    src = ROOT / "mods" / port / "src"
    version = ports.project_version(port)
    if port == "icbm_port":
        base = ports.property_value(src.parent / "gradle.properties", "archives_base_name")
        descriptors = [(base, src / "main/resources/fabric.mod.json")]
    else:
        descriptors = [(f"{port}-fabric-1.19.2", src / "fabric/resources/fabric.mod.json")]
        for module in sorted(src.glob("*/fabric/resources/fabric.mod.json")):
            module_id = json.loads(module.read_text())["id"]
            descriptors.append((f"{module_id}-fabric-1.19.2", module))
    for base, descriptor in descriptors:
        yield ports.port_libs(port) / f"{base}-{version}.jar", descriptor, version


def check_assets(jar, shared, fabric):
    """Catch stale art, data and built-in packs. Fabric resources override their shared copies."""
    assets = {}
    folders = ("assets/", "data/", "resourcepacks/")
    for root in dict.fromkeys((shared, fabric)):
        for folder in folders:
            for file in (root / folder).rglob("*"):
                if file.is_file():
                    assets[file.relative_to(root).as_posix()] = file
    changed = parity.gameplay_paths(jar, roots=folders) ^ assets.keys()
    parity.require(not changed, f"{jar.filename}: missing or unexpected assets {sorted(changed)[:5]}. Rebuild.")
    for name, file in assets.items():
        parity.require(jar.read(name) == file.read_bytes(), f"{jar.filename}: stale asset {name}. Rebuild.")


def verify_jar(path, descriptor, version):
    source = json.loads(descriptor.read_text())
    src = next(parent for parent in descriptor.parents if parent.name == "src")
    build = path.parents[2]
    module = descriptor.parents[2]
    shared = src / "main" if module == src else module
    nested = parity.included_libraries(build) if module == src else ()
    parity.require(path.is_file(), f"Missing production jar {path}. Run without --skip-build.")
    with zipfile.ZipFile(path) as jar:
        parity.require(jar.testzip() is None, f"{path}: corrupt archive")
        parity.require("fabric.mod.json" in jar.namelist(), f"{path}: missing Fabric descriptor")
        meta = json.loads(jar.read("fabric.mod.json"))
        parity.require((meta["id"], meta["version"]) == (source["id"], version),
                       f"{path}: expected {source['id']} {version}")
        parity.require("META-INF/mods.toml" not in jar.namelist(), f"{path}: contains a Forge descriptor")
        parity.require(meta.get("entrypoints") == source["entrypoints"], f"{path}: unexpected entrypoints")
        parity.check_entrypoints(jar, meta, label=path.name)
        parity.check_mixin_refmaps(jar, fabric_mod=meta, label=path.name, markers=parity.FABRIC_REFMAP_MARKERS)
        parity.check_depends_floor(meta, build, label=path.name)
        parity.check_access_widener(None, jar, meta, label=path.name)
        parity.check_nested_libraries(None, jar, meta, nested)
        parity.check_gametests((jar,), *src.glob("gametest*/java"), class_substrings=("gametest",))
        parity.check_gametest_fixtures((jar,), src)
        check_assets(jar, shared / "resources", descriptor.parent)


def dependencies(directory):
    """Select only the two required libraries and preserve their original JAR contents."""
    if directory is None:
        cache = ROOT / ".local/gradle/caches/modules-2/files-2.1"
        candidates = []
        for mod_id, version in EXTERNAL.items():
            group, artifact = parity.DEPENDENCY_COORDINATES[mod_id].split(":")
            candidates.extend((cache / group / artifact / version).glob(f"*/{artifact}-{version}.jar"))
    else:
        candidates = directory.glob("*.jar")
    found = {}
    for path in candidates:
        with zipfile.ZipFile(path) as jar:
            if "fabric.mod.json" not in jar.namelist():
                continue
            meta = json.loads(jar.read("fabric.mod.json"), strict=False)
            mod_id = meta["id"]
            if mod_id in EXTERNAL and meta["version"] == EXTERNAL[mod_id]:
                parity.require(jar.testzip() is None, f"{path}: corrupt library")
                parity.require(mod_id not in found, f"Multiple copies of {mod_id} found. Use --deps with one copy.")
                found[mod_id] = path
    for mod_id, version in EXTERNAL.items():
        parity.require(mod_id in found, f"Missing {mod_id} {version}. Use --deps with both external Fabric jars.")
    return [found[mod_id] for mod_id in EXTERNAL]


def stage(output, deps):
    jars = []
    for port in ports.all_ports():
        for path, descriptor, version in artifacts(port):
            verify_jar(path, descriptor, version)
            jars.append(path)
    checked = jars + dependencies(deps)
    parity.require(len({p.name.casefold() for p in checked}) == len(checked), "Duplicate JAR filename")
    ports.reject_duplicate_mods(checked)
    unmet, conflicts, _ = ports.check_against_pack(checked, {}, environment=ENVIRONMENT)
    if unmet or conflicts:
        raise SystemExit("\n".join(unmet + conflicts))

    readme = """Mystcraft workspace development builds for Minecraft 1.19.2 and Java 17

Use Fabric Loader 0.16.14 or later. This ZIP includes the required libraries.
Keep only one copy of each in mods/.
  Fabric API 0.77.0+1.19.2     https://modrinth.com/mod/fabric-api
  Resourceful Config 1.0.20   https://modrinth.com/mod/resourceful-config

Extract this ZIP to a temporary folder. To check the JARs there, run
sha256sum -c SHA256SUMS (on macOS, shasum -a 256 -c SHA256SUMS).
Back up your worlds. With the game and server closed, move older copies of these
mods out of mods/ and copy the extracted .jar files into mods/ on both sides.
The full client reached a world with a 7 GiB Java heap (-Xmx7G) on Linux.
Allow additional memory for your operating system. A 3.5 GiB test stalled.
Fluid Physics is already bundled. MetalRender is optional on macOS and
conflicts with Sodium, so it is omitted.

Gridwright and ICBM use 128px sprites by default. Disable older texture
study packs to see the new art. The ICBM cloud shaders ship in the JAR.

Bright flash and camera motion
The 32-second cloud opens with a pulse of light. Seeing the flash can
leave a brief afterimage. The wave bends the view, lifts dust and kicks
the camera. When it reaches you, one of three distance mixes plays once.
Blocks controls the volume. Lower Particles for less cloud and wave detail.

Set Distortion Effects to zero to turn off the added scene lighting,
glare, afterimage, refraction, dust wash and shake. The cloud stays
bright. The wave remains visible and audible. Gameplay is unchanged.

For separate controls, add either or both of these to the client's JVM
arguments and restart the game.
  -Dicbm_port.flash=false        Disable added lighting and eye response.
  -Dicbm_port.cameraShake=false  Disable camera rotation only.

The packaging checks inspect the archives and declared dependencies. These
ports are works in progress. Try a fresh world before using an existing save.

Fabric API includes its Apache 2.0 license inside its JAR.
Resourceful Config carries the following notice from Team Resourceful
(https://github.com/Team-Resourceful/Resourceful-Config/blob/26.x/LICENSE.md).

""" + Path(__file__).with_name("LICENSE-Resourceful-Config.txt").read_text(encoding="utf-8")
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        archive = Path(tmp) / output.name
        ports.write_release_zip(archive, checked, readme)
        archive.replace(output)
    print(f"Wrote {output} ({len(jars)} gameplay JARs plus Fabric API and Resourceful Config).")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--skip-build", action="store_true", help="reuse jars already built from this checkout")
    parser.add_argument("--deps", type=Path, help="directory containing Fabric API and Resourceful Config "
                        "(defaults to the workspace Gradle cache)")
    parser.add_argument("--out", type=Path, default=ROOT / "build/mystcraft-fabric.zip", help="output zip path")
    args = parser.parse_args()
    if not args.skip_build:
        for port in ports.all_ports():
            project = f"mods/{port}" if port == "icbm_port" else f"mods/{port}/fabric"
            ports.gradle("-p", project, "build")
    try:
        stage(args.out, args.deps)
    except (OSError, KeyError, ValueError, zipfile.BadZipFile) as error:
        raise SystemExit(f"Cannot package the Fabric ports: {error}") from error


if __name__ == "__main__":
    main()
