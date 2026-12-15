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
  - Upstream left the Flux Pump, Flux Grapple and wireless charger unregistered. The port finishes all three: the Flux
    Pump (see the 1.12 additions below), the Fluxhook (hook entity, Pull and Tether modes) and the Wireless Charger
    (designs in UPSTREAM.md). The Fluxhook has no reach augment (1.20.1's `reach_range_augment` is not in this jar).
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
creative tabs and tooltips (no untranslated keys on the 178 add-on items), Flux Elytra fall-flying and the first-person
Flux Bow and Crossbow. Oh My Gourd's 48 carvings, Uneffectual's hidden effects and No NV Flash's steady night vision, and
the 1.12 additions below, were checked the same way (`-PshowcaseScenes=smallmods`, `legacy`).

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
- The Quiver and the Fletcher trades are unfinished upstream (commented out); the port finishes them from the commented
  1.19 code (and Archer's Paradox 1.16.5's trade switch). The Quiver does not feed crossbows.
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
- Prospecting, Smashing, Smelting, Mob Capture and Soul Speed on horse armor are unfinished upstream (commented-out
  1.16 stubs); the port finishes them (designs in UPSTREAM.md). Smashing reads Thermal's Pulverizer recipes instead of
  1.12's ore dictionary and ignores Fortune; Prospecting's finds and Mob Capture's chances are the port's. Smelting and
  the Fluxbore's Smelting augment smelt in one pass, so together they smelt once.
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
- The Flux Hoe is unregistered upstream (no recipe, empowered mode without behaviour); the port registers it, gives it a
  recipe and makes the empowered mode till a 3x3 area. The Flux Elytra has no EMC (ProjectE leaves the vanilla elytra unvalued). Its chest texture
  is transparent and the empowered elytra uses the same wings, as upstream.

### Oh My Gourd, Uneffectual and No Night Vision Flashing

- **Oh My Gourd.** Ported in full: 24 carved pumpkins and 24 jack o'lanterns, the shear/knife carving cycle (sneak to
  go back), golem heads, jack o'lantern recipes, block loot, `forge:pumpkins/carved` tags. Difference: one click carves
  once and ends the interaction (see UPSTREAM.md). As upstream: the carvings are not in `minecraft:mineable/axe`, cannot
  be worn on the head, are not enderman masks (vanilla checks `Blocks.CARVED_PUMPKIN` only), and only
  `carved_pumpkin_1`/`jack_o_lantern_1` have their own lang names (the rest use the vanilla names).
- **Uneffectual.** Like upstream, only the inventory screen's effect list hides configured effects; the HUD icons stay
  (upstream's extension left Forge's `isVisibleInGui` at true). Row spacing still counts every active effect, and config
  changes need a restart, as upstream.
- **No Night Vision Flashing.** Ported in full; no known gaps.

### Visuals that still need a client check

GameTests cover the behaviour; these were not seen in a client (or only as still frames): the Fluxhook mid-pull and
Tether swinging in real play (motion is server-sent, like knockback) and its first-person held model scale; Soul Speed
particles under a ridden horse; the Wireless Charger's active/idle look; the Excavation Beam has no beam visual.

### Tekxit 4 and Almost Unified

Thermal's material items carry the `c:` tags Almost Unified's patterns read, so AU unifies them with Tech Reborn's and
the other priority mods' (full table in [`DUPLICATES.md`](DUPLICATES.md)). Redstone Arsenal's flux metal gets
port-owned `c:flux_infused_*` tags, niter and sawdust also join `c:saltpeter_dusts`/`c:saw_dusts`, and Thermal crops and
seeds bridge to Farmer's Delight's `c:crops/*`/`c:seeds/*`. Tekxit's AU priority list has no mod owning
`c:{iron,gold,diamond}_gears`, `c:{netherite,lapis}_dusts` or `c:charcoal_blocks`, so AU leaves both Thermal's and
BuildCraft's or Mekanism's items there (fix in the pack: append `mekanism`, `thermal` to `modPriorities`). AU's
duplicate-recipe pass removes `thermal:storage/{tin,lead,bronze}_block` (it ignores shaped patterns); Thermalpedia's
crafting pages fall back to the unified recipe. Tools, enchantments and machines that share a function with other
Tekxit mods are kept (recommendations in `DUPLICATES.md`).

### Team CoFH mods not ported

