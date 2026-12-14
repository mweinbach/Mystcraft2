package moze_intel.projecte.network.packets.to_client.knowledge;

import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.network.PacketContext;
import moze_intel.projecte.network.packets.to_client.ClientCapabilities;
import moze_intel.projecte.network.packets.IPEPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;

public class KnowledgeClearPKT implements IPEPacket {

	@Override
	public void handle(PacketContext context) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			ClientCapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY).ifPresent(cap -> {
				cap.clearKnowledge();
				if (player.containerMenu instanceof TransmutationContainer container) {
					container.transmutationInventory.updateClientTargets();
				}
			});
		}
	}

	@Override
	public void encode(FriendlyByteBuf buffer) {
	}

	public static KnowledgeClearPKT decode(FriendlyByteBuf buffer) {
		return new KnowledgeClearPKT();
	}
}