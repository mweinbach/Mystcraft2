package cofh.core;

import cofh.core.client.gui.FluidFilterScreen;
import cofh.core.client.gui.ItemFilterScreen;
import cofh.core.client.renderer.entity.ElectricArcRenderer;
import cofh.core.client.renderer.entity.ElectricFieldRenderer;
import cofh.core.client.renderer.entity.KnifeRenderer;
import cofh.core.client.renderer.entity.model.ArmorFullSuitModel;
import cofh.core.command.CoFHCommand;
import cofh.core.config.*;
import cofh.core.event.ArmorEvents;
import cofh.core.event.CoreClientEvents;
import cofh.core.init.*;
import cofh.core.network.packet.PacketIDs;
import cofh.core.network.packet.client.*;
import cofh.core.network.packet.server.*;
import cofh.core.util.Proxy;
import cofh.core.util.ProxyClient;
import cofh.core.util.crafting.CustomIngredients;
import cofh.lib.client.renderer.entity.NothingRenderer;
import cofh.lib.loot.TileNBTSync;
import cofh.lib.network.PacketHandler;
import cofh.lib.util.DeferredRegisterCoFH;
import cofh.lib.util.SidedHelper;
import cofh.lib.util.Utils;
import cofh.core.event.CoreClientSetupEvents;
import cofh.core.event.CoreCommonEvents;
import cofh.core.event.EffectEvents;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.core.Registry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.core.Registry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.core.client.renderer.entity.model.ArmorFullSuitModel.ARMOR_FULL_SUIT_LAYER;
import static cofh.core.init.CoreContainers.FLUID_FILTER_CONTAINER;
import static cofh.core.init.CoreContainers.ITEM_FILTER_CONTAINER;
import static cofh.core.init.CoreEntities.*;
import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

public class CoFHCore {

