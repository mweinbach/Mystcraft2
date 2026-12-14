package cofh.lib.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

/**
 * Sends {@link ISpawnDataEntity} data. The server side is driven by {@code ServerEntityMixin}.
 */
public final class SpawnDataSync {

    private SpawnDataSync() {

    }

    public static final ResourceLocation CHANNEL = new ResourceLocation(ID_COFH_CORE, "spawn_data");

    public static Packet<?> createPacket(Entity entity, ISpawnDataEntity data) {

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entity.getId());
        data.writeSpawnData(buf);
        return ServerPlayNetworking.createS2CPacket(CHANNEL, buf);
    }

    @Environment (EnvType.CLIENT)
    public static void registerClient() {

        ClientPlayNetworking.registerGlobalReceiver(CHANNEL, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            FriendlyByteBuf data = new FriendlyByteBuf(buf.copy());
            client.execute(() -> {
                if (client.level != null && client.level.getEntity(id) instanceof ISpawnDataEntity entity) {
                    entity.readSpawnData(data);
                }
                data.release();
            });
        });
    }

}
