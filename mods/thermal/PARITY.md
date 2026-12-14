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
  - Energy, fluid and TNT minecarts expose no Fabric storages to other mods (upstream offered entity capabilities); a
    cart's own interface and its pickup item work.
  - The Flux Drill and Saw no longer answer Forge `ToolAction` queries (other mods asking "can this dig or strip?").
  - Glimmercap and Fluxtooth mushroom light can no longer be turned off by config: Fabric reads block light from the
    block state, fixed at registration. Fluxtooth's redstone signal option still works.
  - Grass seed drops are added to the grass, tall grass, fern and large fern tables (upstream matched those blocks);
    a datapack can no longer change the seed list through the old global loot modifier JSON.
- **Items from the other Thermal modules.** The armor sets, elemental and phytogro explosives, potion augments,
  charge bench, hive extractor and soil infuser are craftable, but they have not been played through. The rockwool
  centrifuge recipes stay off, as upstream.
- **Recipe viewers.** Upstream's JEI plugin is Forge-only and was dropped; no EMI/REI/JEI-Fabric categories yet.
- **Curios → Trinkets.** With Trinkets (optional, 3.4.2) the satchel goes in the back or belt slot and picks up items
  there. Curios' `charm` slot type has no Trinkets counterpart, so the port adds `chest/charm` (another mod adding a
  charm slot in a different group gives players two). Trinkets has no cosmetic slots or per-slot render toggle; worn
  items are not drawn on the player (upstream drew none either).
- **Quark and Patchouli** integration: recipes gated on them stay disabled; the guidebook recipe needs Patchouli.
- **Fog.** Upstream's fluid fog colors and densities (Forge client fluid extensions) are not applied yet.
- **Boats in modded fluids**: vanilla only floats boats on water.
- **Initial light of luminous cells and windowed ducts** after a chunk loads comes from their block state; their
  block-entity light applies on the next light update.
- **`getWeakChanges`** (comparator updates through blocks for gunpowder/TNT blocks) has no vanilla hook.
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
buffers, and there is no conversion to the 1.12 ducts. **Rendering is unverified**: GameTests run on a
dedicated server and cannot see models, and no client run has been inspected.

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
| Fluiduct, Hardened, Signalum-Plated (with Hardened-tier energy), Super-Laminar; windowed and opaque | `fluid_duct_basic`, `_hardened`, `_energy`, `_super` and `_opaque` variants | Done: tiers join one grid (Super-Laminar its own), transfer through the Fabric Transfer API, saved contents, basic duct bursts from hot fluids. Fill rendering (block entity renderer) unverified |
| Itemducts (basic, impulse, signalum-plated, both; windowed and opaque; dense/vacuum) | `item_duct_basic`, `_fast`, `_energy`, `_energy_fast` and `_opaque` variants; dense/vacuum keep 1.12's `DenseType` tag | Done: one grid across kinds, impulse ducts faster, routing to inventories, Fabric item insertion, travelling items and dense weight saved. Travelling-item and center-line rendering (block entity renderer) unverified |
| Servos, filters, retrievers (five tiers), GUIs | `servo_<tier>`, `filter_<tier>`, `retriever_<tier>` (`basic`, `hardened`, `reinforced`, `signalum`, `resonant`) | Done: item servo chest to chest, whitelist filter, item retriever, fluid servo, placing by using the item, saved with their settings; connection menu (filter slots, data slots, shift-click) tested server-side. Screens and attachment models unverified |
| Redstone Relay | `relay` | Done: an input relay's redstone signal reaches an output relay along Structuralducts; menu tested server-side, screen unverified |
| Covers | `cover` (covers creative tab) | Done: cover crafting recipe (Structuralduct + block, invalid cover to stone), placing, saving, drops. Cover rendering (model clipped to a slab with a hole) unverified |
| Viaducts (basic, long range, linking, untreated frame), player transport | `transport_duct_basic`, `_long_range`, `_linking`, `_frame`; vehicle entity `thermaldynamics:transport` | Done: grids, end points and routes, directory, a (mock) player riding to the destination and dropped there, Linking Viaducts joining networks over Long Range lines with the charge pause, naming/icon menus, saving of names, links and vehicles. Rider rendering, first-person view, woosh sound and the directory/config screens unverified |
| Luxduct, Warp and Ender itemducts | | Not ported: upstream 1.12 never registered them |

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

### Known gaps

- **Config.** 1.12's `ShowDebugInfo`, `BaseTransfer`, model scaling, servo redstone control and cover options keep
  their defaults; there is no config file yet.
- **Neighbour tile changes** without a block update (Forge's `onNeighborTileChange`) are not seen.
- **Placed empty Fluxducts** render as their own duct; 1.12 rendered every structural block entity as a Structuralduct.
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
- **Viaduct riders** keep their normal size and are seated with their eyes at the duct centre; 1.12 shrank them and
  used a separate camera entity. Other players see riders lying in the duct through one client mixin
  (`EntityRenderDispatcherMixin`, an inject at the head of `shouldRender`), where 1.12 cancelled a Forge render event.
  Held items and render layers are not hidden as 1.12 did. The charging message is on the action bar.
- **Viaduct dimension travel** (`EntityTransport.teleport`) was never called in 1.12 and is not ported.
- **Large ducts' hit boxes** are large on servers too (1.12 sized them from client-only sprite registration, so
  dedicated servers used small boxes).
