# Loader parity and upstream gaps

JurassiCraft 1.19.2 ships as one gameplay implementation with two thin loader
adapters. This file records how the former separate Forge and Fabric ports were
reconciled, which loader differences remain, and the known gaps against the
imported 1.12.2 baseline (revision `f7b194e`, see [UPSTREAM.md](UPSTREAM.md)).

## Layout

| Path | Contents |
| --- | --- |
| `src/main` | All gameplay, registry definitions, recipes, loot, worldgen, assets, lang and NBT formats. |
| `src/forge` | `ForgeMod`, `ForgePlatform`, `ForgeClient`, `ForgeConfigBackend`, the biome modifier, JEI, the client key-bind and server village/park mixins, `mods.toml` and the access transformer. |
| `src/fabric` | `FabricMod`, `FabricClientMod`, `FabricPlatform`, `FabricConfigBackend`, mixins, the OBJ model loader, EMI, `fabric.mod.json` and the access widener. |
| `src/gametestCommon`, `src/gametestForge`, `src/gametestFabric` | Development-only GameTest mods and fixtures; never packaged. |
| `fabric/` | The isolated Loom build; the root Gradle build produces the Forge JAR. |

Shared code reaches loader services only through `ports.jurassicraft.platform.Platform`
and `ClientPlatform`: registration, menus, networking, persistent entity data,
spawn eggs, record items, food properties, flammability, render layers, key
mappings, renderers and colors. Loader events call the shared handlers in
`JurassicEvents` and `JurassicClient`. Biome additions come from the single
tables in `WorldgenPlacements` and `NaturalSpawns`, which Forge applies through
one `jurassicraft:biome_additions` biome modifier and Fabric through
`BiomeModifications`.

`scripts/check_loader_parity.py` checks both built JARs: descriptor isolation, mod
ID and version, no references to the other loader, byte-identical shared
resources, no GameTest classes or structures, the Fabric and Forge mixin refmaps,
and matching access-transformer and access-widener entries.

## Reconciliations

The rule: where the two ports differed, keep the variant that matches upstream
1.12.2; where upstream does not settle it, keep the union of features.

### World generation

| Topic | Kept | Reason |
| --- | --- | --- |
| Dinosaur fossil ore density | Shared `jurassicraft:fossil_deposits` | One 32-attempt loop per overworld chunk, in upstream's order: a column in the chunk, Y in 0–63, the first strict time-period match, then a Y offset of −4..+3 (periods with no species still consume that offset). One registered species is chosen in `EntityHandler`'s HashMap order. The vein is the 1.12 `WorldGenMinable` of size 5 and replaces stone only. |
| Amber, ice shard, gypsum, nest, trackway, peat and plant decorations | Both (already identical) | Counts, vein sizes, heights and rarities match upstream. |
| Biome attachment | New shared `WorldgenPlacements` table | Replaces Forge's per-feature biome-modifier JSONs and Fabric's separate registration; the generation config is applied once in shared code. |
| Fossil-nest favored biomes | Union in `#jurassicraft:nest_favored` | Upstream favors MOUNTAIN, HILLS, MESA and SANDY. The tag lists mountains, hills, badlands, desert and beach, plus optional `#forge:is_sandy` and `#c:desert`. Forge's hard-coded `forge:is_sandy` check never matched on Fabric; listing desert and beach directly keeps upstream's SANDY scope on both loaders. |
| Plant fossils in coal | Shared late chunk scan | One in ten blocks in `jurassicraft:coal_ores` (vanilla coal ores plus optional `#forge:ores/coal` and `#c:coal_ores`) becomes a plant fossil. The feature runs in `top_layer_modification`, added on Forge's `AFTER_EVERYTHING` phase and Fabric's `POST_PROCESSING` phase, so coal from later decoration steps is included. Untagged ores are not replaced and do not consume this random. Upstream rolled that chance inside the coal vein generator; 1.19.2 has no single coal generator to wrap, so the roll is this scan. Coal added in that same final phase after JurassiCraft, or after biome decoration, is not scanned. |
| Peat biomes | New `#jurassicraft:swamps` | Swamp and mangrove swamp plus optional `#forge:is_swamp` and `#c:swamp`, matching upstream SWAMP on both loaders. |
| Moss and lilac biomes | Fabric tags | Built from vanilla biome tags and `#jurassicraft:swamps`, so they no longer depend on Forge-only tags. |

