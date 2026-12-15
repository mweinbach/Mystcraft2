# Workspace instructions

This repository is a collection of independent ports targeting Minecraft 1.19.2.
Use Java 17 and the checked-in Gradle wrapper. Do not upgrade Minecraft as part of a port.

**Fabric only.** Every port in this workspace is a Fabric mod; Forge support was removed. Do not add
Forge source sets, builds, descriptors or adapters. Ports whose upstream was a Forge mod still carry
upstream code in `src/main`, rewritten onto Fabric APIs, vanilla or port-owned hooks; no port keeps a
`ports.<mod>.lib` Forge API layer or a build-time source rewrite. New code uses Fabric APIs directly. Tekxit 4 runs on Fabric Loader.

Ports use Loader 0.16.14 and Fabric API 0.77.0+1.19.2 in independent Loom builds: `mods/<mod>/fabric`
for ports that keep upstream's `src/main` + `src/fabric` layout, otherwise `mods/<mod>` (such as
`mods/icbm_port`). The root Gradle build includes the ports that build in `mods/<mod>`.

- Read the target mod's README, `port.properties`, and upstream attribution.
- Keep mod-specific work under `mods/<mod-id>`. Each port configures Loom in its
  own build; individual dependency declarations belong in that `build.gradle`.
- Run `./scripts/setup.sh` if needed, then use `./scripts/gradle.sh` in this cloud
  environment so Java and proxy trust are configured.
- Each `mods/<mod>/fabric` port's gate is `mods/<mod>/scripts/check_jar.py`; use the
  shared `scripts/jar_checks.py` helpers for the common artifact checks instead of
  copying them between ports. Every gate runs `assert_built`, `check_descriptor`
  with the license, `check_fabric_jar` (the jar's mixin refmaps in that same jar,
  entrypoint classes, `depends` floors against the build, access widener with at
  least one entry, nested libraries, GameTest fixtures) for every jar it owns,
  `check_no_forge`, `check_gametests` and `check_registered_gametests` (every
  `@GameTest` in `src/gametestCommon` is registered). The gates run on Python 3.9+;
  CI uses 3.12.
- Validate metadata with `python3 scripts/ports.py check`. For tooling changes,
  run `python3 -m unittest discover -s scripts/tests -v`. Build the affected port;
  build all ports for shared changes.
  Run ICBM's server tests with `./scripts/gradle.sh :icbm_port:runGametest -PwithItemAlchemy -PwithProjectE`
  and `./scripts/gradle.sh :icbm_port:runMaterialGametest`, plus
  `./scripts/gradle.sh :icbm_port:runGametest -PwithEmi -PwithJei -PwithRei` and
  `python3 -m unittest discover -s mods/icbm_port/tools/tests -v`.
- Each task already has an isolated environment. Use the existing checkout;
  do not create a worktree unless requested.
- Do not describe a scaffold as a working gameplay port. Keep status, provenance,
  and known gaps current. Preserve upstream licenses and attribution.
- Do not accept the Minecraft EULA on the user's behalf.

## Mystcraft

Gameplay, registry definitions, recipes, assets and destination NBT live under
`mods/mystcraft/src/main`; Fabric adapters in `src/fabric`, and the Loom build in
`mods/mystcraft/fabric`. After Mystcraft changes, run:

- `./scripts/gradle.sh -p mods/mystcraft/fabric build`
- `python3 mods/mystcraft/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/mystcraft/fabric runGametest -PwithItemAlchemy -PwithProjectE`
- `./scripts/gradle.sh -p mods/mystcraft/fabric runSmokeGametest -PenableSmokeTests`

Keep classic 1.12 parity gaps explicit in `mods/mystcraft/PARITY.md`.

## JurassiCraft

