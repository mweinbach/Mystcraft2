package cofh.thermalexpansion.block.apparatus;

import cofh.core.network.packet.server.SideConfigPacket;
import cofh.core.util.control.IReconfigurableTile;
import cofh.core.util.control.ReconfigControlModule;
import cofh.lib.util.Utils;
import net.minecraft.core.Direction;

import static cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_NONE;
import static cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_OUTPUT;

/**
 * Side configuration of 1.12's {@code TileApparatusBase}: two side types, None and Output ({@code SideConfig.sideTypes =
 * {NONE, OUTPUT_ALL}}), and the face is never configurable (1.12 {@code setFacing} cleared it). Every change, including
 * a whole array from a client packet, is kept to those two types.
 */
public class ApparatusReconfigModule extends ReconfigControlModule {

    public ApparatusReconfigModule(IReconfigurableTile tile) {

        super(tile);
    }

    protected SideConfig sanitize(int side, SideConfig config) {

        if (side == facing.ordinal()) {
            return SIDE_NONE;
        }
        return config == SIDE_OUTPUT ? SIDE_OUTPUT : SIDE_NONE;
    }

    @Override
    public void initSideConfig(SideConfig[] sides) {

        SideConfig[] clean = new SideConfig[6];
        for (int i = 0; i < 6; ++i) {
            clean[i] = sanitize(i, sides[i]);
        }
        super.initSideConfig(clean);
    }

    @Override
    public void setSideConfig(SideConfig[] sides) {

        SideConfig[] clean = new SideConfig[6];
        for (int i = 0; i < 6; ++i) {
            clean[i] = sanitize(i, sides[i]);
        }
        super.setSideConfig(clean);
    }

    /** Sets the facing, clearing the new face (1.12 {@code setFacing}: {@code sideCache[facing] = 0}). */
    public void setFacingRaw(Direction facing) {

        this.facing = facing;
        this.sides[facing.ordinal()] = SIDE_NONE;
    }

    @Override
    public boolean prevSideConfig(Direction side) {

        return toggle(side);
    }

    @Override
    public boolean nextSideConfig(Direction side) {

        return toggle(side);
    }

    @Override
    public boolean setSideConfig(Direction side, SideConfig config) {

        if (!isReconfigurable() || side == null || config == null || side == facing) {
            return false;
        }
        return apply(side, sanitize(side.ordinal(), config));
    }

    protected boolean toggle(Direction side) {

        if (!isReconfigurable() || side == null || side == facing) {
            return false;
        }
        return apply(side, sides[side.ordinal()] == SIDE_OUTPUT ? SIDE_NONE : SIDE_OUTPUT);
    }

    protected boolean apply(Direction side, SideConfig config) {

        sides[side.ordinal()] = config;
        if (Utils.isClientWorld(tile.world())) {
            SideConfigPacket.sendToServer(tile);
        } else {
            tile.onControlUpdate();
        }
        return true;
    }

}
