# Minecraft 1.19.2 ports

A workspace for bringing older Minecraft mods to **Minecraft 1.19.2**.
Each port lives in `mods/<mod-id>` and produces its own JAR. **Fabric is the primary loader for
every port**; Forge variants are optional and kept where they are cheap. Fabric builds are independent
Loom builds (Fabric Loader 0.16.14, Fabric API 0.77.0+1.19.2). The root Gradle build compiles the
Forge variants and pins Java 17, Forge 43.5.0, ForgeGradle 6.0.54, and Gradle 8.8.

| Port | Status | Notes |
| --- | --- | --- |
| [Mystcraft](mods/mystcraft/) | In progress | Fabric + Forge development port with linking, descriptive books, generated Ages, writing, portals and an in-game Agewriter's Guide. Full classic parity remains in progress. |
| [ICBM](mods/icbm_port/) | In progress | Fabric alpha: staged payloads, persistent flight/exposure, energy, delivery, defenses, radar/radio, screens, 128×128 payload art, a volumetric mushroom cloud, a traveling wave and optional EMI, JEI and REI. |
| [Fluid Physics](mods/fluidphysics/) | In progress | Fabric-only library that gives registered modded fluids Forge `FluidType`-style swimming, drowning, pushing, fall distance, boating and path types. Bundled by Mystcraft, Extreme Reactors and Mekanism Fabric. |
| [MetalRender](mods/metalrender/) | In progress | Clean-room Fabric renderer that draws terrain with Apple Metal (Metal 4, Metal 3 mesh shaders or Compute+ICB, plus optional MetalFX upscaling) on macOS clients. Replaces Sodium on macOS. Inactive on other systems and on servers. |
| [JurassiCraft](mods/jurassicraft/) | In progress | Fabric + Forge alpha with shared gameplay: fossils, dinosaurs, genetics, plants, laboratories, and park equipment. |
| [BuildCraft](mods/buildcraft/) | In progress | Fabric + Forge port of BuildCraft 8.0.x: engines, item/fluid/kinesis pipes, tank, pump, mining well, quarry, oil wells and the distiller/heat exchanger fuel chain, with Team Reborn Energy/Forge Energy at 1 MJ = 10 units. |
| [Advanced Genetics](mods/advancedgenetics/) | In progress | Fabric + Forge port of the 1.0.3 release with shared gameplay: all genes, six machines, Team Reborn Energy or Forge Energy, and server GameTests on both loaders. Survival and multiplayer play-testing remain. |
| [Extreme Reactors](mods/extremereactors/) | In progress | Fabric + Forge alpha of Extreme Reactors 2 with shared gameplay: reactors, turbines, reprocessor and fluidizer with the upstream simulation and screens, Team Reborn Energy/Forge Energy, ComputerCraft, JEI, EMI, Patchouli and Mekanism integrations, and server GameTests on both loaders. |
| [Mekanism](mods/mekanism/) | In progress | Fabric + Forge port of Mekanism 10.3.9 (core, Generators, Tools and Additions) from upstream MIT sources with shared gameplay, Jade/WTHIT/TOP, JEI, ComputerCraft, CraftTweaker, Trinkets/Curios, Flux Networks and server GameTests on both loaders. |
| [Gridwright](mods/gridwright/) | In progress | Clean-room, Extra Utilities 2–style Fabric mod (Forge optional) (no upstream code or art): player/team Grid Power with its producers and fifteen fuel generators making Team Reborn Energy or Forge Energy, the resonator, transfer nodes and pipes, quantum and ender quarries, mechanical miner/user/crafter, utility items and wards, a chunk loading ward and the Deep Dark dimension, with server GameTests on both loaders. Includes [128×128 art and compact mills](mods/gridwright/docs/texture-plan.md). Machine screens still need client review. |
| [ProjectE](mods/projecte/) | In progress | Fabric + Forge port of ProjectE 1.1.0 from upstream's own MIT sources, mod id `projecte`. Every upstream item and mechanic passes server GameTests on both loaders: the EMC mapper and transmutation, collectors, condensers and the chest, matter tools and armour, rings, amulets, the pedestal, explosives and fuels. The Fabric jar boots in the Tekxit 4 client and server, with and without Item Alchemy, and opens its screens there. Every Fabric port's CI GameTests audit its live ProjectE EMC. |
| [AgriCraft](mods/agricraft/) | In progress | Fabric + Forge backport of AgriCraft 4.0.6 (upstream code, assets and data): crop sticks, plant genetics and the six stats, cross-breeding and JSON mutations, weeds, the seed analyzer and journal, farming tools and data-driven plants and soils, plus irrigation (tanks, channels, valves, sprinklers) ported from AgriCraft 3, EMI, JEI and REI recipe pages, Jade/WTHIT tooltips, config screens and Botania hooks, with server GameTests on both loaders. Client screens are not yet play-tested. |

