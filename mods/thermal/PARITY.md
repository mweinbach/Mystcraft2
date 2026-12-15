# Parity with upstream

Status: **in progress.** The whole suite compiles on Fabric and its data loads through Fabric's systems, but it has
not yet been played through. GameTests cover registration, data and transfer; machine-by-machine checks are still to
come.

## Known gaps

- **EMC.** Every item has a ProjectE and Item Alchemy value or a reasoned exclusion ([`emc/README.md`](emc/README.md)),
  and CI's EmcAudit compares them with both live EMC mods. Some machine recipes still gain EMC by design: ore
  multiplication and chance by-products (pulverizer, smelter), the insolator, the sawmill's extra planks and sawdust,
  the refinery's bitumen and sulfur from bucket-priced oil, the centrifuge splitting alloy dust, and grinding a
  diamond tool (one diamond plus a 64 EMC sawdust). Augments and catalysts raise output chances further. The press
  also unpacks a magma block (128) into four magma cream, a vanilla value mismatch emc.py does not override.
- **Thermal Innovation, Cultivation and Locomotion** are ported (tools, crops, foods, rails and carts) and covered by
  `ThermalAddonGameTests` (registration, recipes, powered CoFH rails, crop and mushroom soils, grass seed drops, drill
  harvest level), but not played through. Their gaps:
  - Upstream left the Flux Pump, Flux Grapple and wireless charger unregistered; they are not ported.
  - The quiver, capacitor, magnet, reservoir and potion infuser work from Trinkets slots when Trinkets is installed
    (quiver: back or belt; the others: a `chest/charm` slot the port adds), as upstream did from Curios slots, and from
    the inventory otherwise. The capacitor and reservoir also fill items worn in Trinkets slots.
  - Energy and fluid minecarts expose their storages through Thermal's own entity lookups, `thermal:energy_storage`
    (Team Reborn Energy) and `thermal:fluid_storage` (Fabric fluid storage). Fabric's Transfer API and Team Reborn
    Energy define no shared entity lookup, so only mods that query these two lookups see the storages; upstream's
    capabilities were Forge's shared ones. TNT minecarts offered no capabilities upstream.
  - Fabric has no `ToolAction`s. The Flux Drill is tagged `#c:pickaxes` and `#c:shovels` and the Flux Saw `#c:axes`, so
    other mods' "is this a pickaxe/axe?" tag checks see them; a mod asking about a single action (stripping, scraping)
    some other way does not.
  - Glimmercap and Fluxtooth mushroom light can no longer be turned off by config: Fabric reads block light from the
    block state, fixed at registration. Fluxtooth's redstone signal option still works.
  - Grass seed drops are added to the grass, tall grass, fern and large fern tables (upstream matched those blocks);
    a datapack can no longer change the seed list through the old global loot modifier JSON.
- **Items from the other Thermal modules.** The armor sets, elemental and phytogro explosives, potion augments,
  charge bench, hive extractor and soil infuser are craftable, but they have not been played through. The rockwool
  centrifuge recipes stay off, as upstream.
- **Recipe viewers.** EMI (Tekxit 4's viewer) gets upstream's JEI content as an EMI plugin: the 14 machine, 3 catalyst,
  7 dynamo fuel and 2 device categories with upstream's backgrounds, slots, tanks, chance and catalyst tooltips, energy
  bars and animations; converted vanilla recipes (furnace, bottler, brewer, Stirling, Disenchantment and Gourmand
  fuels) and every potion's bottling recipe; machines and dynamos as workstations, the Composter for composting and
  the Sequential Fabricator for crafting; side panels as exclusion areas, items and fluid buckets dragged onto ghost
  slots, and potion fluids told apart by NBT. Converted and potion recipes get stable synthetic ids built from their
  inputs and outputs (upstream's ids repeat), and every tag Thermal ships has an EMI name, so EMI's development mode
  reports no warnings from Thermal. `runAutotestClient -PwithEmi` opens every category and checks both. Not carried over:
  upstream's recipe click areas on machine screens (EMI 1.1 has no screen click areas; the machine is a workstation
  instead), and its `jeiBucketTanks` option, which upstream hard-codes on, as here (tanks are drawn as one bucket). No
  JEI-Fabric or REI plugin is shipped.
- **Curios → Trinkets.** With Trinkets (optional, 3.4.2) the satchel goes in the back or belt slot and picks up items
  there. Curios' `charm` slot type has no Trinkets counterpart, so the port adds `chest/charm` (another mod adding a
  charm slot in a different group gives players two). Trinkets has no cosmetic slots or per-slot render toggle; worn
  items are not drawn on the player (upstream drew none either).
- **Quark.** Quark has no Fabric 1.19.2 release. Its only recipe gates (Nether Wart packing and unpacking in the press)
  load when Quark is absent, so they load.
- **Patchouli.** With Patchouli for Fabric installed, the guidebook recipe loads and the book works (upstream's book
  data and its three component processors). Not played through page by page.
- **Fluid fog and overlay.** Upstream's fluid fog colors, fog distances and underwater overlays are applied
  (`FluidClientHooks`). `runAutotestClient` shows the fog inside Redstone, Resonant Ender and Crude Oil with the
  vanilla renderer; it has not been checked with Sodium.
- **Initial light of windowed ducts** after a chunk loads comes from their block state; their block-entity light
  applies on the next light update. Energy and fluid cells check their light when their block entity loads.
- **Key conflict context** for the mode-change keys: vanilla only fires key mappings in game, which matches
  upstream's `IN_GAME` context.

## CoFH add-ons