### Spawning

| Topic | Kept | Reason |
| --- | --- | --- |
| Natural dinosaur spawns | New shared `NaturalSpawns` with `#jurassicraft:spawns/<species>` tags | Replaces Forge's hard-coded biome modifier; same weights and groups on both loaders; disabled by default as upstream. |
| Natural goat spawns | Shared rule following the pig spawn list | Upstream copies pig spawns, so modded and datapack pig biomes work. |
| Attributes and spawn placements | Shared tables, loader sinks | No behavior change. |

### Vehicles

| Topic | Kept | Reason |
| --- | --- | --- |
| Step height | Fabric, 1.5 blocks | Upstream `stepHeight = 1.5F`; Forge used 1.0. |
| Rider heading follows turns | Fabric | Upstream adds the vehicle's rotation delta to passengers. |
| Run-over damage names, record drop when destroyed | Both (equivalent) | Match upstream. |
| Foliage destruction setting | Both | `destroyBlocks` in `jurassicraft-vehicles.toml` on Forge and `jurassicraft-vehicles.properties` on Fabric. |

### Dinosaurs

| Topic | Kept | Reason |
| --- | --- | --- |
| Melee attack pose | Shared species `ATTACKING` keyframes for the full imported duration | Upstream plays that pose from the attack timer. Vanilla `swingTime` is only the hit cue and no longer drives the model. |
| Juveniles follow food | Fabric's `TemptJuvenileDinosaurGoal` | Upstream `TemptNonAdultEntityAI` (under 50% grown); Forge lacked it. |
| Carcass on lethal damage | Both (equivalent) | Matches upstream when `allowCarcass` is on. |
| Birth near a forced pose or tranquilizer | Fabric | Same pause rules; the mother's eggs are found around her. |

### Blocks and items

| Topic | Kept | Reason |
| --- | --- | --- |
| Nest explosion drops | Fabric: only encased nests drop | Upstream `canDropFromExplosion` returns `encased`; Forge always dropped. |
| Hatched egg gender tooltip | Fabric | Upstream shows the gender line. |
| Releasing a gestated coelacanth onto water | Fabric (union) | Not in upstream; kept so the fish isn't released on land. |
| Skull display | Forge placement, sound and saved state, plus Fabric's tooltip | Forge matched upstream's clicked-face placement. Fabric's hidden `skull_display` item model was dropped because no such item is registered. |
| Fence climbing | Shared `FenceWireBlock.isLadder` | Overrides Forge's ladder hook by signature; Fabric's climb mixin calls the same method. |
| Flammability | Shared values, loader registry | `Platform.flammable` applies them through `FireBlock.setFlammable` on Forge (access transformer) and `FlammableBlockRegistry` on Fabric, so Fabric mods that query the registry see JurassiCraft wood. The Fabric widener no longer opens `setFlammable`. |
| Spawn eggs | Shared `DinosaurSpawnEgg` behavior | Forge uses `ForgeSpawnEggItem` (registry-safe supplier); Fabric uses `SpawnEggItem`. Sneak-use cycles gender on both. |
| Records | Both track lengths (4749, 1765, 2044 ticks) | Measured from the upstream audio. Forge takes a tick length and lazy sound; Fabric takes seconds, so its length is overridden in ticks. |
| Harvest levels | Forge tags | Amber and ice shards need iron, fossils and nests need stone, peat uses a shovel, as upstream. Fabric was missing the iron and shovel tags. |
| Axe-mineable blocks | Union | Both ports' wooden blocks. |

### Machines and menus