JurassiCraft follows the same layout: gameplay, registries, recipes, loot,
worldgen, assets and NBT live in `mods/jurassicraft/src/main`; Fabric adapters in
`src/fabric`, and the Loom build in `mods/jurassicraft/fabric`. Code in `src/main`
reaches loader services through `Platform`/`ClientPlatform`. Record gaps against
upstream 1.12.2 in `mods/jurassicraft/PARITY.md`. GameTests and their fixtures live
in `src/gametestCommon` and `src/gametestFabric` and must stay out of production
JARs. The Fabric mixin package may contain only mixins.
After JurassiCraft changes, run:

- `./scripts/gradle.sh -p mods/jurassicraft/fabric build`
- `python3 mods/jurassicraft/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `python3 -m unittest discover -s mods/jurassicraft/tools/tests`
- `./scripts/gradle.sh -p mods/jurassicraft/fabric runGametest -PwithJade -PwithEmi -PwithItemAlchemy -PwithProjectE`

## Advanced Genetics

Advanced Genetics uses the same layout: gameplay, registries, recipes, assets and
data live in `mods/advancedgenetics/src/main`; Fabric adapters in `src/fabric`, and
the Loom build in `mods/advancedgenetics/fabric`. Code in `src/main` reaches loader
services through `Platform`. Gene hooks must fire where upstream's Forge events
fired. Record known gaps in `mods/advancedgenetics/PARITY.md`. Shared GameTests live
in `src/gametestCommon` and run through the Fabric `TestPlatform`.
They must stay out of production JARs. Mixin packages may contain only mixins.
After Advanced Genetics changes, run:

- `./scripts/gradle.sh -p mods/advancedgenetics/fabric build`
- `python3 mods/advancedgenetics/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/advancedgenetics/fabric runGametest -PwithItemAlchemy -PwithProjectE`

## AgriCraft

AgriCraft (`mods/agricraft`) is a backport of upstream AgriCraft's `1.20.1` branch
(4.0.6, MIT) with upstream's packages and mod id. Upstream's `common/` module is
`src/main` and `fabric/` is `src/fabric` (upstream's `forge/` module is not ported);
the Loom build is `mods/agricraft/fabric`. Keep upstream code, assets and data; record every 1.19.2
change and gap in `mods/agricraft/PARITY.md` and provenance in `NOTICE.md`. Plants,
weeds, soils, mutations and fertilizers load through `AgriDataRegistries` (no
datapack registries on 1.19.2). Shared GameTests live in `src/gametestCommon`, run by
the `fabric-gametest` entrypoints, and stay out of production JARs. The mixin package may contain only mixins. After AgriCraft
changes, run:

- `./scripts/gradle.sh -p mods/agricraft/fabric build`
- `python3 mods/agricraft/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/agricraft/fabric runGametest -PwithItemAlchemy -PwithProjectE`
- `./scripts/gradle.sh -p mods/agricraft/fabric runGametest -PwithEmi -PwithJei -PwithRei -PwithJade -PwithWthit`

## Gridwright

Gridwright (`mods/gridwright`) is a clean-room, Extra Utilities 2–style mod. Never
read, copy, translate or paraphrase Extra Utilities 2 code, art, sounds or lang
files (all rights reserved), nor unlicensed rewrites of it; work only from public
behaviour descriptions and record sources in `mods/gridwright/NOTICE.md`. It uses
the same layout as Advanced Genetics: code in `src/main` reaches loader services
through `Platform`; Fabric adapters in `src/fabric`, the Loom build in
`mods/gridwright/fabric`. Shared GameTests live in `src/gametestCommon`. Grid Power
stays separate from Team Reborn Energy except through a deliberate converter block. After Gridwright changes, run:

- `./scripts/gradle.sh -p mods/gridwright/fabric build`
- `python3 mods/gridwright/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/gridwright/fabric runGametest -PwithItemAlchemy -PwithProjectE`
- `./scripts/gradle.sh -p mods/gridwright/fabric runGametest -PwithEmi -PwithJei -PwithRei`

## BuildCraft

BuildCraft uses the same layout: gameplay, registries, recipes, assets and EMC
data in `mods/buildcraft/src/main`; Fabric adapters in `src/fabric`, and the Loom
build in `mods/buildcraft/fabric`. Power crosses blocks only as Team Reborn Energy
at 1 MJ = 10 units; items and fluids use the Fabric Transfer API. Shared GameTest
bodies live in `src/gametestCommon/.../BCTests.java`. Keep upstream gaps in `mods/buildcraft/docs/PARITY.md`. After
BuildCraft changes, run:

- `./scripts/gradle.sh -p mods/buildcraft/fabric build`
- `python3 mods/buildcraft/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/buildcraft/fabric runGametest -PwithItemAlchemy -PwithProjectE`

## Mekanism

Mekanism uses the same layout: upstream's gameplay, registries, recipes, assets and
EMC data in `mods/mekanism/src/main`; Fabric adapters in `src/fabric`, and the Loom
build in `mods/mekanism/fabric`. The shared sources compile as checked in (no Forge
API layer or source rewrite); Forge hooks without a Fabric API or vanilla equivalent are
Mekanism-owned Fabric events or `IMek*` injected interfaces in `src/fabric`. Injected
methods that Porting Lib also adds to vanilla classes are named `mekanism$<name>`
(`mods/mekanism/parity/20-porting-lib.md`); the `build` fails if a new one clashes.
After Mekanism changes, run:

- `./scripts/gradle.sh -p mods/mekanism/fabric build`
- `python3 mods/mekanism/scripts/check_jar.py`
- `python3 mods/mekanism/scripts/generate_fabric_tags.py --check`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/mekanism/fabric runGametest -PwithItemAlchemy -PwithProjectE`
- `./scripts/gradle.sh -p mods/mekanism/fabric runGametest -PwithJade -PwithWthit -PwithComputerCraft -PwithJei -PwithTrinkets -PwithGender -PwithFluxNetworks`
- `./scripts/gradle.sh -p mods/mekanism/fabric runGametest -PwithPortingLib -PwithCraftTweaker`

