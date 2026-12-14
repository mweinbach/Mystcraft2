package cofh.thermaldynamics.duct.fluid;

import cofh.core.util.ProxyUtils;
import cofh.lib.network.packet.IPacketClient;
import cofh.lib.network.packet.PacketBase;
import cofh.lib.fluid.FluidStack;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.util.FluidHelper;
import com.google.common.collect.Iterables;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/**
 * Tells clients the render fluid and level of every windowed duct of a fluid grid (1.12's {@code PacketFluid}).
 */
public class PacketFluid extends PacketBase implements IPacketClient {

    public static final int ID = 2;

    @Nullable
    FluidStack fluid;
    int[] positions = new int[0];

    public PacketFluid() {

        super(ID, ThermalDynamics.PACKET_HANDLER);
    }

    public PacketFluid(GridFluid grid, int size) {

        this();
        fluid = grid.getRenderFluid();
        positions = new int[size * 3];
        int i = 0;
        for (DuctUnitFluid duct : Iterables.concat(grid.nodeSet, grid.idleSet)) {
            if (!duct.getDuctType().opaque && i < positions.length) {
                positions[i++] = duct.x();
                positions[i++] = duct.y();
                positions[i++] = duct.z();
            }
        }
    }

    @Override
    public void write(FriendlyByteBuf buf) {

        FluidHelper.writeFluid(buf, fluid);
        buf.writeVarInt(positions.length / 3);
        for (int value : positions) {
            buf.writeVarInt(value);
        }
    }

    @Override
    public void read(FriendlyByteBuf buf) {

        fluid = FluidHelper.readFluid(buf);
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
            BlockEntity tile = world.getBlockEntity(pos);
            DuctUnitFluid duct = IDuctHolder.getTokenFromTile(tile, DuctToken.FLUID);
            if (duct != null) {
                duct.myRenderFluid = fluid;
                duct.updateLighting();
                duct.parent.callBlockUpdate();
            }
        }
    }

}
