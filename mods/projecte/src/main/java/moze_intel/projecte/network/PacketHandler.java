package moze_intel.projecte.network;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import moze_intel.projecte.PECore;
import moze_intel.projecte.emc.EMCMappingHandler;
import moze_intel.projecte.emc.FuelMapper;
import moze_intel.projecte.network.packets.IPEPacket;
import moze_intel.projecte.network.packets.to_client.CooldownResetPKT;
import moze_intel.projecte.network.packets.to_client.SyncBagDataPKT;
import moze_intel.projecte.network.packets.to_client.SyncEmcPKT;
import moze_intel.projecte.network.packets.to_client.SyncEmcPKT.EmcPKTInfo;
import moze_intel.projecte.network.packets.to_client.SyncFuelMapperPKT;
import moze_intel.projecte.network.packets.to_client.UpdateCondenserLockPKT;
import moze_intel.projecte.network.packets.to_client.UpdateWindowIntPKT;
import moze_intel.projecte.network.packets.to_client.UpdateWindowLongPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeClearPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncChangePKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncEmcPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncInputsAndLocksPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.UpdateTransmutationTargetsPkt;
import moze_intel.projecte.network.packets.to_server.KeyPressPKT;
import moze_intel.projecte.network.packets.to_server.LeftClickArchangelPKT;
import moze_intel.projecte.network.packets.to_server.SearchUpdatePKT;
import moze_intel.projecte.network.packets.to_server.UpdateGemModePKT;
import moze_intel.projecte.utils.LogicalSides;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

/**
 * ProjectE's packets, on one Fabric networking channel: each payload starts with the packet's index in the order below.
 * Handlers run on the receiving side's main thread.
 */
public final class PacketHandler {

	private static final ResourceLocation CHANNEL = PECore.rl("main_channel");
	private static final List<PacketType<?>> TYPES = new ArrayList<>();
	private static final Map<Class<?>, PacketType<?>> BY_CLASS = new IdentityHashMap<>();

	private record PacketType<MSG extends IPEPacket>(int index, Class<MSG> type, Function<FriendlyByteBuf, MSG> decoder, boolean toServer) {
	}

	public static void register() {
		//Client to server messages
		registerClientToServer(KeyPressPKT.class, KeyPressPKT::decode);
		registerClientToServer(LeftClickArchangelPKT.class, LeftClickArchangelPKT::decode);
		registerClientToServer(SearchUpdatePKT.class, SearchUpdatePKT::decode);
		registerClientToServer(UpdateGemModePKT.class, UpdateGemModePKT::decode);

		//Server to client messages
		registerServerToClient(CooldownResetPKT.class, CooldownResetPKT::decode);
		registerServerToClient(KnowledgeClearPKT.class, KnowledgeClearPKT::decode);
		registerServerToClient(KnowledgeSyncPKT.class, KnowledgeSyncPKT::decode);
		registerServerToClient(KnowledgeSyncEmcPKT.class, KnowledgeSyncEmcPKT::decode);
		registerServerToClient(KnowledgeSyncInputsAndLocksPKT.class, KnowledgeSyncInputsAndLocksPKT::decode);
		registerServerToClient(KnowledgeSyncChangePKT.class, KnowledgeSyncChangePKT::decode);
		registerServerToClient(SyncBagDataPKT.class, SyncBagDataPKT::decode);
		registerServerToClient(SyncEmcPKT.class, SyncEmcPKT::decode);
		registerServerToClient(SyncFuelMapperPKT.class, SyncFuelMapperPKT::decode);
		registerServerToClient(UpdateCondenserLockPKT.class, UpdateCondenserLockPKT::decode);
		registerServerToClient(UpdateTransmutationTargetsPkt.class, UpdateTransmutationTargetsPkt::decode);
		registerServerToClient(UpdateWindowIntPKT.class, UpdateWindowIntPKT::decode);
		registerServerToClient(UpdateWindowLongPKT.class, UpdateWindowLongPKT::decode);

		ServerPlayNetworking.registerGlobalReceiver(CHANNEL, (server, player, handler, buf, responseSender) -> {
			IPEPacket packet = decode(buf, true);
			if (packet != null) {
				server.execute(() -> packet.handle(new PacketContext(player)));
			}
		});
	}

