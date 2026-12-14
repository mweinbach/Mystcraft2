package cofh.lib.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * An entity that sends extra data to clients when it starts being tracked, sent right after the vanilla spawn packet.
 * Fabric replacement for Forge's {@code IEntityAdditionalSpawnData}.
 */
public interface ISpawnDataEntity {

    void writeSpawnData(FriendlyByteBuf buffer);

    void readSpawnData(FriendlyByteBuf buffer);

}
