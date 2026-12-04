# Mystcraft Fabric installation checks

Tested on Minecraft 1.19.2 with Java 17, Fabric Loader 0.16.14, Fabric API
0.77.0+1.19.2 and Resourceful Config 1.0.20. See the
[installation instructions](../README.md#install-the-workspace-ports-together).
These are development builds. Back up existing worlds and try a separate instance first.

## Updating from the earlier 128px build

Replace the ICBM JAR on the client and server. The other 14 JARs match the
previous 128px pack byte for byte. The filename is unchanged. The updated
archive includes the cloud shaders, three sound mixes and the controls below.

## Updating from the 32px build

Only the Gridwright and ICBM JARs changed. Their filenames stayed the same.
Replacing those two files in the earlier installation reproduces all 15
JARs in the current ZIP byte for byte. Update both client and server. Disable
any resource pack that overrides the new art. The 145 Gridwright sprites and
97 ICBM block, item and entity sprites use 128×128 frames by default. Models
that reference Minecraft textures still use the active vanilla resource pack.

## Client

The Linux Minecraft client joined an integrated world with the same 15 JARs
as the ZIP, saved it and exited cleanly. A 3.5 GiB heap stalled during loading.
A 7 GiB heap worked with software OpenGL. Hardware requirements can vary.

- The [Gridwright lineup](../mods/gridwright/docs/installed-blocks.png)
  shows the mills, panels, machines and portal. Two captures showed the
  lit generator and portal changing frames. The mill rotors stay still.
  A [close-up](../mods/icbm_port/docs/images/casings-in-game.png) shows the
  ICBM casings beside Gridwright machines. Minecraft loaded the 4096×4096
  block atlas without texture or model warnings for either mod.
- The [mushroom cloud](../mods/icbm_port/docs/images/mushroom-cloud.png)
  appeared over the loaded forest after a test fixture sent the normal
  visual event. The [wave](../mods/icbm_port/docs/images/shockwave.png)
  crossed the camera just before the view shook. This check left terrain
  intact. See the [ICBM client checks](../mods/icbm_port/docs/VALIDATION.md).

### ICBM client settings

**The cloud opens with a bright flash.** The [bundled shaders](../mods/icbm_port/docs/ASSET_PROVENANCE.md#mushroom-cloud)
draw a 32-second cloud and a single pulse of light across the scene. Looking
at the flash can leave a short afterimage that stays in place as you turn.
The wave bends the view along its rim. At the crossing, the camera kicks
for up to 1.3 seconds and dust briefly washes across the view near the ground.
Combined rotation stays below 3.5°. Player movement, aim and gameplay are unchanged.

- Set **Distortion Effects** to zero to skip the added scene effects and shake.
  The cloud itself stays bright. The wave remains visible and audible.
- To disable just the added lighting, glare and eye response, use
  `-Dicbm_port.flash=false`. To disable only camera rotation, use
  `-Dicbm_port.cameraShake=false`. Add either or both to the client's JVM
  arguments and restart.
- Lower **Particles** for less cloud and wave detail. Minimal omits embers,
  tumbling grit and trailing dust curls.
- **Blocks** controls the [cloud sound](../mods/icbm_port/docs/CLOUD_AUDIO.md).
  Each cloud plays one of three original mixes when the front reaches the
  camera. Moving changes the arrival time and can change which mix plays.

## Combined server

A temporary Fabric GameTest loaded the production JARs together in one world.
It checked that each gameplay namespace registered items and recipes, all
three ICBM cloud sound events registered and Fabric loaded the nested
Fluid Physics library. The server passed, saved the
world and stopped. The SHA-256 digests of all 15 installation JARs matched
the copies used in that run. The test fixture stays outside the ZIP.

| Gameplay namespace | Items | Recipes |
| --- | ---: | ---: |
| advancedgenetics | 94 | 54 |
| agricraft | 25 | 24 |
| bigreactors | 113 | 141 |
| buildcraft | 230 | 243 |
| gridwright | 95 | 119 |
| icbm_port | 142 | 144 |
| jurassicraft | 626 | 180 |
| mekanism | 379 | 1,456 |
| mekanismadditions | 295 | 1,060 |
| mekanismgenerators | 33 | 35 |
| mekanismtools | 72 | 87 |
| mystcraft | 25 | 12 |
| projecte | 107 | 148 |
| **Total** | **2,236** | **3,703** |

These counts show what registered in this configuration. Optional mods and
datapacks can change the counts. They do not establish that every recipe is
reachable in survival.

## Mystcraft Age across a restart

Two dedicated server processes opened the same test save with the 15 installation
JARs. The first generated an Age from a descriptive book, placed blocks from 12
gameplay namespaces and stored seven ICBM reinforced concrete items in a Gridwright
resonator. After a clean shutdown the second process found the Age, all 12 blocks
and the complete inventory stack before activating the book again. The book
retained its Age identifier, dimension, seed and pages.

In both runs the Mystcraft portal transfer service moved a Mekanism Tools bronze
pickaxe into the Age and back with the same item entity identifier. This covers
item transfer and saved state.

The lighting and sound build also opened private copies of three earlier
test worlds from the 32px pack, the first 128px pack and the first volumetric
cloud pack. All three retained their original Age identifiers. The same checks passed for the book, all
12 blocks, the resonator inventory and the pickaxe round trip. Player
controls, operation of every machine and migration of other worlds need
separate checks.

## Individual Fabric checks

The builds passed 470 JUnit cases across the workspace. Two macOS-specific
cases were skipped on Linux. The tooling suite passed 181 tests and the ICBM
asset tools passed 19. The ICBM resource audit checked 677 JSON files, 1,903
references and 98 textures. Gridwright's texture generator reproduced the
installed art.

The server GameTests below use each project's own development fixtures.
The 128px update rebuilt and retested Gridwright and ICBM. The cloud,
lighting and sound updates reran the ICBM suites. Results for unchanged
projects come from the earlier workspace run.
Gridwright and ICBM each ran twice, once with Item Alchemy and ProjectE and
once with EMI, JEI and REI. Each row gives the number of cases in a single run.

| Project | Passed |
| --- | ---: |
| Advanced Genetics | 42 |
| AgriCraft | 44 |
| BuildCraft | 176 |
| Extreme Reactors | 31 |
| Fluid Physics | 25 |
| Gridwright | 167 |
| ICBM | 215 |
| JurassiCraft | 264 |
| Mekanism | 275 |
| MetalRender (optional) | 2 |
| Mystcraft | 14 |
| ProjectE | 63 |

ICBM also passed a separate test that reloads material tags five times. Its
optional performance benchmark was disabled. Counting that reload test and
both configurations of Gridwright and ICBM gives **1,701 Fabric GameTest
passes**. This count excludes the temporary combined tests above.

Gridwright separately passed all 167 server cases on Forge with ProjectE
and again with the recipe viewers. The [loader comparison](../mods/gridwright/docs/PARITY.md)
also checked the shared resources. The installation ZIP is Fabric-only.

## Material exchanges

The first combined run exposed a 384 EMC gain when Mekanism exchanged sulfur
dust for ICBM dust. ICBM now loads a small ProjectE data pack when Mekanism
is present. A second GameTest ran two Oredictionificators and checked the
actual stacks and both buy and sell prices. One sulfur dust exchanged for one
at 192 EMC, and one steel ingot exchanged for one at 261 EMC. Neither exchange
gained EMC. ICBM alone retains its 576 EMC sulfur price. Optional Item Alchemy
has its own table and needs [separate configuration](emc.md) with Mekanism.

## Build and installation limits

- All 12 workspace projects built on Fabric. The combined server also passed
  with optional MetalRender installed. Its renderer stays inactive on Linux.
  It conflicts with Sodium, requires macOS for hardware testing and is omitted
  from the ZIP.
- Some development Maven hosts returned HTTP 403 here. The builds used a local
  mirror of the matching official releases, including the full Fabric REI JAR
  for its compile-time APIs. The ZIP does not require a recipe viewer.
- The [EMC checks](emc.md) passed. ProjectE also logs warnings while comparing
  intermediate tag values. Its default vanilla conversions still allow small
  gains through rounding, including nugget crafting. Economy balance and key
  bindings may need attention on a shared server.
- ProjectE could not fetch its optional list for the High Alchemist greeting in
  this environment. Startup and world saving succeeded. Several mods also log
  missing legacy data fixers. Keep a backup before trying a different world.
- Minecraft reported 12 unresolved references while reading AgriCraft crop
  templates. All 392 base crop models that use those templates supply the
  corresponding textures, and the referenced PNGs exist. Optional crop packs
  were outside this check.
- The checks cover a plain Fabric installation. Other modpacks, shader packs,
  long multiplayer sessions and upgrades of existing saves need separate testing.