| Topic | Kept | Reason |
| --- | --- | --- |
| Machine inventories (DNA machines, combinator, cultivator, grinder, hatchery, bug crate, feeder, cleaning station) | Fabric's `WorldlyContainer` with per-face `canPlace`/`canTake` | One stable slot set and the same NBT on both loaders. The combinator keeps its slots across mode changes and filters by mode, instead of Forge's per-mode capability invalidation. Forge exposes the same container through `SidedInvWrapper`. |
| Block-entity visual sync | Fabric's `load()` path | Works on both loaders; Forge's extra `handleUpdateTag` was redundant. |
| Menu opening | Shared `Platform.openMenu` | The block position travels in the menu buffer on both loaders. |

### Loot, recipes and tags

| Topic | Kept | Reason |
| --- | --- | --- |
| Structure bonus loot (visitor centre, dining figures, digsites) | Fabric: named `jurassicraft_bonus` pools in the structure loot JSON | Forge's runtime append duplicated the JSON pools. Pools do not scale with `lootSpawnrate`, as upstream. |
| Village and structure chest injection | Shared `addTo(...)` with loader sinks | Same pools on both loaders. |
| Fossil blocks and wooden fence gates | `forge:` and `c:` tags | Upstream's fossil ore dictionary and the wooden gates are exposed as `forge:fossils` / `c:fossils` and `forge:fence_gates/wooden` / `c:wooden_fence_gates`, block and item tags alike. |
| Bonus chest and fishing loot | Built-in tables only | Forge's `LootTableLoadEvent` does not fire for a table a datapack replaced; Fabric's `LootTableEvents.MODIFY` adapter checks `LootTableSource.isBuiltin()` to match. |
| Iron nuggets, iron ingots, redstone, blue dyes | New `#jurassicraft:` tags | Successors of upstream ore-dictionary inputs: the vanilla item plus optional `#forge:` and `#c:` tags. Literal `minecraft:iron_ingot` stays where upstream used the item. |
| Fossil-nest replaceable blocks | Union | Both ports' stone, dirt and sand groups plus optional `forge` and `c` ore tags. |
| Water-bottle nucleotide recipe | Per loader | The NBT ingredient type is loader-specific (`forge:partial_nbt` and `fabric:nbt`). |
| DNA machine block models | Per loader | Forge's `forge:obj` loader and Fabric's `jurassicraft_obj` loader read the same OBJ and MTL files. Fabric also substitutes item models that parent those blocks, because a vanilla block model cannot parent that custom model. Both still use the block display transforms from `minecraft:block/block`. |

Machine motion follows the 1.12.2 renderers that were actually registered. The cleaning station uses the same spin-up and spin-down and sprays the original wash particles while it is cleaning. The DNA extractor and sequencer show the raw item model, and the sequencer bob uses the local player's age. Feeder lids and incubator eggs were already on the upstream timings. The embryonic machine adds the petri-dish cubes for slot 0 and the test-tube rack for slot 1, which is how the upstream properties were named. Combinator screens are drawn by the block entity because their texture offsets change in hybridizer mode. A placed calcification machine always shows the egg cubes: upstream treated an empty slot as present (`!= null`). The cultivator spin renderer exists upstream but its registration is commented out, so this port does not run it. The fossil grinder, synthesizer, and the remaining machine cubes have no motion in the snapshot; their Tabula files contain no animations.

### Structures and villages

