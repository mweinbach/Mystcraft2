package cofh.thermalexpansion.block.plate;

import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.block.simple.BlockAirForce;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateExcursion}: projects a beam of force up to {@code distance + 1} blocks
 * (1-26) straight out of the plate, made of invisible {@link BlockAirForce} blocks that carry entities along it,
 * away from the plate, or back toward it when the redstone control is not satisfied (1.7.10: the beam reverses
 * instead of switching off). The beam breaks blocks with no hardness in its way, stops at anything else, costs
 * 1 RF per block per tick, shortens when energy runs low and is re-checked every 32 ticks.
 */
public class TilePlateExcursion extends TilePlatePoweredBase {

    public static final int MIN_DISTANCE = 0;
    public static final int MAX_DISTANCE = 25;
    public static final int CAPACITY = 200000;

    public byte distance = 24;
    public byte realDist = -1;
    protected boolean wasForward = true;

    public TilePlateExcursion(BlockPos pos, BlockState state) {

        super(TE1710Plates.PLATE_EXCURSION_TILE.get(), pos, state, CAPACITY, CAPACITY);
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    /** The beam carries entities away from the plate (true) or back toward it. */
    public boolean forward() {

        return redstoneControl.getState();
    }

    /** The force direction of the beam blocks (1.7.10: alignment ^ (forward ? 0 : 1), pushing toward meta ^ 1). */
    public Direction beamDirection() {

        Direction out = Direction.from3DDataValue(getAlignment()).getOpposite();
        return forward() ? out : out.getOpposite();
    }

    /** Things on the plate itself are lifted into the beam (1.7.10 onEntityCollidedWithBlock). */
    @Override
    public void onEntityCollided(Entity entity) {

        if (realDist == -1 || !BlockAirForce.affects(entity)) {
            return;
        }
        BlockAirForce.repositionEntity(entity.level, worldPosition, entity, beamDirection(), 0.1);
    }

    @Override
    protected void rotated() {

        removeBeam();
    }

    @Override
    public void blockBroken() {

        removeBeam();
    }

    @Override
    public void tickServer() {

        if (wasForward != forward()) {
            wasForward = forward();
            removeBeam();
            updateBeam();
        } else if (realDist < 0 || (level.getGameTime() & 31) == 0) {
            updateBeam();
        }
        if (realDist > -1) {
            energyStorage.modify(-Math.min(realDist, energyStorage.getEnergyStored()));
        }
    }

    protected BlockPos beamPos(int i) {

        int[] v = getVector(i);
        return worldPosition.offset(v[0], v[1], v[2]);
    }

    /** 1.7.10 {@code updateBeam}. */
    protected void updateBeam() {

        BlockState force = TE1710Plates.AIR_FORCE.get().defaultBlockState().setValue(BlockAirForce.FACING, beamDirection());
        int e = Math.min(energyStorage.getEnergyStored() - 1, distance);
        int i;
        for (i = 1; i <= e; ++i) {
            BlockPos pos = beamPos(i);
            if (!level.isLoaded(pos)) {
                break;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(force.getBlock())) {
                if (!state.isAir() && state.getDestroySpeed(level, pos) == 0) {
                    if (!level.destroyBlock(pos, true)) {
                        break;
                    }
                }
                if (!level.isEmptyBlock(pos)) {
                    break;
                }
                level.setBlock(pos, force, 2);
            } else if (state.getValue(BlockAirForce.FACING) != beamDirection()) {
                break;
            }
        }
        int prevDist = realDist;
        realDist = (byte) (i - 1);
        if (e < 1) {
            realDist = (byte) (e < 0 ? -1 : 0);
        }
        for (int j = Math.max(realDist, 0) + 1; j <= prevDist; ++j) {
            BlockPos pos = beamPos(j);
            if (level.getBlockState(pos).is(force.getBlock())) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
        if (realDist != prevDist) {
            setChanged();
            cofh.core.network.packet.client.TileStatePacket.sendToClient(this);
        }
    }

    protected void removeBeam() {

        if (level == null || level.isClientSide) {
            return;
        }
        for (int i = 1; i <= realDist; ++i) {
            BlockPos pos = beamPos(i);
            if (level.getBlockState(pos).is(TE1710Plates.AIR_FORCE.get())) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
        realDist = -1;
        setChanged();
    }

    @Override
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        if (action == ContainerPlate.ACTION_SETTINGS) {
            int newDist = MathHelper.clamp(buffer.readByte(), MIN_DISTANCE, MAX_DISTANCE);
            if (newDist != distance) {
                removeBeam();
                distance = (byte) newDist;
            }
            setChanged();
        } else {
            super.handleAction(player, action, buffer);
        }
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeByte(distance);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        distance = buffer.readByte();
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeByte(realDist);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        realDist = buffer.readByte();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        if (nbt.contains("Dist")) {
            distance = nbt.getByte("Dist");
        }
        realDist = nbt.contains("rDist") ? nbt.getByte("rDist") : -1;
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte("Dist", distance);
        nbt.putByte("rDist", realDist);
    }
    // endregion

}
