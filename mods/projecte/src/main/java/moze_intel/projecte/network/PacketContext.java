package moze_intel.projecte.network;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * What a packet handler knows about where its packet came from. Handlers run on the receiving side's main thread.
 *
 * @param sender The player who sent a packet to the server; {@code null} for packets the client received.
 */
public record PacketContext(@Nullable ServerPlayer sender) {

	@Nullable
	public ServerPlayer getSender() {
		return sender;
	}
}
