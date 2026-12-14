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
- **Thermal Innovation, Cultivation and Locomotion** are not part of this port yet.
- **Flag-gated items.** Their recipes load only when a feature flag is on, and these flags are never turned on by
  the included modules (upstream behaves the same without the other Thermal modules): beekeeper, diving and hazmat
  armor and fabric, elemental and phytogro grenades and TNT, potion augments, the charge bench, the hive extractor,
  the soil infuser and the rockwool dyeing recipes. The items are registered but cannot be crafted.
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