Status: **in progress**, like the rest of the jar. Every add-on compiles, its data loads and its GameTests pass (see
[`README.md`](README.md#cofh-add-ons) for what each covers); none has been played through. Client rendering was checked
once in the dev client (`runAddonShowcaseClient`): all 15 Archer's Paradox arrows in flight and stuck in blocks, the
flux arrow, the thrown and held Flux Trident (third and first person), flux armor and the Flux Elytra wings, the nine
Tools Complement armor sets, the Flux Shield, Bow and Crossbow poses, the flux shielding HUD row, Phalanx's FOV, the
creative tabs and tooltips (no untranslated keys on the 178 add-on items). Flux Elytra fall-flying and first-person bow
views were not photographed.

Optional integrations, each tested with the mod in the GameTest run (Tekxit 4 ships all of them):

- **Trinkets** (`-PwithTrinkets`): worn-slot support in place of upstream's Curios, see below and the Thermal bullets
  above.
- **Reach Entity Attributes** (nested in Create Fabric; `-PwithReachEntityAttributes`) and **Pehkui**
  (`-PwithPehkui`): Ensorcellation's Reach and the Flux Trident's attack range.
- **Create** (`-PwithCreate`) and **Farmer's Delight [Fabric]** (`-PwithFarmersDelight`): Thermal Integration's compat
  recipes.

### Tools Complement

- Upstream's tool and armor config groups are commented out upstream; every tool and armor flag is on, as upstream.

### Thermal Integration

- Not shipped, because the integrated mods have no Fabric 1.19.2 release on Modrinth or CurseForge (checked 2026-12;
  Biomes O' Plenty's Fabric builds start at 1.20.1, Refined Storage's at 1.21.1, the others have none, and none is in
  Tekxit 4): Biomes O' Plenty, Dyenamics, Immersive Engineering (and `create_ie`), Mystical Agriculture, Quark,
  Refined Storage, Tinkers' Construct (and `tconstruct_ie`).
- The Create (Create Fabric 0.5.1-i) and Farmer's Delight [Fabric] 1.3.10.2 recipes are tested with those mods loaded
  (`ThermalIntegrationCompatGameTests`: each loads only with its mod, and every ingredient, fluid and result resolves).
  With Farmer's Delight but no mod providing a milk fluid (Create's Milk Lib does), the milk bottle recipe stays out.
  The Mekanism recipes are not tested with Mekanism loaded (Thermal's build has no `-PwithMekanism`). EMC counts all
  three as not loaded.

### Archer's Paradox

- Upstream has no per-arrow enable flags (only damage, strength, radius and similar options) and no recipe conditions;
  the port keeps that.
- Not registered because they are unfinished upstream: the quiver (commented out and does not compile upstream; no
  model, recipe or lang) and fletcher trades (handler body commented out, its config switch missing).
  `CoFHAddonUnshippedContentGameTests` keeps them out.
- The server config is global (`config/archers_paradox-server.toml`), not per world, and is not synced to clients
  (true of every CoFH module's server config in the port); the arrows run on the server, so only a client's tooltip
  numbers can differ.
- The Potion Quiver only takes plain arrows, as upstream.

### Ensorcellation

- Untested in-world: Gourmand, Quick Draw, Trueshot, Angler's Bounty, Hunter's Bounty, Vorpal, Outlaw, Vigilante, Cavalier, Frost
  Aspect, Magic Edge, Instigating, Bulwark, Displacement, Flaming/Chilling Rebuke, Insight, Frost Walker's lava freezing
  and horse armor, Preservation.
- Vanilla enchantments are not replaced in the registry; mods that check `instanceof` against Ensorcellation's override
  classes, or replace the same vanilla enchantments themselves, see the vanilla classes.
- Reach raises Reach Entity Attributes' reach attribute when that mod is installed (Tekxit 4 has it through Create
  Fabric), as upstream raised Forge's; otherwise CoFH's own hooks add it to the block pick range and the server's block
  break and use checks, and there is no attribute for other mods to read. With Pehkui, its block reach scale multiplies
  it. Container distance checks (a chest's 8 blocks) stay vanilla's unless REA is installed. Entity reach is unchanged
  (as upstream's block-reach attribute).
- Block experience is only changed when it drops through `Block#popExperience`.
- Shields from other mods that are neither a `ShieldItem` nor use the `BLOCK` animation are not treated as shields
  (Forge's `ToolActions.SHIELD_BLOCK`).
- The `nyi` enchantments (Mob Capture, Prospecting, Smashing, Smelting, Soul Speed override) are unfinished upstream
  (commented-out 1.16 stubs without effect code; the Soul Speed override is not in upstream's overrides) and stay
  unregistered.
- Preservation keeps upstream's cost rule; an item with no prior-work penalty gives a 0-level result, which vanilla's
  anvil does not hand out. Not verified against Forge's anvil.
- Books for the custom-category enchantments are listed in the creative tab of their base vanilla category (Forge
  listed them only in search).

### Redstone Arsenal

- Flux shielding and CoFH ammo (the Flux Quiver) are also found in Trinkets slots, as upstream searched Curios slots.
  Upstream tags no Redstone Arsenal item for a Curios slot and neither does the port, so this covers items a pack tags
  into a Trinkets slot.
- Shields: CoFH's `ShieldBlockCallback` (Forge's ShieldBlockEvent) lets shields and other mods block part of a hit,
  keep the shield undamaged or cancel the block; the Flux Shield always blocks fully, as upstream. The
  `DAMAGE_BLOCKED_BY_SHIELD` statistic still counts the whole hit.
- The flux shielding HUD row is placed from vanilla's right-hand HUD rows; Fabric has no shared counter like Forge's
  `ForgeGui.rightHeight`, so other mods' rows are not accounted for.
- Uncharged Flux Pickaxe/Hammer/Excavator no longer refuse Forge tool actions (nothing in vanilla asks); their harvest
  checks and dig speeds still need energy.
- The Flux Hoe is ported but, as upstream, not registered (registration commented out upstream, no recipe, empowered
  mode without behaviour). The Flux Elytra has no EMC (ProjectE leaves the vanilla elytra unvalued). Its chest texture
  is transparent and the empowered elytra uses the same wings, as upstream.

## Thermal Dynamics 1.12 (classic ducts)

Team CoFH's ThermalDynamics-1.12-Legacy (`1.12` branch, rev `c9b70757b1a6`) is ported into the same jar under its
1.12 namespace `thermaldynamics` (package `cofh.thermaldynamics`). Status per item is kept current below; "done" means
covered by `ThermalDynamicsLegacyGameTests`, never "played through". It replaces the 1.19 Thermal Dynamics module, which was removed (with
its `thermal_dynamics` mod id): worlds made with the earlier jar lose its Fluxducts, Fluiducts, attachments and item
buffers, and there is no conversion to the 1.12 ducts. GameTests run on a dedicated server and cannot see models;
rendering is checked in a client with `./scripts/gradle.sh -p mods/thermal/fabric runDynamicsAutotestClient`, which builds a
scene of every duct, attachment, cover, fluid, moving item and menu plus a Viaduct ride and screenshots it to
`fabric/build/autotest-dynamics-client/autotest/` (looked at by a person; see "In-game check" below).

### Design

| 1.12 | 1.19.2 Fabric |
| --- | --- |
| Four metadata blocks `duct_0` .. `duct_64`, one `TileGrid` subclass per duct | One block, block item and block entity type per duct, `thermaldynamics:<name>`; the block entity factory comes from the duct's `Duct` entry |
| Multiblock grids (`MultiBlockGrid`, `MultiBlockFormer`), ticked by `TickHandler`/`WorldGridList` on Forge tick events | Same classes, ticked from Fabric's `ServerTickEvents` (world start/end, server end) and cleared on `ServerWorldEvents.UNLOAD`/server stop. Grids are rebuilt from block entities on load, as in 1.12, so there is no saved grid data and no duplicate-registration path: queuing a duct twice is a no-op |
| `invalidate()` / `onChunkUnload()` | `BlockEntity#setRemoved` (vanilla calls it for both) |
| Forge capabilities (`IEnergyReceiver`, `IItemHandler`, `IFluidHandler`) | `cofh.lib.transfer` handlers through `IHandlerHost`; `FabricTransfer` exposes them as Team Reborn Energy and Fabric Transfer API storages and wraps other mods' storages |
| `onNeighborTileChange` (Forge comparator hook) | Not available; neighbour caches refresh on block updates |
| CoFH `PacketTileInfo`, tile description packets | `cofh.thermaldynamics.network.PacketTileInfo` on `thermaldynamics:general`; the 1.12 description stream travels as a byte array in the vanilla block entity update tag |
| CodeChickenLib raytracer sub-hits (`IndexedCuboid6`) | CoFH's `IndexedVoxelShape`/`MultiIndexedVoxelShape`, same sub-hit numbers (0-13 duct, 14-19 attachments, 20-25 covers) |
| CCL models (`CCModel`, `Vector3`, `Cuboid6`, rotations) | Port-owned minimal equivalents in `cofh.thermaldynamics.util.vec` and `render.model`; `ModelHelper` and `RenderDuct` geometry ported unchanged |
| CCL block renderer / item bakery | `DuctBakedModel` (Fabric Renderer API, render attachment `DuctRenderData`) for blocks and items; translucent fills use a translucent material where 1.12 rendered a second pass |
| Runtime-composited duct sprites (`TextureOverlay`), faded fluid sprites (`TextureTransparent`) | `scripts/generate_duct_textures.py` writes the composites to `textures/block/duct/generated`; fill transparency is vertex alpha |
| `.lang` files | JSON lang files with 1.19 keys (`block.thermaldynamics.<name>`, `item.thermaldynamics.<item>_<tier>`), converted from all 14 1.12 languages |
| Recipes in `TDCrafting` and the item classes | `scripts/generate_td_recipes.py` writes JSON recipes; ore dictionary names became `forge:` tags |

### Content

| 1.12 content | Id | Status |
| --- | --- | --- |
| Leadstone, Hardened, Redstone Energy, Signalum, Resonant Fluxducts | `energy_duct_leadstone`, `_hardened`, `_reinforced`, `_signalum`, `_resonant` | Done: grids, tiers do not mix, 1,000/4,000/9,000/16,000/25,000 RF/t, energy saved per node |
| Cryo-Stabilized Fluxduct | `energy_duct_super` | Done: delivers energy straight to its outputs (no buffer) |
| Empty Fluxduct crafting stages | `energy_duct_reinforced_empty`, `_signalum_empty`, `_resonant_empty`, `_super_empty` | Done (structural block entity) |
| Structuralduct | `structure_duct` | Done (grid) |
| Fluiduct, Hardened, Signalum-Plated (with Hardened-tier energy), Super-Laminar; windowed and opaque | `fluid_duct_basic`, `_hardened`, `_energy`, `_super` and `_opaque` variants | Done: tiers join one grid (Super-Laminar its own), transfer through the Fabric Transfer API, saved contents, basic duct bursts from hot fluids. Fill rendering checked in-game |
| Itemducts (basic, impulse, signalum-plated, both; windowed and opaque; dense/vacuum) | `item_duct_basic`, `_fast`, `_energy`, `_energy_fast` and `_opaque` variants; dense/vacuum keep 1.12's `DenseType` tag | Done: one grid across kinds, impulse ducts faster, routing to inventories, Fabric item insertion, travelling items and dense weight saved. Travelling items and the dense/vacuum overlays checked in-game; the routing center-line pulse was not captured |
| Servos, filters, retrievers (five tiers), GUIs | `servo_<tier>`, `filter_<tier>`, `retriever_<tier>` (`basic`, `hardened`, `reinforced`, `signalum`, `resonant`) | Done: item servo chest to chest, whitelist filter, item retriever, fluid servo, placing by using the item, saved with their settings; connection menu (filter slots, data slots, shift-click) tested server-side. Screens and attachment models checked in-game |
| Redstone Relay | `relay` | Done: an input relay's redstone signal reaches an output relay along Structuralducts; menu tested server-side, screen and a lamp lit by the output relay checked in-game |
| Covers | `cover` (covers creative tab) | Done: cover crafting recipe (Structuralduct + block, invalid cover to stone), placing, saving, drops. Cover rendering (model clipped to a slab with a hole) and the cover item checked in-game |
| Viaducts (basic, long range, linking, untreated frame), player transport | `transport_duct_basic`, `_long_range`, `_linking`, `_frame`; vehicle entity `thermaldynamics:transport` | Done: grids, end points and routes, directory, a (mock) player riding to the destination and dropped there, Linking Viaducts joining networks over Long Range lines with the charge pause, naming/icon menus, saving of names, links and vehicles. Rider rendering, first-person view and the directory/naming screens checked in-game; the woosh sound and dimensional travel were not checked in a client. Dimensional links and shrunken riders are tested on the server |
| Warp Itemduct (windowed, opaque; dense/vacuum) | `item_duct_ender`, `item_duct_ender_opaque` | Done (designed, see below): items warp instantly for 50 RF each while the duct's own energy grid holds power, and travel like a slow itemduct without it; energy saved. Duct looks, the overlays and the powered starfield checked in-game |
| Omniduct (windowed, opaque) | `item_duct_omni`, `item_duct_omni_opaque` | Done (designed, see below): items, fluid (Hardened tier, no temperature limit) and energy (1,000 RF/t) between Omniducts only; contents saved. Large enderium frame and fluid inside checked in-game |
| Luxduct | `light_duct` | Done (designed, see below): a redstone signal beside any Luxduct, or a relay on it, lights the whole grid (light 15). Look and light on/off checked in-game |

### Ducts 1.12 never registered

1.12 kept the Warp Itemduct, Omniduct and Luxduct code but commented out their registration ("TODO: Readd Omni/Warp
Ducts"); its classes are partly unfinished. The port finishes them from the 1.7.10 and 1.10.2/1.11.2 branches of the
same repository, and the parts no version had are the port's design:
- **Warp Itemduct.** Energy (1.7.10 `EnergySubGridEnder`): each Warp Itemduct is also an energy duct on a separate
  grid (`GridEnergyWarp`, 400 RF/t, 1,000 RF per duct) that accepts Fluxduct and machine energy. As with Fluxducts,
  only ducts touching an energy source count towards the grid's storage, so a Warp line with no energy input never
  powers up. Powered (at least
  50 RF stored) an inserted item goes straight to its destination in the same tick (1.12's `multiAdvance`) for 50 RF;
  unpowered it travels at a path length of 60 per duct. Fabric Transfer API insertions that arrive inside an open
  transaction are queued and warped on the next tick. The tile packet carries the dense/vacuum type as well as 1.12's
  power flag. Windowed ducts show a starfield when powered (vanilla's end portal render type standing in for Thermal
  Foundation 1.12's shader).
- **Omniduct.** No version finished it. It carries items like an Itemduct, fluid like a Hardened Fluiduct without the
  temperature limit, and energy at 1,000 RF/t; each joins only other Omniducts. Name and tooltip ("Transfers Items,
  Fluids and Redstone Flux (RF).") are the port's.
- **Luxduct.** 1.12's `DuctLight` had a `TODO rs`; as in 1.7.10, a redstone signal next to any duct of the grid, or a
  relay channel, lights every duct of the grid at light 15. Clients get the state through `PacketLight`; Luxducts are
  structural, so relays attach.
- **Recipes.** Warp: 1.7.10's (2 Itemducts + 3 enderium nuggets → 2; 6 Itemducts + enderium ingot → 6), for windowed
  and opaque. Omni (designed): Itemduct + Hardened Fluiduct + Leadstone Fluxduct + 3 enderium nuggets → 2; two of
  each + enderium ingot → 6. Luxduct: 1.7.10's `LIL` (lumium, lead ingots) → 6. Both itemducts have the windowed /
  opaque conversions and dense/vacuum recipes of the other itemducts. Textures are composited from the 1.12 enderium
  and lumium duct art by `generate_duct_textures.py`.

### Recipe substitutions

| 1.12 | 1.19.2 |
| --- | --- |
| Fluid Transposer: empty Redstone Energy / Signalum / Resonant Fluxduct + 200 mB Destabilized Redstone, 800 RF | Fluid Encapsulator (`thermal:bottler`) with 200 mB `thermal:redstone`, 800 RF |
| Fluid Transposer: empty Cryo-Stabilized Fluxduct + 500 mB Gelid Cryotheum | Crafting: empty duct + 2 Blizz Powder + Snowball + Redstone (1.19 Thermal has no cryotheum fluid; 500 mB was two cryotheum dust) |
| `blockGlassHardened` | `#thermal:glass/hardened` |
| Fluid Transposer: Viaduct Frame + 100 mB Aerotheum, 800 RF | Crafting: frame + Blitz Powder (1.19 Thermal has no aerotheum fluid) |
| Fluid Transposer: Viaduct + 1,000 mB Resonant Ender, 8,000 RF | Fluid Encapsulator with 1,000 mB `thermal:ender`, 8,000 RF |
| Fluid Transposer: Itemduct / Signalum-Plated Itemduct + 200 mB Energized Glowstone, 800 RF | Fluid Encapsulator with 200 mB `thermal:glowstone`, 800 RF |
| Dense / Vacuum itemducts (shapeless with NBT result) | Same ingredients; results carry `DenseType` through the port's `thermaldynamics:crafting_shapeless_nbt` serializer (vanilla 1.19 recipes cannot set NBT) |
| `RecipeCover` (dynamic recipe) | `thermaldynamics:cover` special recipe |
| `cover_blacklist.json` config (1.12 block ids with metadata) | Block tag `thermaldynamics:cover_blacklist` with the 1.19 equivalents of 1.12's default list; blocks with block entities or without an item stay invalid |

### In-game check

The autotest client (`runDynamicsAutotestClient`, `src/gametestFabric/java/cofh/gametest/client/ThermalDynamicsAutotest.java`)
was run on macOS and its screenshots looked at. They show:
- every Fluxduct tier, the empty stages (as Structuralducts), the Cryo-Stabilized and Super-Laminar large ducts;
- water and lava inside windowed Fluiducts, opaque Fluiducts without;
- items travelling through windowed Itemducts, the dense and vacuum overlays;
- servos, filters and retrievers of every tier, a relay pair lighting a lamp, a fluid servo on a Fluid Cell;
- covers of several blocks on every side, with holes where a duct passes;
- Viaducts, Long Range, Linking and frame ducts;
- duct, attachment and cover items in the hotbar and hand;
- the servo, filter, retriever, fluid servo, relay, Viaduct directory and Viaduct naming screens;
- riding a Viaduct in first person (view along the duct) and third person (rider lying in the duct);
- Warp Itemducts (windowed, opaque, dense, vacuum) fed by a Leadstone Fluxduct, showing the starfield inside while
  powered; windowed and opaque Omniducts with water inside; Luxducts at night lighting the floor around them, going
  dark when the redstone block is removed and lighting again when it is put back; the new duct items in the hotbar;
- with `-PwithEmi`: the Cover Crafting category (735 recipes in the dev pack, Structuralduct + block → 6 covers), a
  Dense Itemduct's recipe with its NBT result, a Resonant Fluxduct's crafting and Fluid Encapsulator recipes,
  information pages (Fluxduct, Fluiduct, Impulse and Warp Itemducts, Luxduct, servo, retriever, dense ducts) and the
  index with the dense/vacuum ducts and only the stone cover; the report checks every Thermal Dynamics item has an
  EMI recipe and covers/dense ducts are distinct stacks.
The scene does not cover the woosh sound, dimensional travel, item tooltips, or the starfield switching off when a
Warp grid runs out of energy.

### Known gaps

- **Config.** 1.12's `common.cfg`/`client.cfg` are `config/thermaldynamics-server.toml` (`General.ShowDebugInfo`,
  `Duct.Energy.BaseTransfer`, `Duct.Recipes.UseFluidTransposer`, `Attachment.Servo.<Tier>.RedstoneControl`,
  `Attachment.Cover.Recipe`) and `config/thermaldynamics-client.toml` (`Render.InnerModelScaling`,
  `Render.LargeInnerModelScaling`, `Interface.ItemsInCommonTab`, `Interface.CoversInEMI`, 1.12's `CoversInJEI`). The
  unified Thermal Series tabs option is gone with Thermal Foundation 1.12. `UseFluidTransposer`
  was read but unused in 1.12; here it switches the duct fills between Fluid Encapsulator recipes (true, default) and
  1.12's no-Transposer fallback (crafting with a bucket of the fluid), through a `thermaldynamics:config` resource
  condition. Server options load at startup (no per-world sync, as everywhere in this port).
- **EMI** (1.12's JEI plugin, `cofh.thermaldynamics.compat.emi.TDEmiPlugin`). The Cover Crafting category
  (`thermaldynamics:covers`, crafting table workstation) has one recipe per valid cover block (Structuralduct + block
  → six covers), generated when EMI asks for them and only while `Attachment.Cover.Recipe` is on. Covers are told
  apart by their block and dense/vacuum item ducts by `DenseType`; EMI lists every cover only with
  `Interface.CoversInEMI` on (default off, as 1.12's `CoversInJEI`; otherwise the stone cover), and the dense and
  vacuum variant after each item duct. The duct recipes, including the `thermaldynamics:crafting_shapeless_nbt`
  dense/vacuum recipes (EMI shows `ShapelessRecipe` subclasses with their NBT result), the Fluid Encapsulator fills
  and, with `UseFluidTransposer` off, their bucket recipes, come from EMI's and Thermal Expansion's plugins. New in the
  port: an information page per duct (windowed and opaque together), per attachment tier, for dense/vacuum ducts and
  covers, with the 1.12 tooltip details plus throughput (Fluiducts: 120 mB/t for water, 80 to 600 by viscosity),
  item speed (seconds per duct), the Warp Itemduct's 50 RF per item and Luxduct behaviour. EMI runs plugins only on
  clients, so the GameTests check the recipes, pages, cover list and subtype keys, and the dynamics autotest client
  (`-PwithEmi`) checks the plugin in EMI and screenshots it.
- **Neighbour block entity changes** reach ducts through one inject-only mixin at the end of
  `Level#updateNeighbourForOutputSignal` (`LevelNeighbourTileMixin`), which vanilla calls from every
  `BlockEntity#setChanged`, as Forge's `onNeighborChange` did; only Thermal Dynamics ducts are told.
- **Placed empty Fluxducts** look, connect and select like Structuralducts and drop themselves, as in 1.12. The
  untreated Viaduct frame keeps its own large frame (1.12 also showed it as a Structuralduct, which the port treats as
  an oversight).
- **Block entity light** (luminous fluids in windowed Fluiducts, Luxducts) is re-checked once a duct joins its grid
  after loading, so chunk light no longer waits for the next change.
- **Fluid properties** (viscosity for flow rate, temperature for basic Fluiducts, luminance, gas) come from Fabric's
  fluid variant attributes; Fabric's viscosity scale (water 5) is converted to Forge's (water 1,000).
- **Fluid input sides.** As in 1.12, a Fluiduct accepts fluid only on sides facing a block it outputs to or a servo.
- **Fabric insertion into itemducts and servos.** Fabric Transfer API insertions are simulated in the transaction and
  executed after it commits, when no transaction may be opened. Routing simulates insertion into the destination
  inventories, so the commit reuses the route found by the simulation in the same tick (`PendingRoute`). As in 1.12,
  an itemduct works out its routes over the ticks after the first insertion attempt and refuses items until then.
- **Ore dictionary filtering** uses item tags.
- **Retriever (fluid)** pulls through the side it is checking; 1.12 looked up the handler and attachment of the
  retriever's own side for every node, which only worked for unsided tanks.
- **Covers** use the covering block's default state (1.12 metadata variants are separate blocks on 1.19), and their
  creative tab lists every valid block.
- **Viaduct riders** are shrunk to 0.25 blocks with a 0.35 eye height as in 1.12 (`ViaductRiderMixin`, an inject at
  the end of `Entity#refreshDimensions`). The view sits at the duct centre because the rider is seated with its eyes
  there, instead of 1.12's separate camera entity (same view; swapping the camera entity on 1.19 would need a
  client-only living entity and break vanilla first-person handling). Other players see riders lying in the duct,
  drawn by a riding player renderer with only armour, head and ear layers and 1.12's `RenderPlayerRiding` rotations,
  through one client mixin (`EntityRenderDispatcherMixin`, an inject at the head of `shouldRender`) where 1.12
  cancelled a Forge render event. The charging message is on the action bar.
- **Viaduct dimension travel.** No Thermal Dynamics version linked dimensions; 1.7.10-1.12 shipped
  `EntityTransport#teleport` but never called it. The port adds dimensional links: use a Linking Viaduct with no Long
  Range Viaduct beside it, then a Linking Viaduct in another dimension, to pair them (saved in both). Paired Linking
  Viaducts are end points; the directory lists the far network's end points with their dimension; travellers charge
  for 20 ticks at the link, then cross with `teleport`, still seated (players through `ServerPlayer#teleportTo`, other
  entities recreated with the same UUID), with a 15-second portal chunk ticket at the far end. Pending pairings are
  not saved, and listing far destinations loads the far chunk.
- **Large ducts' hit boxes** are large on clients and servers alike. 1.12 sized them from texture registration, which
  only happened on clients, so its dedicated servers used small boxes that disagreed with what players saw; the port
  keeps the client-side (intended) size everywhere.

## Thermal Expansion / Foundation 1.12 (classic)

Team CoFH's ThermalExpansion-1.12-Legacy (`1.12`, `92b52710c19f`), ThermalFoundation-1.12-Legacy (`1.12`,
`4f088d8`) and CoFHCore-1.12-Legacy (`1.12`, `3119c11`) content that modern Thermal lacks is ported into the same jar
under the 1.12 namespaces `thermalexpansion` (package `cofh.thermalexpansion`) and `thermalfoundation` (package
`cofh.thermalfoundation`); blocks 1.12 dropped after 1.7.10 (Tesseract, Sponge, Plates, Illuminators, Workbench,
Activator, Breaker) come from the `1.7.10` branch of the same repository. Modern Thermal's own blocks and items stay.
"Done" means covered by GameTests (and, for looks, checked in the legacy autotest client); nothing is "played through".

### Design

| 1.12 | 1.19.2 Fabric |
| --- | --- |
| One block per storage kind with the level in NBT (`Level`, `Creative`); `ILeveledItem`, `IUpgradeable`, `IUpgradeItem` | Same: one block per kind, the level in the block entity and at the top of the item tag (and in its block entity tag, so contents load at the right capacity). `cofh.lib.api.upgrade` holds `IUpgradeable`, `IUpgradeableItem`, `IUpgradeItem` and `UpgradeType`; modern Thermal's `AugmentableBlockEntity` implements the level system (opt-in with `isTierable()`), so legacy and modern blocks share it |
| Thermal Foundation `upgrade` metadata item (incremental 1-4, full 2-4, creative) | Eight items `thermalfoundation:<tier>_upgrade_kit`, `<tier>_conversion_kit`, `creative_conversion_kit`, used on a block through Fabric's `UseBlockCallback` (1.12 `onItemUseFirst`); grid upgrades are one special recipe (`thermalfoundation:upgrade_kit_crafting`) that each block kind's UpgradeKitCrafting option gates |
| `TilePowered`/`TileReconfigurable`/`TileAugmentableSecure`, GuiContainerCore tabs | Modern Thermal's block entity bases (side configuration, redstone control, security, Holding) and cofh.core screen panels with the 1.12 GUI backgrounds and element positions |
| CCL bakeries (`BakeryCell`...) | Fabric renderer API models built in code (`cofh.thermalexpansion.render.LegacyModels`) from the block entity's model data, with the 1.12 textures |
| `.lang` files | All 1.12 languages copied verbatim (1.12 keys); blocks and items name their 1.12 translation key |
| Forge config (`common.cfg`) | `config/thermalexpansion-server.toml` / `-client.toml` (`TEConfig`); boolean options can be resource conditions (`thermalexpansion:config`) |
| JEI plugin | EMI plugin `TELegacyEmiPlugin`: level comparison for every leveled item, kit recipes (world interaction), information pages |

### Content

| 1.12 content | Id | Status |
| --- | --- | --- |
| Energy Cells (Basic, Hardened, Reinforced, Signalum, Resonant, Creative) | `thermalexpansion:cell`, frame `thermalexpansion:frame_cell` | Done: 2M RF x 1/4/9/16/25 and 1,000 RF/t x the same, sends from its output sides every tick (default bottom), receive/send limits in the 1.12 GUI, side configuration, redstone control, security, Holding, kits in place (creative: full, sends on every side without draining), level and energy kept on the item, item charge/drain. Looks checked in-game |
| Upgrade / Conversion / Creative Conversion Kits | `thermalfoundation:*_kit` | Done: 1.12 rules (incremental needs the level below, conversion any lower level), used on any leveled block; grid upgrades behind each kind's UpgradeKitCrafting option (off by default, as 1.12) |
| Tiered modern machines, dynamos and devices (1.12 machine levels) | modern ids | Planned (next phase) |
| Portable Tanks, Caches, Strongboxes, Flux Capacitors, Satchels, Reservoirs | | Planned |
| Tesseract (1.7.10) | | Planned |
| Item Buffer, Fluid Buffer, Lexicon, Factorizer, Mob Catcher, Heat Sink; Florbs and Morbs; Forge Lexicon (TF) | `thermalexpansion:device_{item_buffer,fluid_buffer,lexicon,factorizer,mob_catcher,heat_sink}`, `thermalexpansion:frame_device`, `thermalexpansion:florb`, `florb_magmatic`, `morb`, `morb_reusable`, `morb_stasis`, `thermalfoundation:tome_lexicon` | Done (GameTests, looks checked in the autotest client): 1.12 transfer timings and amounts, side types, redstone control, security, the 1.12 GUIs; Factorizer and Coolant EMI categories; Florbs place fluids, Morbs catch and release mobs, dispensers throw both; the Stasis Morb is finished by the port. See [Devices, Florbs, Morbs and the Forge Lexicon](#devices-florbs-morbs-and-the-forge-lexicon) |
| Reactant and Enervation dynamos | | Planned |
| Sponge, Plates, Illuminators, Workbench, Activator, Breaker (1.7.10) | | Planned |
| Metal tools/armor Tools Complement lacks; elemental fluids and dusts | | Planned |
| 1.12 machines with modern counterparts as separate blocks; machine augments; dynamos and devices modern already has | | Not ported by design: modern's machines get 1.12's levels instead (no duplicates) |

### Recipe substitutions

| 1.12 | 1.19.2 |
| --- | --- |
| Electrum Flux Transmission Coil (`powerCoilElectrum`) | `thermal:rf_coil` |
| `dustCryotheum` (Signalum Upgrade Kit), `dustPyrotheum` (Resonant Upgrade Kit) | Blizz Powder, Blaze Powder until the classic elemental dusts are ported |
| `blockGlassHardened` | `#thermal:glass/hardened` |
| Classic cell frames and classic cell recipes (`ClassicCrafting`) | Not ported; the option only stops kits working in the world |
| Device Frame (`ItemFrame.frameDevice`) | Ported as `thermalexpansion:frame_device` (1.12 recipe; modern Thermal has no device frame) |
| Redstone Servo (`ItemMaterial.redstoneServo`), Crystal Slag, Rosin glob, `dustWood` | `thermal:redstone_servo`, `thermal:slag`, `thermal:rosin`, `#forge:dusts/wood` |
| `chestWood`, `blockGlass`, `workbench`, `gearIron`/`gearCopper` | `#forge:chests/wooden`, `#forge:glass`, the vanilla Crafting Table, `#forge:gears/iron`/`#forge:gears/copper` |
| Florb fills (Fluid Transposer, 1,600 RF, every placeable fluid) | Fluid Encapsulator default fill recipes made at every reload for every placeable fluid (1,600 RF times the Encapsulator's energy scale), shown in EMI like the bucket fills |
| Stasis Morb (no 1.12 recipe) | Designed: Reusable Morb + 2 Blizz Powder + Packed Ice |

### Devices, Florbs, Morbs and the Forge Lexicon

1.12's single `thermalexpansion:device` meta block is one block per device, named by its 1.12 tile entity id. The
devices ported are the ones modern Thermal lacks (the 1.12 Aqueous Accumulator, Nullifier, Arboreal Extractor, Fisher,
Insightful Condenser, Decoctive Diffuser and Item Collector have modern counterparts; so does the unfinished 1.12 chunk
loader). 1.12 devices had no levels or augments, so these have none either.

- **Base** (`TileDeviceBase` on modern's `Reconfigurable4WayBlockEntity`, no augment slots): side configuration is always
  on; 1.12's side types None, Input, Output, Open and Omni are modern's None, Input, Output, Accessible and Both. The
  Securable, DisableAutoInput and DisableAutoOutput options of `[Device]` are kept. Devices keep side configuration,
  redstone control and owner on the item through modern's block entity item data; with modern's keep options, also
  their contents (1.12 dropped contents). Hardness 15/25 and the 1.12 light levels while active. The model is
  `render/DeviceModel` (1.12 `BakeryDevice`: casing, face or active face, config overlays); the screens use the 1.12
  backgrounds with cofh.core panels, and 1.12's sprite-sheet buttons are `ElementSheetButton`.
- **Item Allocator**: 9 slots; every 16 ticks pushes up to `amountOutput` (default 4, 0-64) from its last slots and pulls
  up to `amountInput` into its first free slot per side, round-robin; comparator output. The 1.12 9-slot filter is
  cofh.core's item filter with 9 slots (allow/deny list and NBT; the ore dictionary and metadata options have no 1.19
  meaning). It opens with sneak-use, as in 1.12, or the filter tab.
- **Fluid Allocator**: three 8,000 mB tanks filled in order and drained from the last, 1,000 mB (0-8,000) per operation
  both ways, every 8 ticks; tank locks keep their fluid when empty.
- **Thermal Mediator** (Heat Sink): coolants from `CoolantManager` (Water 250,000 RF/1,000 mB factor 20, Gelid
  Cryotheum `thermalfoundation:cryotheum` 3,000,000/60 when installed); 100 mB at a time; with the factor as percent
  chance per tick it runs every adjacent block implementing `cofh.lib.api.block.entity.IAccelerable` for one extra
  process tick and spends 5 cooling RF per RF used. Modern `MachineBlockEntity` and `DynamoBlockEntity` implement it (1.12:
  machines, dynamos and apparatus). Sides are None or Input only. 1.12's Forestry and IndustrialCraft 2 coolants have no
  Fabric 1.19.2 counterparts. The face shows the coolant under the active texture.
- **Factorizer**: `FactorizerManager` is a Thermal recipe manager rebuilt on every reload (server and client): 1.12's
  sandstone, red sandstone and glowstone Combine recipes, quartz both ways, and every 3x3 crafting recipe of nine
  identical items both ways (1.12 also scanned ore names; their storage blocks and nuggets come from those crafting
  recipes). Recipes match by item. EMI shows Combine and Split on the 1.12 background.
- **Creature Encaptulator**: every 60 ticks (random offset) moves Morbs in/out (16 at a time) and catches mobs within
  `Radius` (default 5) into its four outputs by mode (all, hostile, passive). Change: only empty Morbs are accepted as
  input (1.12 accepted filled ones and overwrote them).
- **Lexical Transmuter** and **Forge Lexicon**: 1.12's ore dictionary groups are item tags `forge:<kind>/<material>` for
  1.12's prefixes (`storage_blocks`, `ores`, `dusts`, `ingots`, `nuggets`, `gems`, `plates`); an item's group is its
  first such tag. 1.12's whitelist/blacklist files are the `[Lexicon]` options `Kinds` and `Blacklist` (in
  `thermalexpansion-server.toml`, with `[Tome.Lexicon]`, since the Thermal Foundation module has no config file). The
  transmuter's nine array slots are ghost copies kept outside its inventory, so they never drop. The tome's Knowledge
  screen lists tag ids instead of ore names (search, scroll, set/clear preference); Transmutation is 1.12's screen.
  1.12 converted picked-up items in `EntityItemPickupEvent`; Fabric has no such event, so an empowered Lexicon in the
  inventory converts items within the player's pickup box on the tick before pickup (no mixin). Preferences live in
  the player's persistent data and survive respawning.
- **Florbs**: `ItemFlorb` keeps 1.12's `Fluid` tag (now the fluid id); a source fluid with a block can be held, hot
  fluids (1,000 K or more by Fabric's fluid temperature) need the Magmatic Florb. The model is cofh.core's fluid
  container model with the 1.12 mask. A thrown Florb places the source block (not water in ultra-warm dimensions, 1.12:
  Nether biomes) or drops back; gaseous fluids fall slower. Recipes need `EnableRecipe`; `Blacklist` takes fluid ids.
- **Morbs**: the entity's save data with its `id` at the top of the item tag (1.12 layout; position, motion and UUID
  removed); valid mobs are those with spawn eggs minus `Blacklist`; tinted by the egg's colours. Standard Morbs return
  25% of the time, Reusable always. The Morbs tab lists a generic Morb per valid mob.
- **Stasis Morb** (finished by the port): 1.12 shipped a "stasis" variant in `morb.json` and its texture but no item,
  behaviour or name (none in the 1.10.2, 1.11.2 or dev branches either). It is a Reusable Morb whose released mob gets
  NoAI and is never despawned; named "Stasis Morb"; recipe as in the table above.
- **Creative tabs**: 1.12's Florbs and Morbs tabs are `thermalexpansion:florbs` and `thermalexpansion:morbs`; the
  devices and frame are in the Classic tab, the tome in Thermal Foundation's tab.
- Not ported: per-device `Enable` options (1.12 hid disabled devices and their recipes), JEI's Factorizer/Coolant client
  toggles, the 1.12 coolant shown on dynamo augments (modern augments are different).