	/**
	 * Receives the server's packets. Called from the client entrypoint.
	 */
	public static void registerClient() {
		ClientPlayNetworking.registerGlobalReceiver(CHANNEL, (client, handler, buf, responseSender) -> {
			IPEPacket packet = decode(buf, false);
			if (packet != null) {
				client.execute(() -> packet.handle(new PacketContext(null)));
			}
		});
	}

	private static <MSG extends IPEPacket> void registerClientToServer(Class<MSG> type, Function<FriendlyByteBuf, MSG> decoder) {
		registerMessage(type, decoder, true);
	}

	private static <MSG extends IPEPacket> void registerServerToClient(Class<MSG> type, Function<FriendlyByteBuf, MSG> decoder) {
		registerMessage(type, decoder, false);
	}

	private static <MSG extends IPEPacket> void registerMessage(Class<MSG> type, Function<FriendlyByteBuf, MSG> decoder, boolean toServer) {
		PacketType<MSG> packetType = new PacketType<>(TYPES.size(), type, decoder, toServer);
		TYPES.add(packetType);
		BY_CLASS.put(type, packetType);
	}

	@Nullable
	private static IPEPacket decode(FriendlyByteBuf buf, boolean toServer) {
		int index = buf.readVarInt();
		if (index < 0 || index >= TYPES.size() || TYPES.get(index).toServer() != toServer) {
			PECore.LOGGER.warn("Ignoring unknown ProjectE packet {} sent to the {}", index, toServer ? "server" : "client");
			return null;
		}
		return TYPES.get(index).decoder().apply(buf);
	}

	private static FriendlyByteBuf encode(IPEPacket msg, boolean toServer) {
		PacketType<?> type = BY_CLASS.get(msg.getClass());
		if (type == null || type.toServer() != toServer) {
			throw new IllegalArgumentException("Packet " + msg.getClass().getName() + " is not registered to be sent to the " + (toServer ? "server" : "client"));
		}
		FriendlyByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(type.index());
		msg.encode(buf);
		return buf;
	}

	private static boolean isLocal(ServerPlayer player) {
		return player.server.isSingleplayerOwner(player.getGameProfile());
	}

	public static <MSG extends IPEPacket> void sendNonLocal(MSG msg, ServerPlayer player) {
		if (!isLocal(player)) {
			sendTo(msg, player);
		}
	}

	private static void sendFragmentedEmcPacket(ServerPlayer player, SyncEmcPKT pkt, SyncFuelMapperPKT fuelPkt) {
		if (!isLocal(player)) {
			sendTo(pkt, player);
			sendTo(fuelPkt, player);
		}
	}

	public static void sendFragmentedEmcPacket(ServerPlayer player) {
		sendFragmentedEmcPacket(player, new SyncEmcPKT(serializeEmcData()), FuelMapper.getSyncPacket());
	}

	public static void sendFragmentedEmcPacketToAll() {
		if (LogicalSides.currentServer() != null) {
			SyncEmcPKT pkt = new SyncEmcPKT(serializeEmcData());
			SyncFuelMapperPKT fuelPkt = FuelMapper.getSyncPacket();
			for (ServerPlayer player : LogicalSides.currentServer().getPlayerList().getPlayers()) {
				sendFragmentedEmcPacket(player, pkt, fuelPkt);
			}
		}
	}

	private static EmcPKTInfo[] serializeEmcData() {
		EmcPKTInfo[] data = EMCMappingHandler.createPacketData();
		//Simulate encoding the EMC packet to get an accurate size
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		int index = buf.writerIndex();
		new SyncEmcPKT(data).encode(buf);
		PECore.debugLog("EMC data size: {} bytes", buf.writerIndex() - index);
		buf.release();
		return data;
	}

	/**
	 * Sends a packet to the server.<br> Must be called Client side.
	 */
	public static <MSG extends IPEPacket> void sendToServer(MSG msg) {
		ClientPlayNetworking.send(CHANNEL, encode(msg, true));
	}

	/**
	 * Send a packet to a specific player.<br> Must be called Server side.
	 */
	public static <MSG extends IPEPacket> void sendTo(MSG msg, ServerPlayer player) {
		if (!(player instanceof FakePlayer) && player.connection != null) {
			ServerPlayNetworking.send(player, CHANNEL, encode(msg, false));
		}
	}
}