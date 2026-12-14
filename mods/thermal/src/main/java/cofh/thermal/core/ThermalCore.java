package cofh.thermal.core;

import cofh.core.client.renderer.entity.TNTMinecartRendererCoFH;
import cofh.core.config.ConfigManager;
import cofh.core.config.world.FeatureConfig;
import cofh.core.entity.AbstractGrenade;
import cofh.core.entity.AbstractTNTMinecart;
import cofh.core.event.CoreClientEvents;
import cofh.lib.client.renderer.entity.TntRendererCoFH;
import cofh.lib.entity.PrimedTntCoFH;
import cofh.lib.util.DeferredRegisterCoFH;
import cofh.lib.util.SidedHelper;
import cofh.thermal.core.event.TCoreClientEvents;
import cofh.thermal.core.event.TCoreClientSetupEvents;
import cofh.thermal.core.event.TCoreCommonEvents;
import cofh.thermal.core.event.TCoreCommonSetupEvents;
import cofh.thermal.core.client.ThermalTextures;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import cofh.thermal.core.client.gui.ChargeBenchScreen;
import cofh.thermal.core.client.gui.TinkerBenchScreen;
import cofh.thermal.core.client.gui.device.*;
import cofh.thermal.core.client.gui.storage.EnergyCellScreen;
import cofh.thermal.core.client.gui.storage.FluidCellScreen;
import cofh.thermal.core.client.gui.storage.SatchelScreen;
import cofh.thermal.core.client.renderer.entity.*;
import cofh.thermal.core.client.renderer.entity.model.BasalzModel;
import cofh.thermal.core.client.renderer.entity.model.BlitzModel;
import cofh.thermal.core.client.renderer.entity.model.BlizzModel;
import cofh.thermal.core.client.renderer.entity.model.ElementalProjectileModel;
import cofh.thermal.core.config.ThermalClientConfig;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.core.config.ThermalDeviceConfig;
import cofh.thermal.core.config.ThermalWorldConfig;
import cofh.thermal.core.entity.explosive.DetonateUtils;
import cofh.thermal.core.entity.monster.Basalz;
import cofh.thermal.core.entity.monster.Blitz;
import cofh.thermal.core.entity.monster.Blizz;
import cofh.thermal.core.fluid.RedstoneFluid;
import cofh.thermal.core.init.*;
import cofh.thermal.lib.common.ThermalFlags;
import cofh.thermal.lib.common.ThermalProxy;
import cofh.thermal.lib.common.ThermalProxyClient;
import com.mojang.serialization.Codec;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.Registry;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.core.Registry;
import cofh.lib.util.RegistryObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.thermal.core.init.TCoreContainers.*;
import static cofh.thermal.core.init.TCoreEntities.*;
import static cofh.thermal.lib.common.ThermalFlags.*;
import static cofh.thermal.lib.common.ThermalIDs.*;

public class ThermalCore {

