package mekanism.common.network;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The receiving side of one Mekanism packet. Packets are handled on the receiving side's game thread.
 *
 * @param sender The player who sent a client-to-server packet; null for packets the client receives.
 */
public record PacketContext(@Nullable ServerPlayer sender) {

    @Nullable
    public ServerPlayer getSender() {
        return sender;
    }
}
