package cofh.thermaldynamics;

import cofh.lib.network.PacketHandler;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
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

        TDDucts.addDucts();
        TDBlocks.register();
        TDItems.register();

        registerAttachments();
        registerPackets();

        TickHandler.register();
    }

    private void registerAttachments() {

        AttachmentRegistry.registerAttachment(AttachmentRegistry.FACADE, Cover::new);
        AttachmentRegistry.registerAttachment(AttachmentRegistry.RELAY, Relay::new);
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
