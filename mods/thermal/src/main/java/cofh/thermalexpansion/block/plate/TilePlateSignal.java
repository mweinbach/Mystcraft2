package cofh.thermalexpansion.block.plate;

import cofh.core.block.entity.SignalAirTile;
import cofh.core.init.CoreBlocks;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateSignal} (Redstone Plate): while something stands on it, a redstone
 * signal of the set strength (0-15) appears in the air {@code distance + 1} blocks (1-16) away in the plate's
 * direction, and lingers for the set duration (2-40 ticks) after the last contact. The signal is CoFH Core's
 * Signal Air (1.7.10 had its own {@code BlockAirSignal}); it only appears in empty air. 1.7.10's collision mode (0 any
 * entity, 1 living, 2 players, 3 monsters) is kept but, as in 1.7.10, has no control on the screen.
 */
public class TilePlateSignal extends TilePlateBase {

    public static final int MIN_DISTANCE = 0;
    public static final int MAX_DISTANCE = 15;
    public static final int MIN_INTENSITY = 0;
    public static final int MAX_INTENSITY = 15;
    public static final int MIN_DURATION = 2;
    public static final int MAX_DURATION = 40;

    public byte distance = 15;
    public byte intensity = 15;
    public byte duration = 20;
    public byte collisionMode = 0;
    protected byte collided = 0;

    public TilePlateSignal(BlockPos pos, BlockState state) {

        super(TE1710Plates.PLATE_SIGNAL_TILE.get(), pos, state);
    }

    protected BlockPos signalPos() {

        int[] v = getVector(distance + 1);
        return worldPosition.offset(v[0], v[1], v[2]);
    }

    protected void removeSignal() {

        if (level == null || level.isClientSide) {
            return;
        }
        BlockPos pos = signalPos();
        if (level.getBlockState(pos).is(CoreBlocks.SIGNAL_AIR.get())) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected void rotated() {

        removeSignal();
    }

    @Override
    public void blockBroken() {

        removeSignal();
    }

    protected boolean matchesMode(Entity entity) {

        return switch (collisionMode) {
            case 1 -> entity instanceof LivingEntity;
            case 2 -> entity instanceof Player;
            case 3 -> entity instanceof Enemy;
            default -> true;
        };
    }

    /** 1.7.10 {@code updateEntity} and {@code onEntityCollidedWithBlock}, checked every tick (see {@code getEntitiesOnPlate}). */
    @Override
    public void tickServer() {

        boolean touched = false;
        for (Entity entity : getEntitiesOnPlate()) {
            if (matchesMode(entity) && passesSecurity(entity)) {
                touched = true;
                break;
            }
        }
        if (touched) {
            boolean refresh = collided > 0;
            collided = duration;
            BlockPos pos = signalPos();
            if (level.getBlockState(pos).is(CoreBlocks.SIGNAL_AIR.get())) {
                if (level.getBlockEntity(pos) instanceof SignalAirTile tile) {
                    tile.setDuration(duration + 1);
                    if (tile.getPower() != intensity) {
                        tile.setPower(intensity);
                        level.updateNeighborsAt(pos, CoreBlocks.SIGNAL_AIR.get());
                    }
                }
            } else if ((!refresh || level.getGameTime() % 10 == 0) && level.isEmptyBlock(pos) && level.setBlock(pos, CoreBlocks.SIGNAL_AIR.get().defaultBlockState(), 3)) {
                if (level.getBlockEntity(pos) instanceof SignalAirTile tile) {
                    tile.setDuration(duration + 1);
                    tile.setPower(intensity);
                    level.updateNeighborsAt(pos, CoreBlocks.SIGNAL_AIR.get());
                }
            }
            setChanged();
        } else if (collided > 0) {
            if (--collided == 0) {
                removeSignal();
            }
            setChanged();
        }
    }

    @Override
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        switch (action) {
            case ContainerPlate.ACTION_SETTINGS -> {
                int newDistance = MathHelper.clamp(buffer.readByte(), MIN_DISTANCE, MAX_DISTANCE);
                if (newDistance != distance) {
                    removeSignal();
                    distance = (byte) newDistance;
                }
                intensity = (byte) MathHelper.clamp(buffer.readByte(), MIN_INTENSITY, MAX_INTENSITY);
                duration = (byte) MathHelper.clamp(buffer.readByte(), MIN_DURATION, MAX_DURATION);
                setChanged();
            }
            case ContainerPlate.ACTION_MODE -> {
                collisionMode = (byte) Math.floorMod(buffer.readByte(), 4);
                setChanged();
            }
            default -> super.handleAction(player, action, buffer);
        }
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeByte(distance);
        buffer.writeByte(intensity);
        buffer.writeByte(duration);
        buffer.writeByte(collisionMode);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        distance = buffer.readByte();
        intensity = buffer.readByte();
        duration = buffer.readByte();
        collisionMode = buffer.readByte();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        if (nbt.contains("Dist")) {
            distance = nbt.getByte("Dist");
            intensity = nbt.getByte("Int");
            duration = nbt.getByte("Time");
        }
        collided = nbt.getByte("Col");
        collisionMode = nbt.getByte("cMode");
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte("Dist", distance);
        nbt.putByte("Int", intensity);
        nbt.putByte("Time", duration);
        nbt.putByte("Col", collided);
        nbt.putByte("cMode", collisionMode);
    }
    // endregion

}
