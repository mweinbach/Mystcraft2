package moze_intel.projecte.network.packets.to_client;

import moze_intel.projecte.PECore;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.network.PacketContext;
import moze_intel.projecte.network.packets.IPEPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record SyncBagDataPKT(CompoundTag nbt) implements IPEPacket {

	@Override
	public void handle(PacketContext context) {
		if (Minecraft.getInstance().player != null) {
			Minecraft.getInstance().player.getCapability(PECapabilities.ALCH_BAG_CAPABILITY).ifPresent(cap -> cap.deserializeNBT(nbt));
		}
		PECore.debugLog("** RECEIVED BAGS CLIENTSIDE **");
	}

	@Override
	public void encode(FriendlyByteBuf buffer) {
		buffer.writeNbt(nbt);
	}

	public static SyncBagDataPKT decode(FriendlyByteBuf buffer) {
		return new SyncBagDataPKT(buffer.readNbt());
	}
}