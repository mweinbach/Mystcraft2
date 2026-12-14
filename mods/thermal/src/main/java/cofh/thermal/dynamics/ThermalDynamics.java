package cofh.thermal.dynamics;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import cofh.thermal.dynamics.event.TDynClientSetupEvents;
import cofh.lib.network.PacketHandler;
import cofh.lib.util.DeferredRegisterCoFH;
import cofh.thermal.dynamics.api.grid.IGridContainer;
import cofh.thermal.dynamics.api.grid.IGridType;
import cofh.thermal.dynamics.client.DebugRenderer;
import cofh.thermal.dynamics.client.gui.ItemBufferScreen;
import cofh.thermal.dynamics.client.gui.attachment.EnergyLimiterAttachmentScreen;
import cofh.thermal.dynamics.client.gui.attachment.FluidFilterAttachmentScreen;
import cofh.thermal.dynamics.client.gui.attachment.FluidServoAttachmentScreen;
import cofh.thermal.dynamics.client.gui.attachment.FluidTurboServoAttachmentScreen;
import cofh.thermal.dynamics.handler.GridEvents;
import cofh.thermal.dynamics.init.*;
import cofh.thermal.dynamics.network.packet.client.AttachmentControlPacket;
import cofh.thermal.dynamics.network.packet.client.GridDebugPacket;
import cofh.thermal.dynamics.network.packet.server.AttachmentConfigPacket;
import cofh.thermal.dynamics.network.packet.server.AttachmentRedstoneControlPacket;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.Supplier;

import static cofh.core.network.packet.PacketIDs.*;
import static cofh.lib.util.constants.ModIds.ID_THERMAL_DYNAMICS;
import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.dynamics.init.TDynContainers.*;
import static cofh.thermal.dynamics.init.TDynIDs.*;
import static cofh.thermal.dynamics.util.TDynConstants.PACKET_GRID_DEBUG;
import static cofh.thermal.lib.common.ThermalFlags.FLAG_XP_STORAGE_AUGMENT;
import static cofh.thermal.lib.common.ThermalFlags.setFlag;
import static cofh.thermal.lib.common.ThermalIDs.ID_DEVICE_COLLECTOR;
import static cofh.thermal.lib.common.ThermalIDs.ID_DEVICE_NULLIFIER;

public class ThermalDynamics {

    public static final Logger LOG = LogManager.getLogger(ID_THERMAL_DYNAMICS);
    public static final PacketHandler PACKET_HANDLER = new PacketHandler(new ResourceLocation(ID_THERMAL_DYNAMICS, "general"), LOG);

    public static final ResourceLocation GRID_REGISTRY_LOC = new ResourceLocation(ID_THERMAL_DYNAMICS, ID_GRID_TYPE);
    public static final DeferredRegisterCoFH<IGridType<?>> GRIDS = DeferredRegisterCoFH.<IGridType<?>>create(GRID_REGISTRY_LOC, ID_THERMAL_DYNAMICS);

    /**
     * Grid types. Not synced or saved by id: every side registers the same types in code.
     */
    @SuppressWarnings ({"unchecked", "rawtypes"})
    public static final Registry<IGridType<?>> GRID_TYPE_REGISTRY = FabricRegistryBuilder.createSimple((Class<IGridType<?>>) (Class) IGridType.class, GRID_REGISTRY_LOC).buildAndRegister();

    public ThermalDynamics() {

        setFeatureFlags();

        registerPackets();


        GRIDS.setRegistry(GRID_TYPE_REGISTRY);

        TDynBlocks.register();
        TDynItems.register();
        TDynGrids.register();

        TDynContainers.register();
        TDynBlockEntities.register();

        GridEvents.register();
    }

    private void registerPackets() {

        PACKET_HANDLER.registerPacket(PACKET_CONTROL, AttachmentControlPacket::new);
        PACKET_HANDLER.registerPacket(PACKET_CONFIG, AttachmentConfigPacket::new);
        PACKET_HANDLER.registerPacket(PACKET_REDSTONE_CONTROL, AttachmentRedstoneControlPacket::new);

        PACKET_HANDLER.registerPacket(PACKET_GRID_DEBUG, GridDebugPacket::new);
    }

    private void setFeatureFlags() {

        setFlag(ID_DEVICE_COLLECTOR, true);
        setFlag(ID_DEVICE_NULLIFIER, true);

        setFlag(FLAG_XP_STORAGE_AUGMENT, true);
    }

    // region INITIALIZATION
    public void commonSetup() {

    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        registerGuiFactories();
        registerRenderLayers();
        DebugRenderer.register();
        TDynClientSetupEvents.register();
    }
    // endregion

    // region HELPERS
    private void registerGuiFactories() {

        MenuScreens.register(ITEM_BUFFER_CONTAINER.get(), ItemBufferScreen::new);

        MenuScreens.register(ENERGY_LIMITER_ATTACHMENT_CONTAINER.get(), EnergyLimiterAttachmentScreen::new);
        MenuScreens.register(FLUID_FILTER_ATTACHMENT_CONTAINER.get(), FluidFilterAttachmentScreen::new);
        MenuScreens.register(FLUID_SERVO_ATTACHMENT_CONTAINER.get(), FluidServoAttachmentScreen::new);
        MenuScreens.register(FLUID_TURBO_SERVO_ATTACHMENT_CONTAINER.get(), FluidTurboServoAttachmentScreen::new);
    }

    private void registerRenderLayers() {

        RenderType cutout = RenderType.cutout();

        // RenderTypeLookup.setRenderLayer(ENERGY_DISTRIBUTOR_BLOCK, cutout);

        // RenderTypeLookup.setRenderLayer(BLOCKS.get(ID_ENDER_TUNNEL), translucent);

        // RenderTypeLookup.setRenderLayer(BLOCKS.get(ID_DEVICE_FLUID_BUFFER), cutout);
        // RenderTypeLookup.setRenderLayer(BLOCKS.get(ID_DEVICE_ITEM_BUFFER), cutout);

        BlockRenderLayerMap.INSTANCE.putBlocks(cutout, BLOCKS.get(ID_ENERGY_DUCT), BLOCKS.get(ID_FLUID_DUCT), BLOCKS.get(ID_FLUID_DUCT_WINDOWED));
    }
    // endregion
}
