package cofh.lib.network;

import io.netty.buffer.Unpooled;

import cofh.lib.network.packet.IPacket;
import cofh.lib.network.packet.IPacketClient;
import cofh.lib.network.packet.IPacketServer;
import it.unimi.dsi.fastutil.bytes.Byte2ObjectArrayMap;
import it.unimi.dsi.fastutil.bytes.Byte2ObjectMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * One Fabric networking channel carrying CoFH packets, each prefixed with a one-byte id.
 */
public class PacketHandler {

    private final ResourceLocation channelName;
    private final Byte2ObjectMap<Supplier<IPacket>> packets = new Byte2ObjectArrayMap<>(255);

    private final Logger log;

    public PacketHandler(ResourceLocation channelName, Logger log) {

        this.channelName = channelName;
        this.log = log;
        ServerPlayNetworking.registerGlobalReceiver(channelName, (server, player, handler, buf, responseSender) -> {
            IPacket packet = decode(buf, "Server");
            if (packet == null) {
                return;
            }
            if (!(packet instanceof IPacketServer serverPacket)) {
                log.error("Received packet ID that isn't an IPacketServer? ID: {}", packet.getId());
                return;
            }
            server.execute(() -> {
                try {
                    serverPacket.handleServer(player);
                } catch (Throwable ex) {
                    log.error("Error handling packet on channel {}.", channelName, ex);
                }
            });
        });
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ClientReceiver.register(this);
        }
    }

    @SuppressWarnings ("unchecked")
    public <T extends IPacket> void registerPacket(int id, Supplier<? super T> constructor) {

        if (id <= 0 || id >= 255) {
            throw new IllegalArgumentException(String.format("Packet id(%s) not within bounds id <= 0 || id >= 255", id));
        }
        packets.put((byte) id, (Supplier<IPacket>) constructor);
        log.debug("Channel {}, Register packet, ID: {}", channelName, id);
    }

    public ResourceLocation getChannelName() {

        return channelName;
    }

    public Logger log() {

        return log;
    }

    @Nullable
    private IPacket decode(FriendlyByteBuf buf, String side) {

        byte id = (byte) buf.readUnsignedByte();
        Supplier<IPacket> supplier = packets.get(id);
        if (supplier == null) {
            log.error("Received unregistered packet! ID: {}, Side: {}", id, side);
            return null;
        }
        IPacket packet = supplier.get();
        // Some packets keep the buffer and parse it in their handler, which runs on the game thread after Fabric has
        // released the network buffer. Hand them a garbage-collected heap copy of the rest of the payload instead.
        packet.read(new FriendlyByteBuf(Unpooled.copiedBuffer(buf)));
        return packet;
    }

    /**
     * Handles packets sent from the server to the client. Loaded only on the client.
     */
    private static final class ClientReceiver {

        static void register(PacketHandler handler) {

            ClientPlayNetworking.registerGlobalReceiver(handler.channelName, (client, listener, buf, responseSender) -> {
                IPacket packet = handler.decode(buf, "Client");
                if (packet == null) {
                    return;
                }
                if (!(packet instanceof IPacketClient clientPacket)) {
                    handler.log.error("Received packet ID that isn't an IPacketClient? ID: {}", packet.getId());
                    return;
                }
                client.execute(() -> {
                    try {
                        clientPacket.handleClient();
                    } catch (Throwable ex) {
                        handler.log.error("Error handling packet on channel {}.", handler.channelName, ex);
                    }
                });
            });
        }

    }

}
