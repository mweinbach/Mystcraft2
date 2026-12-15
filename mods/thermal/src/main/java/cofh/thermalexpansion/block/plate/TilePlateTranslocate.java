package cofh.thermalexpansion.block.plate;

import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateTranslocate}: moves whatever touches it {@code distance} blocks (0-16)
 * in the plate's direction, if the block there is not solid. Living things land in the middle of the target block;
 * other entities keep their offset. Redstone control as 1.7.10 (default: ignored).
 */
public class TilePlateTranslocate extends TilePlateBase {

    public static final int MIN_DISTANCE = 0;
    public static final int MAX_DISTANCE = 16;

    public byte distance = 16;

    public TilePlateTranslocate(BlockPos pos, BlockState state) {

        super(TE1710Plates.PLATE_TRANSLOCATE_TILE.get(), pos, state);
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    @Override
    public void onEntityCollided(Entity entity) {

        if (level == null || level.isClientSide || !redstoneControl.getState() || !passesSecurity(entity) || entity.isPassenger() || entity.isVehicle()) {
            return;
        }
        int[] v = getVector(distance);
        BlockPos target = worldPosition.offset(v[0], v[1], v[2]);
        BlockState state = level.getBlockState(target);
        if (state.isSolidRender(level, target) || state.getMaterial().isSolid()) {
            return;
        }
        double x, y, z;
        if (entity instanceof LivingEntity) {
            x = target.getX() + 0.5;
            y = target.getY() + 0.125;
            z = target.getZ() + 0.5;
        } else {
            x = entity.getX() + v[0];
            y = entity.getY() + v[1];
            z = entity.getZ() + v[2];
        }
        entity.teleportTo(x, y, z);
        entity.fallDistance = 0;
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    @Override
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        if (action == ContainerPlate.ACTION_SETTINGS) {
            distance = (byte) MathHelper.clamp(buffer.readByte(), MIN_DISTANCE, MAX_DISTANCE);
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
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        if (nbt.contains("Dist")) {
            distance = nbt.getByte("Dist");
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte("Dist", distance);
    }
    // endregion

}
