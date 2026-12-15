# Thermal Series (Fabric)

Team CoFH's Thermal Series for Minecraft 1.19.2, ported to **native Fabric** (Loader 0.16.14,
Fabric API 0.77.0+1.19.2). There is no Forge build and no Forge emulation layer: upstream code that
used Forge capabilities, events or registries was rewritten onto the Fabric Transfer API, Team Reborn
Energy, Fabric events, mixins and the Fabric biome API. [`UPSTREAM.md`](UPSTREAM.md) lists every
replacement.

One jar carries seven 1.19 upstream projects and Thermal Dynamics for 1.12, and provides their mod ids:

| Upstream | Mod id provided | Package |
| --- | --- | --- |
| CoFH Core | `cofh_core` | `cofh.core`, `cofh.lib` |
| Thermal Core | `thermal` | `cofh.thermal.core`, `cofh.thermal.lib` |
| Thermal Foundation | `thermal_foundation` | `cofh.thermal.foundation` |
| Thermal Expansion | `thermal_expansion` | `cofh.thermal.expansion` |
| Thermal Innovation | `thermal_innovation` | `cofh.thermal.innovation` |
| Thermal Cultivation | `thermal_cultivation` | `cofh.thermal.cultivation` |
| Thermal Locomotion | `thermal_locomotion` | `cofh.thermal.locomotion` |
| Thermal Dynamics 1.12 (classic ducts) | `thermaldynamics` | `cofh.thermaldynamics` |

