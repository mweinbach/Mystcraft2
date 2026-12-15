# ProjectE loader parity and known gaps

> **Fabric only.** The Forge build and its adapters were removed in December 2026. Where this file
> still describes Forge behaviour or results "on both loaders", it records the removed Forge build and
> past validation, kept as history and as the reference the Fabric port matches.

Gameplay, registries, recipes, assets and data are shared in `src/main` and are upstream ProjectE 1.1.0. Forge runs
them on Forge itself. Fabric runs them natively: upstream's Forge calls were rewritten onto Fabric Loader, Fabric API
and vanilla, with ProjectE's own hook interfaces and the mixins in `ports.projecte.fabric.mixin` where Fabric has no
hook (see [UPSTREAM.md](UPSTREAM.md)). The Forge API mirror (`ports.projecte.lib`) that earlier Fabric builds ran on is
gone. Every upstream item, block, menu, command, config and data file is registered on both
loaders. This file says which of them have been verified, and how.

"Verified" below means a GameTest on a dedicated GameTest server, on the loaders named. The Fabric jar has also been
launched in the Tekxit 4 client and dedicated server, with and without Item Alchemy
([tekxit4-testing.md](../../docs/tekxit4-testing.md#projecte-fabric-port-in-tekxit-4-2026-10-24)). There, the client
opened the Transmutation Table, Alchemical Chest, Energy Condenser, Energy Collector and Dark Matter Furnace screens,
showed EMC in item tooltips, registered ProjectE's key bindings and showed ProjectE's EMI recipes. The Forge jar has not
been launched in a client.

## Phases

The port lands in phases, one pull request each:

| Phase | Scope | Status |
| --- | --- | --- |
| 1 | EMC core and mapper, player knowledge and EMC sync, Philosopher's Stone, Transmutation Table and Tablet, Alchemical Chest and Bags, Energy Collectors, Antimatter Relays, Energy Condensers, Klein Stars as EMC storage | GameTests below on both loaders |
| 2 | Dark and Red Matter blocks, furnaces, tools and armour; Gem armour | Verified on both loaders (GameTests below) |
| 3 | Rings, amulets, Divining Rods, Watch of Flowing Time, Mercurial Eye, lenses, Destruction Catalyst, Interdiction Torch, Nova Catalyst and Cataclysm, the pedestal, key bindings and modes, Trinkets slots, an EMI plugin | Verified on both loaders (GameTests below); EMI plugin and key bindings verified in Tekxit 4 client (phase 4); JEI and Jade plugins remain unverified in a client |
| 4 | ProjectE EMC audits for every port on Fabric; Tekxit 4 server and client check with and without Item Alchemy | Every Fabric port's CI GameTests compare live ProjectE values with `emc/values.json`; Tekxit 4 server and client passed with and without Item Alchemy |

## Verified on both loaders

| Feature | GameTest |
| --- | --- |
| The EMC mapper reproduces upstream's values for vanilla and ProjectE items (cobblestone 1, torch 9, transmutation table 260, ...) | `EmcMapperGameTests.vanillaAndProjectEValuesMatchUpstream` |
| Items with no recipe path have no EMC | `EmcMapperGameTests.unmappableItemsHaveNoValue` |
| The port's pack EMC table mapper is discovered and treats data namespaces with ProjectE files as native (its selection and min-cost rules: `PackEMCMapperTest`) | `EmcMapperGameTests.packEmcMapperIsLoaded` |
| Burning an item in transmutation learns it and adds its EMC | `TransmutationGameTests.burningAnItemLearnsItAndAddsItsEmc` |
| Withdrawing a learned item costs its EMC | `TransmutationGameTests.withdrawingAnItemCostsItsEmc` |
| Unlearned items cannot be withdrawn | `TransmutationGameTests.unknownItemsCannotBeWithdrawn` |
| Unlearning forgets the item | `TransmutationGameTests.unlearningForgetsTheItem` |
| The Transmutation Tablet opens the transmutation menu | `TransmutationGameTests.tabletOpensTheTransmutationMenu` |
| Knowledge, EMC and alchemical bags are saved with the player and load back, including players saved by earlier versions of the port under `ForgeCaps` | `TransmutationGameTests.playerDataSurvivesSaveAndLoad`, `playerDataSavedUnderForgeCapsStillLoads` |
| Philosopher's Stone world transmutation (stone to cobblestone, crimson to warped planks) | `PhilosophersStoneGameTests.transmutesStoneIntoCobblestone`, `transmutesCrimsonPlanksIntoWarped` |
| The stone stays in the crafting grid (Fabric: through Fabric API's recipe remainder) | `PhilosophersStoneGameTests.craftingKeepsTheStone` |
| An Energy Collector generates EMC | `EmcBlockGameTests.collectorGeneratesEmc` |
| An Energy Condenser turns its input into its locked item | `EmcBlockGameTests.condenserTurnsItsInputIntoItsLock` |
| An Antimatter Relay burns items and feeds a neighbour; it charges a Klein Star | `EmcBlockGameTests.relayBurnsItemsAndFeedsANeighbour`, `relayChargesAKleinStar` |
| The Alchemical Chest stores items through its item handler | `EmcBlockGameTests.alchemicalChestHoldsItemsThroughItsItemHandler` |
| Right-clicking an ore with a Dark Matter Pickaxe mines the connected vein and drops its ore | `MatterGameTests.pickaxeVeinMinesAnOre` |
| A charged shovel, hoe and axe flatten, till and strip a square around the clicked block | `MatterGameTests.chargedShovelFlattensAnArea`, `chargedHoeTillsAnArea`, `chargedAxeStripsAnArea` |
| A charged hammer digs a square | `MatterGameTests.chargedHammerDigsAnArea` |
| Dark Matter Shears shear nearby sheep on right-click (Fabric: vanilla's `Shearable`, which sheep, mooshrooms and snow golems implement) | `MatterGameTests.shearsShearNearbySheep` |
| Swords attack through armour, harder with charge | `MatterGameTests.chargedSwordHitsHarder` |
| Charge raises a tool's attack damage (Fabric: Fabric API's stack-aware attribute modifiers) | `MatterGameTests.chargeRaisesAttackDamage` |
| Charge steps up to the tool's maximum through `IItemCharge` | `MatterGameTests.chargeChangesThroughTheCapability` |
| Matter tools mine matter blocks of their tier at full speed and higher tiers slower | `MatterGameTests.matterToolsMineMatterBlocksOfTheirTier` |
| The Dark and Red Matter furnaces smelt with ordinary fuel and double ores | `MatterGameTests.darkMatterFurnaceSmeltsAndDoublesOres`, `redMatterFurnaceSmeltsAndDoublesOres` |
| Dark Matter armour takes 80% off damage that bypasses armour (Fabric: ProjectE's `PEEvents.LIVING_HURT` hook, fired by a mixin where Forge posted `LivingHurtEvent`) | `MatterGameTests.darkMatterArmourReducesDamage` |
| The Gem Helmet's night vision and the Gem Boots' fall protection act on the armour tick | `MatterGameTests.gemArmourActsOnTheArmourTick` |
| Gem Boots add movement speed through their attribute modifiers | `MatterGameTests.gemBootsAddMovementSpeed` |
| Dark Matter tools and armour refuse enchantments from the table, `Enchantment.canEnchant` and books, and armour turns durability damage away (also with the Mekanism port loaded) | `MatterGameTests.matterGearRefusesEnchantingAndDamage` |
| Fire burns the Nova explosives at Forge's odds of 100, lighting one primes its own entity and lighting vanilla TNT primes vanilla TNT, a primed Nova Catalyst picks as its block, and the Gem of Eternal Density sends its stack without the consumed-items list | `ItemGameTests.nativeBlockAndItemHooks` |
| Gem Boots' step assist raises the player's step height by 0.4, and taking them off lowers it again | `MatterGameTests.gemBootsStepAssistRaisesStepHeight` |
| Active Soul, Body and Life Stones heal and feed their holder for EMC | `RingGameTests.soulStoneHealsItsHolder`, `bodyStoneFeedsItsHolder`, `lifeStoneHealsAndFeeds` |
| The Mind Stone stores its holder's experience and gives it back | `RingGameTests.mindStoneStoresAndReturnsExperience` |
| The Zero Ring freezes water | `RingGameTests.zeroRingFreezesWater` |
| The Ring of Ignition lights a campfire (upstream's right-click: campfires and flammable blocks in place) | `RingGameTests.ignitionRingLightsCampfires` |
| The Evertide and Volcanite Amulets place water and lava | `RingGameTests.amuletsPlaceTheirFluids` |
| The Harvest Goddess Band spends bone meal to grow crops around the clicked block | `RingGameTests.harvestGoddessBandGrowsCrops` |
| The Black Hole Band and Void Ring pull items toward their holder | `RingGameTests.blackHoleBandAndVoidRingPullItems` |
| The Swiftwolf's Rending Gale grants flight, which goes when the ring does | `RingGameTests.swiftwolfsRendingGaleGrantsFlight` |
| The Archangel's Smite fires homing arrows for EMC | `RingGameTests.archangelsSmiteFiresHomingArrows` |
| The Arcana Ring acts as the ring its mode selects | `RingGameTests.arcanaRingUsesItsSelectedMode` |
| The Repair Talisman repairs tools in the inventory | `RingGameTests.repairTalismanRepairsTools` |
| The Gem of Eternal Density condenses cheaper items into iron | `RingGameTests.gemOfEternalDensityCondensesItems` |
| The Watch of Flowing Time speeds up nearby block entities | `RingGameTests.watchOfFlowingTimeSpeedsUpBlockEntities` |
| A ring placed on a Dark Matter Pedestal and switched on runs its pedestal effect | `RingGameTests.pedestalRunsItsItem` |
| Klein Stars store EMC to their capacity through the EMC holder capability | `ItemGameTests.kleinStarStoresEmc` |
| The Destruction Catalyst clears blocks, paid for by an off-hand Klein Star | `ItemGameTests.destructionCatalystClearsBlocksUsingKleinStarEmc` |
| The Hyperkinetic and Catalytic Lenses fire explosive projectiles for EMC | `ItemGameTests.lensesFireExplosiveProjectiles` |
| The Divining Rods read the ground | `ItemGameTests.diviningRodsReadTheGround` |
| The Mercurial Eye builds its target block with the Klein Star inside it, and keeps both slots in its item data | `ItemGameTests.mercurialEyeBuildsWithItsKleinStar`, `mercurialEyeKeepsItsSlotsInItsItemData` |
| The Interdiction Torch pushes mobs away | `ItemGameTests.interdictionTorchRepelsMobs` |
| A primed Nova Catalyst explodes and destroys nearby blocks | `ItemGameTests.novaCatalystExplodes` |
| Alchemical Coal, Mobius Fuel, Aeternalis Fuel and their blocks burn in a vanilla furnace (Fabric: Fabric API's fuel registry) | `ItemGameTests.alchemicalFuelsBurnInAFurnace` |
| A furnace burning Aeternalis Fuel (longer than `Short.MAX_VALUE` ticks) keeps its burn time across a save (Fabric: a mixin stores it as an int, as Forge does) | `ItemGameTests.longBurnTimeSurvivesSaving` |
| The Tome of Knowledge gives full knowledge | `ItemGameTests.tomeOfKnowledgeGivesFullKnowledge` |
| The mode, charge and projectile keys' actions, through the item lookups the key packet calls | `ItemGameTests.modeAndChargeKeysWorkThroughCapabilities`, `projectileKeyFiresThroughTheShooterCapability` |

Fabric only, the port's `/projecte share` (not upstream; see [README.md](README.md#sharing-knowledge-and-emc-projecte-share)):

| Feature | GameTest |
| --- | --- |
| A player in no group uses their own knowledge, unchanged | `ShareGameTests.soloPlayIsUnchanged` |
| Invites are accepted or denied, a player cannot invite themselves, members cannot invite, and accepting makes one group owned by the inviter | `ShareGameTests.invitesAreAcceptedOrDenied` |
| An expired invite cannot be accepted and moves no EMC; invites last 5 minutes | `ShareGameTests.expiredInvitesCannotBeAccepted` |
| Both players see each other's learned items and one EMC balance; burning in one table and withdrawing in another change it for both; unlearning reaches both; input and lock slots stay each player's own | `ShareGameTests.membersShareLearningAndEmc` |
| `/projecte emc add`, `/projecte knowledge learn` and `knowledge clear` on one member act on the group; `/projecte share leave` runs without operator rights | `ShareGameTests.opCommandsActOnThePool` |
| The total EMC of the players, their groups and what they are owed is the same after joining, leaving, removal, disbanding (with offline members), the last member leaving while the owner is offline, and three join/leave cycles | `ShareGameTests.emcIsConservedThroughJoinsAndLeaves` |
| A member removed by name while offline gets the knowledge copy at their next login, not before | `ShareGameTests.offlineRemovalPaysAtNextLogin` |
| Groups, members' names, the pool's EMC and knowledge, and transfers owed to offline players survive saving and loading the world data | `ShareGameTests.groupsSurviveSaveAndReload` |

Fabric only: the Alchemical Chest is a Transfer
API `Storage<ItemVariant>`, and condenser output can be extracted through the Transfer API. Transfer API moves act on
the block entity's own slots at once and are undone if the transaction aborts, so several lookups of one block (or
faces whose handlers share slots) cannot move the same item twice: `twoLookupsCannotExtractTheSameItemTwice`,
`furnaceFacesSharingSlotsCannotDoubleExtract` and `abortedTransactionsRestoreTheChest` check it. With `-PwithTrinkets`
(as CI runs): players have the necklace, ring, belt and Klein Star trinket slots, which accept ProjectE's items
(`FabricTrinketsGameTests.projecteSlotsAcceptProjecteItems`), tick them (`trinketSlotsTickProjecteItems`) and feed EMC
from a Klein Star (`kleinStarSlotFeedsEmcToItems`).

Upstream's JUnit tests (graph mapper, fractions, custom-conversion serialization) pass on both loaders.

The Fabric GameTests also pass with Porting Lib 2.1.1453 (`-PwithPortingLib`), the Mekanism port's Fabric jar
(`-PwithMekanism`) and Trinkets 3.4.2 (`-PwithTrinkets`) loaded beside ProjectE, and without any of them. With Mekanism
loaded, `FabricMekanismGameTests` also checks that a player's ProjectE knowledge and EMC and Mekanism radiation all
survive a save and reload, and that Mekanism's charcoal block (16,000 ticks) and ProjectE's
fuels burn for their own times in a vanilla furnace.

## Differences from upstream

- Fabric, with Item Alchemy installed (Tekxit 4 ships it): Item Alchemy copies ProjectE's recipes with its own outputs,
  so one of each pair could not be crafted. The Fabric jar's Philosopher's Stone (both recipes), Energy Collector MK1 and
  medium and high covalence dust recipes load only without Item Alchemy (`fabric:load_conditions`); with it,
  `data/projecte/recipes/itemalchemy/` loads rearranged recipes with the same ingredients. `check_jar.py` checks
  that the conditioned copies equal the shared recipes. See [the Tekxit 4 record](../../docs/tekxit4-testing.md).

- Fabric: ProjectE's API events (`EMCRemapEvent`, `PlayerAttemptLearnEvent`, `PlayerAttemptCondenserSetEvent`,
  `PlayerKnowledgeChangeEvent`) are Fabric API `Event`s: listeners register with `<Event>.EVENT.register(...)`, and the two
  "attempt" events are stopped by returning `false` instead of canceling. Inter-mod messages (`IMCMethods`) are sent with
  `ProjectEIMC.sendTo` from a `projecte:imc` entrypoint instead of Forge's `InterModComms`.
- Fabric: upstream posted several Forge events for other mods to veto ProjectE's actions. Fabric has no common
  equivalent for most of them, so the Void Ring's teleport (`EntityTeleportEvent`), the Nova explosions
  (`ExplosionEvent.Start`), the water orb turning lava to stone (`FluidPlaceBlockEvent`), blocks ProjectE places
  (`EntityPlaceEvent`) and the matter furnaces' output (`PlayerSmeltedEvent`) fire nothing. Spawn protection and
  `mayUseItemAt` are still checked before ProjectE places a block, and every block ProjectE breaks or replaces for a
  player goes through Fabric API's `PlayerBlockBreakEvents.BEFORE`, which claim and protection mods on Fabric listen to.
- Upstream 1.1.0's `registerDefault` world-transmutation entries have no sneaking alternate, so sneaking with the
  Philosopher's Stone does nothing different for them. This is upstream behaviour, kept.
- Fabric: Curios slots are Trinkets slots (Trinkets 3.4.2, which Tekxit 4 ships). The Fabric jar ships
  `data/trinkets` entries that give players upstream's four Curios slot types: necklace (`chest/necklace`), ring
  (`hand/ring` and `offhand/ring`), belt (`legs/belt`) and Klein Star (a new `chest/klein_star` slot), filled from
  upstream's Curios item tags.
- `PackEMCMapper` (`emc/mappers`, not upstream) gives items of mods that ship no `pe_custom_conversions`
  data the value in the pack's EMC table, by default Item Alchemy's `config/itemalchemy/emc_config.json`, which Tekxit 4
  ships, corrected by `data/<ns>/pe_pack_emc/*.json` (the port ships hand-checked Tekxit 4 corrections). `PackValueFiller`
  uses a pack value only where ProjectE's own mapping leaves the item without one, pins every value ProjectE computed, and
  drops any pack value that lets a pinned item be crafted for less than its value, mapping again until none does.
  Vanilla, ProjectE and Item Alchemy items are never imported. It does nothing when the file is absent; turn it off
  with `enabledMappers.PackEMCMapper` or point it elsewhere with `PackEMCMapper.file` in `config/ProjectE/mapping.toml`.
  See [docs/emc.md](../../docs/emc.md#items-of-other-mods-in-the-pack).
- Both loaders: an EMI plugin (`integration/emi`, not upstream) shows upstream's JEI categories, world transmutation
  and collector fuel upgrades, and adds the Philosopher's Stone and matter furnaces as workstations. Tekxit 4 ships
  EMI rather than JEI.
- Fabric: JEI's and Jade's plugins are registered through the `jei_mod_plugin` and `jade` entrypoints. Tekxit 4 ships
  Jade but not JEI. The One Probe has no Fabric build and is not offered. The WTHIT provider compiles but is not
  registered; Tekxit 4 does not ship WTHIT.
- Fabric: `ItemStack.isCorrectToolForDrops`, `getMaxDamage` and `getHideFlags` answer only for ProjectE's items, so
  another Forge-API layer's (Mekanism Fabric's) identical hooks still answer for its own items.
- Fabric: vanilla saves a furnace's `BurnTime` as a short, which truncates Aeternalis Fuel and the fuel blocks (Forge
  saves an int). `AbstractFurnaceBurnTimeMixin` writes and reads it as an int only when it exceeds `Short.MAX_VALUE`,
  so ordinary saves are unchanged.
- Fabric: CraftTweaker's fluid-stack NSS helpers are absent (CraftTweaker for Fabric 1.19.2 has no fluid stacks).
- Fabric: ProjectE's capabilities are Fabric API lookups (`PECapabilities`): `ItemApiLookup`s for the item
  capabilities, a `BlockApiLookup` for `IEmcStorage` and `EntityApiLookup`s for a player's knowledge and bags. Addons
  call `PECapabilities.find(lookup, target)` or the lookup's own `find` instead of `getCapability`.
- Fabric: a player's knowledge, EMC and bags are saved under `ProjectE` in the player's data, not Forge's `ForgeCaps`
  (which the Mekanism port still uses). Players saved under `ForgeCaps` by earlier versions of this port load from it.
- Fabric: the Mercurial Eye keeps its Klein Star and target block in its item data (`EyeInventory`). Upstream keeps
  them in an item capability that Forge saves with the stack; earlier versions of this port kept them only in memory,
  so they were lost on a copy or a reload.
- Fabric: the alchemical fuels are registered in Fabric's `FuelRegistry` with upstream's burn times instead of
  patching furnace fuel lookups. A patch competed with Mekanism Fabric's identical one: only the first ran, so one
  mod's fuels stopped burning.
- Fabric: ProjectE's shears and Katar shear entities through vanilla's `Shearable`, which drops the items itself, so
  the AOE shear does not collect and double them as upstream does with Forge's `IForgeShearable` drops. Blocks have no
  Fabric shearing hook, so the shears' block shearing falls through to a normal break.
- Fabric: the Harvest Goddess Band and Watch of Flowing Time treat bushes, cactus and sugar cane as plantable and
  leaves, vines, grass, dead bushes, cobwebs and seagrass as shearable, the vanilla blocks Forge marks with
  `IPlantable` and `IForgeShearable`; another mod's plant counts only if its block extends one of those classes.
- Fabric: Dark and Red Matter tools harvest everything except blocks tagged as needing a higher matter tier, the order
  upstream registered with Forge's `TierSortingRegistry`; other mods' tiers are not sorted against them.
- Fabric: ProjectE no longer reads Forge's recipe formats. Its own recipes use Fabric's: the Tome recipes carry
  `fabric:load_conditions` with `projecte:tome_enabled`, and the Tome and Gem armour recipes' Omega Klein Star is a
  `projecte:full_klein_star` custom ingredient that requires a full star only while `fullKleinStars` is on (upstream
  wrote each recipe twice in a `forge:conditional` file). As with upstream's condition, the config is read when the
  recipes load on the server, and clients receive the server's choice with the recipe. Earlier port versions also evaluated Forge `conditions` and
  `forge:` ingredient types in every data pack; that emulation is gone, so a data pack that relies on Forge's formats
  needs the Fabric ones.
- Fabric: step assist raises ProjectE's own `projecte:step_height_addition` attribute, not Forge's
  `forge:step_height_addition`, so other mods that read Forge's attribute do not see it.
- Fabric: the helmet toggle stays on Shift+X and the boots toggle on X, as upstream binds them with Forge's key
  modifiers. The controls screen can rebind the key but not the Shift requirement, and shows the binding as
  "Shift + X" in English only.

- Fabric, not upstream: `/projecte share` lets players pool their EMC and knowledge (README). Upstream has no such
  feature; players in no group are unaffected. Each member keeps their own transmutation input and lock slots.

## Known gaps

- `/projecte share`: the GameTests drive the server side with fake players, which drop packets. That every online
  member's client gets the knowledge, EMC and clear packets (so an open transmutation screen updates) is not verified
  in a client. The click-to-accept buttons in the invite message are also unverified in a client.

- The Tekxit 4 client check opened screens and took screenshots, but no one has played through them. Interaction inside
  the screens, HUD overlays, renderers, the JEI plugin (Tekxit has no JEI) and the Forge client are unverified.
  ProjectE's default keys (G, V, C, R, X) collide with other Tekxit keys; rebind them in Controls.
- Phase 2's Red Matter tool modes, the Katar and Morning Star's combined
  actions, and Gem armour's key-bound abilities (explosion, flight, fire protection) have no GameTest of their own;
  they reuse the `ToolHelper` and ability code the tests above exercise.
- Fabric: Forge hooks no ProjectE class uses are not ported (see [UPSTREAM.md](UPSTREAM.md)). Another mod that
  expects ProjectE's Fabric jar to provide Forge's full hook set will not find it; ProjectE's own items get what
  they need.
