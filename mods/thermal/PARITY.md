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