| Topic | Kept | Reason |
| --- | --- | --- |
| Park murals and paintings | Fabric's `ParkHangingEntities` | Places hanging and other template entities in the anchor chunk after the walls. Forge's `HangingProcessor` relied on a Forge-only hook. |
| `#jurassicraft:park_structures` | Optional structure ids | Forge's create-world screen binds tags against the builtin registries while mod datapacks are already visible, before `visitor_centre` and `raptor_paddock` exist. Optional entries skip that pass and still resolve once the structures load. |
| Structure edge shapes | One-shot neighbour cascade, shape blocks only | Slices are placed without a neighbour update, because the next slice is not there yet. Vanilla `markPosForPostprocessing` updates each marked block once when the chunk is about to tick; that one update still sees the template shape of the wall above, and repeating it until it stops changing raises both arms and drops the post. The one-shot result is the placement cascade instead. When a chunk is post-processed during worldgen, or first loaded with no inhabited time, and every chunk of the piece is in memory, that cascade is replayed once. Template blocks are placed in order so a wall and a vine see the same neighbours, then every block that is not a fence, wall, vine, mushroom or lever is set back, and a chest's saved tag is loaded again. The loot table is cleared before the chest is removed, so it is not rolled and its items are not dropped. Entities are not placed. A broken fence stays air. The piece saves `EdgesSettled`, so a later load does not run it again. A chunk whose inhabited time is already above zero does not start the cascade and is not written. |
| Village pools and trades | Shared `VillagePools` and `VillageTrades` | Same digsites, geneticist and paleontologist trades on both loaders. Each village rolls upstream's 0-or-1 limit for the geneticist house and one shared 0-or-1 limit for every digsite. The digsite variant weights are 5:3:2 for types 3, 1 and 2, matching upstream's 50/30/20 roll. |
| Raptor paddock rarity | Shared `PaddockPlacement` | An eligible chunk succeeds when `nextInt(rarity) == 0`, with no minimum spacing. Upstream drew that roll from the chunk random shared with every other world generator; this port uses the vanilla salted structure random, so the same chunk can differ while the chance stays 1/N. |
| Visitor-centre search | Shared `VisitorPlacement` | Vanilla structure search only visits concentric rings and random-spread placements. The visitor centre is a random-spread placement whose every cell names its single seed-derived chunk, and world generation still accepts only that chunk. |
| Workstation POIs | Shared definitions | Fabric registers them through `PointOfInterestHelper`, which also maps the block states villagers look for. |
| Visitor-centre maps | Forge's `maps` package | Cartographers sell the map on both loaders. |
| Villager digsite memory | Shared logic, loader storage | Forge persistent data; Fabric stores the same tag under `JurassiCraftData` via a mixin. |

### Client and integrations

| Topic | Kept | Reason |
| --- | --- | --- |
| Seat keys, helicopter autopilot and rotation lock | Forge: Ctrl+1–9, Ctrl+A, Ctrl+D | Upstream defaults. Fabric's key API cannot require a modifier, so it defaults to keypad 1–9, Home and End. Seat chords are active only while riding and are not shown as conflicts; they were red before, because the vehicle context overlapped in-game play. Autopilot and rotation lock share the strafe keys. The controls screen hides that warning on both loaders when exactly one of the two bindings is vehicle-only. On Forge the three Ctrl bindings still share one riding context, so descend, autopilot and rotation lock stay gold against each other. |
| Record player key | Union: R | Upstream used only interaction; both ports added a key, now the same one. |
| Zoom and rotation keys | Both | Page Down/Page Up and Left/Right, as upstream. |
| Helicopter ascend and descend | Both: Space and Left Ctrl | Upstream's dedicated bindings. While the pilot holds one, that press does not also jump or sprint. Forge's key lookup gives a shared key to every binding whose context is active. Vanilla Fabric gives a key to one binding, so a client mixin on `KeyMapping.set`/`click` runs after vanilla (at the method tail, without cancelling) and delivers the event only to the vehicle-only bindings on that key, plus the ordinary binding vanilla would have chosen when a vehicle binding owns the key. Other bindings that share a key keep vanilla's single-owner behaviour. `KeyMapping.same` still compares the physical key, so that suppression stays in effect. The controls screen hides the red warning when exactly one of the two bindings is vehicle-only. Ascend is white. Descend stays gold next to autopilot and rotation lock, because Forge counts the Ctrl modifier as the Left Ctrl key and both bindings are vehicle-only. Left Ctrl is itself a modifier, so the Forge binding still counts as held while riding; Forge would otherwise ignore an unmodified key whose context does not overlap in-game play. |
| Journal | Forge: opens on the client | As upstream; Fabric used a server round trip. |
| Field guide | Union | Using it on a dinosaur sends the upstream inspection packet; empty-hand use opens the manual (port addition). |
| Configuration | Shared options, native files | Forge: `jurassicraft-common.toml`, `jurassicraft-vehicles.toml`, `jurassicraft-vehicle-client.toml`. Fabric: flat `jurassicraft-fabric.json` plus Java properties files `jurassicraft-vehicles.properties` and `jurassicraft-vehicle-client.properties`, with the same keys. Fabric's properties files were misnamed `.toml` up to 0.1.0-alpha.1; such a file is read once and kept as `.toml.migrated`. Both loaders add options missing from an existing file and use defaults for missing or invalid values. Forge reloads edited files through `ModConfigEvent.Reloading`; Fabric re-reads its files on `ServerLifecycleEvents.END_DATA_PACK_RELOAD` (`/reload`), and on a client also the client file. |
| Recipe viewers and tooltips | JEI on Forge, EMI on Fabric, Jade on both | Each viewer's plugin is loader-specific; Jade providers are shared. |
| Entity spawn data | Vanilla spawn packets | Forge's `IEntityAdditionalSpawnData` was unnecessary. |
| Creative tab label | Union | Both lang keys remain. |

