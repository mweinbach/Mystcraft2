package cofh.thermaldynamics.network;

import cofh.lib.network.packet.IPacketClient;
import cofh.lib.network.packet.IPacketServer;
import cofh.lib.network.packet.PacketBase;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import io.netty.buffer.Unpooled;
import cofh.core.util.ProxyUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 1.12's {@code PacketTileInfo}: a free-form payload addressed to a duct, sent either way. The duct routes it with
 * {@link TileGrid#handleTileInfoPacket}.
 */
public class PacketTileInfo extends PacketBase implements IPacketServer, IPacketClient {

    public static final int ID = 1;

    protected BlockPos pos;
    protected FriendlyByteBuf payload = new FriendlyByteBuf(Unpooled.buffer());

    public PacketTileInfo() {

        super(ID, ThermalDynamics.PACKET_HANDLER);
    }

    public static PacketTileInfo newPacket(BlockEntity tile) {

        PacketTileInfo packet = new PacketTileInfo();
        packet.pos = tile.getBlockPos();
        return packet;
    }

    // region PAYLOAD
    public PacketTileInfo writeByte(int value) {

        payload.writeByte(value);
        return this;
    }

    public PacketTileInfo writeShort(int value) {

        payload.writeShort(value);
        return this;
    }

    public PacketTileInfo writeInt(int value) {

        payload.writeInt(value);
        return this;
    }

    public PacketTileInfo writeLong(long value) {

        payload.writeLong(value);
        return this;
    }

    public PacketTileInfo writeFloat(float value) {

        payload.writeFloat(value);
        return this;
    }

    public PacketTileInfo writeBoolean(boolean value) {

        payload.writeBoolean(value);
        return this;
    }

    public PacketTileInfo writeUtf(String value) {

        payload.writeUtf(value);
        return this;
    }

    public PacketTileInfo writeItem(ItemStack value) {

        payload.writeItem(value);
        return this;
    }

    public PacketTileInfo writeBlockPos(BlockPos value) {

        payload.writeBlockPos(value);
        return this;
    }

    public FriendlyByteBuf payload() {

        return payload;
    }
    // endregion

    @Override
    public void write(FriendlyByteBuf buf) {

        buf.writeBlockPos(pos);
        buf.writeVarInt(payload.readableBytes());
        buf.writeBytes(payload, payload.readerIndex(), payload.readableBytes());
    }

    @Override
    public void read(FriendlyByteBuf buf) {

        pos = buf.readBlockPos();
        int length = buf.readVarInt();
        payload = new FriendlyByteBuf(Unpooled.buffer(length));
        buf.readBytes(payload, length);
    }

    @Override
    public void handleServer(ServerPlayer player) {

        Level level = player.level;
        if (!level.isLoaded(pos) || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64 * 64) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            tile.handleTileInfoPacket(payload, true, player);
        }
    }

    @Override
    public void handleClient() {

        Level level = ProxyUtils.getClientWorld();
        if (level != null && level.getBlockEntity(pos) instanceof TileGrid tile) {
            tile.handleTileInfoPacket(payload, false, ProxyUtils.getClientPlayer());
        }
    }

    /** 1.12's {@code PacketHandler.sendToAllAround(packet, tile)}. */
    public void sendToAllAround(BlockEntity tile) {

        if (tile.getLevel() instanceof ServerLevel level) {
            sendToAllAround(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 64, level.dimension());
        }
    }

}
