package mekanism.common.network;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import ports.mekanism.fabric.common.entity.IEntityAdditionalSpawnData;

/**
 * Spawns an entity on the client: the vanilla add entity packet followed by the entity's {@link IEntityAdditionalSpawnData}, if it has any. Replaces
 * Forge's {@code NetworkHooks.getEntitySpawningPacket}; {@code mekanism.client.network.ClientNetworking} receives it.
 */
public final class EntitySpawnPacket {

    public static final ResourceLocation ID = new ResourceLocation("mekanism", "fabric_spawn_entity");

    private EntitySpawnPacket() {
    }

    public static Packet<?> create(Entity entity) {
        FriendlyByteBuf payload = PacketByteBufs.create();
        new ClientboundAddEntityPacket(entity).write(payload);
        if (entity instanceof IEntityAdditionalSpawnData spawnData) {
            spawnData.writeSpawnData(payload);
        }
        return ServerPlayNetworking.createS2CPacket(ID, payload);
    }
}