- **Right Click Get Crops** (1.19.x) is not ported (RCH × CoFH crops fixed below): Tekxit 4 ships Jamalam's *Right Click Harvest*
  3.2.3 (`right-click-harvest-3.2.3+1.19.x-1.20.1-fabric.jar`, MIT, sha1 3ba10f7f), which right-click
  harvests and replants vanilla `CropBlock`, `CocoaBlock` and `NetherWartBlock` (and sugar cane) like
  RCGC does. Differences from RCGC: with Tekxit's `config/rightclickharvest.json` (`requireHoe: true`)
  every crop except cocoa/sugar cane needs a hoe in the main hand; it costs hunger (`hungerLevel: NORMAL`),
  damages the hoe, harvests a radius with iron+ hoes (`harvestInRadius: true`), always replants (RCGC
  checks the soil with `canSustainPlant` and has a `Attempt Replant` toggle) and has no per-crop
  allow/deny list (RCGC's `Crops`/`Allow List`; RCH only has block tags). **RCH does not know CoFH's
  `IHarvestable`:** with a hoe in hand it treats Thermal crops as plain `CropBlock`s, so perennials
  (bell pepper, eggplant, green bean, peanut, strawberry, tomato, coffee, tea) are reset to age 0 instead of
  their post-harvest age and the two-block corn crop has only the clicked half replaced. RCGC called
  `IHarvestable#harvest(..., replant)` instead. **Fixed in the port:** with RCH installed,
  `cofh.core.compat.rightclickharvest.RightClickHarvestCompat` runs a `UseBlockCallback` phase ordered before
  RCH's and harvests mature CoFH crops through `IHarvestable#harvest(..., replant=true)` as RCGC did
  (perennials keep their post-harvest age, corn/amaranth/flax harvest both halves), keeping RCH's rules read
  from its config class at use time: `requireHoe` with its hoe tag (`c:hoes`) and
  `rightclickharvest:hoe_never_required`, no harvest on an empty food bar, `0.008 × hungerLevel` exhaustion,
  1 durability from a required hoe. RCH's radius harvest does not start from a CoFH crop, and Thermal adds its
  perennial and tall crops to `rightclickharvest:radius_harvest_blacklist` so RCH's radius harvest around a
  vanilla crop skips them. Not reproduced: RCGC's allow/deny list and `Attempt Replant` toggle (RCH has
  neither), and RCH's `AFTER_HARVEST` callback is not fired for CoFH crops (only RpgStats listens to it).
  Without a hoe (Tekxit's `requireHoe: true`) Thermal's own crop `use()` still harvests (perennials correct,
  annuals broken without replanting, as upstream without RCGC).
- **Capable Cauldrons** (1.19.x) is not ported as such (its missing parts are, below). Upstream gives cauldrons a block entity with a Forge fluid
  handler (1 tank, 1000 mB: empty ⇄ full water cauldron level 3, empty ⇄ lava cauldron; only whole buckets;
  partially filled water cauldrons and powder snow are invisible), plus a dispenser behaviour for buckets
  (an empty bucket fills from a full water/lava cauldron, a water/lava bucket empties into an empty cauldron)
  and a piston mixin that keeps the now block-entity cauldrons pushable. Fabric API 0.77.0+1.19.2
  (`fabric-transfer-api-v1` 2.1.6+413cbbc790) already exposes cauldrons as `FluidStorage.SIDED` through
  `CauldronFluidContent`/`CauldronStorage` for empty, water (per level, 1/3 bucket = one bottle each) and
  lava cauldrons, on every side, with no block entity — a superset of upstream's tank, and pistons push
  cauldrons as in vanilla. **Added in CoFH Core (`cofh.core.compat.capable.CapableContainers`,
  `cofh.core.mixin.DispenserBlockMixin`):** the dispenser ⇄ cauldron bucket behaviour, which neither vanilla
  1.19.2 (bucket dispensing only picks up/places fluid in the world) nor Fabric API has. A dispenser facing
  any cauldron Fabric knows (`CauldronFluidContent`) moves one bucket through Fabric's own cauldron and bucket
  storages: an empty bucket fills from a full cauldron, a full bucket empties into an empty one; whole buckets
  only, like upstream; a 1/3 or 2/3 water cauldron is left alone (vanilla's behaviour then runs). Fish buckets
  are skipped (upstream would have emptied the water and lost the fish). Droppers are unchanged.
- **Capable Composters** (1.19.x) is not ported as such (its missing parts are, below). Upstream gives the composter a block entity with an
  extraction-only Forge item handler (1 bone meal when the composter is at level 8, from any side, with
  no sound; insertion through the capability is refused), a dispenser behaviour that composts any
  compostable item into the composter in front of it, and the matching piston mixin. Fabric API
  0.77.0+1.19.2 registers `ComposterWrapper` as `ItemStorage.SIDED` for the composter: insertion of
  compostables from **above**, extraction of bone meal from **below** (with the vanilla sound), nothing on
  the horizontal faces; vanilla hoppers and droppers already feed composters through
  `WorldlyContainerHolder`. **Added in CoFH Core:** a dispenser facing a composter composts one compostable
  item per pulse through Fabric's top storage (a full composter keeps the item in the dispenser, as upstream);
  and the four side faces expose Fabric's bottom (bone meal) storage, through an `ItemStorage.SIDED` fallback
  provider that only answers where Fabric's composter provider returns nothing, so the top and bottom stay
  Fabric's. Upstream's capability refused insertion; Fabric's top-face insertion is kept.
- **Thermal Horizons** is not ported. Its `1.18.2` branch (1.6.0) only registers the rubberwood set
  (log/wood, stripped log/wood, planks, slab, stairs, fence, gate, door, trapdoor, button, pressure plate,
  sign, leaves, sapling growing a 1×1 or 2×2 "mega" rubber tree), a rare wandering trader offer (8 emeralds
  → rubberwood sapling) and composter/flammability/stripping entries — all of which Thermal Foundation
  1.19 already has in this port (same `thermal:` ids, plus boats and chest boats, biome placement of both
  trees and the same wanderer offer in `TFndCommonSetupEvents`). Its `main` branch is an empty module
  class. The **wolpertinger** exists only as the constant `ID_WOLPERTINGER = "wolpertinger"` in
  `THorzIDs`: there is no entity class, model, renderer, texture, sound, spawn rule, loot table or lang
  entry on any branch, so there is nothing to port.
- **Thermal Atomics** is not ported. Both branches (`main`, `dev`) contain only an empty module class
  whose sole effect is `setFlag(FLAG_NUCLEAR_EXPLOSIVES, true)`. That flag (default false in this port,
  as upstream without Atomics) only shows the already registered `thermal:nuke_tnt`, `thermal:nuke_grenade`
  and `thermal:nuke_tnt_minecart` in the creative tab and enables the nuke TNT minecart recipe; Atomics
  ships no recipes, blocks, items or data of its own, so nuke TNT/grenades stay uncraftable either way.
- **NoNVFlash 1.12** is superseded by NoNVFlash 1.19.x: the same three client options (brightness 0–1,
  fade out on/off, fade ticks 10–200, defaults 1.0/true/20) and the same night-vision scale formula (1.12
  replaced `EntityRenderer#getNightVisionBrightness`, 1.19 injects into `GameRenderer#getNightVisionScale`).
  Nothing in 1.12 is missing from 1.19. NoNVFlash 1.19 is in the jar.
- **Vanilla Tools 1.12** is mostly superseded by Tools Complement 1.19 (iron/gold/diamond/netherite
  sickle, hammer, excavator, plus knives). **Not covered:** wooden and stone sickles/hammers/excavators;
  stone/iron/gold/diamond "reinforced" bows (arrow speed/damage/zoom from the tool material);
  stone/iron/gold/diamond fishing rods (luck/speed modifiers); wooden/stone/gold/diamond shears;
  stone/iron/gold/diamond shields. No Thermal 1.19 module has these item types.
- **Vanilla Satchels 1.12** is superseded by Thermal's satchel (`thermal:satchel`: holding/augment-based
  capacity, item filter, auto-collect toggle, securing, dyeing, Trinkets back/belt slot). **Not covered:**
  the void satchel (destroys everything put in or auto-collected), sneak-using a satchel on a block
  inventory to empty the satchel into it, two-colour dyeing, and the material tiers (basic/iron/gold/
  diamond/emerald upgrade recipes; capacity now comes from Holding and augments).
- **CoFH World 1.12** is superseded by vanilla 1.19 worldgen: Thermal's ores and rubber trees are data-driven
  configured/placed features added through Fabric biome modifications, with a per-ore `Enable` config.
  **Not covered:** CoFH World's JSON feature language (its 14 generators and 9 distributions),
  replacing vanilla ore generation (`ReplaceStandardGeneration` / `00_minecraft.json`), retroactive generation
  in existing chunks, flat bedrock (+ retro), the tree growth chance option and the `/cofhworld
  version|reload|list` command. Datapacks cover custom features; retrogen and flat bedrock have no
  equivalent in this port.
- **Thermal Cultivation 1.12 / Thermal Innovation 1.12**: see the tables below; the items they released
  all have modern counterparts in `cofh.thermal.cultivation` / `cofh.thermal.innovation`. Their 1.12-only
  behaviours and unreleased items are added as described in "Thermal Cultivation / Innovation 1.12 additions"
  below, including Rich Phyto-Soil and the Fluxpump (finished by the port).


### Thermal Cultivation and Innovation 1.12 additions

Thermal Cultivation 0.3.6 and Thermal Innovation 1.12 kept items they never registered, and the 1.12 Fluxbore and
Fluxsaw had modes and enchantments the 1.19 tools lack. They are added the way the 1.12 Warp Itemduct and Omniduct
were: 1.12's code and art where it exists, designed where it stops.

| 1.12 | Port | Status |
|---|---|---|
| Fluxbore modes Tunnel 1×2, Cube 3×3×3 | `thermal:flux_drill` mode cycle | Done: after the square-area modes (Single, 3×3, 5×5… from Area augments) come Tunnel and, with at least one Area augment, Cube, so the modern modes keep their numbers. Tunnel takes the block below a side hit (none for top/bottom hits, as 1.12); Cube is 3×3 on the hit face, three deep |
| Fluxsaw modes Tunnel 1×3, Cube 3×3×3 | `thermal:flux_saw` mode cycle | Done: as above; Tunnel takes the blocks above and below a side hit, or the two beside a top/bottom hit along the player's facing (1.12 fell through and took both sets for top/bottom hits; not repeated) |
| Fluxsaw shearing (`IShearable`) | `RFSawItem#interactLivingEntity` | Done: vanilla `Shearable` entities (sheep, mooshrooms, snow golems), one tool use of energy, needs charge. Vanilla's `shear` has no Fortune, so 1.12's Fortune bonus on wool is not reproduced |
| CoFH Core 1.12 Smelting enchantment on the Fluxbore | `thermal:tool_smelting_augment` | Done (designed as an augment, as 1.19 has no Smelting enchantment): new "Tool" augment type, one per tool; blocks the Fluxbore (or Excavation Beam) harvests drop their furnace results, not with Silk Touch (`ToolAugmentBlockMixin` on `Block#dropResources`) |
| CoFH Core 1.12 Insight enchantment on the Fluxbore | `thermal:tool_insight_augment` | Done (designed as an augment): stacks, one Insight level each, at most 6 (1.12's clamp); experience-dropping blocks give `level + rand(0..3·level)` more, and kills with the tool as much more (`ToolAugmentBlockMixin#popExperience`, `ToolAugmentLivingEntityMixin#dropExperience`) |
| Harvest Scythe (`thermalcultivation:scythe`, unregistered) | `thermal:harvest_scythe` | Done (designed): RF tool (50,000 RF, RF and Upgrade augments); breaking a fully grown crop also breaks every fully grown crop in a square on that level (3×3, one ring more per mode; modes from Area augments, 1.12 had one more per tier), 50 RF each (1.12's `ENERGY_PER_USE`), stopping when the charge runs out; sneaking breaks one. "Fully grown": a mature CoFH crop, nether wart at age 3, or a bonemealable plant that is no longer a valid bonemeal target (1.12: an `IGrowable` that cannot grow). Fortune applies. No replanting (1.12 had none). Texture: 1.12's Reinforced scythe. Recipe designed (iron hoe, iron, gold gear, copper gears, RF coil) |
| Seed Bag (`thermalcultivation:seed_bag`, unregistered) | `thermal:seed_bag` | Done (designed on the Satchel): one kind of seed (crop, stem or nether wart seeds), 9 slots plus Upgrade augments (1.12: tiers, Holding); use on the top of a block plants it on every free spot in a square around it that can hold the plant (3×3, more with Area augments); while it holds a seed it collects that seed on pickup; use in the air opens the Satchel menu (1.12: while sneaking). Secure and Trinkets behaviour are the Satchel's; no filter augments. Texture: 1.12's basic bag. Recipe designed (string, leather, wheat seeds) |
| Excavation Beam (`thermalinnovation:laser`, unregistered; its use handler only printed "using!!!") | `thermal:excavation_beam` | Done (designed from 1.12's parts): a Fluxbore (same energy, mining, augments incl. Smelting/Insight); 16-block reach while charged (1.12 `getReachDistance`: a main-hand Reach Entity Attributes modifier, or `cofh.core.reach`'s block reach provider without REA); modes Single and Cross (hit block plus its four neighbours on the face, mining 2 slower in Cross, 1.12 `MODE_EFF`); holding use zooms in by up to 10 % over a second (1.12 `getFOVMod`, `AbstractClientPlayerBeamMixin`). No beam visual (1.12 had none). Textures: 1.12's Reinforced body and empty/charged/animated active layers. Recipe designed (spyglass, iron, diamond gear, tin gears, RF coil) |
| Rich Phyto-Soil (`thermalcultivation:soil` meta "rich", "(Not Implemented)", creative-only) | `thermal:rich_phytosoil`, `thermal:rich_phytosoil_tilled` | Done (finished by the port as Phyto-Soil's next tier, not a parallel block): the same `ChargedSoilBlock` with a base boost of 2 instead of 1, so every soil tick gives the plant above `2 + charge` extra random ticks (Phyto-Soil: `1 + charge`; both 0–4 charge levels, charging, light and drain unchanged). 1.12's intent was a bigger chance of an extra tick than basic soil (rich ≈ 0.75² ≈ 56 %, fluxed 75 %); modern Phyto-Soil already exceeds that, so Rich is one more tick at every charge level. Tillable with a hoe into the tilled variant, `minecraft:dirt` and shovel tags, drops itself (tilled drops the untilled block, as Phyto-Soil). Textures: 1.12's `soil_rich`/`soil_rich_top`, with Phyto-Soil's animated charge overlay for the charged states. Recipe designed: 5 Phyto-Soil + 2 Phytogro + 2 bone meal → 5 |
| Fluxpump / FluiVac (`thermalinnovation:pump`, unregistered; no pumping code or art) and modern `RFPumpItem` (`thermal:flux_pump`, unregistered; `use` marked "TODO") | `thermal:flux_pump` ("FluiVac", modern lang) | Done (one item, finished by the port): use on a fluid source pumps it and every source in a square on the hit plane (single, 3×3, 5×5… from Area augments, modern upstream's area code) into fluid containers in the player's inventory — off hand first, then the inventory; Fluid Reservoirs, tanks, empty buckets, anything with a Fabric `FluidStorage.ITEM` — one bucket (81000 droplets) per source, simulated first so it never voids fluid; 200 RF per source (modern `ENERGY_PER_USE`), stops when the charge runs out; a fluid filter augment limits what it pumps, sneak-use opens the filter. Art: modern upstream's `flux_pump` textures and models (empty/charged/active). Recipe designed (2 buckets, 3 iron, RF coil, 2 lead; 1.12's commented recipe used redstone, iron and a pump part) |

Related port change: `cofh.lib.util.raytracer.RayTracer#getBlockReachDistance` includes the block reach bonus
(Reach Entity Attributes' attribute or `cofh.core.reach` providers), as upstream's Forge `Player#getReachDistance`
did; area tools (Fluxbore, Excavation Beam, Tools Complement hammers…) now find their area at extended reach.

Checked in a dev client (`runAddonShowcaseClient -PshowcaseScenes=legacy`) as well as by
GameTests. Known gaps: the Seed Bag uses the Satchel's menu, info panel text and slot-lock overlay; the Flux Pump
does not place fluid back (1.12/modern had no design for it); the Excavation Beam has no beam visual.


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
| Fluid Transposer: empty Cryo-Stabilized Fluxduct + 500 mB Gelid Cryotheum, 4,000 RF | Fluid Encapsulator with 500 mB of the port's Thermal Foundation 1.12 `thermalfoundation:cryotheum`, 4,000 RF; with `UseFluidTransposer` off, 1.12's fallback (two empty ducts + a Cryotheum bucket → two). The interim blizz powder crafting recipe was removed |
| `blockGlassHardened` | `#thermal:glass/hardened` |
| Redstone Reception Coil (`powerCoilSilver`; Reactant and Enervation Dynamos) | `thermal:rf_coil` |
| Destabilized Redstone, Energized Glowstone (Reactant Dynamo fuels) | `thermal:redstone`, `thermal:glowstone` |
| `dustBlaze` (Reactant Dynamo reactant) | `minecraft:blaze_powder` |
| Arcane Ensorcellator: `frameMachine`, `powerCoilGold`, `blockLapis` | `thermal:machine_frame`, `thermal:rf_coil`, `#forge:storage_blocks/lapis` |
| Ensorcellator reagents `FISH:3`, `FISH:2`, `CHORUS_FRUIT_POPPED`, `REEDS`, `DOUBLE_PLANT:4`, `SKULL:1` | pufferfish, tropical fish, popped chorus fruit, sugar cane, rose bush, wither skeleton skull |
| Ensorcellator CoFH enchantments `cofhcore:holding`, `insight`, `leech`, `multishot`, `soulbound`, `vorpal` | `cofh_core:holding`, Ensorcellation's `xp_boost`, `leech`, `volley`, `soulbound`, `vorpal`; `smashing` and `smelting` have no 1.19 enchantment and are left out |
| Liquid Experience (`fluidExperience`) | `cofh_core:experience` (same 20 mB per point) |
| Redstone Servo (`ItemMaterial.redstoneServo`: tank, cache, reservoir) | `thermal:redstone_servo` |
| `chestWood` (cache, strongbox), `blockGlass`, `blockWool`, `leather`, `cobblestone` | `#forge:chests/wooden`, `#forge:glass`, `#minecraft:wool`, `#forge:leather`, `#forge:cobblestone` |
| `blockRockwool` (satchel, void satchel) | `#thermal:rockwool` |
| `dustCryotheum`, `dustPyrotheum` (Signalum/Resonant Flux Capacitor and Reservoir) | `#forge:dusts/cryotheum`, `#forge:dusts/pyrotheum` (Thermal Foundation's legacy dusts) |
| Shaped upgrade recipes of the metadata tools (`addShapedUpgradeRecipe`) | `thermalfoundation:shaped_upgrade` with the input level checked (`from`) and shown (key `nbt`) |
| Colour recipes (`ShapelessColorRecipe`, `ShapelessColorRemoveRecipe`) | `thermalexpansion:color` special recipe (EMI shows examples) |
| Satchel lock recipe (`addShapelessSecureRecipe`) | cofh_core's securable recipe (`thermalexpansion:satchel` in `#cofh_core:crafting/securable`) |
| Fluid Transposer: Viaduct Frame + 100 mB Aerotheum, 800 RF | Fluid Encapsulator with 100 mB of `thermalfoundation:aerotheum`, 800 RF; with `UseFluidTransposer` off, eight frames + an Aerotheum bucket → eight. The interim blitz powder crafting recipe was removed |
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
Each part's GameTests and screenshots ran on its own branch. The final merge of all parts (`thermal-legacy-expansion`)
was checked only by code review and the Python checks (generators, EMC, unit tests, asset references) at the user's
request: it has not been compiled, GameTested or seen in a client as a whole.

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
| Energy Cells (Basic, Hardened, Reinforced, Signalum, Resonant, Creative) | `thermalexpansion:cell`, frame `thermalexpansion:frame_cell` | Done: 2M RF x 1/4/9/16/25 and 1,000 RF/t x the same, sends from its output sides every tick (default bottom), receive/send limits in the 1.12 GUI, side configuration, redstone control, security, Holding, kits in place (creative: full, sends on every side without draining), level and energy kept on the item, item charge/drain. 1.12 "classic crafting" (`Storage.Cell.ClassicCrafting`): Hardened/Reinforced/Signalum/Resonant frames (empty and filled), classic cell recipes and shaped upgrades (`thermalfoundation:shaped_upgrade`, level-checked, contents kept) load instead of in-world kits. Looks checked in-game |
| Upgrade / Conversion / Creative Conversion Kits | `thermalfoundation:*_kit` | Done: 1.12 rules (incremental needs the level below, conversion any lower level), used on any leveled block; grid upgrades behind each kind's UpgradeKitCrafting option (off by default, as 1.12) |
| Tiered modern machines, dynamos and devices (1.12 machine levels) | modern ids (`thermal:machine_*`, `thermal:dynamo_*`, `thermal:charge_bench`, `thermal:device_rock_gen`; every other block or item that took Integral Components) | Done: one block per machine type with 1.12 levels Basic..Resonant (+ Creative, off by default as in 1.12): RF/t, energy storage and transfer x1/1.5/2/2.5/3 and 0/1/2/3/4 augment slots, the same kits upgrade in place, level kept on the item ("Redstone Furnace (Resonant)", 1.12 rarity), 1.12 level overlays on the modern models; Integral Components deprecated (become the level or the kit). See [Machine levels](#machine-levels). Looks checked in-game |
| Portable Tanks (Basic .. Resonant, Creative) | `thermalexpansion:tank` | Done: 20,000 mB x 1/4/9/16/25 (+50% per Holding level), auto-output into the block below (1,000/1,000/3,000/6,000/10,000 mB/t; wrench or GUI; on automatically when placed on another tank), surplus passed up to a tank above, lock (sneak-use empty-handed or GUI; keeps the fluid type when emptied), redstone control, security, kits in place and in a grid (UpgradeKitCrafting), classic recipes (ClassicCrafting), fluid, lock and settings kept on the item, which is a fluid container; creative: endless source of the fluid it is given. Fluid drawn at 100 levels (gases fade); 1.12 GUI. Looks checked in-game |
| Caches (Basic .. Resonant, Creative) | `thermalexpansion:cache` | Done: one item type, 20,000 x 1/4/9/16/25 (+50% per Holding level), item shown on the front with the fill meter (and a Lock while locked), use to insert (twice within 15 ticks: every matching stack), hit to take one (a stack sneaking/creative; no hand-breaking, creative players break it sneaking), lock, automation one slot / a stack at a time, kits, classic recipes, contents kept on the item; creative: endless copies. Finished by the port: its screen (1.12 `GuiCache`, unused) with lock and item limit, and the Securable option. Looks checked in-game |
| Strongboxes (Basic .. Resonant, Creative) | `thermalexpansion:strongbox` | Done: 18/36/54/72/90 slots (+9 per Holding level, up to 126), CoFH Core 1.12 storage GUIs, lid animation and sounds, access knob colour, contents kept when broken (nothing spills), automation and comparator only while public, no inventory-holding items inside, kits, classic recipes; creative: one slot of endless copies. Looks checked in-game |
| Flux Capacitors (Basic .. Resonant, Creative) | `thermalexpansion:capacitor` | Done: 1M RF x 1/4/9/16/25 (+50% per Holding level), receive 2,000 / send 1,000 RF/t x the same, sneak-use to activate, mode key: charge equipment (hands, armour, trinkets), inventory or both, Team Reborn Energy item storage, wearable as a trinket (1.12 Bauble), dye colour; creative: 250,000 RF/t without draining. Higher levels crafted around the lower one (charge kept). Looks checked in-game |
| Reservoirs (Basic .. Resonant, Creative) | `thermalexpansion:reservoir` | Done: 10,000 mB x 1/4/9/16/25 (+50% per Holding level), mode key: pick up / place a bucket of fluid in the world, sneak-use to activate: refill held, worn and trinket fluid containers (1,000 mB/t, not buckets), Fabric fluid item storage, fluid drawn through the 1.12 mask, dye colour, trinket; creative: endless source. Kept beside modern's single-tier `thermal:fluid_reservoir` (a different item: levels, bucket modes, colour). Looks checked in-game |
| Satchels (Basic .. Resonant, Void, Creative) | `thermalexpansion:satchel` | Done: 9/18/27/36/45 slots (+9 per Holding level), filter of 3/6/9/12/15 ghost slots (white/blacklist, tags, damage, NBT), auto-collect (mode key) through Thermal's pickup hook, sneak-use on an inventory empties it there, security (Lock in a grid, claimed on first use), two dye colours, CoFH Core 1.12 storage and filter GUIs; Void destroys what it collects or is given; creative: endless copies of one item. Kept beside modern's `thermal:satchel`. Looks checked in-game |
| Tesseract (1.7.10) | `thermalexpansion:tesseract`, frames `thermalexpansion:frame_tesseract_empty`, `frame_tesseract_full` | Done: energy, items and fluids between every loaded Tesseract on the same frequency (0-999) and channel, in any dimension; per-resource send / receive / send-receive / blocked modes; public channel or the owner's (private, friends, team); named frequencies saved with the world; redstone control (default low, as 1.7.10); security; frequency and modes kept on the item; 1.7.10 screen and configuration panel; animated frame and starfield core. Looks checked in-game. See [Tesseract](#tesseract) |
| Item Buffer, Fluid Buffer, Lexicon, Factorizer, Mob Catcher, Heat Sink; Florbs and Morbs; Forge Lexicon (TF) | `thermalexpansion:device_{item_buffer,fluid_buffer,lexicon,factorizer,mob_catcher,heat_sink}`, `thermalexpansion:frame_device`, `thermalexpansion:florb`, `florb_magmatic`, `morb`, `morb_reusable`, `morb_stasis`, `thermalfoundation:tome_lexicon` | Done (GameTests, looks checked in the autotest client): 1.12 transfer timings and amounts, side types, redstone control, security, the 1.12 GUIs; Factorizer and Coolant EMI categories; Florbs place fluids, Morbs catch and release mobs, dispensers throw both; the Stasis Morb is finished by the port. See [Devices, Florbs, Morbs and the Forge Lexicon](#devices-florbs-morbs-and-the-forge-lexicon) |
| Acquisition Apparatus (1.12 `block/apparatus`, finished by the port) | `thermalexpansion:apparatus_collector` | Done (GameTests, looks checked in the autotest client): 1.12 `TileCollector` (directional 3 x 3, 2 deep area, 16-tick cycle, redstone control, push-through to Output sides, `StuffedInv` retry buffer, charge slot); finished by the port: energy per operation, levels (Machine profile), Area augments, equipment mode, GUI, recipe. Not a duplicate of `thermal:device_collector`. See [Acquisition Apparatus](#acquisition-apparatus) |
| Reactant and Enervation dynamos | `thermalexpansion:dynamo_reactant`, `thermalexpansion:dynamo_enervation` | Done: modern dynamo blocks with 1.12 levels, 40 RF/t base, 1.12 fuels as recipes (`thermalexpansion:reactant_fuel`, `enervation_fuel`) with EMI categories, Enervation drains Redstone Flux items, 1.12 GUI backgrounds; see [Reactant and Enervation Dynamos](#reactant-and-enervation-dynamos). Looks checked in-game |
| Sponges, Plates, Illuminators, Machinist's Workbenches, Autonomous Activator, Terrain Smasher (1.7.10) | `thermalexpansion:sponge_{basic,magmatic,creative}`, `plate_{frame,signal,impulse,translocate,charge,excursion,teleport}`, `illuminator`, `lumium_lamp`, `radiant_lamp`, `frame_illuminator`, `workbench_{basic,hardened,reinforced,resonant,creative}`, `schematic`, `device_activator`, `device_breaker`; `thermal:area_depth_augment` | Done: every 1.7.10 type with its behaviour, screen, 1.7.10 textures and recipes; 1.12's unfinished Illuminator and apparatus Breaker/Activator merged in, and the unfinished parts finished. Looks checked in-game. See [Thermal Expansion 1.7.10 blocks](#thermal-expansion-1710-blocks) |
| Metal tools/armor Tools Complement lacks (TFEquipment) | `thermalfoundation:<metal>_<kind>` | Done: aluminum, platinum and steel tool and armor sets; bows, fishing rods, shears, shields and horse armor of all twelve 1.12 metals; iron/gold/diamond bows, rods, shields and gold/diamond shears; 1.12 numbers, textures, models and recipes. Iridium and Mana Infused (mithril) sets, commented out in 1.12, finished by the port. Looks checked in-game. See [Equipment](#equipment) |
| Elemental fluids and dusts: Blazing Pyrotheum, Gelid Cryotheum, Zephyrean Aerotheum, Tectonic Petrotheum, Primal Mana | fluids `thermalfoundation:<name>` (`_flowing`), blocks `fluid_<name>`, `<name>_bucket`, `dust_<name>` | Done: real fluids with source/flowing blocks and buckets, 1.12 properties, every 1.12 world and entity effect (Aerotheum flows upwards), drowning/fog through Fluid Physics and CoFH's fluid hooks, the 1.12 production chain (crafting, Magma Crucible, Centrifugal Separator, Magmatic Dynamo, Transposer cryotheum fills) and the Thermal Dynamics/kit recipes switched back to them. Mana Dust's recipe and Mana's commented-out transmutations finished by the port. Looks checked in-game ([below](#elemental-fluids-and-dusts)) |
| Arcane Ensorcellator (no modern counterpart) | `thermalexpansion:machine_enchanter`, Recombinant Focus `thermalexpansion:machine_enchanter_empowered_augment` | Done: modern machine with 1.12 levels, every 1.12 enchanting recipe (`thermalexpansion:enchanter`), Arcana Slot lock, 1.12 GUI; the empowered mode 1.12 left unfinished is finished by the port (`thermalexpansion:enchanter_empowered`, max-level books with the Recombinant Focus); EMI categories. See [Arcane Ensorcellator](#arcane-ensorcellator). Looks checked in-game |
| 1.12 machines with modern counterparts as separate blocks; machine augments; dynamos and devices modern already has | | Not ported by design: modern's machines get 1.12's levels instead (no duplicates) |

### Recipe substitutions

| 1.12 | 1.19.2 |
| --- | --- |
| Electrum Flux Transmission Coil (`powerCoilElectrum`) | `thermal:rf_coil` |
| `dustObsidian` (Petrotheum Dust) | `#forge:dusts/obsidian` (e.g. Mekanism), `#c:obsidian_dusts` or an obsidian block: modern Thermal has no obsidian dust |
| Centrifugal Separator: 2 Petrotheum Dust → 2 basalz powder, obsidian dust, redstone | `thermal:centrifuge` without the obsidian dust |
| Magma Crucible (`crucible_tf.json`): dust → 250 mB, 8,000 RF | `thermal:crucible`, same amounts and energy |
| Magmatic Dynamo: Pyrotheum 2,000,000 RF per bucket | `thermal:magmatic_fuel`, 2,000,000 RF per bucket (twenty times modern lava) |
| Fluid Transposer cryotheum fills (`TransposerManager`) | Fluid Encapsulator (`thermal:bottler`) recipes under `thermalexpansion`, same amounts and energy; the crystal fills are not ported (modern Thermal has no 1.12 crystals) |
| Mana Dust, Primal Mana (no recipe in 1.12) | Finished by the port: one of each elemental dust and lapis lazuli craft a Mana Dust; the Magma Crucible melts it into 250 mB |
| `blockGlassHardened` | `#thermal:glass/hardened` |
| Redstone Servo (`ItemMaterial.redstoneServo`: tank, cache, reservoir) | `thermal:redstone_servo` |
| `chestWood` (cache, strongbox), `blockGlass`, `blockWool`, `leather`, `cobblestone` | `#forge:chests/wooden`, `#forge:glass`, `#minecraft:wool`, `#forge:leather`, `#forge:cobblestone` |
| `blockRockwool` (satchel, void satchel) | `#thermal:rockwool` |
| `dustCryotheum`, `dustPyrotheum` (Signalum/Resonant Flux Capacitor and Reservoir) | `#forge:dusts/cryotheum`, `#forge:dusts/pyrotheum` (Thermal Foundation's legacy dusts) |
| Shaped upgrade recipes of the metadata tools (`addShapedUpgradeRecipe`) | `thermalfoundation:shaped_upgrade` with the input level checked (`from`) and shown (key `nbt`) |
| Colour recipes (`ShapelessColorRecipe`, `ShapelessColorRemoveRecipe`) | `thermalexpansion:color` special recipe (EMI shows examples) |
| Satchel lock recipe (`addShapelessSecureRecipe`) | cofh_core's securable recipe (`thermalexpansion:satchel` in `#cofh_core:crafting/securable`) |
| Fluid Transposer frame fills (4,000 mB Destabilized Redstone, 16,000 RF) | Fluid Encapsulator with 4,000 mB `thermal:redstone`, 16,000 RF |
| Tesseract Frame fill: Fluid Transposer, 16,000 RF + 1,000 mB `fluidEnder` (1.7.10) | Fluid Encapsulator (`thermal:bottler`), 16,000 RF + 1,000 mB `thermal:ender` |
| `gemDiamond`, `ingotEnderium`, `ingotSilver`, `ingotBronze` (Tesseract, Tesseract Frame) | `#forge:gems/diamond`, `#forge:ingots/enderium`, `#forge:ingots/silver`, `#forge:ingots/bronze` |
| Tesseract secure recipe (`TECraftingHandler.addSecureRecipe`) | cofh_core's lock recipe (Tesseract added to `#cofh_core:crafting/securable`), or a Lock used on the placed Tesseract |
| `dustWood` (Sponges, 1.7.10) | `#forge:sawdust` (modern Thermal's Sawdust) |
| `slimeball` (Plain Sponge) | `minecraft:slime_ball` |
| Hardened Glass `blockGlassHardened` (Plates, lights, Illuminator Frame) | `thermal:obsidian_glass` |
| Redstone Reception / Transmission Coils `powerCoilGold`/`powerCoilSilver` (Plates, Activator) | `thermal:rf_coil` |
| Pneumatic Servo `pneumaticServo` (Terrain Smasher) | `thermal:redstone_servo` |
| `thermalexpansion:machineTin` (devices) | `#forge:ingots/tin` |
| Hardened Energy Cell (Teleport Plate) | `thermalexpansion:cell` at `Level: 1` (a `fabric:nbt` ingredient) |
| Fluid Transposer fills of plates and the Illuminator (Destabilized Redstone, Energized Glowstone, Resonant Ender) | Fluid Encapsulator (`thermal:bottler`) with `thermal:redstone`, `thermal:glowstone`, `thermal:ender`, same amounts |
| Workbench tier upgrades (`RecipeUpgrade`, contents kept) | `thermalexpansion:crafting_shaped_nbt` (copies the lower workbench's tag); the Basic and Hardened recipes with a Basic Strongbox use the classic `thermalexpansion:strongbox` at Basic level and move its contents into the workbench (they match only while its stacks fit; its level and Holding enchantments are not copied) |
| `dyeBlue` (Schematic) | `#forge:dyes/blue` |
| Invar Pickaxe `toolInvarPickaxe` (Terrain Smasher) | `tools_complement:invar_pickaxe`; the Diamond Pickaxe option is `Device.Breaker.Recipe.RequireDiamondPickaxe` |
| Chest (Activator) | `#forge:chests/wooden` |
| Axial Enhancement (1.12 `apparatusDepth`, no recipe) | Finished by the port: `thermal:area_depth_augment` from a piston, iron gear, two tin ingots and a redstone servo (the Radial Enhancement's recipe with a piston on top) |
| `ingotAluminum`, `ingotPlatinum`, `ingotIridium`, `ingotMithril` (equipment) | `forge:ingots/<metal>` (bridged to `c:<metal>_ingots`); the recipes load only when a mod fills the tag (`fabric:tags_populated`) |
| `stickWood`, `string`, `blockWool`, `gemDiamond` (equipment) | `forge:rods/wooden`, `forge:string`, `#minecraft:wool`, `forge:gems/diamond` |
| Device Frame (`ItemFrame.frameDevice`) | Ported as `thermalexpansion:frame_device` (1.12 recipe; modern Thermal has no device frame) |
| Redstone Servo (`ItemMaterial.redstoneServo`), Crystal Slag, Rosin glob, `dustWood` | `thermal:redstone_servo`, `thermal:slag`, `thermal:rosin`, `#forge:dusts/wood` |
| `chestWood`, `blockGlass`, `workbench`, `gearIron`/`gearCopper` | `#forge:chests/wooden`, `#forge:glass`, the vanilla Crafting Table, `#forge:gears/iron`/`#forge:gears/copper` |
| Florb fills (Fluid Transposer, 1,600 RF, every placeable fluid) | Fluid Encapsulator default fill recipes made at every reload for every placeable fluid (1,600 RF times the Encapsulator's energy scale), shown in EMI like the bucket fills |
| Stasis Morb (no 1.12 recipe) | Designed: Reusable Morb + 2 Cryotheum Dust (`#forge:dusts/cryotheum`) + Packed Ice |
| Acquisition Apparatus (no 1.12 recipe: `BlockApparatus#addRecipes` was empty) | Designed in the 1.12 machine/device shape: Hopper over tin ingots (`#forge:ingots/tin`) and `thermal:machine_frame`, copper gears (`#forge:gears/copper`) and `thermal:rf_coil` |

### Tesseract

Ported from Thermal Expansion 4 (`TE_1.7.10`: `block/ender/{BlockEnder,TileTesseract,ItemBlockEnder}`,
`gui/client/ender/GuiTesseract`, `gui/element/{TabConfigTesseract,ListBoxElementEnderText}`,
`render/{RenderTesseract,RenderTesseractStarfield}`) and the CoFH Core / CoFH Lib 1.7.10 ender registry
(`RegistryEnderAttuned`, `cofh.lib.transport.{EnderRegistry,ServerEnderChannelRegistry}`).

| 1.7.10 | 1.19.2 Fabric |
| --- | --- |
| `EnderRegistry`: input/output lists per channel and frequency, filled when a Tesseract registers | `TesseractRegistry`: one list of loaded Tesseracts per channel and frequency (all dimensions); modes are read when sending, so a mode change needs no re-registration. Tesseracts register on load/tuning and leave when broken, retuned or unloaded (`setRemoved`), and re-check their registration every tick |
| Channel `_public_` or the owner's lower-case name | `_public_` or the owner's UUID (private, friends and team share the owner's channel, as all non-public modes did in 1.7.10); unowned Tesseracts are public |
| `EnderFrequencies.cfg` in the save | `TesseractFrequencies` saved data (`data/thermalexpansion_tesseract.dat`, overworld storage); names up to 30 characters |
| `RegistryEnderAttuned.Packet`, tile info packets | `thermalexpansion:tesseract` channel: the screen sends settings and name changes; the server applies them only for a player with that Tesseract's screen open and access to it, and sends the channel's names to players whose open screen uses it (1.7.10 marked this FIXME) |
| Items: one slot; a stack is sent at once and an undeliverable rest waits in the slot (retried every 32 ticks, lost when broken) | The Tesseract is a Fabric Transfer API participant: an insert goes to the receivers' neighbours inside the caller's transaction, so it takes only what they can take now and stores nothing. Only a cofh.lib handler asked to execute inside a transaction's close callbacks (which may not open transactions) keeps what it was given and sends it next tick, refusing more of that resource meanwhile; waiting items drop when broken |
| `isSendingEnergy` etc. stop a Tesseract receiving its own send | Kept, plus a global guard: while any Tesseract sends a resource, no Tesseract may start sending that resource, so loops through other blocks cannot recurse (1.7.10 could) |
| Receivers skip adjacent Tesseracts; round robin over receivers and sides (`*TrackerRemote`, `*TrackerAdjacent`) | Same; trackers advance only when the transaction commits |
| Tesseract Frame (Empty/Full) metadata frame blocks | Items `frame_tesseract_empty`/`frame_tesseract_full` (crafting components only), drawn as the frame without / with the Ender core |
| CCL block renderer, starfield shader (or end-portal texture layers) | Fabric renderer API model (`render/TesseractModel`: frame outside, inner walls 0.1875 in, animated active textures when tuned and enabled, still Resonant Ender core when untuned); tuned cores are drawn by a block entity renderer with vanilla's end portal render type (`render/RenderTesseract`) |
| `GuiTesseract` (GuiBaseAdv text fields, list box, slider), `TabConfigTesseract`, `TabRedstone`, `TabSecurity`, `TabInfo` | `GuiTesseract` on the 1.7.10 background with vanilla text fields and the 1.7.10 buttons; list rows drawn in code (tuned frequency on Resonant Ender); `TesseractConfigPanel` with the 1.7.10 mode icons; cofh.core redstone, security and info panels; the info panel also carries 1.7.10's tutorial tab text |

Finished by the port: 1.7.10 only told the player who changed a frequency name about it (its `ALTER_NAME_LIST`
handler is marked FIXME); every player with a screen on that channel now gets the new list.

Gaps and differences:
- Unloaded Tesseracts are not linked (as in 1.7.10); nothing force-loads chunks.
- Throughput is unlimited per call, as in 1.7.10; the sender's neighbour decides how much it pushes.
- 1.7.10's `IEnderAttuned#setFrequency` API for other mods (only for public Tesseracts) has no counterpart.
- 1.7.10 shipped BuildCraft gate trigger textures (`Trigger_Tesseract_*`) but no trigger code; they are not ported (this
  jar has no BuildCraft gate integration).
- 1.7.10's `Sky_Ender` texture (the starfield without shaders) is not needed: the end portal render type always works.
- A cofh.lib adapter that simulated an item insert into the Tesseract and executes it in a close callback gets the
  items accepted into the waiting list even if the receivers filled up in between; they are delivered when there is
  room.

### Machine levels

Thermal Expansion 1.12 kept one block per machine and dynamo with the level in NBT; the port gives modern Thermal's own
blocks that system instead of adding the 1.12 machine blocks, so there is one block per machine type.

| 1.12 machine | Modern block | Levels |
| --- | --- | --- |
| Redstone Furnace, Pulverizer, Sawmill, Induction Smelter, Phytogenic Insolator, Centrifugal Separator, Magma Crucible, Fractionating Still, Alchemical Imbuer | `thermal:machine_furnace`, `_pulverizer`, `_sawmill`, `_smelter`, `_insolator`, `_centrifuge`, `_crucible`, `_refinery`, `_brewer` | 1.12 (Machine) |
| Compactor | `thermal:machine_press` | 1.12 (Machine) |
| Fluid Transposer | `thermal:machine_bottler` | 1.12 (Machine) |
| Glacial Precipitator | `thermal:machine_chiller` | 1.12 (Machine) |
| Sequential Fabricator | `thermal:machine_crafter` | 1.12 (Machine) |
| Energetic Infuser | `thermal:charge_bench` | 1.12 (Machine) |
| Igneous Extruder | `thermal:device_rock_gen` | 1.12 (Machine): the level scales the output rate (1/1.5/2/2.5/3 blocks per cycle, fractions carried over); it takes no augments |
| (no 1.12 machine) | `thermal:machine_pyrolyzer`, `thermal:machine_crystallizer` | 1.12 (Machine), as modern machines |
| Arcane Ensorcellator | none in modern Thermal | Ported as a new tiered machine (see its section) |
| Steam, Magmatic, Compression, Gourmand, Numismatic dynamos | `thermal:dynamo_stirling`, `_magmatic`, `_compression`, `_gourmand`, `_numismatic` | 1.12 (Dynamo) |
| (no 1.12 dynamo) | `thermal:dynamo_lapidary`, `thermal:dynamo_disenchantment` | 1.12 (Dynamo), as modern dynamos |
| Reactant, Enervation dynamos | none in modern Thermal | Ported as new tiered dynamos (see their section) |

Per-level stats (1.12 `TileMachineBase`/`TileDynamoBase`: `POWER_SCALING` 100/150/200/250/300 percent, `ENERGY_SCALING`
100 so RF per operation is unchanged, `NUM_AUGMENTS` 0/1/2/3/4; 1.12 storage was 1,000 x RF/t, so it scales with the
same factor). The base values stay modern's (configurable per machine), so for example the Redstone Furnace and a
Magmatic Dynamo:

| Level | Scale | Augment slots | Redstone Furnace RF/t / storage / receive | Magmatic Dynamo RF/t / storage / send |
| --- | ---: | ---: | --- | --- |
| Basic | 1x | 0 | 20 / 50,000 / 200 | 40 / 50,000 / 400 |
| Hardened | 1.5x | 1 | 30 / 75,000 / 300 | 60 / 75,000 / 600 |
| Reinforced | 2x | 2 | 40 / 100,000 / 400 | 80 / 100,000 / 800 |
| Signalum | 2.5x | 3 | 50 / 125,000 / 500 | 100 / 125,000 / 1,000 |
| Resonant | 3x | 4 | 60 / 150,000 / 600 | 120 / 150,000 / 1,200 |
| Creative | 3x | 4 | never runs out of energy (port addition; 1.12 creative machines only unlocked creative augments) | full output without fuel (port addition) |

- **Where it lives.** `ThermalTiers` profiles (`MACHINE`, `DYNAMO`, `INTEGRAL`) in modern `cofh.thermal.lib.util`; the
  level is the base-mod attribute, set in `AugmentableBlockEntity#resetAttributes` before any storage is resized, so
  augments still multiply on top. Augment slots above the level's count accept nothing and are hidden in the screen
  (the augment tab is gone at Basic, as in 1.12); a slot that still holds an augment stays visible so it can be taken out.
  `config/thermalexpansion-server.toml` has 1.12's `[Machine]`/`[Dynamo]` options (Upgradable, Creative, ClassicCrafting,
  UpgradeKitCrafting, CustomAugmentScaling + `AugmentSlots`, CustomPowerScaling + `PowerScaling`) and `[Integral]`.
- **Items.** `BlockItemAugmentable` implements `IUpgradeableItem`: one item per level in the creative tab and EMI,
  "Redstone Furnace (Resonant)" with 1.12's rarity, the level's augment slots for the Tinker Bench, kit upgrades in a
  grid behind UpgradeKitCrafting (off by default, as 1.12). EMI shows kit recipes for every level and an information
  page per kind (`/info/tiers/machine`, `dynamo`, `integral`).
- **Looks.** 1.12 drew `machine_overlay_<level>` (coloured corner brackets) over a machine; the port adds that sprite as
  an extra quad on every face of the modern model (`TierOverlays`, through `ReconfigurableBakedModel`,
  `DynamoBakedModel` and `UnderlayBakedModel`; on dynamos it is stretched over the shorter faces, and 1.12's
  dynamo-model overlay layout is not used because modern dynamos have a different model). The Charge Bench and Tinker
  Bench keep their vanilla-JSON models and show their level only on the item.
- **Integral Components** (`thermal:upgrade_augment_1/2/3`: Hardened 2x, Reinforced 3x, Resonant 4x; `_4` was never
  registered) duplicated levels. They stay registered for old worlds but have no recipe, no augment data and are hidden:
  a loose one becomes `thermalfoundation:hardened_upgrade_kit` / `reinforced_conversion_kit` / `resonant_conversion_kit`
  in a player's inventory; one installed in a block becomes that block's level (Hardened 1, Reinforced 2, Resonant 4) when
  the block loads or is placed from an old item; one installed in a tool, minecart or block item becomes the item's level
  (checked every second in player inventories). A block saved before levels existed also rises until its other
  augments fit, so no augment is lost. On machines and dynamos the Resonant Integral Component's 4x becomes Resonant's 3x
  (1.12); everything else keeps its old factor (below).
- **Other blocks and items that took Integral Components** (devices except the Nullifier, the Tinker Bench, modern
  Energy and Fluid Cells, the Flux Drill, Saw, Magnet and Capacitor, Fluid Reservoir, Potion Infuser and Quiver,
  Watering Can, Satchel, Energy and Fluid Minecarts; the add-on round's Harvest Scythe, Seed Bag (through the Satchel),
  Flux Pump, Fluxhook and Wireless Charger, which also took them) get levels on the port's `INTEGRAL` mapping: base mod
  x1/2/3/3.5/4 (the Integral Components' factors, Signalum between), modern slot counts, no Creative. 1.12 devices had
  no levels (`TileDeviceBase#setLevel` forces 0), so this is not 1.12 behaviour; it keeps one upgrade path instead of
  two. Placed blocks take kits in the world; tools and minecarts are upgraded with a kit in a crafting grid; their name
  shows the level once above Basic.
- **Guidebook.** The Integral Components entry is now "Levels and Upgrade Kits" (same id, so every link still works; the
  translated copies were removed so Patchouli falls back to the English entry); English pages that listed Integral
  Components link to it as "Levels (Upgrade Kits)"; the Igneous Extruder and Holding pages give the level figures.
  Translated pages other than that entry still say "Integral Components".
- **Gaps.** 1.12's `SmallStorage`, `DisableAutoInput/Output` and level-gated auto-input/output/redstone control are not
  ported (modern machines have those features at every level).

### Elemental fluids and dusts
Thermal Foundation 1.12's `TFFluids` elemental fluids and `ItemMaterial` dusts, registered by `TFElementals` (one line
in `TFLegacyParts`); classes in `cofh.thermalfoundation.fluid`.
- **Content.** Fluids `thermalfoundation:pyrotheum`, `cryotheum`, `aerotheum`, `petrotheum`, `mana` (and `_flowing`),
  blocks `fluid_<name>` (1.12's registry names), buckets `<name>_bucket` (1.12 used Forge's universal bucket; named
  "<fluid> Bucket"), dusts `dust_<name>` (1.12 `material` 1024-1028) tagged `#forge:dusts/<name>` (with the generated
  `c:<name>_dusts` bridges). No equivalent fluid or dust exists in modern Thermal or the Tekxit 4 pack. 1.12's
  luminosity, density, viscosity, temperature, rarity, tick rates, hardness and particle colours are kept.
- **Infrastructure.** CoFH's modern fluid helpers (`FluidCoFH`, `FlowingFluidCoFH`, `FluidAttributes`,
  `FluidRenderRegistration`): Fabric fluid variant attributes (tanks, ducts, EMI), world and GUI rendering, the
  underwater overlay and fog (the particle colour, as 1.12's `getFogColor`, 3-6 blocks deep) through CoFH's fog hooks.
  Entity physics through the Fluid Physics library: no swimming (1.12's custom materials had none), drowning in
  Cryotheum, Petrotheum and Mana (1.12 counted the head as inside a fluid of non-negative density; Pyrotheum excluded
  itself). Aerotheum has no entity physics (new `FluidAttributes.Properties#entityPhysics(false)`): 1.12 never counted
  entities as inside a negative-density fluid, and its effects work by touch.
- **World effects** run at the start of each scheduled fluid tick (1.12 `updateTick`: placement and neighbour changes):
  Pyrotheum ignites flammable neighbours, puts fire on top of solid ones and bakes cobblestone/ice/water to stone,
  sand to glass, clay to terracotta, grass to dirt, melts snow and turns cobblestone stairs (1.12 `stone_stairs`) into
  stone brick stairs keeping their shape; Cryotheum freezes water and lava sources (ice, obsidian) and flowing water
  and lava (snow, stone), turns grass blocks to dirt, withers leaves (`#minecraft:leaves`), grass and ferns, puts out
  fire and snows on top of solid blocks; Petrotheum breaks stone, cobblestone, stone bricks and mossy cobblestone to gravel (only the six faces,
  as 1.12; `Extreme` breaks and drops any stone block); Mana transmutes (dirt, coarse dirt, glass, redstone and lapis
  ore with their deepslate forms, farmland, lead ore and blocks to gold) or leaves snow or fire on solid blocks and gives
  a redstone signal of 15. Pyrotheum, Cryotheum, Petrotheum and Mana sources sink through their own flow (Pyrotheum
  also into flammable blocks). 1.12's options are `[Fluid.<Name>]` in `config/thermalexpansion-server.toml`.
- **Entity effects** (1.12 `onEntityCollidedWithBlock`, in `entityInside`): Pyrotheum slows and burns (2, armour
  piercing fire damage, "death.attack.pyrotheum") all but fire-immune entities and detonates creepers (power 6,
  mobGriefing); Cryotheum puts out, slows and chills (2; Blazes 10) and turns zombies and creepers into snow golems,
  hastening and healing Blizzes and snow golems; Aerotheum caps living entities' motion, halves falls, gives
  Levitation to the living and scatters projectiles; Petrotheum gives Haste; Mana teleports touching entities now and
  then (1.12's offsets of +8 to +24 blocks are kept).
- **Aerotheum** rises: vanilla fluids only flow down, so it has its own mirror image of vanilla's flow (a block above
  Aerotheum is a rising column; a block that cannot rise spreads sideways two levels per block, without vanilla's slope
  search). Sources float up through their column and dissipate above `MaxHeight` (120) or near it under a ceiling.
  Spreading layers render on the floor of their block space (vanilla's renderer).
- **Production and uses.** Dust crafting (1.12 recipes), Magma Crucible (`thermal:crucible`, 250 mB per dust, 8,000 RF),
  Centrifugal Separator (`thermal:centrifuge`), Pyrotheum as Magmatic Dynamo fuel (2,000,000 RF per bucket), the Fluid
  Transposer's cryotheum fills as Fluid Encapsulator recipes, and the 1.12 recipes that took them: the Cryo-Stabilized
  Fluxduct and Viaduct fills, the Signalum and Resonant Upgrade Kits (see the substitution tables).
- **Finished by the port.** 1.12 registered Mana Dust and Primal Mana without any way to make them: Mana Dust is
  crafted from one of each elemental dust and lapis lazuli, and melts into Primal Mana like the others. Mana's
  transmutations 1.12 kept commented out are enabled with their 1.19 blocks: stained glass to glass, diamond ore to tin
  ore (1.12 `blockOre` 1), cauldron to orange carpet, cactus to a cake with five bites eaten, enchanting table to
  brewing stand, bookshelf to chest, ender chest to a Resonant Ender source, dragon egg to bedrock, double smooth stone,
  sandstone and quartz slabs to their smooth blocks.
- **Adaptations.** Vanilla flow loses a whole number of levels per block, so the fluids spread three blocks from a
  source (1.12: four for Pyrotheum and Cryotheum, five for the others). As in 1.12 (`canDisplace`) they never displace
  other fluids. Interaction sounds play (1.12 called the client-only `playSound` on the server, so Pyrotheum's and
  Petrotheum's were silent). Drips under ceilings are coloured dust particles. 1.12's silver to mithril (Mana) and
  Energized Glowstone to glowstone (Cryotheum) are not reproduced: there is no mithril, and modern Thermal's glowstone
  fluid has no block.
- **Not reproduced.** Forge's face-sensitive fire hooks (Pyrotheum's `isFlammable` on its sides, `getFireSpreadSpeed`
  800, `isFireSource`): vanilla's flammability has no face, so registering the block would let fire burn forever on top
  of every pool, which 1.12 never allowed; Pyrotheum still lights its surroundings through its own tick. Thermal
  Expansion 1.12's other uses (Pulverizer/Redstone Furnace augment fluids, Reactant and Enervation dynamo fuels,
  coolant, Arcane Ensorcellator, Insightful Condenser catalyst) belong to machines this port replaces with modern ones.
- **Assets.** The fluid textures are Thermal Foundation 1.12's (`textures/blocks/fluid`); modern Thermal already ships
  byte-identical copies under `thermal:block/fluids`, which the fluids use. The dust textures (animated) are copied from
  1.12. The bucket icons are composited by the port from modern Thermal's redstone bucket and the fluid textures.
- **EMC.** Dusts follow their crafting recipes; a bucket is an empty bucket and four dust (the crucible's 250 mB each);
  the Cryo-Stabilized Fluxduct, Viaduct and (so the encapsulator never gains) the Linking Viaduct are priced at their
  Fluid Encapsulator inputs (`emc/policy.json`).
- **EMI.** Three information pages per fluid (blocks, entities, making and uses) with its bucket and dust; every recipe
  shows through EMI's and Thermal's plugins.
- **Tests.** `ThermalFoundationElementalGameTests`: registration (fluids, blocks, buckets with Fabric fluid storage,
  dust tags, attributes, Fluid Physics), bucket place/pick up, each fluid's world effects in place (Cryotheum: ice,
  obsidian, leaves, snow; Pyrotheum: stone, glass, water, terracotta, corner stairs, fire; Petrotheum: gravel, faces
  only; Mana: grass, sand, gold, lapis, lit lamp, the finished transmutations), Aerotheum rising and levitating, sources
  sinking, entity effects (burning, fire immunity, creeper explosion, snow golems, Blaze damage, extinguishing, Haste),
  the crafting/crucible/centrifuge/Magmatic recipes and the Thermal Dynamics, kit and Transposer recipes.
- **In-game check.** The legacy autotest client (`LegacyAutotestElementals`) shows each fluid as a two-deep pool of
  sources and a source spreading into flowing fluid on the floor, inside a windowed Hardened Fluiduct and a Fluid Cell,
  Aerotheum rising in a column, the fog seen from inside each pool, the buckets and dusts in the hotbar, and with EMI
  an information page and the recipes and uses of Cryotheum and Pyrotheum Dust.

### Thermal Expansion 1.7.10 blocks

Ported from Thermal Expansion 4 (`TE_1.7.10`: `block/sponge`, `block/plate`, `block/light`, `block/workbench`,
`block/device/{TileActivator,TileBreaker,TileDeviceBase}`, their GUIs and containers) and CoFH Core 1.7.10
(`CoFHFakePlayer`, `SignalAir`), with 1.7.10 textures under `textures/block/te1710/`, `gui/te1710/` and
`item/te1710/` (1.12 copies reused where byte-identical), 1.7.10 translation keys in every language 1.7.10 shipped,
EMI information pages and GameTests (`ThermalExpansion1710{Sponge,Plate,Light,Workbench,Device}GameTests`). Recipes:
`scripts/legacy_recipes/te1710_*.py` (substitutions above).

| 1.7.10 | 1.19.2 Fabric |
| --- | --- |
| `BlockSponge` (Plain, Magmatic, Creative) | Same three; on placement a dry sponge soaks up every source of one fluid in the 3x3x3 cube and fills the cube with invisible `thermalexpansion:air_barrier` blocks until broken; the Plain Sponge leaves fluids of 1,000 K and up alone; the soaked fluid is kept on the item (Fabric fluid storage drains it) |
| `BlockPlate` + `TilePlate*` | Seven blocks; plates lie on any face and point where clicked; Signal (CoFH `SignalAir` reused), Impulse (launch; client-side push for players), Translocate, Charge (Team Reborn Energy items), Excursion (`thermalexpansion:air_force` beam), Teleport (frequencies in world saved data, `TeleportRegistry`, separate from Tesseracts; 130-tick wait as 1.7.10); 1.7.10 screens and plate models built in code |
| `BlockLight` (Illuminator, Lumium Lamp, Radiant Lumium Lamp) and 1.12's commented-out `BlockLight` | One block per type with the 1.12 ids; the 1.7.10 nine styles, six redstone modes, colours (dye or screen), dim mode and the Radiant halo |
| `BlockWorkbench` (Basic..Resonant, Creative), `ItemDiagram` Schematic | Five blocks with the 1.7.10 inventory/schematic sizes and GUIs; ghost 3x3 grid crafting from the inventory; Schematics write and load recipes; upgrades keep contents; the Basic and Hardened Workbench can also be made from a Basic Strongbox, keeping its contents |
| `TileActivator` (and 1.12's apparatus Activator, lang and textures only) | `thermalexpansion:device_activator`: the "[CoFH]" fake player (`FakePlayer1710`, a connectionless `ServerPlayer`, since Fabric API 0.77 has no fake player) uses the nine slots every 16 ticks while redstone control allows (and on a pulse into empty space): right click on the block in front (or the one below/above it when aiming 45 degrees into empty space), then on a creature, then in the air; left click mines at the held tool's speed or attacks; 20 RF per action, 24,000 RF buffer, 60 RF/t, charge slot; settings click/sneak/slot order/aim on the 1.7.10 sheet buttons |
| `TileBreaker` and 1.12's apparatus `TileBreaker` (one block) | `thermalexpansion:device_breaker`: 1.7.10 behaviour (no energy, every 16 ticks: push the buffered drops to the output sides, default the back, and only when empty break as the fake player; drops plus loose items within two blocks, as CoFH Lib's `breakBlock`) plus 1.12's area: device augment slots take Radial (`thermal:area_radius_augment`) and Axial (`thermal:area_depth_augment`) Enhancements for radius and depth |
| `TileDeviceBase` side config, `allowYAxisFacing` | `TileDevice1710Base` on modern `AugmentableBlockEntity` with a `ReconfigControlModule`: six facings (wrench turns), the face unconfigured, the back the default output; Activator none/input/output/both, Smasher none/output; 1.7.10 config overlays in the model and the side panel |
| Forge `PlayerInteractEvent`, `BreakEvent` | Fabric `UseBlockCallback`/`UseItemCallback` (fired by `ServerPlayerGameMode`), `UseEntityCallback`, `AttackBlockCallback`, `AttackEntityCallback` and `PlayerBlockBreakEvents` are invoked for the fake player, so protection mods can stop the devices |

Finished by the port (unfinished upstream): the Signal Plate's collision-mode button and the plates' secure filter
toggle (fields with no control in 1.7.10); Impulse Plate item insertion; the workbench `gridClear`/`noRecipe` texts;
1.12's commented-out Illuminator (one block set, 1.7.10 behaviour); the Activator releases bows and other
use-on-release items at its next activation (1.7.10 held them forever); the Terrain Smasher's fluid mode
(`augmentFluid`, which nothing in 1.7.10 or 1.12 switched on) is always on: a fluid source in front goes into a fluid
handler on an output side when that takes the whole bucket, and is left alone otherwise (1.7.10 deleted fluids); 1.12's
apparatus depth/radius augments (commented out) are modern Thermal's Radial and the finished Axial Enhancement; the
Smasher's held drops drop when it is broken (1.7.10 lost them).

Known gaps:

- 1.7.10's device augments (`RecipeAugmentable` defaults) have no counterpart; 1.12's apparatus energy use was never
  written and the Terrain Smasher needs no power, as in 1.7.10.
- Sponges ignore waterlogged blocks; EMI cannot fill a workbench grid; shift + right click on a Schematic loads it into
  the grid only.
- 1.12's apparatus textures and `apparatus` lang keys are not used (the 1.7.10 device textures are).
- Pattern diagram: declared in 1.7.10's `ItemDiagram` enum with no code, texture or lang, so there is nothing to finish
  from.

### Reactant and Enervation Dynamos

Thermal Expansion 1.12's two dynamos modern Thermal never had, as modern dynamo blocks under `thermalexpansion`.

- **Reactant Dynamo** (`TileDynamoReactant`): one solid reactant plus 100 mB of a fluid fuel per reaction; reactions are
  `thermalexpansion:reactant_fuel` recipes from 1.12's `reactant.json` and `reactant_elemental.json` (sugar, nether
  wart, gunpowder, blaze powder, ghast tear with redstone 80,000-150,000 RF or glowstone 100,000-200,000 RF; each
  elemental dust with the opposite elemental fluid, 400,000 RF, using the port's Thermal Foundation elementals). The
  manager keeps 1.12's 10,000-200,000,000 RF limits. The slot takes only reactants and the tank only reaction fluids.
- **Enervation Dynamo** (`TileDynamoEnervation`): `thermalexpansion:enervation_fuel` recipes (redstone dust 64,000 RF,
  redstone block 640,000 RF; any `#forge:` redstone item via tags) and any item that stores Redstone Flux (CoFH energy
  items or Team Reborn Energy items), drained in place as in 1.12 (as much as the item gives up per fuel cycle; the
  energy augments' multiplier does not apply to drained energy, as in 1.12).
- Both use modern Thermal's dynamo base: 40 RF/t base (1.12 `basePower`), 1.12 levels through the `DYNAMO` profile
  (40/60/80/100/120 RF/t, 0-4 augment slots, kits, level overlays), throttling, augments (fuel efficiency, output,
  throttle), redstone control and security. Models are modern `thermal:block/dynamo_base` with textures cut by the port
  from the 1.12 dynamo texture atlases (top, bottom and side bands, idle and active), and the screens use the 1.12 GUI
  backgrounds (`textures/gui/dynamo/reactant.png`, `enervation.png`) with the 1.12 element positions.
- EMI: `thermalexpansion:reactant_fuel` and `thermalexpansion:enervation_fuel` categories (`TEMachineEmiPlugin`).
- **Not ported (duplicates):** 1.12's mode augments: the Reactant Dynamo's elemental-only "Isentropic Reactant Chamber"
  (elemental reactions already run without it) and the Enervation Dynamo's "Disjunctive Extraction" (enchanted items as
  fuel), which modern Thermal's Disenchantment Dynamo covers. The 1.12 Dynamo "SmallStorage" option is not ported.

### Arcane Ensorcellator

Thermal Expansion 1.12's tenth machine had no modern counterpart (modern Thermal only reserves the id
`machine_enchanter`), so it is ported as a new tiered machine, `thermalexpansion:machine_enchanter`.

- **Machine** (`TileEnchanter`): modern Thermal's machine base (levels on the `MACHINE` profile: 20/30/40/50/60 RF/t,
  0-4 augment slots, kits, level overlays; side configuration, redstone control, security, augments, charge slot).
  Arcana slot, reagent slot, output, and a 10,000 mB Liquid Experience tank (`cofh_core:experience`). As in 1.12 the
  inputs may be in either slot (`isRecipeReversed`), and the Arcana Slot is locked to arcana by default; the lock button
  in the screen toggles it (sent with the config packet).
- **Recipes** (`thermalexpansion:enchanter`, `EnchanterManager`): every 1.12 default (`addEnchantmentBooks`) - a book
  and a reagent make a level I enchanted book; 1.12's tier costs (4,000-60,000 RF, 500-7,500 mB). Generated by
  `scripts/legacy_recipes/te_enchanter.py`; substitutions in the table above.
- **Finished by the port:** 1.12 left the empowered mode half-written (the `Type.EMPOWERED` check and JEI category
  exist, but the recipes in `addDefaultEnchantmentRecipe` and the `machineEnchanterEmpowered` augment are commented out,
  and `ITEM_BOOK2` is undefined). The port registers the augment as the **Recombinant Focus** (1.12's name, tooltip and
  texture, `thermalexpansion:machine_enchanter_empowered_augment`; recipe designed after 1.12's machine specialization
  augments: Redstone Flux Coil, Enderium gear, lapis, book) and `thermalexpansion:enchanter_empowered` recipes for every
  enchantment with more than one level: the same book and reagent make the book at its maximum level for three times
  the next tier's energy and the next tier's experience, the costs the commented-out code gave. Without the focus the
  standard recipes run; with it the empowered one wins where there is one.
- **Looks:** modern `thermal:block/machine_base` with 1.12's `machine_face_enchanter` / `machine_active_enchanter`
  textures (1.12's faces are full opaque faces like modern ones); the screen uses the 1.12 background
  (`textures/gui/machine/enchanter.png`) and element positions, including the lock button and Arcana Slot overlay.
- **EMI:** `thermalexpansion:enchanter` and `thermalexpansion:enchanter_empowered` categories (`TEMachineEmiPlugin`).
- **Not ported:** enchantments 1.19 added after 1.12 (soul speed, swift sneak, trident and crossbow enchantments) get no
  recipes, as 1.12 had none.

### Equipment

Thermal Foundation 1.12's `TFEquipment` (CoFH Core 1.12's `Item*Core` tool classes), limited to what the jar lacks.
Tools Complement (`tools_complement`) already has the tool and armor sets of copper, tin, silver, lead, nickel, bronze,
electrum, invar and constantan and the iron/gold/diamond/netherite sickles, hammers and excavators, and Thermal
Integration's steel and rose gold are materials only, so `cofh.thermalfoundation.init.TFEquipment` registers 141 items:

| Items | Metals | Ids |
| --- | --- | --- |
| Sword, shovel, pickaxe, axe, hoe, sickle, hammer, excavator; helmet, chestplate, leggings, boots | aluminum, platinum, steel; iridium, mithril (finished by the port) | `<metal>_sword` ... `<metal>_boots` |
| Reinforced bow, fishing rod, shears, shield, horse armor | copper, tin, silver, lead, aluminum, nickel, platinum, steel, electrum, invar, bronze, constantan; iridium, mithril (finished by the port) | `<metal>_bow`, `_fishing_rod`, `_shears`, `_shield`, `_horse_armor` |
| Reinforced bow, fishing rod, shield (`ToolSetVanilla`); shears for gold and diamond (iron's are vanilla) | iron, gold, diamond | `<material>_bow` ... |

- **Numbers.** 1.12's tool materials, armor materials and horse armor protection; durability formulas (sickle 4x,
  hammer and excavator 2x, bow +325, fishing rod +5, shears -12, shield +275); attack values of `ItemSwordCore`,
  `ItemAxeCore`, `ItemHammerCore` (8/10 total for harvest level > 0), `ItemHoeCore` (no damage, speed damage - 3);
  bows shoot arrows `1 + damage / 4` times as hard and `1 + efficiency / 20` times as fast and zoom by
  `efficiency / 30` (clamped 0.15-0.30, vanilla materials 0-0.30) while drawn; fishing rods add `level / 2` Luck of the
  Sea and `efficiency / 3` Lure; sickles cut a 7x7 layer, hammers and excavators 3x3. Enchantability is the material's,
  repairs use the material's ingot tag. GameTests check these.
- **Behaviour.** Bows fire through CoFH Core's archery (quivers, Ensorcellation's bow enchantments work), shields block
  (CoFH `IShieldItem`) and wear like vanilla's for players (1 + damage for hits of 3+), go in the off hand from
  dispensers and mobs; shears shear every `Shearable` entity (sheep, Mooshrooms, Snow Golems) and loot blocks as vanilla
  shears (leaves, grass, vines, cobwebs drop themselves), take Efficiency/Unbreaking at the table like vanilla shears.
- **Assets.** 1.12 item textures and models (bow pulling stages, cast rods, 1.12's 3D shield and its blocking pose),
  armor layers as `textures/models/armor/<metal>_layer_N.png`; horse armor textures converted from 1.12's 128x128
  horse layout to 1.19's 64x64 one, face by face (`UPSTREAM.md`). Names are the 1.12 translation keys. Two creative
  tabs, `thermalfoundation:tools` and `thermalfoundation:armor`.
- **Iridium and mithril: finished by the port.** 1.12 (and 1.10/1.11) left `// IRIDIUM` and `// MITHRIL` in every
  equipment enum, with materials, translations and art missing. The port registers both full sets and extras with
  designed numbers: iridium tool material (level 4, 1800 uses, efficiency 8, damage 4, enchantability 10), armor
  (factor 40, 3/6/8/3, enchantability 10, toughness 3, diamond sound), horse armor 13 - the hardest metal, above
  platinum; Mana Infused Metal (enchanted silver) tools (level 3, 1000 uses, efficiency 12, damage 3, enchantability
  28), armor (factor 30, 3/5/7/3, enchantability 28, toughness 1.5, gold sound), horse armor 11. Textures are derived
  from the platinum ones, recoloured into the palettes of TF 1.12's iridium and mithril ingot/nugget/gear/plate/coin/dust
  art (`UPSTREAM.md`); names follow 1.12's ("Iridium ...", "Mana Infused ...") as new keys.
- **Aluminum, platinum, iridium and mithril** have no ingot in the jar (Tekxit gets them from other mods on `c:` tags).
  Their items exist, but their recipes load, and the items show in the creative tabs and EMI, only when
  `forge:ingots/<metal>` has an item; without one they are excluded from EMC.
- **Tags.** `forge:tools/<metal>`, `forge:armor/<metal>`, `forge:tools/{swords,axes,pickaxes,shovels,hoes,bows,
  fishing_rods,shields}`, `forge:shears`, `forge:armors/*` (and the bridged `c:` tags).
- **Not ported.** Stone and wooden variants (1.12 disabled them by default) and 1.12's per-item Equipment config (every
  recipe is on). `TFCrafting`'s vanilla horse armor recipes: ProjectE and Item Alchemy value vanilla horse armor above
  the ingots, so the recipes would gain EMC.
- **Gaps.** Shears do not carve pumpkins, harvest beehives or disarm tripwire (vanilla checks `minecraft:shears`;
  1.12's shears did not do these either).

### Tiered storage

Thermal Expansion 1.12's `block/storage/{BlockTank,TileTank,ItemBlockTank,BlockCache,TileCache,ItemBlockCache,
BlockStrongbox,TileStrongbox,ItemBlockStrongbox}`, `item/{ItemCapacitor,ItemReservoir,ItemSatchel}`,
`gui/{client,container}/storage/*` and `render/{BakeryTank,BakeryCache,RenderCache,RenderStrongbox,item/ModelReservoir}`,
registered by `TEStorage`/`TEStorageItems` (one line in `TELegacyParts`); classes in `cofh.thermalexpansion.block.storage`,
`.item`, `.gui` and `.render`.
- **Blocks.** Tank, cache and strongbox block entities extend modern `AugmentableBlockEntity` (levels, kits, security,
  redstone control, Holding); 1.12's per-kind options are `[Storage.Tank|Cache|Strongbox]` (`Creative`, `Securable`,
  `ClassicCrafting`, `UpgradeKitCrafting`, `BaseCapacity`). Each drops itself with its level and contents
  (`cofh_core:nbt_sync`) and is mined with a pickaxe. Fluids and items cross through CoFH handlers, which the Fabric
  Transfer API sees (`FabricTransfer`): the tank from every side (fill from below refused while auto-output is on),
  the cache as one slot, a public strongbox as its slots.
- **Opening screens.** 1.12 opened the tank's (and, had it been enabled, the cache's) configuration screen with
  Thermal Foundation's Multimeter, which the port does not have: an empty-handed use opens the tank's screen (which
  did nothing in 1.12), and an empty-handed use on a cache side other than the front opens the cache's (the front keeps
  1.12's insert and double-click insert-all).
- **Rendering.** The tank and cache are Fabric renderer API models (`TankModel`, `CacheModel`) with the 1.12 textures;
  the tank's fluid is part of its model at one of 100 levels (re-rendered when the level changes, as 1.12 re-baked
  it). The cache's item (drawn flat as in an inventory, 1.12 `renderItemOnBlockSide`) and the strongbox (1.12's
  `ModelStrongbox` as a `ModelPart`, lid angle, access knob) are block entity renderers; the strongbox item uses the
  same renderer. The tools are layered generated-item models chosen per stack (`LegacyItemModel`, 1.12's mesh
  definitions and `ModelReservoir`), with the dye colours as tints. 1.12 showed no count on the cache; neither does
  the port (its screen does).
- **Tools.** 1.12's metadata variants are the `Level`/`Creative` tags (and `Void` for the Void Satchel); EMI tells them
  apart (`IUpgradeableItem#getItemVariant`). They take Holding (`IContainerItem`). Higher levels are crafted around the
  lower level, as in 1.12; Upgrade Kits do not apply to them (1.12 had no kit recipes for them). The mode key is
  CoFH Core's multimode key; 1.12's chat messages are overlay messages. The capacitor and reservoir tick while worn as
  Trinkets (1.12 Baubles, `TRINKET`).
- **Satchel.** Inventory in the item tag (`Inventory`, 1.12's layout); filter in `Filter` (1.12's `ItemFilter` flags);
  pickup through Thermal's `ItemEntityMixin` hook (`TCoreCommonEvents.addPickupHandler`) before modern satchels; the
  ore-dictionary flag matches any shared item tag and the metadata flag compares damage. The filter flag buttons are
  vanilla menu buttons. The hotbar slot holding the satchel is locked while it is open.
- **EMI.** Three information pages per kind (use, upgrading, and what each level holds: EMI does not scroll long text), examples of
  the colour, wash and lock recipes, and the leveled recipes with the input level shown.
- **Gaps.** 1.12's `Enable` options are not ported (every kind is registered). The cache does not offer Storage
  Drawers' API (1.12 had compat; no Storage Drawers port is in the pack). The strongbox's Quark drop-off support and
  Inventory Tweaks callbacks are not ported.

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
  Cryotheum `thermalfoundation:cryotheum` 3,000,000/60); 100 mB at a time; with the factor as percent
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

### Acquisition Apparatus

1.12's `thermalexpansion:apparatus` meta block (Breaker, Collector) is one block per apparatus. The Breaker is the
single breaker block of the 1.7.10 port (Terrain Smasher, `thermalexpansion:device_breaker`), so only the Collector is
added here, as `thermalexpansion:apparatus_collector` ("Acquisition Apparatus", 1.12 tile entity id, name key, hardness
15/25, textures `textures/block/apparatus`). Code: `block/apparatus/{BlockApparatus,ItemBlockApparatus,
TileApparatusBase,TileCollector,ApparatusReconfigModule}`, `render/ApparatusModel`, `gui/client/apparatus/GuiCollector`.

- **1.12 behaviour kept**: six facings (placed facing the player horizontally, a wrench turns it through all six; a new
  face is cleared and the side behind it becomes an Output, as 1.12's `setFacing`); every 16 ticks while redstone
  control allows, it first offers its buffer to the inventories on its Output sides and, once the buffer is empty,
  takes every dropped item in the area in front of its face (`2 * radius + 1` wide and high, `depth + 1` deep from the
  block in front; radius 1 and depth 1 give 3 x 3, 2 deep) and pushes it out at once. What an inventory refuses stays in
  the `StuffedInv` buffer (saved under 1.12's NBT name) and nothing new is collected until it is empty. Side types are
  None and Output only; the face is never configured; auto-output can be switched off. The 1.12 charge slot (under the
  energy bar) charges the apparatus from an energy item. Securable (1.12's `Securable` option was commented out, so
  always on).
- **Differences from `thermal:device_collector` (Vacuumulator)**: the modern collector gathers items and experience in a
  radius-4 box around itself into its own 15-slot inventory, with an item filter, without energy. The apparatus is
  directional (only the area in front of its face), has no inventory or filter, passes items straight through to the
  inventories on its Output sides (the buffer only holds what they refuse), uses energy, has levels, and can strip
  equipment. It is therefore not a duplicate.
- **Finished by the port** (1.12 registered the apparatus without recipes, energy configuration, level use, working
  augments or a GUI of its own):
  - *Energy*: 1.12 never set an energy cost (`postAugmentInstall`: "calculate energy cost"). An operation that collects
    something costs 320 RF (16 ticks of a modern machine's base 20 RF/t); an empty cycle is free. Storage 50,000 RF and
    200 RF/t in, as modern's powered devices, scaled by the level. Without the energy for an operation it does nothing
    and the face stays inactive (1.12 drew the active face whenever redstone control allowed).
  - *Levels*: 1.12's item stored a level that nothing read. The apparatus uses the Machine level profile (kits; augment
    slots 0/1/2/3/4 at Basic..Resonant; storage and transfer x1/1.5/2/2.5/3), and the level speeds the cycle to
    `16 / scale` ticks (16, 11, 8, 6, 5). The area does not grow with the level (augments do that).
  - *Augments*: 1.12's apparatus Radius/Depth augments (items named "WIP", never registered) are modern's Area augments
    (`thermal:area_radius_augment`, and the 1.7.10 port's depth augment); each adds to the base radius 1 / depth 1 (1.12's
    `preAugmentInstall` reset the area to 0 on every augment update, so a placed 1.12 collector only covered one block).
    Energy (RF coil) augments are also accepted.
  - *Equipment mode*: 1.12 declared `augmentEntityCollection` but nothing set it. It is a GUI toggle (no new augment
    item): the apparatus also takes, into its buffer, equipment that living things in the area would always drop (mobs:
    a drop chance of at least 100%, as for items they picked up; armour stands and other non-mob living things:
    everything) and the equipment of players other than the owner, the owner's friends and the owner's team (1.12's
    `ignoreOwner`/`ignoreFriends`/`ignoreTeam`). Players in creative or spectator mode, and every player when the
    apparatus has no owner, are left alone (1.12 stripped every player when the apparatus was not secured). The mode is
    kept on the item and copied by the Redprint.
  - *GUI*: 1.12's `GuiCollector` was an empty powered screen on the Breaker's texture. `textures/gui/apparatus/collector.png`
    is that texture with a toggle-button sheet derived from cofh core's 20 px buttons (green tint when on); the screen
    shows the area, the cycle and the buffered stacks, the energy bar and charge slot, and the information, redstone,
    side configuration (apparatus textures, Output overlay), security and augment tabs.
  - The buffer is dropped when the block is broken (1.12 lost it). Recipe in the table above; EMI information pages.
- Not ported: the 1.12 fake player of `TileApparatusBase` (the Collector never used it).