Mystcraft, JurassiCraft, BuildCraft, Advanced Genetics, Extreme Reactors, Gridwright, Mekanism, ProjectE and AgriCraft
support Fabric and Forge;
ICBM, Fluid Physics and MetalRender target Fabric. Install the variant matching your game loader;
a mod's Forge and Fabric JARs cannot be installed together.

## Install the workspace ports together

For a plain Minecraft 1.19.2 instance, use Java 17 and Fabric Loader 0.16.14 or later.
The full Linux client reached a world with a 7 GiB heap (`-Xmx7G`). A 3.5 GiB
test stalled. Leave memory for the operating system as well.
After setup, run `python3 scripts/mystcraft_pack.py` to build the gameplay ports and write
`build/mystcraft-fabric.zip`. The command checks declared dependencies and compares packaged
art, data and built-in packs with the checkout. It takes the two required libraries from the workspace Gradle cache.
Use `--deps DIR` to point to your own copies and `--skip-build` to reuse a current build.

Back up your saves, close the game and server, and move older copies out of `mods/`.
Extract the ZIP and copy the 15 JARs into `mods/` on every client and the server. The ZIP
contains 13 gameplay JARs, including Mystcraft, Gridwright, ICBM and all four Mekanism modules,
plus [Fabric API 0.77.0+1.19.2](https://modrinth.com/mod/fabric-api) and
[Resourceful Config 1.0.20](https://modrinth.com/mod/resourceful-config). Keep one copy of
each library. Fluid Physics is bundled. The optional macOS renderer MetalRender conflicts
with Sodium and stays separate. The ZIP includes checksums. Try a fresh world first, since
these are development builds and other installed mods can affect compatibility. See the
[combined Fabric test results](docs/mystcraft-fabric-testing.md). For Tekxit 4, see the
[pack-specific checks and installation notes](docs/tekxit4-testing.md).

**ICBM has a bright flash and brief camera motion.** Set **Distortion Effects** to zero
to disable the added scene effects and shake. The cloud stays bright and the traveling
wave remains visible. To disable just the added light and eye response, use
`-Dicbm_port.flash=false`. To disable only shake, use `-Dicbm_port.cameraShake=false`.
Add either or both to the client's JVM arguments and restart. **Particles** controls detail
and **Blocks** controls the sound that arrives with the wave. See the
[ICBM client settings](mods/icbm_port/README.md#mushroom-cloud-and-motion-settings).

## Get started

On Linux, install the workspace JDK and prepare the build:

```sh
./scripts/setup.sh
./scripts/gradle.sh build
```

Setup needs Python 3, curl, and tar. It uses a system JDK 17 if installed, or
downloads Eclipse Temurin 17 and verifies the vendor-provided SHA-256 before
extracting it into the ignored `.local/` directory. A working Java 17
installation can also be supplied through `JAVA_HOME`. The first Forge build
downloads and prepares Minecraft and can take several minutes.

On Windows, install JDK 17, set `JAVA_HOME`, and use `gradlew.bat` in place of
`./scripts/gradle.sh`. On macOS, use an installed JDK 17 with `./gradlew`.

```sh
python3 scripts/ports.py list
./scripts/gradle.sh -p mods/mystcraft/fabric build
./scripts/gradle.sh :mystcraft:build
./scripts/gradle.sh :mystcraft:runClient
./scripts/gradle.sh :mystcraft:runServer
./scripts/gradle.sh :mystcraft:runData
./scripts/gradle.sh :icbm_port:build
./scripts/gradle.sh :icbm_port:runGametest
./scripts/gradle.sh :icbm_port:runClient
./scripts/gradle.sh -p mods/fluidphysics build
./scripts/gradle.sh -p mods/fluidphysics test
./scripts/gradle.sh -p mods/fluidphysics runGametest
./scripts/gradle.sh -p mods/metalrender build
./scripts/gradle.sh -p mods/metalrender runGametest
./scripts/gradle.sh -p mods/metalrender runAutotestClient
./scripts/gradle.sh -p mods/jurassicraft/fabric build
./scripts/gradle.sh :jurassicraft:build
./scripts/gradle.sh -p mods/jurassicraft/fabric runGametest -PwithJade -PwithEmi
./scripts/gradle.sh :jurassicraft:runGameTestServer
./scripts/gradle.sh -p mods/buildcraft/fabric build
./scripts/gradle.sh :buildcraft:build
./scripts/gradle.sh -p mods/buildcraft/fabric runGametest
./scripts/gradle.sh :buildcraft:runGameTestServer
./scripts/gradle.sh -p mods/advancedgenetics/fabric build
./scripts/gradle.sh :advancedgenetics:build
./scripts/gradle.sh -p mods/advancedgenetics/fabric runGametest
./scripts/gradle.sh :advancedgenetics:runGameTestServer
./scripts/gradle.sh -p mods/extremereactors/fabric build
./scripts/gradle.sh :extremereactors:build
./scripts/gradle.sh -p mods/extremereactors/fabric runGametest
./scripts/gradle.sh :extremereactors:runGameTestServer
./scripts/gradle.sh -p mods/mekanism/fabric build
./scripts/gradle.sh :mekanism:build
./scripts/gradle.sh -p mods/mekanism/fabric runGametest
./scripts/gradle.sh :mekanism:runGameTestServer
./scripts/gradle.sh -p mods/gridwright/fabric build
./scripts/gradle.sh :gridwright:build
./scripts/gradle.sh -p mods/gridwright/fabric runGametest
./scripts/gradle.sh :gridwright:runGameTestServer
./scripts/gradle.sh -p mods/projecte/fabric build
./scripts/gradle.sh :projecte:build
./scripts/gradle.sh -p mods/projecte/fabric runGametest
./scripts/gradle.sh :projecte:runGameTestServer
./scripts/gradle.sh -p mods/agricraft/fabric build
./scripts/gradle.sh :agricraft:build
./scripts/gradle.sh -p mods/agricraft/fabric runGametest
./scripts/gradle.sh :agricraft:runGameTestServer
```

JARs land in `mods/<mod-id>/build/libs/`; Mystcraft, JurassiCraft, BuildCraft, Advanced Genetics, Extreme
Reactors, Gridwright, Mekanism, ProjectE and AgriCraft Fabric JARs
land in `mods/<mod-id>/fabric/build/libs/`. Fabric also requires Fabric API on server
and clients. Client, server, and data runs use
separate directories under that mod's `run/`. A graphical display is required
for the client. Read and accept the Minecraft EULA yourself before running a
server. Setup does not accept it for you.

## Add a port

```sh
python3 scripts/ports.py new examplemod --name 'Example mod' \
  --upstream https://github.com/owner/examplemod --license MIT
./scripts/gradle.sh -p mods/examplemod build
```

The command copies `templates/fabric-mod/` by default (matching the workspace's
Fabric-first policy), sets the package and metadata, and creates an independent
Loom build with `mod_loader=fabric`. Pass `--loader forge` to scaffold from
`templates/forge-mod/` instead. It does not download upstream code. Gradle
discovers projects from `mods/*/port.properties`; no root build edits are
needed.
Check the upstream license before importing source or assets, retain its notices
and license text in the port, and record the imported revision in `port.properties`.
See [the porting guide](docs/porting.md) and [contribution guide](CONTRIBUTING.md).
To give a port's items EMC values for ProjectE and Item Alchemy, follow
[docs/emc.md](docs/emc.md). For Claude Code cloud sessions, see
[docs/claude-cloud.md](docs/claude-cloud.md).

## Layout

```text
mods/                   One independently packaged project per port
templates/fabric-mod/   Default Fabric starter used by scripts/ports.py new
templates/forge-mod/    Optional Forge starter used by scripts/ports.py new --loader forge
gradle/forge-mod.gradle Shared Java, Forge, resources, and run configuration
scripts/                Setup, Gradle environment, and port management
docs/                   Porting and development instructions
```

`./scripts/gradle.sh build` builds the default variants of all ports. Build
the Fabric variants separately with the commands above. GitHub Actions runs
these checks in parallel, one job per port, plus a tooling job. The `build`
job keeps the existing check name and passes only when every port job passes:

- checks metadata, EMC coverage, Mekanism and ProjectE Fabric tag bridges, and
  the port-management, EMC, mixin, ICBM, and JurassiCraft tooling tests;
- builds Fluid Physics, MetalRender, ICBM, and both variants of Mystcraft,
  JurassiCraft, BuildCraft, Advanced Genetics, Extreme Reactors, Gridwright,
  Mekanism, ProjectE, and AgriCraft;
- verifies loader parity for each dual-loader port;
- runs the Fabric dedicated-server GameTests of Fluid Physics, MetalRender, and
  ICBM, plus the Fabric and Forge GameTest suites (and optional-integration runs)
  of Mystcraft, JurassiCraft, BuildCraft, Advanced Genetics, Extreme Reactors,
  Gridwright, Mekanism, ProjectE, and AgriCraft;
- audits all built JARs for Tekxit 4 / cross-port mixin collisions and unmapped
  superclass interface overrides, then uploads the resulting JARs.

Add mod-specific dependencies and tests to that port's `build.gradle` and source
tree.

## Origins and licensing

This repository started as a fork of [Mystcraft2](https://github.com/Mystcraft/Mystcraft2).
Its original README, license, and CLA workflow are preserved under `mods/mystcraft/`.
The upstream CLA workflow is archived rather than applied to unrelated ports.
The existing root [LGPLv3 license](LICENSE) remains in place. Imported code and
assets retain their upstream licenses; each port records its own licensing and
attribution. A folder in this collection does not imply an official upstream release.