## ProjectE

ProjectE (`mods/projecte`) is upstream sinkillerj/ProjectE `mc1.19.x` (PE1.1.0,
MIT) on Fabric, with mod id `projecte`. Use only the official repository; never
read or copy Fabricated Exchange or other remakes. It uses the Mekanism layout:
upstream sources in `src/main`, compiled as checked in (no Forge API layer or
source rewrite); entrypoints, mixins, slot inventories and the Trinkets replacement
in `src/fabric`; the Loom build in `mods/projecte/fabric`. Forge hooks without a
Fabric API or vanilla equivalent are ProjectE interfaces with names Forge does not
use (`IBlockBreakHook`, `IPlayerRemovalHook`, ...), asked by ProjectE's mixins.
Mixins must not `@Redirect` or `@Overwrite`, and wrapped calls run ProjectE hooks
only for objects implementing them, so ProjectE coexists with the Mekanism port and
Porting Lib.
Record upstream edits in `mods/projecte/UPSTREAM.md` and verification status in
`mods/projecte/PARITY.md`. After ProjectE changes, run:

- `./scripts/gradle.sh -p mods/projecte/fabric build` (includes `checkFabricClashes`)
- `python3 mods/projecte/scripts/check_jar.py`
- `python3 mods/projecte/scripts/generate_fabric_tags.py --check`
- `./scripts/gradle.sh -p mods/projecte/fabric runGametest`
- `./scripts/gradle.sh -p mods/projecte/fabric runGametest -PwithMekanism -PwithPortingLib -PwithTrinkets`

## Extreme Reactors

Extreme Reactors uses the same layout: Extreme Reactors 2's gameplay, assets and
data live in `mods/extremereactors/src/main`; Fabric adapters in `src/fabric`, and
the Loom build in `mods/extremereactors/fabric`. ZeroCore 2 is all rights reserved except its MIT
multiblock package: never read, copy or translate other ZeroCore 2 code or
assets, and implement what Extreme Reactors needs in `ports.extremereactors.corelib`
from its call sites, observable behavior and the vanilla and Fabric APIs.
Record changes to upstream files in `mods/extremereactors/UPSTREAM.md` and gaps
in `mods/extremereactors/PARITY.md`. Shared GameTest bodies live in
`src/gametestCommon/.../ExtremeReactorsGameTests.java` and every one must be
forwarded by the Fabric GameTest class. After Extreme Reactors changes, run:

- `./scripts/gradle.sh -p mods/extremereactors/fabric build`
- `python3 mods/extremereactors/scripts/check_jar.py`
- `python3 scripts/emc.py check`
- `./scripts/gradle.sh -p mods/extremereactors/fabric runGametest -PwithItemAlchemy -PwithProjectE`
- `./scripts/gradle.sh -p mods/extremereactors/fabric runGametest -PwithCompat -PwithMekanism`

## Fluid Physics support

`mods/fluidphysics` is a **library**, not a gameplay port. It gives modded fluids
the part of Forge's `FluidType` behaviour vanilla applies only to water and lava:
swimming, drowning, current pushing, the fall distance modifier, extinguishing,
boat support and path types. It has no jar gate. The Mystcraft, Extreme Reactors
and Mekanism builds consume it through `include(...)`. Keep its
limitations in `mods/fluidphysics/README.md` current and test it with:

- `./scripts/gradle.sh -p mods/fluidphysics build`
- `./scripts/gradle.sh -p mods/fluidphysics runGametest`

## MetalRender

`mods/metalrender` is a **clean-room**, MIT-licensed Fabric renderer that draws
terrain with Apple Metal and composites it into Minecraft's OpenGL frame through
`IOSurface`. `https://github.com/webblepebbles/MetalRender` is a feature reference
only: never copy its code, shaders or assets. The mod must stay inactive (vanilla
OpenGL terrain) on Linux, Windows and dedicated servers. The committed natives in
`src/main/resources/natives/macos/` are rebuilt by `compileNative` on macOS; commit
them whenever `src/main/native` changes. Keep the verified/unverified lists in
`mods/metalrender/README.md` current and test with:

- `./scripts/gradle.sh -p mods/metalrender build` (JUnit, JNI hardware tests and `nativeSelfTest` on macOS)
- `./scripts/gradle.sh -p mods/metalrender runGametest`
- `./scripts/gradle.sh -p mods/metalrender runAutotestClient` (macOS, opens a game window; writes `build/autotest-client/autotest/report.txt`)

## Thermal Series

Thermal (`mods/thermal`) is Team CoFH's CoFH Core, Thermal Core, Foundation, Expansion, Innovation,
Cultivation and Locomotion (`1.19.x` branches) plus Thermal Dynamics 1.12 (`cofh.thermaldynamics`) in one native Fabric jar, mod id `thermal`, ported with Team CoFH's permission
under their "Don't Be A Jerk" license (`mods/thermal/NOTICE.md`). Upstream sources and assets live in
`src/main`; Fabric-only descriptors and generated tag bridges in `src/fabric/resources`; the Loom
build in `mods/thermal/fabric`. There is no Forge emulation layer: energy is Team Reborn Energy,
items and fluids the Fabric Transfer API. Record upstream edits in `mods/thermal/UPSTREAM.md` and gaps
in `mods/thermal/PARITY.md`. The jar also carries the CoFH add-ons Ensorcellation, Archer's Paradox, Tools
Complement, Redstone Arsenal and Thermal Integration (provenance and the permission caveat in `NOTICE.md`).
After Thermal changes, run:

- `./scripts/gradle.sh -p mods/thermal/fabric build`
- `python3 mods/thermal/scripts/check_jar.py`
- `python3 mods/thermal/scripts/convert_conditions.py --check`
- `python3 mods/thermal/scripts/generate_fabric_tags.py --check`
- `python3 mods/thermal/scripts/generate_render_layers.py --check`
- `python3 mods/thermal/scripts/generate_tag_translations.py --check`
- `python3 mods/thermal/scripts/generate_legacy_recipes.py --check`
- `./scripts/gradle.sh -p mods/thermal/fabric runGametest`
- `./scripts/gradle.sh -p mods/thermal/fabric runGametest -PwithEmi -PwithPatchouli`
