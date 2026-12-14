package mekanism.common.network;

import net.minecraft.network.FriendlyByteBuf;

public interface IMekanismPacket {

    /**
     * Handles the packet on the receiving side's game thread.
     */
    void handle(PacketContext context);

    void encode(FriendlyByteBuf buffer);
}
