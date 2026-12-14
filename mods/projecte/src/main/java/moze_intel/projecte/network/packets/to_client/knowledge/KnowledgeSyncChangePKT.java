package moze_intel.projecte.network.packets.to_client.knowledge;

import moze_intel.projecte.PECore;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.network.PacketContext;
import moze_intel.projecte.network.packets.to_client.ClientCapabilities;
import moze_intel.projecte.network.packets.IPEPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;

public record KnowledgeSyncChangePKT(ItemInfo change, boolean learned) implements IPEPacket {

	@Override
	public void handle(PacketContext context) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			ClientCapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY).ifPresent(cap -> {
				if (learned) {
					if (!cap.hasKnowledge(change) && cap.addKnowledge(change) && player.containerMenu instanceof TransmutationContainer container) {
						container.transmutationInventory.itemLearned();
					}
				} else if (cap.hasKnowledge(change) && cap.removeKnowledge(change) && player.containerMenu instanceof TransmutationContainer container) {
					container.transmutationInventory.itemUnlearned();
				}
			});
		}
		PECore.debugLog("** RECEIVED TRANSMUTATION KNOWLEDGE CHANGE DATA CLIENTSIDE **");
	}

	@Override
	public void encode(FriendlyByteBuf buffer) {
		buffer.writeId(Registry.ITEM, change.getItem());
		buffer.writeNbt(change.getNBT());
		buffer.writeBoolean(learned);
	}

	public static KnowledgeSyncChangePKT decode(FriendlyByteBuf buffer) {
		return new KnowledgeSyncChangePKT(ItemInfo.fromItem(buffer.readById(Registry.ITEM), buffer.readNbt()), buffer.readBoolean());
	}
}