The jar also carries five Team CoFH add-ons (see [CoFH add-ons](#cofh-add-ons)): Ensorcellation, Archer's Paradox,
Tools Complement, Redstone Arsenal and Thermal Integration.

Read [`NOTICE.md`](NOTICE.md) first. The code and art are Team CoFH's under the "Don't Be A Jerk"
license ([`LICENSE`](LICENSE)), ported with Team CoFH's permission as recorded there.

- Mod id `thermal`, version `10.3.1-alpha.1`, license `LicenseRef-CoFH-DBAJ-2`.
- **In progress.** The whole suite compiles on Fabric and its data loads through Fabric's systems,
  but it has not been played through. Energy crosses blocks as Team Reborn Energy, items and fluids
  through the Fabric Transfer API. Gaps (worn-slot tools, machine recipes that gain EMC by design) are in
  [`PARITY.md`](PARITY.md). EMC values are
  in [`emc/README.md`](emc/README.md).

Thermal Dynamics is the classic 1.12 version (tiered Fluxducts, Fluiducts, Itemducts, servos, filters, retrievers,
relays, covers and Viaducts, plus the Warp Itemduct, Omniduct and Luxduct that 1.12 left unregistered); its status,
design and gaps are in
[`PARITY.md`](PARITY.md#thermal-dynamics-112-classic-ducts). It replaced the 1.19 Thermal Dynamics module
(`cofh.thermal.dynamics`: `thermal:energy_duct`, `thermal:fluid_duct`, `thermal:fluid_duct_windowed`, the
`thermal:*_attachment` items and `thermal:item_buffer`), which was removed together with its `thermal_dynamics` mod id;
worlds that contain those blocks or items lose them.

Thermal Expansion and Thermal Foundation 1.12 content that modern Thermal lacks (Energy Cells, Portable Tanks, Caches,
Strongboxes, Flux Capacitors, Satchels and Reservoirs of every level, Upgrade and Conversion Kits, the Tesseract, the
1.12 devices, Florbs, Morbs and the Forge Lexicon, the Acquisition Apparatus, the 1.7.10 Sponges, Plates, Illuminators,
Machinist's Workbenches, Autonomous Activator and Terrain Smasher, metal tools and armor Tools Complement lacks, and the
elemental fluids and dusts) uses the 1.12 namespaces
`thermalexpansion` and `thermalfoundation`; status, design and gaps are in [`PARITY.md`](PARITY.md#thermal-expansion--foundation-112-classic).
Modern Thermal's own machines, dynamos and the other blocks and items that took Integral Components have 1.12's levels
(Basic to Resonant, raised by the kits) instead; Integral Components are deprecated and turn into kits or levels. The
1.12 Reactant and Enervation Dynamos and the Arcane Ensorcellator, which modern Thermal lacks, are ported as new tiered
blocks.
`./scripts/gradle.sh -p mods/thermal/fabric runLegacyAutotestClient [-PwithEmi]` builds a test scene of the legacy
content and screenshots it to `fabric/build/autotest-legacy-client/autotest/`.

## CoFH add-ons

Merged like the eight modules above, with upstream packages and namespaces; provenance and the permission note are in
[`NOTICE.md`](NOTICE.md), changes in [`UPSTREAM.md`](UPSTREAM.md#cofh-add-ons), gaps in
[`PARITY.md`](PARITY.md#cofh-add-ons). None has been played through; GameTests cover what is listed below.

| Upstream | Mod id provided | Package | Config |
| --- | --- | --- | --- |
| Ensorcellation | `ensorcellation` | `cofh.ensorcellation` | `config/ensorcellation-server.toml` |
| Archer's Paradox | `archers_paradox` | `cofh.archersparadox` | `config/archers_paradox-server.toml` |
| Tools Complement | `tools_complement` | `cofh.toolscomplement` | none (disabled upstream) |
| Redstone Arsenal | `redstone_arsenal` | `cofh.redstonearsenal` | `config/redstone_arsenal-server.toml` |
| Thermal Integration | `thermal_integration` | `cofh.thermal.integration` | `config/thermal_integration-common.toml` |
| Oh My Gourd | `omgourd` | `cofh.omgourd` | none |
| Uneffectual | `uneffectual` | `cofh.uneffectual` | `config/uneffectual-client.toml` |
| No Night Vision Flashing | `no_nv_flash` | `cofh.nonvflash` | `config/no_nv_flash-client.toml` |

- **Ensorcellation**: 30 enchantments (Magic Protection, Displacement, Flaming and Chilling Rebuke, Air Affinity,
  Insight, Gourmand, Reach, Vitality, Ender Disruption, Vigilante, Outlaw, Cavalier, Frost Aspect, Instigating, Leech,
  Magic Edge, Vorpal, Excavating, Hunter's Bounty, Quick Draw, Trueshot, Volley, Angler's Bounty, Pilfering, Bulwark,
  Phalanx, Soulbound and the Curses of Foolishness and Mercy) and makeovers of eleven vanilla enchantments. Vanilla
  enchantments are not replaced in the registry; they take on the overrides' rules through mixins.
  `EnsorcellationGameTests` cover registration, config gating, the overrides and nine in-world effects.
- **Archer's Paradox**: 15 special arrows with renderers, training/challenge effects and recipes. They are vanilla
  `ArrowItem`s, so bows, crossbows and dispensers fire them. `ArchersParadoxGameTests` cover registration, spawn
  packets, recipes, bow/crossbow/dispenser firing and the Explosive and Frost Arrows.
- **Tools Complement**: excavators, hammers, sickles and knives in iron, gold, diamond, netherite and the nine Thermal
  metals, plus full Thermal-metal tool and armor sets (133 items). `ToolsComplementGameTests` cover registration,
  recipes, crafting through the tag bridges and hammer and sickle area mining.
- **Redstone Arsenal**: flux metal and gems and Redstone Flux-powered weapons, tools, armor (with flux shielding) and the
  Flux Elytra. Every flux item is a Team Reborn Energy item storage, so the charge bench and other mods' chargers fill
  it. `RedstoneArsenalGameTests` cover registration, recipes, charging (Team Reborn Energy and the charge bench), energy
  use when mining and hitting, area mining and flux shielding.
- **Thermal Integration**: steel and rose gold material sets and compatibility recipes for Create, Farmer's Delight,
  Mekanism and Redstone Arsenal (the integrations for Forge-only mods are not shipped). `ThermalIntegrationGameTests`
  cover registration, tags, recipes, compat gating and the config file.

- **Oh My Gourd, Uneffectual and No Night Vision Flashing** (Team CoFH, `1.19.x`) are in the jar too (`provides`
  `omgourd`, `uneffectual`, `no_nv_flash`). Oh My Gourd adds 24 carvings each of carved pumpkin and jack o'lantern:
  right-click a carved pumpkin or jack o'lantern with shears or a knife to cycle forwards through the carvings (sneak to
  go back); every carving lights, heads golems, crafts into its jack o'lantern with a torch and drops itself.
  Uneffectual hides configured effects from the inventory screen's effect list (`config/uneffectual-client.toml`,
  `"Hidden Effects" = ["minecraft:night_vision", ...]`); like upstream, the HUD icons stay. No Night Vision Flashing
  replaces vanilla's flashing in the last 10 seconds of Night Vision with constant brightness and a short fade
  (`config/no_nv_flash-client.toml`: `Fade Out`, `Fade Out Ticks`, `Max Brightness`).
- **Legacy content and duplicates.** Right Click Get Crops, Capable Cauldrons/Composters, Thermal Horizons, Thermal
  Atomics and the 1.12-only Vanilla Tools, Vanilla Satchels, NoNVFlash 1.12 and CoFH World are not ported (duplicates or
  stubs; see PARITY.md), but their missing behaviour is: with Right Click Harvest installed Thermal crops harvest through
  their own `IHarvestable` logic, and dispensers fill and empty buckets at cauldrons and compost items. Thermal
  Cultivation and Innovation 1.12's extras are in: the Harvest Scythe, Seed Bag, Excavation Beam, Rich Phyto-Soil and
  Flux Pump (FluiVac), the Fluxbore/Fluxsaw Tunnel and Cube modes, Fluxsaw shearing and the Smelting/Insight tool
  augments (`LegacyGapsGameTests`).
- **Finished by the port.** Content upstream shipped unregistered or commented out is finished and registered:
  Ensorcellation's Prospecting, Smashing, Smelting, Mob Capture and Soul Speed on horse armor, Redstone Arsenal's Flux
  Hoe, Archer's Paradox's Quiver and fletcher trades, and Thermal Innovation's Fluxhook and Wireless Charger
  (`FinishedContentGameTests`; designs in UPSTREAM.md).

CoFH Core also exposes Fabric events for shield blocks (partial blocks), projectile impacts and death drops
(`cofh.lib.api.event`).

## Integrations

Optional; each is compile-only (or data only) and loads only when that mod is installed. Tekxit 4 ships all of them
except Item Alchemy and ProjectE, and GameTests cover each with the mod loaded.

- **EMI** (1.1.24, Tekxit 4's recipe viewer): every machine, catalyst, dynamo fuel and device category of upstream's JEI
  plugin, as `emi` entrypoints (`cofh.core.compat.emi`, `cofh.thermal.core.compat.emi`,
  `cofh.thermal.expansion.compat.emi`), plus Thermal Dynamics' Cover Crafting category, cover and dense-duct
  subtypes and duct/attachment information pages (`cofh.thermaldynamics.compat.emi`).
- **Patchouli** (Fabric): the Thermal guidebook (`thermal:tools/guidebook` recipe and upstream's book data).
- **Trinkets** 3.4.2: the satchel, potion quiver, flux capacitor, flux magnet, fluid reservoir and potion infuser go in
  Trinkets slots (back, belt and a `chest/charm` slot the port adds) and work there; Redstone Arsenal's flux shielding
  and CoFH quivers are found in them, as upstream did with Curios.
- **Reach Entity Attributes** (nested in Create Fabric) and **Pehkui**: Ensorcellation's Reach and the Flux Trident's
  attack range use REA's attributes when it is installed and CoFH's own reach hooks otherwise; Pehkui's reach scales
  apply on top.
- **Create** and **Farmer's Delight [Fabric]**: Thermal Integration's compat recipes.
- **Right Click Harvest** (3.2.3): Thermal crops harvest through their own `IHarvestable` logic.
- **Almost Unified**: every material item carries the one `c:` tag AU's patterns read; Thermalpedia crafting pages whose
  recipe AU removed show the unified recipe ([`DUPLICATES.md`](DUPLICATES.md)).
- **Item Alchemy, ProjectE**: EMC values (`emc/`).

## Layout

- `src/main/java`, `src/main/resources`: upstream sources and assets, edited where Forge was used.
- `src/fabric/resources`: Fabric-only data, such as the generated `forge:`/`c:` tag bridges.
- `src/gametestCommon`, `src/gametestFabric`: server GameTests (`thermal_gametest`), kept out of the
  production jar.
- `fabric/`: the Loom build.
- `scripts/`: generators and the jar gate.

## Generated data

Run these after changing upstream data; CI runs each with `--check`.

- `python3 mods/thermal/scripts/convert_conditions.py` turns Forge recipe conditions into
  `fabric:load_conditions`.
- `python3 mods/thermal/scripts/generate_fabric_tags.py` writes the `forge:` ↔ `c:` tag bridges.
- `python3 mods/thermal/scripts/generate_render_layers.py` turns upstream's model `render_type`
  fields into `assets/cofh_core/render_layers.json`, read by the client at startup.
- `python3 mods/thermal/scripts/generate_duct_textures.py` composites the classic duct textures (1.12 built them at
  runtime).
- `python3 mods/thermal/scripts/generate_td_recipes.py` writes the classic Thermal Dynamics recipes.
- `python3 mods/thermal/scripts/generate_tag_translations.py` writes EMI names for Thermal's item, block and fluid tags
  (`assets/thermal_emi/lang/en_us.json` in `src/fabric/resources`).

## Build and test

```sh
./scripts/gradle.sh -p mods/thermal/fabric build
python3 mods/thermal/scripts/check_jar.py
python3 mods/thermal/scripts/convert_conditions.py --check
python3 mods/thermal/scripts/generate_fabric_tags.py --check
python3 mods/thermal/scripts/generate_render_layers.py --check
python3 mods/thermal/scripts/generate_duct_textures.py --check
python3 mods/thermal/scripts/generate_td_recipes.py --check
python3 mods/thermal/scripts/generate_tag_translations.py --check
./scripts/gradle.sh -p mods/thermal/fabric runGametest
./scripts/gradle.sh -p mods/thermal/fabric runGametest -PwithEmi -PwithPatchouli
```

Development runs can add optional mods: `-PwithTrinkets`, `-PwithRightClickHarvest`, `-PwithPehkui`, `-PwithReachEntityAttributes`,
`-PwithCreate` (Create Fabric 0.5.1-i with its nested libraries, including Porting Lib and Reach Entity Attributes) and
`-PwithFarmersDelight`; `-PwithItemAlchemy -PwithProjectE` run the live EMC audit. Pehkui 3.8.3 does not start in a
Mojang-mapped run by itself; the GameTest mod carries a development-only shim mixin for it. `runAddonShowcaseClient`
opens a development client that photographs the CoFH add-ons' renderers, HUD, FOV, creative tabs and tooltips
(`-PshowcaseDir=<dir>`; not in the jar).

Patchouli 1.19.2-77 cuts a book's path at the first `data/` in its absolute path, so in a checkout below a directory
containing `data/` (for example `.../userdata/...`) it loads no mod's book in development and
`guidebookFollowsPatchouli` fails, saying so. Production jars are not affected.

`./scripts/gradle.sh -p mods/thermal/fabric runAutotestClient -PwithEmi` opens a game window, builds a test scene and
writes screenshots (machines, the camera in each fluid, a boat on crude oil, a machine screen, every Thermal EMI
category) and `report.txt` to `fabric/build/autotest-client/autotest/`, then quits. The report also lists duplicate
Thermal EMI recipe ids and EMI's development-mode warnings that concern Thermal (all warnings go to
`emi_warnings.txt`); either fails the run.

Thermal Dynamics rendering is checked in a client: `./scripts/gradle.sh -p mods/thermal/fabric runDynamicsAutotestClient`
opens a game window, builds a superflat-like test scene of every duct, attachment, cover and menu (plus a Viaduct
ride) and writes screenshots and a report to `mods/thermal/fabric/build/autotest-dynamics-client/autotest/`; with
`-PwithEmi` it also checks the Thermal Dynamics EMI plugin and screenshots its category, recipes, information pages and
index (`gui_emi_*.png`). Its config files
are `config/thermaldynamics-server.toml` and `config/thermaldynamics-client.toml`.
