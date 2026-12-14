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
