package cofh.thermalexpansion.block.device;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.core.network.packet.client.TileStatePacket;
import cofh.core.util.control.IReconfigurableTile;
import cofh.core.util.control.ReconfigControlModule;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.client.model.ModelData;
import cofh.lib.client.model.ModelProperty;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.util.FakePlayer1710;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

import static cofh.lib.api.control.IReconfigurable.SideConfig.*;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * Thermal Expansion 1.7.10's {@code TileDeviceBase} for the Autonomous Activator and the Terrain Smasher: a block
 * facing any of six directions (1.7.10 {@code allowYAxisFacing}), with side configuration (the device's face is
 * never configured; turning the device makes the back its default output), redstone control and security from
 * modern Thermal, and a CoFH fake player ({@link FakePlayer1710}) to act in the world.
 */
public abstract class TileDevice1710Base extends AugmentableBlockEntity implements IReconfigurableTile, ITickableTile.IServerTickable {

    public static final ModelProperty<Boolean> ACTIVE = new ModelProperty<>();

    protected final ReconfigControlModule reconfigControl = new ReconfigControlModule(this, () -> true);
    @Nullable
    protected FakePlayer1710 fakePlayer;

    protected TileDevice1710Base(BlockEntityType<?> type, BlockPos pos, BlockState state) {

        super(type, pos, state);
        Direction facing = state.hasProperty(FACING_ALL) ? state.getValue(FACING_ALL) : Direction.NORTH;
        reconfigControl.setFacing(facing);
        reconfigControl.initSideConfig(defaultSides(facing));
    }

    /** The side configurations the device cycles through (1.7.10 {@code SideConfig.numConfig}). */
    protected abstract List<SideConfig> allowedSides();

    /** 1.7.10 {@code setDefaultSides}/{@code setFacing}: the face is unconfigured, the back takes {@link #backSide()}. */
    protected SideConfig[] defaultSides(Direction facing) {

        SideConfig[] sides = new SideConfig[6];
        java.util.Arrays.fill(sides, defaultSide());
        sides[facing.get3DDataValue()] = SIDE_NONE;
        sides[facing.getOpposite().get3DDataValue()] = backSide();
        return sides;
    }

    protected abstract SideConfig defaultSide();

    protected abstract SideConfig backSide();

    /** 1.7.10 devices always had redstone control. */
    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    public Direction getFacing() {

        return reconfigControl.getFacing();
    }

    @Override
    public ReconfigControlModule reconfigControl() {

        return reconfigControl;
    }

    @Override
    public void setBlockState(BlockState state) {

        Direction prev = reconfigControl.getFacing();
        super.setBlockState(state);
        if (state.hasProperty(FACING_ALL) && state.getValue(FACING_ALL) != prev) {
            Direction facing = state.getValue(FACING_ALL);
            reconfigControl.setFacing(facing);
            SideConfig[] sides = reconfigControl.getSideConfig().clone();
            sides[facing.get3DDataValue()] = SIDE_NONE;
            sides[facing.getOpposite().get3DDataValue()] = backSide();
            reconfigControl.setSideConfig(sides);
            onFacingChanged();
            updateHandlers();
        }
    }

    protected void onFacingChanged() {

    }

    // region SIDE CONFIG
    private SideConfig step(SideConfig cur, int dir) {

        List<SideConfig> allowed = allowedSides();
        int i = allowed.indexOf(cur);
        return allowed.get(Math.floorMod((i < 0 ? 0 : i) + dir, allowed.size()));
    }

    @Override
    public boolean nextSideConfig(Direction side) {

        return side != null && side != getFacing() && reconfigControl.setSideConfig(side, step(reconfigControl.getSideConfig(side), 1));
    }

    @Override
    public boolean prevSideConfig(Direction side) {

        return side != null && side != getFacing() && reconfigControl.setSideConfig(side, step(reconfigControl.getSideConfig(side), -1));
    }

    @Override
    public boolean setSideConfig(Direction side, SideConfig config) {

        return side != null && side != getFacing() && allowedSides().contains(config) && reconfigControl.setSideConfig(side, config);
    }

    @Override
    public boolean clearAllSides() {

        return reconfigControl.clearAllSides();
    }

    @Override
    public void onControlUpdate() {

        super.onControlUpdate();
        updateHandlers();
        if (level != null && !level.isClientSide) {
            setChanged();
            TileStatePacket.sendToClient(this);
        }
    }
    // endregion

    protected FakePlayer1710 fakePlayer() {

        if (fakePlayer == null && level instanceof ServerLevel serverLevel) {
            fakePlayer = new FakePlayer1710(serverLevel);
        }
        return fakePlayer;
    }

    @Override
    public void setRemoved() {

        super.setRemoved();
        fakePlayer = null;
    }

    protected void updateActive(boolean active) {

        boolean prev = isActive;
        isActive = active;
        updateActiveState(prev);
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        reconfigControl.writeToBuffer(buffer);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        reconfigControl.readFromBuffer(buffer);
        cofh.lib.client.model.ModelData.requestRefresh(this);
    }

    @Override
    public FriendlyByteBuf getControlPacket(FriendlyByteBuf buffer) {

        super.getControlPacket(buffer);
        reconfigControl.writeToBuffer(buffer);
        return buffer;
    }

    @Override
    public void handleControlPacket(FriendlyByteBuf buffer) {

        super.handleControlPacket(buffer);
        reconfigControl.readFromBuffer(buffer);
        cofh.lib.client.model.ModelData.requestRefresh(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket pkt) {

        super.onDataPacket(net, pkt);
        cofh.lib.client.model.ModelData.requestRefresh(this);
    }
    // endregion

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder().with(ModelUtils.SIDES, reconfigControl.getRawSideConfig()).with(ModelUtils.FACING, getFacing()).with(ACTIVE, isActive).build();
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        reconfigControl.read(nbt);
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        reconfigControl.write(nbt);
    }
    // endregion

}
