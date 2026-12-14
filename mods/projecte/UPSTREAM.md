# Upstream attribution

Each JAR carries this file as `META-INF/ProjectE-UPSTREAM.md`. Notices and credits are in [NOTICE.md](NOTICE.md).

| Part | Source | Revision | Terms | Where it lives |
| --- | --- | --- | --- | --- |
| ProjectE (API, code, assets, generated data, JUnit tests, data generators) | [sinkillerj/ProjectE](https://github.com/sinkillerj/ProjectE), branch `mc1.19.x`, tag `PE1.1.0` | `97d51a5a675d46c2106682de21c3a364d14e6a6c` | MIT, Copyright (c) 2020 Sin Tachikawa, [LICENSE](LICENSE) | `src/main`, `src/test` |
| Forge API mirror, Fabric adapters, mixins, GameTests, tooling | Written for this port; the Forge API mirror adapted from this repository's Mekanism port | this repository | MIT, [licenses/PORT-LICENSE.txt](licenses/PORT-LICENSE.txt) | `src/fabric`, `src/gametest*`, `fabric/`, `scripts/`, `build.gradle` |
| Forge's own `forge:` tag values (Fabric jar only), merged into the Fabric tag bridges | Minecraft Forge universal jar | `1.19.2-43.5.0` | LGPL 2.1, [licenses/Forge-LICENSE.txt](licenses/Forge-LICENSE.txt) | `scripts/forge-tags.json`, `src/fabric/resources/data/forge/tags` |

PE1.1.0 is the last ProjectE release for Minecraft 1.19.2. Only the official repository was used.

## What was imported

Upstream's tree was copied unchanged in commit `c1ad5169`:

- `src/api/java` and `src/main/java`, merged into `src/main/java`.
- `src/main/resources` and the checked-in datagen output `src/datagen/generated/projecte`, merged into
  `src/main/resources`. Upstream's `META-INF` (`mods.toml`, `accesstransformer.cfg`) moved to `src/forge/resources` (removed with the Forge build).
- The data generators, in `src/datagen/java`, which was removed with the Forge build (they ran only through Forge's `runData`); their checked-in output stays.
- The JUnit tests (`GraphMapperTest`, `HiddenFractionSpecificTest`, `SerializationTest`, `CustomConversionMapperTest`
  and the API tests), in `src/test/java`. They run in `test` on both loaders.

## Edits to upstream files

Shared code stays upstream's. The edits, each listed here:

| File | Change | Why |
| --- | --- | --- |
| `integration/IntegrationHelper`, `integration/curios/*`, `integration/top/*` | Moved unchanged from `src/main` to `src/forge` (removed with the Forge build); Fabric has its own `IntegrationHelper` and Trinkets-backed `curios` classes in `src/fabric` | Curios and The One Probe have no Fabric 1.19.2 builds |
| `integration/crafttweaker/nss/CrTNSSResolver`, `ExpandCrTTypes` | The `IFluidStack` import, `fromFluid(IFluidStack)` and the `IFluidStackExpansion` sit in `// region forge-only` blocks | CraftTweaker for Fabric 1.19.2 has no fluid stack API |
| `integration/jei/world_transmute/WorldTransmuteRecipeCategory` | `addIngredient(ForgeTypes.FLUID_STACK, stack)` became `addFluidStack(fluid, amount, tag)` | JEI's common API, which both loaders have; same slot contents |
| `integration/jei/PEJeiPlugin` | Skips registering categories, recipes, catalysts and collector click areas when `emi` is loaded | `PEEmiPlugin` registers the same categories and workstations; without this guard EMI's JEI bridge lists them twice |
| `emc/mappers/PackEMCMapper`, `emc/PackValueFiller`, `emc/collector/RecordingCollector` (new files, with `PackEMCMapperTest` and `PackValueFillerTest`) | Added: gives items of mods without ProjectE data that ProjectE cannot value itself the value in the pack's EMC table (Item Alchemy's `emc_config.json` by default), with `data/<ns>/pe_pack_emc` corrections | Fabric mods in Tekxit 4 never shipped ProjectE data, so ProjectE could only price what their vanilla-type recipes make |
| `emc/EMCMappingHandler` | `map` records the mappers' output, takes `PackEMCMapper`'s values separately, and generates through `PackValueFiller` (one upstream mapping, then gap-filling passes with every upstream value pinned) | Pack values must not change any value ProjectE computes or open a loop its graph can see; with no pack values the result is upstream's single pass |
| `mods.toml` (removed with the Forge build) | Upstream's Gradle tokens filled in (`[43,)`, `[1.19.2]`, `[43.1.3,)`; the version from `port.properties`), `updateJSONURL` removed, and `issueTrackerURL` pointed at this repository | Upstream's `mods.toml` used ProjectE's own Gradle property names (not `port.properties` keys), its update feed would offer upstream's jar, and port bugs belong here |

### Native Fabric rewrite

The port's Forge API mirror (`ports.projecte.lib`) is being removed one subsystem at a time; each step moves the
shared sources onto Fabric Loader, Fabric API or vanilla directly, and edits upstream files to do it.

| Step | Upstream files changed | Change |
| --- | --- | --- |
| Loader basics | `PECore`, `PEPermissions`, `config/ProjectEConfig`, `config/PEModConfig`, `utils/AnnotationHelper`, `utils/PlayerHelper`, `impl/TransmutationProxyImpl`, `impl/TransmutationOffline`, `events/PlayerEvents`, `network/PacketHandler`, `network/commands/ShowBagCMD`, `emc/EMCMappingHandler`, `emc/mappers/PackEMCMapper`, `gameObjs/customRecipes/PhiloStoneSmeltingRecipe`, `gameObjs/items/ItemPE`, `gameObjs/items/KleinStar`, `gameObjs/items/armor/GemFeet`, `gameObjs/registration/impl/ContainerTypeDeferredRegister`, `rendering/LayerYue`, `ClientRegistration`, `integration/jei/PEJeiPlugin`; new `utils/LogicalSides`; `network/ThreadCheckUpdate` removed | `ModList`, `FMLEnvironment` and `FMLPaths` became `FabricLoader`; `ServerLifecycleHooks` and thread-group checks became `LogicalSides` (the server tracked through Fabric API's lifecycle events); `DistExecutor` became an environment check. Permission nodes (`projecte.command.*`, same names and defaults) are checked through fabric-permissions-api. EMC mappers, recipe type mappers and NBT processors are declared as the `projecte:emc_mapper`, `projecte:recipe_type_mapper` and `projecte:nbt_processor` entrypoints instead of found by annotation scanning; the annotations still give priority, required mods and `Instance` fields. The update checker is gone: it could only ever point at upstream's Forge downloads. |
| Config | `PECore`, `config/*` (`PEModConfig` removed; new `PEConfigSpec`, `PEConfigType`) | `ForgeConfigSpec` became ProjectE's own `PEConfigSpec` on Night Config (same builder calls, value types, range comments and correction), and `ProjectEConfig` loads the files itself: client and common at startup, server (`server.toml`, `processing.toml`, still in `config/ProjectE`) while a server runs. A dedicated server sends its server configs to joining clients, which drop them on disconnect. |
| Networking | `network/PacketHandler`, `network/packets/**`, `ClientRegistration`, `gameObjs/registration/impl/ContainerTypeDeferredRegister`, the blocks, items and command that open menus, the nine entity classes; new `network/PacketContext`, `utils/MenuHelper` | Packets go over one Fabric networking channel (`projecte:main_channel`, a packet index then its data) and are handled on the main thread with a `PacketContext` instead of Forge's `NetworkEvent.Context`. Menu types are Fabric `ExtendedScreenHandlerType`s and open through `MenuHelper` (an `ExtendedScreenHandlerFactory`) instead of `NetworkHooks.openScreen`. The entities' `getAddEntityPacket` overrides are gone: none sends extra spawn data, so the vanilla packets (with the projectile owner) are used. |
| Registries | `PECore`, `gameObjs/registration/**` (new `PEDeferredRegister`, `RegistryEntry`), `gameObjs/registries/PEEntityTypes`, `gameObjs/PETags`, `api/PESounds`, `api/ItemInfo`, `api/nss/AbstractNSSTag`, `NSSItem`, `NSSFluid`, `NSSTag`, `AbstractNBTNSSTag`, `utils/LazyTagLookup`, `utils/RegistryUtils`, `utils/WorldHelper`, `utils/EntityRandomizerHelper`, `utils/ItemInfoHelper`, the EMC mappers and packets that looked items up, `network/commands/DumpMissingEmc`, `network/commands/parser/NSSItemParser` | `DeferredRegister`/`RegistryObject` became ProjectE's `PEDeferredRegister`/`RegistryEntry`, which register into the vanilla registries from `PECore`'s constructor (sounds, blocks, items, entity types, block entity types, menus, recipe serializers, argument types, in that order). `ForgeRegistries.*` became `Registry.*`, Forge's tag manager became the vanilla registries' tags, `PESounds` hands out suppliers, packets write registry ids with vanilla `writeId`/`readById`, the creative tab extends vanilla's tab array itself, argument types register through Fabric API's `ArgumentTypeRegistry`, and the entity type builders use vanilla's `clientTrackingRange`/`updateInterval`. |
| Events | `PECore`, `ClientRegistration`, `events/*` (new `PEEvents`, `PEClientEvents`), `api/event/*`, `api/imc/*` (new `ProjectEIMC`), `impl/IMCHandler`, `impl/capability/KnowledgeImpl`, `emc/EMCMappingHandler`, `emc/json/NSSSerializer`, `utils/WorldTransmutations`, `utils/ClientKeyHelper`, `utils/PlayerHelper`, `utils/WorldHelper`, `rendering/TransmutationRenderingOverlay`, `gameObjs/items/armor/GemLegs`, `gameObjs/items/rings/ArchangelSmite`, `gameObjs/items/rings/VoidRing`, `gameObjs/entity/EntityWaterProjectile`, `gameObjs/block_entities/CondenserBlockEntity`, `gameObjs/container/inventory/TransmutationInventory`, `gameObjs/container/slots/MatterFurnaceOutputSlot` | No Forge event bus or mod bus is left. `@Mod.EventBusSubscriber` classes became `register()` methods on Fabric API callbacks (server and player lifecycle, commands, tags, tooltips, client entity load, key bindings, HUD, block outline, renderer, feature renderer and sprite registration); events Fabric has no callback for are ProjectE-owned `PEEvents`/`PEClientEvents` fired by ProjectE mixins. PECore's mod-bus stages are plain calls (`init`, `registerCapabilities`, `commonSetup`, `processIMC`). ProjectE's API events are Fabric `Event`s, and IMC goes through `ProjectEIMC` and the `projecte:imc` entrypoint. Events posted only for other mods to veto are dropped (see PARITY.md), except block breaks, which go through `PlayerBlockBreakEvents.BEFORE`. |
| Capabilities | `PECore`, `api/capabilities/*` (`PECapabilities` is now Fabric API lookups), `api/block_entity/BaseEmcBlockEntity`, `capability/*` (item wrappers and `SerializableCapabilityResolver` removed; new `ItemCapabilities`, `ItemHandlers`, `IItemHandlerProvider`, `InfiniteFluidStorage`, `PlayerInventoryHandler`), `capability/managing/*`, `impl/capability/*` (new `PlayerData`), `handlers/*`, `impl/TransmutationOffline`, `network/commands/ShowBagCMD`, `network/packets/to_server/KeyPressPKT`, `events/PlayerEvents`, `gameObjs/items/ItemPE`, `gameObjs/items/tools/*`, `gameObjs/items/MercurialEye`, `gameObjs/items/EvertideAmulet`, `gameObjs/block_entities/CapabilityEmcBlockEntity`, `utils/WorldHelper`, and every file that asked for a capability (`x.getCapability(CAP)` became `PECapabilities.find(CAP, x)` or `ItemHandlers.find(x)`) | Forge capabilities are gone. ProjectE's capabilities are `ItemApiLookup`s (items declare theirs and the item itself answers, since every upstream wrapper only forwarded to the item), a `BlockApiLookup` for EMC storage answered by every `BaseEmcBlockEntity`, and `EntityApiLookup`s for players. Player data (knowledge, bags, timers and abilities) lives in `PlayerData`, which a ProjectE mixin keeps on each player and saves under `ProjectE`; players saved under `ForgeCaps` by earlier versions still load. Block entity item handlers reach other mods through `ItemStorage.SIDED`, other mods' block entities are read through it, and fluids are poured with `FluidStorage.SIDED`. The Evertide Amulet's tank is a `FluidStorage.ITEM` storage, the Mercurial Eye keeps its slots in its item data, and Trinkets items are registered with `TrinketsApi` directly. |
| Item and fluid handlers | every file importing `net.minecraftforge.items.*` (now `ports.projecte.inventory.*`), `api/nss/NSSFluid`, `api/data/ConversionBuilderNSSHelper`, `CustomConversionNSSHelper`, `CustomConversionBuilderNSSHelper`, `api/capabilities/block_entity/IEmcStorage`, `gameObjs/container/slots/IInsertableSlot`, `emc/mappers/BrewingMapper`, `utils/WorldHelper`, `utils/text/TextComponentUtil`, `integration/jei/world_transmute/*`, `integration/emi/PEEmiPlugin` | Fabric API 0.77 has no slot-indexed storage, so ProjectE keeps its slot inventories (`IItemHandler`, `ItemStackHandler`, the wrappers) as its own `ports.projecte.inventory` package; `FabricTransfer` exposes them to other mods as `ItemStorage.SIDED` and wraps other mods' storages. Forge's `FluidStack` became Fabric's `FluidVariant`: the API's fluid helpers take a `FluidVariant` (and an amount in millibuckets where they used the stack's amount), fluid names come from `FluidVariantAttributes`, and `IFluidBlock` handling is gone because only `BucketPickup` exists on Fabric. JEI and EMI show world transmutation fluids as one bucket in Fabric's droplets (81,000), where the port used to pass 1,000. |
| Common Forge utilities | `gameObjs/PETags`, `gameObjs/EnumMatterType`, `gameObjs/items/tools/PEHammer`, `PEKatar`, `PEMorningStar`, `PESword`, `PEShears`, `PEShovel`, `gameObjs/items/rings/HarvestGoddess`, `TimeWatch`, `gameObjs/block_entities/DMFurnaceBlockEntity`, `CollectorMK1BlockEntity`, `RelayMK1BlockEntity`, `gameObjs/items/DiviningRod`, `GemEternalDensity`, `utils/ToolHelper`, `utils/WorldHelper`, `utils/ItemHelper`; new `gameObjs/CommonTags` | Forge's `Tags` became ProjectE's `CommonTags` (the same `forge:` and `c:` tags). Tool actions became `ToolHelper.ToolAction` with the block changes read from the vanilla strip, scrape, wax, flatten and till tables (which Fabric API's registries extend); the tools' `canPerformAction` overrides are gone, as nothing on Fabric asks. Shearing uses vanilla's `Shearable`; `IPlantable` and `IForgeShearable` blocks became `WorldHelper.isPlantable` and the vanilla block classes Forge marks shearable. `TierSortingRegistry` became `EnumMatterType.isCorrectTierForDrops`. `Lazy`/`NonNullLazy` became Guava's `Suppliers.memoize`. The sheep, mooshroom, snow golem, plantable-block and tier mixins are gone. |
| Recipe conditions and ingredients | `PECore`, `data/projecte/recipes/tome`, `tome_alt`, `gem_helmet`, `gem_chestplate`, `gem_leggings`, `gem_boots` and their `advancements/recipes` files; `gameObjs/customRecipes/TomeEnabledCondition` and `FullKleinStarsCondition` removed; new `gameObjs/customRecipes/FullKleinStarIngredient` | The `forge:conditional` recipe and advancement files became single Fabric files: `projecte:tome_enabled` is a Fabric resource condition under `fabric:load_conditions`, and the full Omega Klein Star (upstream's `forge:partial_nbt` alternative under `projecte:full_klein_stars`) is the `projecte:full_klein_star` custom ingredient, which checks the config when it matches. The advancements keep their (identical) criteria. The port's global Forge condition and ingredient emulation (`SimpleJsonResourceReloadListenerMixin`, `IngredientMixin`, `ports.projecte.lib.common.crafting`) is removed. |
| Brewing and fake players | `emc/mappers/BrewingMapper`, `gameObjs/items/rings/ArchangelSmite`, `network/PacketHandler`, `events/PlayerEvents` | `BrewingMapper` reads vanilla's `PotionBrewing` directly: Fabric has no brewing recipe registry like Forge's, and the port's copy only ever held the vanilla entry. Forge's `FakePlayer` and `FakePlayerFactory` moved to ProjectE's own `ports.projecte.fakeplayer` package (Fabric API 0.77 has none), and the factory now drops a level's fake players when the level unloads; before, each one kept its unloaded level in memory. |
| Fuels, step height, keys and client helpers | `api/capabilities/IAlchBagProvider`, `IKnowledgeProvider`, `gameObjs/PETags`, `gameObjs/items/AlchemicalFuel`, `gameObjs/items/blocks/ItemFuelBlock`, `gameObjs/block_entities/DMFurnaceBlockEntity`, `gameObjs/gui/GUITransmutation`, `handlers/InternalAbilities`, `utils/ClientKeyHelper`, `rendering/TransmutationRenderingOverlay`, `integration/jei/world_transmute/WorldTransmuteEntry`, `ClientRegistration`, `config/NBTProcessorConfig`; new `gameObjs/registries/PEAttributes`, `utils/PEKeyMapping` | No upstream file imports Forge any more. The fuels' `getBurnTime` overrides are gone (their burn times were already in Fabric's `FuelRegistry`), and the matter furnaces read that registry. Forge's step-height attribute became ProjectE's `projecte:step_height_addition` (`PEAttributes`). Forge's key modifiers and conflict contexts became `PEKeyMapping`, an in-game mapping that may require Shift. The transmutation overlay reads a fluid's sprite and tint from its Fabric fluid render handler. Tags are made with `TagKey.create`, item properties go into vanilla's `ItemProperties` map, and the transmutation screen reads vanilla's `hoveredSlot`. The capability APIs declare `serializeNBT`/`deserializeNBT` themselves instead of extending `INBTSerializable`. `ports.projecte.lib.patched` and the layer's key-binding classes and `ForgeMod` are removed. |
| Item hooks | `gameObjs/items/ItemPE`, `EvertideAmulet`, `VolcaniteAmulet`, `PhilosophersStone`, `rings/Arcana`, `rings/Zero`, `armor/PEArmor`, `armor/GemArmorBase`, `armor/GemChest`, `GemFeet`, `GemHelmet`, `GemLegs`, `tools/PETool`, `PEPickaxe`, `PEShovel`, `PEHoe`, `PEAxe`, `PESword`, `PEShears`, `PEHammer`, `PEKatar`, `PEMorningStar`, `block_entities/DMFurnaceBlockEntity`, `emc/mappers/recipe/BaseRecipeTypeMapper`; new `gameObjs/items/IEnchantmentRules`, `IDurabilityHook`, `IArmorTicker` | Forge item hooks with a Fabric API equivalent became `FabricItem` overrides: `shouldCauseReequipAnimation` is `allowNbtUpdateAnimation`, `getAttributeModifiers(slot, stack)` is `getAttributeModifiers(stack, slot)`, the stack-aware `isCorrectToolForDrops` is `isSuitableFor`, and `hasCraftingRemainingItem`/`getCraftingRemainingItem` are one `getRecipeRemainder` (which the EMC mapper and matter furnaces also read for other mods' items). Hooks without one became ProjectE interfaces that ProjectE's mixins ask: `canApplyAtEnchantingTable`/`isBookEnchantable` are `IEnchantmentRules`, `damageItem` is `IDurabilityHook`, `onArmorTick` is `IArmorTicker`. `ItemPEMixin`, `ChargeAttributesMixin` and `CraftingRemainderMixin` are removed. |

`// region forge-only` ... `// endregion forge-only` blocks are blanked (markers included) in the Fabric copy, so line
numbers still match the shared source.

## How the Fabric build compiles the same sources

`fabric/build.gradle` copies `src/main/java`, `src/test/java` and `src/gametestCommon/java` into
`build/generated/sources/fabricShared` and rewrites them line for line; the checked-in sources are never changed.

- `net.minecraftforge.*` becomes `ports.projecte.lib.*`, the port's Forge API mirror.
- Every method Forge adds to a vanilla class is supplied on Fabric by an injected interface default named
  `projecte$<name>`, and the shared sources' uses are renamed to match. The names are in
  [src/fabric/vanilla-extensions.txt](src/fabric/vanilla-extensions.txt) (a path regex limits a name to the files
  that mean Forge's method). Methods whose descriptors contain the mirror's own types (`canPerformAction`,
  `getToolModifiedState`, `getFluidType`, ...) keep their Forge names, since
  no other layer can declare the same descriptor.

### Coexisting with other Forge-to-Fabric layers

A Fabric pack such as Tekxit 4 also carries the Mekanism port's Forge API layer and Porting Lib (nested by Create and
many other mods). Two layers that add the same method to a vanilla class make the JVM refuse the call; two
`@Redirect`s of one call, or an `@Overwrite` of a patched method, fail when mixins apply. So:

- Every injected default with a vanilla- or JDK-only descriptor is `projecte$`-prefixed (above).
- ProjectE's items override Fabric API's `FabricItem` hooks (`allowNbtUpdateAnimation`, `getAttributeModifiers`,
  `isSuitableFor`, `getRecipeRemainder`) directly, and its own item hooks (`IEnchantmentRules`, `IDurabilityHook`,
  `IArmorTicker`) have names Forge does not use, so they never meet another layer's defaults on `Item`.
- The mixins use injects and `WrapOperation`s, never `@Redirect` or `@Overwrite`. Wrapped calls run ProjectE's hook
  only for ProjectE's own objects (`PEHooks.ours`) and call the original for everything else.
- Only the hooks ProjectE overrides or listens to are wired. Forge hooks no ProjectE class uses (model loaders,
  arrow, bow and elytra hooks, piglin and enderman checks, portal and light hooks, key-binding conflict GUI, ...) are
  not ported.

`./scripts/gradle.sh -p mods/projecte/fabric checkFabricClashes` (part of `check`) runs `scripts/fabric_clashes.py`
against the Porting Lib versions Flux Networks 1.19.2-7.2.1.16 and Create 0.5.1-i build 1630 nest;
`-PclashJars=a.jar,b.jar` adds more jars. Against the Mekanism port's four Fabric jars (`10.3.9-port.1`, as
installed in the Tekxit test instance) and Create 0.5.1-i build 1630 it reports 0 method and 0 patch clashes.
`runGametest -PwithMekanism` and `runGametest -PwithPortingLib` run the GameTests with those layers loaded.

### Forge-only and Fabric-only classes

| Forge jar only | Why |
| --- | --- |
| `integration/top/*` | The One Probe has no Fabric build |
| `integration/crafttweaker/nss/ExpandCrTTypes$IFluidStackExpansion` | CraftTweaker Fabric has no fluid stacks |
| `moze_intel/projecte/shaded/org/apache/commons/math3/**` | Upstream relocates Commons Math into the jar; Fabric nests the library instead |

| Fabric jar only | Why |
| --- | --- |
| `ports/projecte/**` | The Forge API mirror, Fabric entrypoints, networking, events and mixins |
| Inner classes of `integration/curios/*` | The Trinkets-backed replacements |

## Tests not taken from upstream

Upstream has no GameTests. The shared GameTests in `src/gametestCommon` were written for this port; the Fabric-only
ones in `src/gametestFabric` cover the Transfer API adapters. They are a separate development-only mod and never
enter a JAR.