## GameTests

Both loaders run in-world GameTests from development-only mods, and all required GameTests pass on both loaders
(`./scripts/gradle.sh :jurassicraft:runGameTestServer` and
`./scripts/gradle.sh -p mods/jurassicraft/fabric runGametest -PwithJade -PwithEmi`).
Their classes, structures and test-only data are excluded from the production JARs.
The same Forge suite passed again with `-PwithProjectE`, and the Fabric suite
passed again with `-PwithItemAlchemy`. Each EMC audit compared 626 items with
the live mod.

The vehicle record test and the dinosaur birth test failed intermittently. Vanilla
starts a test one tick after placing its structure, while newly forced chunks
load their entity sections asynchronously; until those chunks are entity-ticking,
`getEntitiesOfClass` misses entities spawned by the test. `GameTestEntityGate`
wraps every registered test body so it starts only after its structure's chunks
are loaded and entity-ticking. Assertion failures are rescheduled so they still
fail the test immediately. With the gate, Forge passed 15 consecutive full runs.

Tests changed while merging:

- Bonus-loot tests read the server loot tables, since the bonus pools now live in the JSON.
- Park structure tests expect entity-free template placement followed by `ParkHangingEntities`.
- The plant-fossil test also covers modded coal ores through the shared coal tag.
- Fossil tests replay the shared 32-attempt loop, including empty periods and the stone-only minable vein, and check that a chunk stays inside that budget.
- Plant-fossil tests replace tagged coal in chunk-scan order at one in ten, leave other ores, and require the feature after vanilla coal and `freeze_top_layer`.
- The combinator test checks the stable slot set and per-mode face filtering.
- The birth test searches for eggs around the mother, who may move while recovering.
- The goat, natural-spawn, village and loot tests call the real loader sinks and config.
- The Fabric coal test tags a stand-in block as `c:coal_ores` from the GameTest mod, since Fabric API 0.77 ships no such block tag, and checks that the shared coal tag picks it up.
- The ancient-tree layout reference moved to `src/gametestCommon` so both suites read it.
- The structure walk places the visitor centre in two rotations and the raptor paddock chunk by chunk, replays the neighbour cascade, and compares fences, walls, vines, mushrooms and levers with a one-shot placement. A mismatch in those blocks, or in visitor-centre loot, murals or paintings, fails the test. A broken boundary fence must stay broken when the neighbouring slice is post-processed, and a chest's loot table must be unchanged. The generated visitor centre's entrance must sit on the same ocean-floor column used at generation. Village differences are written out as notes.
- Wide murals are spawned only after their supporting wall is present on the worldgen region. `HangingEntity.survives()` reads the server level and deadlocks chunk generation, so it is not used there. Anchors already placed are saved on the structure piece, so reloading it does not spawn those murals again.
- Two mock players share helicopter and tour-rail seats, one feeder menu, one powered fence, and a mussaurus egg.
- Fabric Transfer inserts into the feeder, bug crate, cultivator, calcifier, extractor and synthesizer.
- The helicopter altitude test feeds ascend and descend through the vehicle control packet and checks that a jeep and an explorer ignore those bits.
- Every JurassiCraft log, leaf, plank, stair, slab, fence and gate must have the upstream fire odds as the loader reports them (Forge `IForgeBlock`, Fabric `FlammableBlockRegistry`), and the loot adapter must add bonus pools for each built-in `LootTableSource`.
- Client mixins do not run in a server GameTest, so the Fabric build runs two standalone checks: `VehicleKeyDispatchTest` covers which bindings receive a shared key, and `FabricConfigBackendTest` covers adding missing keys to existing files, reloading edits, the `.toml` to `.properties` migration and leaving an unreadable file untouched.

