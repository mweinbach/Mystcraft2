package moze_intel.projecte.impl;

import com.google.common.base.Preconditions;
import java.util.UUID;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.impl.share.KnowledgeSharing;
import moze_intel.projecte.network.packets.to_client.ClientCapabilities;
import moze_intel.projecte.api.proxy.ITransmutationProxy;
import moze_intel.projecte.utils.LogicalSides;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class TransmutationProxyImpl implements ITransmutationProxy {

	public static final TransmutationProxyImpl instance = new TransmutationProxyImpl();

	private TransmutationProxyImpl() {
	}

	@NotNull
	@Override
	public IKnowledgeProvider getKnowledgeProviderFor(@NotNull UUID playerUUID) {
		if (!LogicalSides.isServerThread()) {
			if (!LogicalSides.isPhysicalClient()) {
				throw new RuntimeException("unreachable");
			}
			Preconditions.checkState(Minecraft.getInstance().player != null, "Client player doesn't exist!");
			return ClientCapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY).orElseThrow(NullPointerException::new);
		} else {
			Preconditions.checkNotNull(playerUUID);
			Preconditions.checkNotNull(LogicalSides.currentServer(), "Server must be running to query knowledge!");
			Player player = findOnlinePlayer(playerUUID);
			if (player != null) {
				return PECapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY, player).orElseThrow(NullPointerException::new);
			}
			//Port: an offline share group member reads the group's knowledge and EMC
			return KnowledgeSharing.offlineProvider(playerUUID, () -> TransmutationOffline.forPlayer(playerUUID));
		}
	}

	private Player findOnlinePlayer(UUID playerUUID) {
		for (Player player : LogicalSides.currentServer().getPlayerList().getPlayers()) {
			if (player.getUUID().equals(playerUUID)) {
				return player;
			}
		}
		return null;
	}
}