# Duplicate audit: the Thermal jar and Tekxit 4

Audit of the jar against itself and the Tekxit 4 pack (Almost Unified 0.8.2 with Tekxit's `unify.json`). Thermal's
material items carry exactly the `c:` tags AU's patterns read (`ThermalUnificationGameTests` enforces it); content that
tags cannot unify is kept, with a recommendation. Tekxit's pack configuration, not this port, decides the tags listed
under "Tags AU leaves duplicated".

## Method

- AU config read from `Tekxit 4 (Official)/minecraft/config/almostunified/unify.json` (AU 1.19.2-0.8.2):
  15 tag patterns (`c:{m}_nuggets|dusts|gears|gems|ingots|raw_materials|ores|plates|rods|blocks|wires|storage_blocks`,
  `c:raw_{m}_ores|blocks|storage_blocks`), 47 materials, priorities `minecraft, kubejs, crafttweaker, create, techreborn,
  modern_industrialization, indrev`, strata `stone nether deepslate granite diorite andesite`, no ignores/overrides,
  `itemsHidingJeiRei: true` (AU 0.8.2 ships an `emi` entrypoint, so hidden items also leave EMI). `duplicates.json`
  ignores `pattern`/`key` for `minecraft:crafting_shaped`, so **two shaped recipes with the same (unified) result are
  duplicates** — that is why `thermal:storage/{tin,lead,bronze}_block` vanish.
- AU 0.8.2 on Fabric (javap): ore tags are `c:ores/.+|c:.+_ores`; the stratum is the first configured stratum whose
  `<stratum>_` occurs in the item path (Thermal's `deepslate_tin_ore` → deepslate, like Tech Reborn's).
- Every item/block tag (all namespaces, nested jars) of the 330 Tekxit jars was scanned
  , resolved through tag references, and joined
  with this branch's generated `c:` tags. Name collisions (English names) were scanned separately (`name_clash.py`).
- AU only unifies a tag when one of its items comes from a priority mod; otherwise every item stays.

## Result of the tag check

Before this audit Thermal's generated `c:` tags already matched AU's patterns and every Thermal item sat in exactly one
unify tag (the GameTest now enforces this). Changes:

| Change | Why |
|---|---|
| `redstone_arsenal:flux_{ingot,nugget,dust,gear,gem,metal_block}` → `c:flux_infused_{ingots,nuggets,dusts,gears,gems,blocks}` (+ block tag); `redstone_arsenal:obsidian_rod` → `c:obsidian_rods` | RSA 1.19 ships no material tags. Named "flux_infused" (the items' names) so they never meet Flux Networks' unrelated `flux_dust`. `obsidian` is an AU material, so a future obsidian rod from another mod unifies with RSA's. Flux gem block left untagged (would share `c:flux_infused_blocks` with the metal block). No flux plate is registered upstream. |
| `thermal:niter_dust` → also `c:saltpeter_dusts`; `forge:dusts/niter` accepts `#c:saltpeter_dusts` | Tech Reborn's and ICBM's saltpeter dust is the same material; Thermal recipes now take it and theirs take Thermal's. Not an AU material (AU lists `potassium_nitrate`, which no mod uses), so no unify-tag conflict. |
| `thermal:sawdust` → also `c:saw_dusts`; `forge:dusts/wood` accepts `#c:saw_dusts` | Tech Reborn's `saw_dust`. Mekanism's sawdust already shared `c:wood_dusts`. |
| `forge:crops/<crop>` / `forge:seeds/<crop>` → `c:crops/<crop>` / `c:seeds/<crop>` (all Thermal Cultivation crops) | Farmer's Delight Fabric names tomato/onion/rice/cabbage `c:crops/*`, `c:seeds/*`; on Forge `forge:crops/tomato` linked them. Thermal's tomato sauce etc. now accept FD's tomato and FD's recipes accept Thermal's. |

All via `scripts/generate_fabric_tags.py` (`CONVENTION_ALIASES`, `ADDON_CONVENTION_TAGS`, `crops`/`seeds` in
`convention_name`); `generate_tag_translations.py` regenerated (+ overrides "Sawdust", "Flux-Infused …").

## AU unification table (every unify tag holding a Thermal-jar item)

"→ x" = AU's preferred item (everything else in the tag is replaced in recipes and hidden). For ores the result is per
stratum.

| c: tag | Thermal item(s) | Other Tekxit items | AU result |
|---|---|---|---|
| `c:apatite_dusts` | `thermal:apatite_dust` | — | Thermal only |
| `c:apatite_gems` | `thermal:apatite` | — | Thermal only |
| `c:apatite_ores` | `thermal:apatite_ore`, `thermal:deepslate_apatite_ore` | — | stone: Thermal only; deepslate: Thermal only |
| `c:apatite_blocks` | `thermal:apatite_block` | — | Thermal only |
| `c:bitumen_blocks` | `thermal:bitumen_block` | — | Thermal only |
| `c:bronze_nuggets` | `thermal:bronze_nugget` | `indrev:bronze_nugget`, `mekanism:nugget_bronze`, `techreborn:bronze_nugget` | → `techreborn:bronze_nugget` |
| `c:bronze_dusts` | `thermal:bronze_dust` | `indrev:bronze_dust`, `mekanism:dust_bronze`, `techreborn:bronze_dust` | → `techreborn:bronze_dust` |
| `c:bronze_gears` | `thermal:bronze_gear` | — | Thermal only |
| `c:bronze_ingots` | `thermal:bronze_ingot` | `indrev:bronze_ingot`, `magistuarmory:bronze_ingot`, `mekanism:ingot_bronze`, `mythicmetals:bronze_ingot`, `techreborn:bronze_ingot` | → `techreborn:bronze_ingot` |
| `c:bronze_plates` | `thermal:bronze_plate` | `indrev:bronze_plate`, `techreborn:bronze_plate` | → `techreborn:bronze_plate` |
| `c:bronze_blocks` | `thermal:bronze_block` | `indrev:bronze_block`, `mekanism:block_bronze`, `mythicmetals:bronze_block`, `techreborn:bronze_storage_block` | → `techreborn:bronze_storage_block` |
| `c:charcoal_blocks` | `thermal:charcoal_block` | `mekanism:block_charcoal` | **not unified** (no priority mod) |
| `c:cinnabar_dusts` | `thermal:cinnabar_dust` | `techreborn:cinnabar_dust` | → `techreborn:cinnabar_dust` |
| `c:cinnabar_gems` | `thermal:cinnabar` | — | Thermal only |
| `c:cinnabar_ores` | `thermal:cinnabar_ore`, `thermal:deepslate_cinnabar_ore` | `techreborn:cinnabar_ore` | stone: → `techreborn:cinnabar_ore`; deepslate: Thermal only |
| `c:cinnabar_blocks` | `thermal:cinnabar_block` | — | Thermal only |
| `c:coal_coke_blocks` | `thermal:coal_coke_block` | — | Thermal only |
| `c:constantan_nuggets` | `thermal:constantan_nugget` | — | Thermal only |
| `c:constantan_dusts` | `thermal:constantan_dust` | — | Thermal only |
| `c:constantan_gears` | `thermal:constantan_gear` | — | Thermal only |
| `c:constantan_ingots` | `thermal:constantan_ingot` | — | Thermal only |
| `c:constantan_plates` | `thermal:constantan_plate` | — | Thermal only |
| `c:constantan_blocks` | `thermal:constantan_block` | — | Thermal only |
| `c:copper_nuggets` | `thermal:copper_nugget` | `agricraft:copper_nugget`, `create:copper_nugget`, `indrev:copper_nugget`, `oreberries:copper_nugget`, `techreborn:copper_nugget` | → `create:copper_nugget` |
| `c:copper_dusts` | `thermal:copper_dust` | `indrev:copper_dust`, `mekanism:dust_copper` | → `indrev:copper_dust` |
| `c:copper_gears` | `thermal:copper_gear` | — | Thermal only |
| `c:copper_plates` | `thermal:copper_plate` | `create:copper_sheet`, `indrev:copper_plate`, `techreborn:copper_plate` | → `create:copper_sheet` |
| `c:diamond_dusts` | `thermal:diamond_dust` | `indrev:diamond_dust`, `mekanism:dust_diamond`, `techreborn:diamond_dust` | → `techreborn:diamond_dust` |
| `c:diamond_gears` | `thermal:diamond_gear` | `buildcraft:gear_diamond` | **not unified** (no priority mod) |
| `c:electrum_nuggets` | `thermal:electrum_nugget` | `indrev:electrum_nugget`, `techreborn:electrum_nugget` | → `techreborn:electrum_nugget` |
| `c:electrum_dusts` | `thermal:electrum_dust` | `indrev:electrum_dust`, `techreborn:electrum_dust` | → `techreborn:electrum_dust` |
| `c:electrum_gears` | `thermal:electrum_gear` | — | Thermal only |
| `c:electrum_ingots` | `thermal:electrum_ingot` | `indrev:electrum_ingot`, `techreborn:electrum_ingot` | → `techreborn:electrum_ingot` |
| `c:electrum_plates` | `thermal:electrum_plate` | `indrev:electrum_plate`, `techreborn:electrum_plate` | → `techreborn:electrum_plate` |
| `c:electrum_blocks` | `thermal:electrum_block` | `indrev:electrum_block`, `techreborn:electrum_storage_block` | → `techreborn:electrum_storage_block` |
| `c:emerald_dusts` | `thermal:emerald_dust` | `mekanism:dust_emerald`, `techreborn:emerald_dust` | → `techreborn:emerald_dust` |
| `c:emerald_gears` | `thermal:emerald_gear` | — | Thermal only |
| `c:enderium_nuggets` | `thermal:enderium_nugget` | — | Thermal only |
| `c:enderium_dusts` | `thermal:enderium_dust` | — | Thermal only |
| `c:enderium_gears` | `thermal:enderium_gear` | — | Thermal only |
| `c:enderium_ingots` | `thermal:enderium_ingot` | — | Thermal only |
| `c:enderium_plates` | `thermal:enderium_plate` | — | Thermal only |
| `c:enderium_blocks` | `thermal:enderium_block` | — | Thermal only |
| `c:gold_dusts` | `thermal:gold_dust` | `indrev:gold_dust`, `mekanism:dust_gold` | → `indrev:gold_dust` |
| `c:gold_gears` | `thermal:gold_gear` | `buildcraft:gear_gold` | **not unified** (no priority mod) |
| `c:gold_plates` | `thermal:gold_plate` | `create:golden_sheet`, `indrev:gold_plate`, `techreborn:gold_plate` | → `create:golden_sheet` |
| `c:invar_nuggets` | `thermal:invar_nugget` | `techreborn:invar_nugget` | → `techreborn:invar_nugget` |
| `c:invar_dusts` | `thermal:invar_dust` | `techreborn:invar_dust` | → `techreborn:invar_dust` |
| `c:invar_gears` | `thermal:invar_gear` | — | Thermal only |
| `c:invar_ingots` | `thermal:invar_ingot` | `techreborn:invar_ingot` | → `techreborn:invar_ingot` |
| `c:invar_plates` | `thermal:invar_plate` | `techreborn:invar_plate` | → `techreborn:invar_plate` |
| `c:invar_blocks` | `thermal:invar_block` | `techreborn:invar_storage_block` | → `techreborn:invar_storage_block` |
| `c:iron_dusts` | `thermal:iron_dust` | `indrev:iron_dust`, `mekanism:dust_iron` | → `indrev:iron_dust` |
| `c:iron_gears` | `thermal:iron_gear` | `buildcraft:gear_iron` | **not unified** (no priority mod) |
| `c:iron_plates` | `thermal:iron_plate` | `ad_astra:iron_plate`, `create:iron_sheet`, `icbm_port:iron_plate`, `indrev:iron_plate`, `techreborn:iron_plate` | → `create:iron_sheet` |
| `c:lapis_dusts` | `thermal:lapis_dust` | `mekanism:dust_lapis_lazuli` | **not unified** (no priority mod) |
| `c:lapis_gears` | `thermal:lapis_gear` | — | Thermal only |
| `c:lead_nuggets` | `thermal:lead_nugget` | `indrev:lead_nugget`, `mekanism:nugget_lead`, `techreborn:lead_nugget` | → `techreborn:lead_nugget` |
| `c:lead_dusts` | `thermal:lead_dust` | `indrev:lead_dust`, `mekanism:dust_lead` | → `indrev:lead_dust` |
| `c:lead_gears` | `thermal:lead_gear` | — | Thermal only |
| `c:lead_ingots` | `thermal:lead_ingot` | `indrev:lead_ingot`, `mekanism:ingot_lead`, `techreborn:lead_ingot` | → `techreborn:lead_ingot` |
| `c:lead_ores` | `thermal:deepslate_lead_ore`, `thermal:lead_ore` | `indrev:deepslate_lead_ore`, `indrev:lead_ore`, `mekanism:deepslate_lead_ore`, `mekanism:lead_ore`, `techreborn:deepslate_lead_ore`, `techreborn:lead_ore` | deepslate: → `techreborn:deepslate_lead_ore`; stone: → `techreborn:lead_ore` |
| `c:lead_plates` | `thermal:lead_plate` | `indrev:lead_plate`, `techreborn:lead_plate` | → `techreborn:lead_plate` |
| `c:lead_blocks` | `thermal:lead_block` | `indrev:lead_block`, `mekanism:block_lead`, `techreborn:lead_storage_block` | → `techreborn:lead_storage_block` |
| `c:raw_lead_ores` | `thermal:raw_lead` | `indrev:raw_lead`, `mekanism:raw_lead`, `techreborn:raw_lead` | → `techreborn:raw_lead` |
| `c:raw_lead_blocks` | `thermal:raw_lead_block` | `mekanism:block_raw_lead`, `techreborn:raw_lead_storage_block` | → `techreborn:raw_lead_storage_block` |
| `c:lumium_nuggets` | `thermal:lumium_nugget` | — | Thermal only |
| `c:lumium_dusts` | `thermal:lumium_dust` | — | Thermal only |
| `c:lumium_gears` | `thermal:lumium_gear` | — | Thermal only |
| `c:lumium_ingots` | `thermal:lumium_ingot` | — | Thermal only |
| `c:lumium_plates` | `thermal:lumium_plate` | — | Thermal only |
| `c:lumium_blocks` | `thermal:lumium_block` | — | Thermal only |
| `c:netherite_nuggets` | `thermal:netherite_nugget` | `techreborn:netherite_nugget` | → `techreborn:netherite_nugget` |
| `c:netherite_dusts` | `thermal:netherite_dust` | `mekanism:dust_netherite` | **not unified** (no priority mod) |
| `c:netherite_gears` | `thermal:netherite_gear` | — | Thermal only |
| `c:netherite_plates` | `thermal:netherite_plate` | — | Thermal only |
| `c:nickel_nuggets` | `thermal:nickel_nugget` | `techreborn:nickel_nugget` | → `techreborn:nickel_nugget` |
| `c:nickel_dusts` | `thermal:nickel_dust` | `techreborn:nickel_dust` | → `techreborn:nickel_dust` |
| `c:nickel_gears` | `thermal:nickel_gear` | — | Thermal only |
| `c:nickel_ingots` | `thermal:nickel_ingot` | `techreborn:nickel_ingot` | → `techreborn:nickel_ingot` |
| `c:nickel_ores` | `thermal:deepslate_nickel_ore`, `thermal:nickel_ore` | — | deepslate: Thermal only; stone: Thermal only |
| `c:nickel_plates` | `thermal:nickel_plate` | `techreborn:nickel_plate` | → `techreborn:nickel_plate` |
| `c:nickel_blocks` | `thermal:nickel_block` | `techreborn:nickel_storage_block` | → `techreborn:nickel_storage_block` |
| `c:raw_nickel_ores` | `thermal:raw_nickel` | — | Thermal only |
| `c:raw_nickel_blocks` | `thermal:raw_nickel_block` | — | Thermal only |
| `c:obsidian_rods` | `redstone_arsenal:obsidian_rod` | — | Thermal only |
| `c:ruby_dusts` | `thermal:ruby_dust` | `techreborn:ruby_dust` | → `techreborn:ruby_dust` |
| `c:ruby_gears` | `thermal:ruby_gear` | — | Thermal only |
| `c:ruby_gems` | `thermal:ruby` | — | Thermal only |
| `c:ruby_ores` | `thermal:deepslate_ruby_ore`, `thermal:ruby_ore` | `techreborn:deepslate_ruby_ore`, `techreborn:ruby_ore` | deepslate: → `techreborn:deepslate_ruby_ore`; stone: → `techreborn:ruby_ore` |
| `c:ruby_blocks` | `thermal:ruby_block` | `techreborn:ruby_storage_block` | → `techreborn:ruby_storage_block` |
| `c:sapphire_dusts` | `thermal:sapphire_dust` | `techreborn:sapphire_dust` | → `techreborn:sapphire_dust` |
| `c:sapphire_gears` | `thermal:sapphire_gear` | — | Thermal only |
| `c:sapphire_gems` | `thermal:sapphire` | — | Thermal only |
| `c:sapphire_ores` | `thermal:deepslate_sapphire_ore`, `thermal:sapphire_ore` | `techreborn:deepslate_sapphire_ore`, `techreborn:sapphire_ore` | deepslate: → `techreborn:deepslate_sapphire_ore`; stone: → `techreborn:sapphire_ore` |
| `c:sapphire_blocks` | `thermal:sapphire_block` | `techreborn:sapphire_storage_block` | → `techreborn:sapphire_storage_block` |
| `c:signalum_nuggets` | `thermal:signalum_nugget` | — | Thermal only |
| `c:signalum_dusts` | `thermal:signalum_dust` | — | Thermal only |
| `c:signalum_gears` | `thermal:signalum_gear` | — | Thermal only |
| `c:signalum_ingots` | `thermal:signalum_ingot` | — | Thermal only |
| `c:signalum_plates` | `thermal:signalum_plate` | — | Thermal only |
| `c:signalum_blocks` | `thermal:signalum_block` | — | Thermal only |
| `c:silver_nuggets` | `thermal:silver_nugget` | `indrev:silver_nugget`, `techreborn:silver_nugget` | → `techreborn:silver_nugget` |
| `c:silver_dusts` | `thermal:silver_dust` | `indrev:silver_dust` | → `indrev:silver_dust` |
| `c:silver_gears` | `thermal:silver_gear` | — | Thermal only |
| `c:silver_ingots` | `thermal:silver_ingot` | `indrev:silver_ingot`, `magistuarmory:silver_ingot`, `mythicmetals:silver_ingot`, `techreborn:silver_ingot` | → `techreborn:silver_ingot` |
| `c:silver_ores` | `thermal:deepslate_silver_ore`, `thermal:silver_ore` | `indrev:deepslate_silver_ore`, `indrev:silver_ore`, `mythicmetals:silver_ore`, `techreborn:deepslate_silver_ore`, `techreborn:silver_ore` | deepslate: → `techreborn:deepslate_silver_ore`; stone: → `techreborn:silver_ore` |
| `c:silver_plates` | `thermal:silver_plate` | `indrev:silver_plate`, `techreborn:silver_plate` | → `techreborn:silver_plate` |
| `c:silver_blocks` | `thermal:silver_block` | `indrev:silver_block`, `mythicmetals:silver_block`, `techreborn:silver_storage_block` | → `techreborn:silver_storage_block` |
| `c:raw_silver_ores` | `thermal:raw_silver` | `indrev:raw_silver`, `mythicmetals:raw_silver`, `techreborn:raw_silver` | → `techreborn:raw_silver` |
| `c:raw_silver_blocks` | `thermal:raw_silver_block` | `mythicmetals:raw_silver_block`, `techreborn:raw_silver_storage_block` | → `techreborn:raw_silver_storage_block` |
| `c:steel_nuggets` | `thermal:steel_nugget` | `ad_astra:steel_nugget`, `indrev:steel_nugget`, `magistuarmory:steel_nugget`, `mekanism:nugget_steel`, `techreborn:steel_nugget` | → `techreborn:steel_nugget` |
| `c:steel_dusts` | `thermal:steel_dust` | `indrev:steel_dust`, `mekanism:dust_steel`, `techreborn:steel_dust` | → `techreborn:steel_dust` |
| `c:steel_gears` | `thermal:steel_gear` | — | Thermal only |
| `c:steel_ingots` | `thermal:steel_ingot` | `ad_astra:steel_ingot`, `amethyst_imbuement:steel_ingot`, `icbm_port:steel_ingot`, `indrev:steel_ingot`, `magistuarmory:steel_ingot`, `mekanism:ingot_steel`, `mythicmetals:steel_ingot`, `techreborn:steel_ingot` | → `techreborn:steel_ingot` |
| `c:steel_plates` | `thermal:steel_plate` | `ad_astra:steel_plate`, `icbm_port:steel_plate`, `indrev:steel_plate`, `magistuarmory:steel_plate`, `techreborn:steel_plate` | → `techreborn:steel_plate` |
| `c:steel_blocks` | `thermal:steel_block` | `ad_astra:steel_block`, `amethyst_imbuement:steel_block`, `indrev:steel_block`, `mekanism:block_steel`, `mythicmetals:steel_block`, `techreborn:steel_storage_block` | → `techreborn:steel_storage_block` |
| `c:sulfur_dusts` | `thermal:sulfur_dust` | `icbm_port:sulfur_dust`, `indrev:sulfur_dust`, `mekanism:dust_sulfur`, `techreborn:sulfur_dust` | → `techreborn:sulfur_dust` |
| `c:sulfur_gems` | `thermal:sulfur` | — | Thermal only |
| `c:sulfur_ores` | `thermal:deepslate_sulfur_ore`, `thermal:sulfur_ore` | — | deepslate: Thermal only; stone: Thermal only |
| `c:sulfur_blocks` | `thermal:sulfur_block` | — | Thermal only |
| `c:tin_nuggets` | `thermal:tin_nugget` | `indrev:tin_nugget`, `mekanism:nugget_tin`, `oreberries:tin_nugget`, `techreborn:tin_nugget` | → `techreborn:tin_nugget` |
| `c:tin_dusts` | `thermal:tin_dust` | `indrev:tin_dust`, `mekanism:dust_tin` | → `indrev:tin_dust` |
| `c:tin_gears` | `thermal:tin_gear` | — | Thermal only |
| `c:tin_ingots` | `thermal:tin_ingot` | `indrev:tin_ingot`, `magistuarmory:tin_ingot`, `mekanism:ingot_tin`, `mythicmetals:tin_ingot`, `techreborn:tin_ingot` | → `techreborn:tin_ingot` |
| `c:tin_ores` | `thermal:deepslate_tin_ore`, `thermal:tin_ore` | `indrev:deepslate_tin_ore`, `indrev:tin_ore`, `mekanism:deepslate_tin_ore`, `mekanism:tin_ore`, `mythicmetals:tin_ore`, `techreborn:deepslate_tin_ore`, `techreborn:tin_ore` | deepslate: → `techreborn:deepslate_tin_ore`; stone: → `techreborn:tin_ore` |
| `c:tin_plates` | `thermal:tin_plate` | `indrev:tin_plate`, `techreborn:tin_plate` | → `techreborn:tin_plate` |
| `c:tin_blocks` | `thermal:tin_block` | `indrev:tin_block`, `mekanism:block_tin`, `mythicmetals:tin_block`, `techreborn:tin_storage_block` | → `techreborn:tin_storage_block` |
| `c:raw_tin_ores` | `thermal:raw_tin` | `indrev:raw_tin`, `mekanism:raw_tin`, `mythicmetals:raw_tin`, `techreborn:raw_tin` | → `techreborn:raw_tin` |
| `c:raw_tin_blocks` | `thermal:raw_tin_block` | `mekanism:block_raw_tin`, `mythicmetals:raw_tin_block`, `techreborn:raw_tin_storage_block` | → `techreborn:raw_tin_storage_block` |

### Tags AU leaves duplicated (pack config, not Thermal code)

No priority mod has an item in these, so AU keeps every item (both show in EMI):

| Tag | Items | Recommendation |
|---|---|---|
| `c:iron_gears`, `c:gold_gears`, `c:diamond_gears` | `thermal:*_gear`, `buildcraft:gear_*` | add `"priorityOverrides": {"c:iron_gears": "thermal", ...}` (or add `thermal`/`buildcraft` to `modPriorities`) |
| `c:netherite_dusts`, `c:lapis_dusts` | `thermal:*_dust`, `mekanism:dust_*` | priority override to `mekanism` or `thermal` |
| `c:charcoal_blocks` | `thermal:charcoal_block`, `mekanism:block_charcoal` (Better End's `charcoal_block` is untagged) | priority override |
| `c:osmium_*`, `c:uranium_*` (not Thermal) | Mekanism vs Mythic Metals / Extreme Reactors | same mechanism |

Adding `mekanism` and `thermal` at the end of `modPriorities` fixes all of them at once without changing any current
choice (every other tag already resolves to an earlier mod).

### Not unified because the material is not in AU's list

| Thermal | Same thing elsewhere | Shared tag now | Note |
|---|---|---|---|
| `thermal:rose_gold_*` | `mca:rose_gold_ingot`, `mca:rose_gold_block` (MCA, untagged) | — | MCA's rose gold is its ring material; leave. |
| `thermal:niter_dust` | `techreborn:saltpeter_dust`, `icbm_port:saltpeter_dust` | `c:saltpeter_dusts` | Unify by adding `saltpeter` to AU materials if wanted (only Thermal's niter would be replaced; its gem and block stay). |
| `thermal:sawdust` | `mekanism:sawdust`, `techreborn:saw_dust`, `indrev:sawdust` (untagged) | `c:wood_dusts`, `c:saw_dusts` | AU would need `wood` + a `c:saw_dusts`-style pattern. |
| `thermal:quartz_dust`, `thermal:ender_pearl_dust` | Mekanism/TR quartz dust; TR ender pearl dust, AE2 ender dust | `c:quartz_dusts`, `c:ender_pearl_dusts` | `quartz`/`ender_pearl` not AU materials. |
| `thermal:sulfur` (gem) | `indrev:sulfur_crystal` (`c:sulfurs`) | — | IR's tag name is non-standard; Thermal's sulfur dust already unifies with TR's. |
| Thermal Cultivation tomato/onion/rice (+seeds) | Farmer's Delight | `c:crops/*`, `c:seeds/*` | Both items stay (FD's crops have other uses/blocks); recipes now accept either. |
| `thermal:rubber` | `techreborn:rubber` (untagged) | — | No convention tag exists; leave. |
| Thermal coins | — | — | no other coins in Tekxit. |

### Thermal vs itself

No material is registered twice inside the jar: Thermal Integration adds no items (steel and rose gold are Thermal
Foundation's `thermal:` items); Redstone Arsenal's flux metal and Tools Complement's tools are their own materials;
gem nuggets/plates/coins (`thermal:diamond_nugget`, `ruby_plate`, ...) have models and lang but are not registered
(commented out upstream), so they are not duplicates. Thermal Dynamics 1.12 replaced the modern TD, so no duct pairs.

## Same function, not unifiable by tags (do not delete; recommendations)

| Thermal content | Tekxit equivalent(s) | Recommendation |
|---|---|---|
| Tools Complement tools/armor: bronze, copper, tin, lead, silver, nickel, electrum, invar, constantan sets | Mekanism Tools (bronze, …), Industrial Revolution (copper/tin/lead/silver/bronze tools+armor), Mythic Metals (copper, bronze, silver), Tech Reborn (bronze, silver armor) | Different stats; AU does not touch tools. Tools Complement's per-material flags (`TComFlags`: `tin_tools`, `bronze_tools`, …) can switch sets off in the pack's config if wanted. |
| Tools Complement iron/gold/diamond/netherite knives | Farmer's Delight knives (same names) | Different behaviour (FD knives cut FD crops); keep. |
| Ensorcellation Soulbound / Bulwark / Insight (xp_boost) | Alessandrv's Enchantments Soulbound; Amethyst Imbuement Bulwark, Insight | Enchanted books show twice. Ensorcellation has per-enchantment `Enable` options in its config; the pack can disable either side. |
| Thermal machines: Pulverizer, Sawmill, Induction Smelter, Redstone Furnace, … | IR Pulverizer/Sawmill/Alloy Smelter, TR Grinder/Industrial Sawmill/Alloy Smelter, Mekanism | Distinct machines; keep. AU unifies their outputs. |
| Rubberwood set (planks, door, boat, …) | Terrestria and Tech Reborn rubber wood | Distinct wood types; keep. |
| `thermal:hazmat_*`, `thermal:fluid_cell`, `thermal:machine_frame`, `thermal:watering_can`, `thermal:item_filter_augment`, `thermaldynamics:filter_*`, `thermal:nuke_tnt` | Mekanism hazmat, TR cells, Gridwright machine frame / watering can / item filter, Modern Dynamics filter, ICBM nuclear explosive | Same names, different mechanics; keep. |
| `thermal:gunpowder_block`, `thermal:charcoal_block` | Charm gunpowder block, Better End charcoal block (untagged) | Could only unify if those mods tagged them; keep. |

## Thermalpedia (Patchouli) and AU's recipe removal

- Cause: AU replaces `thermal:tin_block` with `techreborn:tin_storage_block` in `thermal:storage/tin_block`, then removes
  it as a duplicate of Tech Reborn's shaped recipe (pattern/key ignored). Same for lead and bronze. Tekxit's
  `latest.log` shows exactly these three warnings.
- Fix: `cofh.thermal.core.compat.patchouli.GuidebookRecipes` (new, loader/Patchouli-free). `CraftingProcessor.setup`
  now asks it: the page's recipe if present; else a crafting recipe making the page's item (named by the recipe id's
  last path segment, as every Thermalpedia crafting page is); else one making an item that shares a `c:` material tag
  of AU's forms with it — i.e. the unified Tech Reborn recipe. Logged at debug; the old warning remains only when no
  recipe exists at all. `CraftingProcessor.setup(ResourceLocation, RecipeManager)` is split out so tests can run it.
- Book data is unchanged (all 9 languages keep upstream's ids).

