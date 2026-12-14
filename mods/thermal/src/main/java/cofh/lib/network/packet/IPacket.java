package cofh.lib.network.packet;

import cofh.lib.network.PacketHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * All packets implement this.
 *
 * @author covers1624
 */
public interface IPacket {

    /**
     * The id for this packet.
     * The packet id bounds are 0 < id < 255
     *
     * @return The id.
     */
    byte getId();

    /**
     * The PacketHandler that can handle this packet.
     *
     * @return The handler that handles this packet.
     */
    PacketHandler getHandler();

    /**
     * Write the packet's data to the buffer.
     *
     * @param buf The buffer.
     */
    void write(FriendlyByteBuf buf);

    /**
     * Read the data from the packet's buffer.
     *
     * @param buf The buffer.
     */
    void read(FriendlyByteBuf buf);

    /**
     * Writes this packet's id and data to a new buffer.
     */
    default FriendlyByteBuf toBuffer() {

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeByte(getId());
        write(buf);
        return buf;
    }

    /**
     * Creates a vanilla server-to-client {@link Packet} on this packet's channel.
     */
    default Packet<?> toClientboundPacket() {

        return ServerPlayNetworking.createS2CPacket(getHandler().getChannelName(), toBuffer());
    }

}
