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
  - The quiver, capacitor, magnet and reservoir work from the inventory only; upstream's Curios (worn slot) support is
    gone, as for the satchel.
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
- **Curios.** The satchel's Curios slot and Curios-based pickup are gone (no Curios on 1.19.2 Fabric).
- **Quark and Patchouli** integration: recipes gated on them stay disabled; the guidebook recipe needs Patchouli.
- **Fog.** Upstream's fluid fog colors and densities (Forge client fluid extensions) are not applied yet.
- **Boats in modded fluids**: vanilla only floats boats on water.
- **Initial light of luminous cells and windowed ducts** after a chunk loads comes from their block state; their
  block-entity light applies on the next light update.
- **`getWeakChanges`** (comparator updates through blocks for gunpowder/TNT blocks) has no vanilla hook.
- **Key conflict context** for the mode-change keys: vanilla only fires key mappings in game, which matches
  upstream's `IN_GAME` context.

## Thermal Dynamics 1.12 (classic ducts)

Team CoFH's ThermalDynamics-1.12-Legacy (`1.12` branch, rev `c9b70757b1a6`) is ported into the same jar under its
1.12 namespace `thermaldynamics` (package `cofh.thermaldynamics`). Status per item is kept current below; "done" means
covered by `ThermalDynamicsLegacyGameTests`, never "played through". **Rendering is unverified**: GameTests run on a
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
| Cryo-Stabilized Fluxduct | `energy_duct_super` | Ported (no buffer, direct delivery); transfer not yet tested |
| Empty Fluxduct crafting stages | `energy_duct_reinforced_empty`, `_signalum_empty`, `_resonant_empty`, `_super_empty` | Done (structural block entity) |
| Structuralduct | `structure_duct` | Done (grid) |
| Fluiduct, Hardened, Signalum-Plated (with Hardened-tier energy), Super-Laminar; windowed and opaque | `fluid_duct_basic`, `_hardened`, `_energy`, `_super` and `_opaque` variants | Done: tiers join one grid (Super-Laminar its own), transfer through the Fabric Transfer API, saved contents, basic duct bursts from hot fluids. Fill rendering (block entity renderer) unverified |
| Itemducts (basic, impulse, signalum-plated, both; windowed and opaque; dense/vacuum) | `item_duct_*` | Phase 4 |
| Servos, filters, retrievers (five tiers), GUIs | `servo_<tier>`, `filter_<tier>`, `retriever_<tier>` | Phase 4 |
| Redstone Relay | `relay` | Logic ported; item and GUI phase 5 |
| Covers | `cover` | Data ported; item, recipe and rendering phase 5 |
| Viaducts (basic, long range, linking, untreated frame), player transport | `transport_duct_*` | Phase 5 |
| Luxduct, Warp and Ender itemducts | | Not ported: upstream 1.12 never registered them |

### Recipe substitutions

| 1.12 | 1.19.2 |
| --- | --- |
| Fluid Transposer: empty Redstone Energy / Signalum / Resonant Fluxduct + 200 mB Destabilized Redstone, 800 RF | Fluid Encapsulator (`thermal:bottler`) with 200 mB `thermal:redstone`, 800 RF |
| Fluid Transposer: empty Cryo-Stabilized Fluxduct + 500 mB Gelid Cryotheum | Crafting: empty duct + 2 Blizz Powder + Snowball + Redstone (1.19 Thermal has no cryotheum fluid; 500 mB was two cryotheum dust) |
| `blockGlassHardened` | `#thermal:glass/hardened` |

### Known gaps

- **Config.** 1.12's `ShowDebugInfo`, `BaseTransfer`, model scaling, servo redstone control and cover options keep
  their defaults; there is no config file yet.
- **Neighbour tile changes** without a block update (Forge's `onNeighborTileChange`) are not seen.
- **Placed empty Fluxducts** render as their own duct; 1.12 rendered every structural block entity as a Structuralduct.
- **Fluid properties** (viscosity for flow rate, temperature for basic Fluiducts, luminance, gas) come from Fabric's
  fluid variant attributes; Fabric's viscosity scale (water 5) is converted to Forge's (water 1,000).
- **Fluid input sides.** As in 1.12, a Fluiduct accepts fluid only on sides facing a block it outputs to or a servo.
- **Large ducts' hit boxes** are large on servers too (1.12 sized them from client-only sprite registration, so
  dedicated servers used small boxes).
