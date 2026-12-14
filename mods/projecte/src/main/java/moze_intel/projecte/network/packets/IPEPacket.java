package moze_intel.projecte.network.packets;

import moze_intel.projecte.network.PacketContext;
import net.minecraft.network.FriendlyByteBuf;

public interface IPEPacket {

	/**
	 * Handles the packet on the receiving side's main thread.
	 */
	void handle(PacketContext context);

	void encode(FriendlyByteBuf buffer);
}
