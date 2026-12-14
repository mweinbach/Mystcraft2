package cofh.thermaldynamics.duct.fluid;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.network.FriendlyByteBuf;

/**
 * The fluid part of an Omniduct (1.10.2 - 1.12's {@code DuctUnitFluidOmni}): a Hardened-Fluiduct-like fluid part whose
 * fluid is drawn only towards the sides where it really carries fluid, not towards every side the Omniduct connects
 * to (items or energy).
 */
public class DuctUnitFluidOmni extends DuctUnitFluid {

    byte fluidMask;

    public DuctUnitFluidOmni(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    public void writeToTilePacket(FriendlyByteBuf payload) {

        super.writeToTilePacket(payload);

        byte mask = 0;
        for (int i = 0; i < ductCache.length; i++) {
            if (ductCache[i] != null || tileCache[i] != null) {
                mask |= (1 << i);
            }
        }
        payload.writeByte(mask);
    }

    @Override
    public void handleTilePacket(FriendlyByteBuf payload) {

        super.handleTilePacket(payload);
        this.fluidMask = payload.readByte();
    }

    @Override
    public int[] getRenderFluidConnections() {

        int[] renderFluidConnections = super.getRenderFluidConnections();
        for (int i = 0; i < 6; i++) {
            if ((fluidMask & (1 << i)) == 0) {
                renderFluidConnections[i] = BlockDuct.ConnectionType.STRUCTURE_CONNECTION.ordinal();
            }
        }
        return renderFluidConnections;
    }

}