### Shared suite

Gameplay tests live in `src/gametestCommon`. `SharedGameTests` registers every common test class through one
generator per loader (`JurassiCraftForgeGameTests`, `JurassiCraftFabricGameTests`), so both loaders run the same
`<Class>.<method>` set. Loader APIs a test needs sit behind `TestPlatform`: item access (Forge capabilities vs
the Fabric Transfer API, sided and unsided), death and mob-griefing hooks, natural spawns, fire odds, the loot and
trade sinks, loader-only data folders and the record sound index. `ForgeTestPlatform` and `FabricTestPlatform`
implement it.

Only tests that exercise a single loader's API stay loader-only; each is listed with its reason in
`gametest-loader-only.txt` (9 entries: Forge named loot pools, Forge biome-modifier dedupe, the Forge
`LivingDeathEvent` carcass fixture, the Forge placement-event skull fixture, the Fabric datapack-replacement loot
guard, and the EMI recipe-transfer and click-area tests).

Moving the suite to Fabric found one gameplay bug, now fixed: Fabric gave unsided item storage (`side == null`)
every slot of a sided machine, so pipes and hoppers without a face could pull inputs or hidden hybrid-mode slots.
`FabricItemStorage` now exposes the up and down faces combined, as Forge's unsided handler does.

## Known gaps against 1.12.2

- The goat's neck sway is not the 1.12.2 procedural chain.
- Dinosaur feet do not plant on slopes; the 1.12.2 leg solver is not ported. Tail and neck sway, breathing, walk cycles, head look, and species attack poses follow the original animators.
- Village buildings are injected into the vanilla house pools. A datapack that replaces those pools does not inherit them.
- When a digsite variant can't fit, a different variant is placed, whereas upstream placed nothing.
- The cryonics chest uses the laboratory loot table. Upstream names `jurassicraft:structure/visitor_centre/cryonics` and the visitor-centre structure has a Cryonics marker, but revision f7b194e and its parent commit never define a pool: `Loot.handleTable` has no cryonics branch, the loot directory has no `cryonics.json`, and the structure NBT stores no loot table. An undefined 1.12 table leaves the chest empty; the laboratory fallback is what this port can recover.
- The hybridizer has no recipes because the imported version registers no hybrid species.
- The dart gun has a new survival recipe.
- Genetic item variants use separate IDs instead of damage values; 1.12 worlds and items are not migrated.
- A surviving lone dinosaur parent does not form a new family, as upstream.
- Opening the Forge development world to LAN advertised an IPv6 link-local address. A second development client listed the world and failed to connect to that address (`Invalid argument`).
- The Fabric client's reload loop, `BlockModel parent has to be a block model`, was fixed by the merged machine-model parent change. This pass did not boot that client again.

## Loader limits

- Install the same loader's JAR on the server and every client. Cross-loader multiplayer and moving worlds between loaders are not supported.
- Forge and Fabric configuration files differ in format (TOML versus JSON and Java properties) and are not converted between loaders.
- Saves from the earlier separate Fabric alpha are not migrated.
- Claim mods such as Open Parties and Claims see the vehicle, not its driver, when vehicles break foliage; this is untested in claimed areas.