    public static final Logger LOG = LogManager.getLogger(ID_COFH_CORE);

    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_COFH_CORE);
    public static final PacketHandler PACKET_HANDLER = new PacketHandler(new ResourceLocation(ID_COFH_CORE, "general"), LOG);
    public static final Proxy PROXY = SidedHelper.forSide(() -> ProxyClient::new, () -> Proxy::new);

    public static final DeferredRegisterCoFH<Block> BLOCKS = DeferredRegisterCoFH.create(Registry.BLOCK_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<Fluid> FLUIDS = DeferredRegisterCoFH.create(Registry.FLUID_REGISTRY, ID_COFH_CORE);

    public static final DeferredRegisterCoFH<MenuType<?>> CONTAINERS = DeferredRegisterCoFH.create(Registry.MENU_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<Enchantment> ENCHANTMENTS = DeferredRegisterCoFH.create(Registry.ENCHANTMENT_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<EntityType<?>> ENTITIES = DeferredRegisterCoFH.create(Registry.ENTITY_TYPE_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<MobEffect> MOB_EFFECTS = DeferredRegisterCoFH.create(Registry.MOB_EFFECT_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<ParticleType<?>> PARTICLES = DeferredRegisterCoFH.create(Registry.PARTICLE_TYPE_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegisterCoFH.create(Registry.RECIPE_SERIALIZER_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<SoundEvent> SOUND_EVENTS = DeferredRegisterCoFH.create(Registry.SOUND_EVENT_REGISTRY, ID_COFH_CORE);
    public static final DeferredRegisterCoFH<BlockEntityType<?>> TILE_ENTITIES = DeferredRegisterCoFH.create(Registry.BLOCK_ENTITY_TYPE_REGISTRY, ID_COFH_CORE);

    public static boolean curiosLoaded = false;

    /**
     * Queues CoFH Core's registrations and configs. Called by {@link cofh.ThermalSuite} before registration runs.
     */
    public CoFHCore() {

        registerPackets();

        CONFIG_MANAGER
                .addClientConfig(new CoreClientConfig())
                .addCommonConfig(new CoreCommonConfig())
                .addServerConfig(new CoreCommandConfig())
                .addServerConfig(new CoreEnchantConfig());

        CoreItems.register();
        CoreBlocks.register();
        CoreFluids.register();

        CoreContainers.register();
        CoreEnchantments.register();
        CoreEntityDataSerializers.register();
        CoreEntities.register();
        CoreMobEffects.register();
        CoreParticles.register();
        CoreRecipeSerializers.register();
        CoreSounds.register();
        CoreTileEntities.register();
    }

    private void registerPackets() {

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_CONTROL, TileControlPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_GUI, TileGuiPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_REDSTONE, TileRedstonePacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_STATE, TileStatePacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_RENDER, TileRenderPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_MODEL_UPDATE, ModelUpdatePacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_OVERLAY, OverlayMessagePacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_MOTION, PlayerMotionPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_FILTERABLE_GUI_OPEN, FilterableGuiTogglePacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_GHOST_ITEM, GhostItemPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_CONTAINER_CONFIG, ContainerConfigPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_CONTAINER_GUI, ContainerGuiPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_SECURITY, SecurityPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_CONFIG, TileConfigPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_SECURITY_CONTROL, SecurityControlPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_REDSTONE_CONTROL, RedstoneControlPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_TRANSFER_CONTROL, TransferControlPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_SIDE_CONFIG, SideConfigPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_STORAGE_CLEAR, StorageClearPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_CLAIM_XP, ClaimXPPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_ITEM_MODE_CHANGE, ItemModeChangePacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_ITEM_LEFT_CLICK, ItemLeftClickPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_ITEM_RAYTRACE_BLOCK, ItemRayTraceBlockPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_ITEM_RAYTRACE_ENTITY, ItemRayTraceEntityPacket::new);

        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_EFFECT_ADD, EffectAddedPacket::new);
        PACKET_HANDLER.registerPacket(PacketIDs.PACKET_EFFECT_REMOVE, EffectRemovedPacket::new);
    }

    // region INITIALIZATION

    /**
     * After registration: loot types, flags, events and commands.
     */
    public void commonSetup() {

        CoreFlags.manager().setup();
        cofh.core.compat.trinkets.TrinketsProxy.register();
        cofh.core.compat.rightclickharvest.RightClickHarvestCompat.register();
        cofh.core.compat.capable.CapableContainers.register();

        TileNBTSync.setup();
        ArmorEvents.setup();
        CoreFluids.setup();
        CustomIngredients.setup();
        cofh.core.block.SoilBlock.registerTillables();

        cofh.core.util.helpers.ArcheryHelper.addValidBow(net.minecraft.world.item.Items.BOW);

        ArmorEvents.register();
        cofh.core.event.AreaEffectEvents.register();
        CoreCommonEvents.register();
        EffectEvents.register();
        cofh.core.event.ShieldEvents.register();
        cofh.core.event.LivingDropsEvents.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> CoFHCommand.register(dispatcher));
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {
        cofh.lib.network.SpawnDataSync.registerClient();

        EntityModelLayerRegistry.registerModelLayer(ARMOR_FULL_SUIT_LAYER, ArmorFullSuitModel::createBodyLayer);

        EntityRendererRegistry.register(KNIFE.get(), KnifeRenderer::new);
        EntityRendererRegistry.register(SHOCKWAVE.get(), NothingRenderer::new);
        EntityRendererRegistry.register(ELECTRIC_ARC.get(), ElectricArcRenderer::new);
        EntityRendererRegistry.register(ELECTRIC_FIELD.get(), ElectricFieldRenderer::new);
        EntityRendererRegistry.register(FROST_FIELD.get(), NothingRenderer::new);

        MenuScreens.register(FLUID_FILTER_CONTAINER.get(), FluidFilterScreen::new);
        MenuScreens.register(ITEM_FILTER_CONTAINER.get(), ItemFilterScreen::new);

        ProxyClient.registerItemModelProperties();
        cofh.core.client.renderer.ArmorRenderers.register();

        CoreClientSetupEvents.register();
        CoreClientEvents.register();
        cofh.core.event.AreaEffectClientEvents.register();
        cofh.core.init.CoreShaders.register();
        cofh.core.client.gui.CoreTextures.register();
        CoreClientEvents.addNamespace(ID_COFH_CORE);
    }
    // endregion
}
