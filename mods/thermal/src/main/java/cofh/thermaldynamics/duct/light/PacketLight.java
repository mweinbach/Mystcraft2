package cofh.thermaldynamics.duct.light;

import cofh.core.util.ProxyUtils;
import cofh.lib.network.packet.IPacketClient;
import cofh.lib.network.packet.PacketBase;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import com.google.common.collect.Iterables;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;

/**
 * Tells clients whether a Luxduct grid is lit, with the position of every duct in it (1.12's {@code PacketLight}).
 */
public class PacketLight extends PacketBase implements IPacketClient {

    public static final int ID = 8;

    boolean lit;
    int[] positions = new int[0];

    public PacketLight() {

        super(ID, ThermalDynamics.PACKET_HANDLER);
    }

    public PacketLight(boolean lit, GridLight grid) {

        this();
        this.lit = lit;
        positions = new int[grid.size() * 3];
        int i = 0;
        for (DuctUnitLight tile : Iterables.concat(grid.nodeSet, grid.idleSet)) {
            if (i + 2 < positions.length) {
                positions[i++] = tile.x();
                positions[i++] = tile.y();
                positions[i++] = tile.z();
            }
        }
    }

    @Override
    public void write(FriendlyByteBuf buf) {

        buf.writeBoolean(lit);
        buf.writeVarInt(positions.length / 3);
        for (int value : positions) {
            buf.writeVarInt(value);
        }
    }

    @Override
    public void read(FriendlyByteBuf buf) {

        lit = buf.readBoolean();
        int n = buf.readVarInt();
        positions = new int[n * 3];
        for (int i = 0; i < positions.length; i++) {
            positions[i] = buf.readVarInt();
        }
    }

    @Override
    public void handleClient() {

        Level world = ProxyUtils.getClientWorld();
        if (world == null) {
            return;
        }
        for (int i = 0; i + 2 < positions.length; i += 3) {
            BlockPos pos = new BlockPos(positions[i], positions[i + 1], positions[i + 2]);
            if (!world.isLoaded(pos)) {
                continue;
            }
            DuctUnitLight lamp = IDuctHolder.getTokenFromTile(world.getBlockEntity(pos), DuctToken.LIGHT);
            if (lamp != null) {
                lamp.setLitClient(lit);
            }
        }
    }

}
