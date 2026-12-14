package mekanism.common.network;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Function;
import mekanism.common.Mekanism;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * One mod's packets on one Fabric networking channel. Each payload starts with the packet's index (a var int) in registration order, followed by the
 * packet's own encoding, the same wire format Forge's SimpleChannel used. Handlers run on the receiving side's game thread.
 */
public final class PacketChannel {

    /**
     * What only a client can do: listen for packets from the server and send packets to it. {@code mekanism.client.network.ClientNetworking} installs
     * it, so this class, which the server also loads, never touches client classes.
     */
    public interface ClientSide {

        void listen(PacketChannel channel);

        void send(ResourceLocation channel, FriendlyByteBuf payload);
    }

    private static final List<PacketChannel> CHANNELS = new CopyOnWriteArrayList<>();
    @Nullable
    private static volatile ClientSide clientSide;

    private record PacketType<MSG extends IMekanismPacket>(int index, Class<MSG> type, Function<FriendlyByteBuf, MSG> decoder, boolean toServer) {
    }

    private final ResourceLocation name;
    private final String protocolVersion;
    private final List<PacketType<?>> types = new ArrayList<>();
    private final Map<Class<?>, PacketType<?>> byClass = new IdentityHashMap<>();

    PacketChannel(ResourceLocation name, String protocolVersion) {
        this.name = name;
        this.protocolVersion = protocolVersion;
        ServerPlayNetworking.registerGlobalReceiver(name, (server, player, handler, buf, responseSender) -> {
            IMekanismPacket packet = decode(buf, true);
            if (packet != null) {
                server.execute(() -> packet.handle(new PacketContext(player)));
            }
        });
        CHANNELS.add(this);
        ClientSide client = clientSide;
        if (client != null) {
            client.listen(this);
        }
    }

    /**
     * Installs the client half. Channels created before and after this call both get client listeners.
     */
    public static synchronized void installClient(ClientSide side) {
        if (clientSide != null) {
            throw new IllegalStateException("Mekanism's client networking is already installed");
        }
        clientSide = side;
        CHANNELS.forEach(side::listen);
    }

    public ResourceLocation name() {
        return name;
    }

    public String protocolVersion() {
        return protocolVersion;
    }

    <MSG extends IMekanismPacket> void register(Class<MSG> type, Function<FriendlyByteBuf, MSG> decoder, boolean toServer) {
        PacketType<MSG> packetType = new PacketType<>(types.size(), type, decoder, toServer);
        if (byClass.putIfAbsent(type, packetType) != null) {
            throw new IllegalArgumentException("Duplicate packet " + type.getName() + " on " + name);
        }
        types.add(packetType);
    }

    /**
     * Decodes and queues a packet the client received. Called by the client half on the network thread.
     */
    public void receiveOnClient(FriendlyByteBuf buf, Executor gameThread) {
        IMekanismPacket packet = decode(buf, false);
        if (packet != null) {
            gameThread.execute(() -> packet.handle(new PacketContext(null)));
        }
    }

    @Nullable
    private IMekanismPacket decode(FriendlyByteBuf buf, boolean toServer) {
        int index = buf.readVarInt();
        if (index < 0 || index >= types.size() || types.get(index).toServer() != toServer) {
            Mekanism.logger.warn("Ignoring unknown packet {} on {} sent to the {}", index, name, toServer ? "server" : "client");
            return null;
        }
        return types.get(index).decoder().apply(buf);
    }

    private FriendlyByteBuf encode(Object message, boolean toServer) {
        PacketType<?> type = byClass.get(message.getClass());
        if (type == null || type.toServer() != toServer) {
            throw new IllegalArgumentException("Packet " + message.getClass().getName() + " is not registered on " + name + " to be sent to the "
                                               + (toServer ? "server" : "client"));
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(type.index());
        ((IMekanismPacket) message).encode(buf);
        return buf;
    }

    void sendTo(Object message, ServerPlayer player) {
        if (player.connection != null) {
            ServerPlayNetworking.send(player, name, encode(message, false));
        }
    }

    void sendToServer(Object message) {
        ClientSide client = clientSide;
        if (client == null) {
            throw new IllegalStateException("Packets can only be sent to the server from a client");
        }
        client.send(name, encode(message, true));
    }
}
