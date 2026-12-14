package mekanism.client.network;

import mekanism.common.network.EntitySpawnPacket;
import mekanism.common.network.PacketChannel;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import ports.mekanism.fabric.common.entity.IEntityAdditionalSpawnData;

/**
 * The client half of Mekanism's networking: listens on every mod's {@link PacketChannel}, sends packets to the server and spawns entities sent with
 * {@link EntitySpawnPacket}. Called once from the client entrypoint.
 */
public final class ClientNetworking {

    private static boolean registered;

    private ClientNetworking() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        PacketChannel.installClient(new PacketChannel.ClientSide() {
            @Override
            public void listen(PacketChannel channel) {
                ClientPlayNetworking.registerGlobalReceiver(channel.name(), (client, handler, buf, responseSender) -> channel.receiveOnClient(buf, client));
            }

            @Override
            public void send(ResourceLocation channel, FriendlyByteBuf payload) {
                ClientPlayNetworking.send(channel, payload);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(EntitySpawnPacket.ID, (client, handler, buf, responseSender) -> {
            ClientboundAddEntityPacket packet = new ClientboundAddEntityPacket(buf);
            FriendlyByteBuf spawnData = new FriendlyByteBuf(buf.readBytes(buf.readableBytes()));
            client.execute(() -> {
                try {
                    spawnEntity(handler, packet, spawnData);
                } finally {
                    spawnData.release();
                }
            });
        });
    }

    private static void spawnEntity(ClientPacketListener handler, ClientboundAddEntityPacket packet, FriendlyByteBuf spawnData) {
        handler.handleAddEntity(packet);
        if (handler.getLevel() != null) {
            Entity entity = handler.getLevel().getEntity(packet.getId());
            if (entity instanceof IEntityAdditionalSpawnData additional) {
                additional.readSpawnData(spawnData);
            }
        }
    }
}
