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

## CoFH add-ons

Status: **in progress**, like the rest of the jar. Every add-on compiles, its data loads and its GameTests pass (see
[`README.md`](README.md#cofh-add-ons) for what each covers), but none has been played through, and client-side behaviour
(renderers, HUD overlays, tooltips, FOV, key handling, elytra flight) has no automated coverage.

### Tools Complement

- Upstream's tool and armor config groups are commented out upstream; every tool and armor flag is on, as upstream.
- Mobs holding a hammer do not disable shields: vanilla's `Mob#maybeDisableShield` only checks axes. Players' hammer
  attacks do (`PlayerMixin`).

### Thermal Integration

- Not shipped, because the integrated mods have no Fabric 1.19.2 release: Biomes O' Plenty, Dyenamics, Immersive
  Engineering (and `create_ie`), Mystical Agriculture, Quark, Refined Storage, Tinkers' Construct (and `tconstruct_ie`).
- The Create, Farmer's Delight and Mekanism recipes load only when that mod is installed and its config switch is on;
  they have not been tested with those mods installed (Create Fabric and Farmer's Delight Fabric are assumed to keep the
  Forge item and fluid ids). EMC counts them as not loaded.

### Archer's Paradox

- Upstream has no per-arrow enable flags (only damage, strength, radius and similar options) and no recipe conditions;
  the port keeps that. Fletcher trades were commented out upstream and are not added.
- The server config is global (`config/archers_paradox-server.toml`), not per world, and is not synced to clients.
- No `ProjectileImpactEvent` is posted for the arrows with custom `tick`s, so other mods cannot cancel their impacts.
- The Potion Quiver only takes plain arrows, as upstream.

### Ensorcellation

- Untested in-world: Gourmand, Quick Draw, Trueshot, Angler's Bounty, Hunter's Bounty, Pilfering, Vorpal, Outlaw,
  Vigilante, Cavalier, Frost Aspect, Magic Edge, Instigating, Bulwark, Phalanx (FOV is client-only), Displacement,
  Flaming/Chilling Rebuke, Insight, Frost Walker's lava freezing and horse armor, Preservation.
- Vanilla enchantments are not replaced in the registry; mods that check `instanceof` against Ensorcellation's override
  classes, or replace the same vanilla enchantments themselves, see the vanilla classes.
- Reach adds to the block pick range and the server's block break/use distance checks only; there is no reach attribute
  for other mods to read, and entity reach is unchanged (as upstream's block-reach attribute).
- Pilfering fires once per right click that reaches the fishing rod (`UseItemCallback`); upstream fired on
  RightClickBlock, RightClickItem and the client-only RightClickEmpty.
- Extra death drops (Hunter's Bounty, Outlaw, Vorpal heads) are spawned directly, not added to a drop list other mods
  can edit; block experience is only changed when it drops through `Block#popExperience`.
- Shields from other mods that are neither a `ShieldItem` nor use the `BLOCK` animation are not treated as shields.
- Preservation keeps upstream's cost rule; an item with no prior-work penalty gives a 0-level result, which vanilla's
  anvil does not hand out. Not verified against Forge's anvil.
- Books for the custom-category enchantments are listed in the creative tab of their base vanilla category (Forge
  listed them only in search).

### Redstone Arsenal

- No Curios on Fabric: flux shielding and the Flux Quiver are found in armor slots and the inventory only.
- The Flux Trident's extra attack reach while charged (Forge's `ATTACK_RANGE` attribute) is dropped.
- Shields: vanilla always blocks the whole hit, so a partial block from `IShieldItem#onBlock` is not applied (the Flux
  Shield always blocks fully, as upstream).
- The flux shielding HUD row is placed from vanilla's right-hand HUD rows; other mods' rows are not accounted for.
- Other mods cannot cancel Flux Slash or Flux Wrench impacts (no `ProjectileImpactEvent`).
- Uncharged Flux Pickaxe/Hammer/Excavator no longer refuse Forge tool actions (nothing in vanilla asks); their harvest
  checks and dig speeds still need energy.
- The cape still renders under a worn Flux Elytra (vanilla's `CapeLayer` only hides it for the vanilla elytra).
- The Flux Hoe is ported but, as upstream, not registered. The Flux Elytra has no EMC (ProjectE leaves the vanilla
  elytra unvalued).
