package cofh.thermaldynamics;

import cofh.thermaldynamics.init.TDConfig;

import cofh.thermaldynamics.crafting.RecipeCover;
import cofh.thermaldynamics.crafting.ShapelessNBTRecipeSerializer;
import net.minecraft.core.Registry;
import cofh.thermaldynamics.duct.attachments.filter.FilterFluid;
import cofh.thermaldynamics.duct.attachments.filter.FilterItem;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverFluid;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverItem;
import cofh.thermaldynamics.duct.attachments.servo.ServoFluid;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import cofh.lib.network.PacketHandler;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.gui.TDContainers;
import cofh.thermaldynamics.duct.entity.TransportHandler;
import cofh.thermaldynamics.init.TDSounds;
import cofh.thermaldynamics.duct.fluid.PacketFluid;
import cofh.thermaldynamics.init.TDBlocks;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.network.PacketTileInfo;
import cofh.thermaldynamics.util.TickHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Team CoFH's Thermal Dynamics for Minecraft 1.12 (the classic tiered ducts), ported to 1.19.2 Fabric as a module of
 * the Thermal Series jar. Its content uses the 1.12 namespace {@code thermaldynamics}.
 */
public class ThermalDynamics {

    public static final String MOD_ID = "thermaldynamics";
    public static final Logger LOG = LogManager.getLogger(MOD_ID);
    public static final PacketHandler PACKET_HANDLER = new PacketHandler(new ResourceLocation(MOD_ID, "general"), LOG);

    public ThermalDynamics() {

        TDConfig.load();

        TDDucts.addDucts();
        TDBlocks.register();
        TDItems.register();

        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(MOD_ID, "crafting_shapeless_nbt"), ShapelessNBTRecipeSerializer.INSTANCE);
        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(MOD_ID, "cover"), RecipeCover.SERIALIZER);
        registerAttachments();
        registerPackets();
        TDContainers.register();
        TDSounds.register();
        TransportHandler.register();

        TickHandler.register();
    }

    private void registerAttachments() {

        AttachmentRegistry.registerAttachment(AttachmentRegistry.FACADE, Cover::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.RELAY, Relay::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.SERVO_ITEM, ServoItem::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.SERVO_FLUID, ServoFluid::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.FILTER_ITEM, FilterItem::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.FILTER_FLUID, FilterFluid::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.RETRIEVER_ITEM, RetrieverItem::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.RETRIEVER_FLUID, RetrieverFluid::new);
    }

    private void registerPackets() {

        PACKET_HANDLER.registerPacket(PacketTileInfo.ID, PacketTileInfo::new);
        PACKET_HANDLER.registerPacket(PacketFluid.ID, PacketFluid::new);
    }

    // region INITIALIZATION
    public void commonSetup() {

    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        ThermalDynamicsClient.setup();
    }
    // endregion

}