    public static final Logger LOG = LogManager.getLogger(ID_THERMAL);
    public static final ThermalProxy PROXY = SidedHelper.forSide(() -> ThermalProxyClient::new, () -> ThermalProxy::new);
    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_THERMAL);

    public static final DeferredRegisterCoFH<Block> BLOCKS = DeferredRegisterCoFH.create(Registry.BLOCK_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<Fluid> FLUIDS = DeferredRegisterCoFH.create(Registry.FLUID_REGISTRY, ID_THERMAL);

    public static final DeferredRegisterCoFH<MenuType<?>> CONTAINERS = DeferredRegisterCoFH.create(Registry.MENU_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<EntityType<?>> ENTITIES = DeferredRegisterCoFH.create(Registry.ENTITY_TYPE_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<RecipeType<?>> RECIPE_TYPES = DeferredRegisterCoFH.create(Registry.RECIPE_TYPE_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegisterCoFH.create(Registry.RECIPE_SERIALIZER_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<SoundEvent> SOUND_EVENTS = DeferredRegisterCoFH.create(Registry.SOUND_EVENT_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<BlockEntityType<?>> TILE_ENTITIES = DeferredRegisterCoFH.create(Registry.BLOCK_ENTITY_TYPE_REGISTRY, ID_THERMAL);
    public static final DeferredRegisterCoFH<PlacementModifierType<?>> PLACEMENT_MODIFIERS = DeferredRegisterCoFH.create(Registry.PLACEMENT_MODIFIER_REGISTRY, ID_THERMAL);

    static {
        TCoreBlocks.register();
        TCoreItems.register();
        TCoreFluids.register();

        TCoreContainers.register();
        TCoreEntities.register();
        TCoreRecipeSerializers.register();
        TCoreRecipeTypes.register();
        TCoreSounds.register();
        TCoreTileEntities.register();

        TCoreRecipeManagers.register();
        TCorePlacementModifiers.register();
    }

    public ThermalCore() {

        setFeatureFlags();
        addOreConfigs();

        CONFIG_MANAGER
                .addClientConfig(new ThermalClientConfig())
                .addServerConfig(new ThermalCoreConfig())
                .addServerConfig(new ThermalDeviceConfig())
                .addCommonConfig(new ThermalWorldConfig());
    }

    private void setFeatureFlags() {

        setFlag(FLAG_FILTER_AUGMENTS, true);
        setFlag(FLAG_STORAGE_AUGMENTS, true);
        setFlag(FLAG_UPGRADE_AUGMENTS, true);

        setFlag(FLAG_CREATIVE_AUGMENTS, true);

        setFlag(ID_TINKER_BENCH, true);

        // Port: upstream, Thermal Innovation, Cultivation and Locomotion turn these on. Their content is registered here
        // in Thermal Core, so this port enables the recipes itself (see mods/thermal/UPSTREAM.md).
        setFlag(FLAG_BEEKEEPER_ARMOR, true);
        setFlag(FLAG_DIVING_ARMOR, true);
        setFlag(FLAG_HAZMAT_ARMOR, true);
        setFlag(FLAG_BASIC_EXPLOSIVES, true);
        setFlag(FLAG_ELEMENTAL_EXPLOSIVES, true);
        setFlag(FLAG_PHYTOGRO_EXPLOSIVES, true);
        setFlag(FLAG_POTION_AUGMENTS, true);
        setFlag(ID_CHARGE_BENCH, true);
        setFlag(ID_DEVICE_HIVE_EXTRACTOR, true);
        setFlag(ID_DEVICE_SOIL_INFUSER, true);

        // setFlag(ID_CHUNK_LOADER, true);
    }

    private void addOreConfigs() {

        ThermalWorldConfig.addOreConfig("niter_ore", new FeatureConfig("Niter", getFlag(FLAG_RESOURCE_NITER)));
        ThermalWorldConfig.addOreConfig("sulfur_ore", new FeatureConfig("Sulfur", getFlag(FLAG_RESOURCE_SULFUR)));

        ThermalWorldConfig.addOreConfig("tin_ore", new FeatureConfig("Tin", getFlag(FLAG_RESOURCE_TIN)));
        ThermalWorldConfig.addOreConfig("lead_ore", new FeatureConfig("Lead", getFlag(FLAG_RESOURCE_LEAD)));
        ThermalWorldConfig.addOreConfig("silver_ore", new FeatureConfig("Silver", getFlag(FLAG_RESOURCE_SILVER)));
        ThermalWorldConfig.addOreConfig("nickel_ore", new FeatureConfig("Nickel", getFlag(FLAG_RESOURCE_NICKEL)));

        ThermalWorldConfig.addOreConfig("apatite_ore", new FeatureConfig("Apatite", getFlag(FLAG_RESOURCE_APATITE)));

        ThermalWorldConfig.addOreConfig("cinnabar_ore", new FeatureConfig("Cinnabar", getFlag(FLAG_RESOURCE_CINNABAR)));
        ThermalWorldConfig.addOreConfig("oil_sand", new FeatureConfig("Oil Sand", getFlag(FLAG_RESOURCE_OIL)));
    }

    // region INITIALIZATION
    public void commonSetup() {

        ThermalFlags.manager().setup();

        FabricDefaultAttributeRegistry.register(BASALZ.get(), Basalz.registerAttributes());
        FabricDefaultAttributeRegistry.register(BLITZ.get(), Blitz.registerAttributes());
        FabricDefaultAttributeRegistry.register(BLIZZ.get(), Blizz.registerAttributes());

        TCoreBlocks.setup();
        TCoreItems.setup();
        TCoreFluids.setup();
        TCoreEntities.setup();

        TCoreCommonEvents.register();
        TCoreCommonSetupEvents.register();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        EntityModelLayerRegistry.registerModelLayer(BasalzModel.BASALZ_LAYER, BasalzModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(BlitzModel.BLITZ_LAYER, BlitzModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(BlizzModel.BLIZZ_LAYER, BlizzModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(ElementalProjectileModel.PROJECTILE_LAYER, ElementalProjectileModel::createBodyLayer);

        for (RegistryObject<EntityType<? extends AbstractGrenade>> grenade : DetonateUtils.GRENADES) {
            EntityRendererRegistry.register(grenade.get(), ThrownItemRenderer::new);
        }
        for (RegistryObject<EntityType<? extends PrimedTntCoFH>> tnt : DetonateUtils.TNT) {
            EntityRendererRegistry.register(tnt.get(), TntRendererCoFH::new);
        }
        for (RegistryObject<EntityType<? extends AbstractTNTMinecart>> cart : DetonateUtils.CARTS) {
            EntityRendererRegistry.register(cart.get(), TNTMinecartRendererCoFH::new);
        }
        EntityRendererRegistry.register(BASALZ.get(), BasalzRenderer::new);
        EntityRendererRegistry.register(BLITZ.get(), BlitzRenderer::new);
        EntityRendererRegistry.register(BLIZZ.get(), BlizzRenderer::new);

        EntityRendererRegistry.register(BASALZ_PROJECTILE.get(), BasalzProjectileRenderer::new);
        EntityRendererRegistry.register(BLITZ_PROJECTILE.get(), BlitzProjectileRenderer::new);
        EntityRendererRegistry.register(BLIZZ_PROJECTILE.get(), BlizzProjectileRenderer::new);

        registerGuiFactories();
        registerRenderLayers();

        TCoreClientSetupEvents.register();
        TCoreClientEvents.register();
        ThermalTextures.register();
        CoreClientEvents.addNamespace(ID_THERMAL);
    }
    // endregion

    // region HELPERS
    private void registerGuiFactories() {

        MenuScreens.register(DEVICE_HIVE_EXTRACTOR_CONTAINER.get(), DeviceHiveExtractorScreen::new);
        MenuScreens.register(DEVICE_TREE_EXTRACTOR_CONTAINER.get(), DeviceTreeExtractorScreen::new);
        MenuScreens.register(DEVICE_FISHER_CONTAINER.get(), DeviceFisherScreen::new);
        MenuScreens.register(DEVICE_COMPOSTER_CONTAINER.get(), DeviceComposterScreen::new);
        MenuScreens.register(DEVICE_SOIL_INFUSER_CONTAINER.get(), DeviceSoilInfuserScreen::new);
        MenuScreens.register(DEVICE_WATER_GEN_CONTAINER.get(), DeviceWaterGenScreen::new);
        MenuScreens.register(DEVICE_ROCK_GEN_CONTAINER.get(), DeviceRockGenScreen::new);
        MenuScreens.register(DEVICE_COLLECTOR_CONTAINER.get(), DeviceCollectorScreen::new);
        MenuScreens.register(DEVICE_XP_CONDENSER_CONTAINER.get(), DeviceXpCondenserScreen::new);
        MenuScreens.register(DEVICE_POTION_DIFFUSER_CONTAINER.get(), DevicePotionDiffuserScreen::new);
        MenuScreens.register(DEVICE_NULLIFIER_CONTAINER.get(), DeviceNullifierScreen::new);
        MenuScreens.register(TINKER_BENCH_CONTAINER.get(), TinkerBenchScreen::new);
        MenuScreens.register(CHARGE_BENCH_CONTAINER.get(), ChargeBenchScreen::new);
        MenuScreens.register(SATCHEL_CONTAINER.get(), SatchelScreen::new);
        MenuScreens.register(ENERGY_CELL_CONTAINER.get(), EnergyCellScreen::new);
        MenuScreens.register(FLUID_CELL_CONTAINER.get(), FluidCellScreen::new);

        // MenuScreens.register(ITEM_CELL_CONTAINER, ItemCellScreen::new);
    }

    private void registerRenderLayers() {

        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), RedstoneFluid.instance().still().get(), RedstoneFluid.instance().flowing().get());
    }
    // endregion
}
