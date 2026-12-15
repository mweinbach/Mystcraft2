package cofh.thermalexpansion.block.plate;

import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateImpulse}: launches whatever touches it in the plate's direction with
 * the set force (0-35, in tenths of a block per tick) and angle (-15 to 60 degrees above the plate, in tenths of a
 * degree; ignored when the plate points straight out). Velocity the entity already has along the push is kept and
 * added to; velocity against it is cancelled first (1.7.10's sign-bit trick). A floor plate pointing up also cancels
 * fall damage. Players are launched on their own client (they control their movement), everything else on the server.
 */
public class TilePlateImpulse extends TilePlateBase {

    public static final int MIN_INTENSITY = 0;
    public static final int MAX_INTENSITY = 35;
    public static final int MIN_ANGLE = -150;
    public static final int MAX_ANGLE = 600;

    public int intensity = 10;
    public int angle;
    protected double intensityX;
    protected double intensityY;

    public TilePlateImpulse(BlockPos pos, BlockState state) {

        super(TE1710Plates.PLATE_IMPULSE_TILE.get(), pos, state);
        updateForce();
    }

    @Override
    public void onEntityCollided(Entity entity) {

        if (intensity == 0 || (entity instanceof Player) != entity.level.isClientSide || (entity.level.isClientSide && !entity.isControlledByLocalInstance())) {
            return;
        }
        if (!passesSecurity(entity)) {
            return;
        }
        if ((direction >> 1) == 0 && getAlignment() == 0) {
            entity.fallDistance = 0;
        }
        double[] v = getVector(intensityX, intensityY, 0D);
        accelerateEntity(entity, v[0], v[1], v[2]);
    }

    /** 1.7.10 {@code accelerateEntity}: keep motion that already goes the push's way on each axis, else replace it. */
    public static void accelerateEntity(Entity entity, double x, double y, double z) {

        entity.setOnGround(false);
        Vec3 m = entity.getDeltaMovement();
        entity.setDeltaMovement(axis(m.x, x), axis(m.y, y), axis(m.z, z));
        entity.hasImpulse = true;
    }

    private static double axis(double motion, double push) {

        long tv = Double.doubleToRawLongBits(motion);
        long tc = push == 0 ? ~tv : Double.doubleToRawLongBits(push);
        tv &= ~((tv & 0x8000000000000000L) ^ (tc & 0x8000000000000000L)) >> 63;
        return Double.longBitsToDouble(tv) + push;
    }

    protected void updateForce() {

        double fAngle = angle * Math.PI / 1800D;
        if ((direction >> 1) == 0) {
            fAngle = 0;
        }
        intensityX = Math.cos(fAngle) * intensity / 10D;
        intensityY = Math.sin(fAngle) * intensity / 10D;
    }

    // region ITEM INSERTION
    /*
     * 1.7.10 left an unfinished IItemDuct "insertItem" here (items piped into the plate's edges drop onto it and are
     * launched); the port finishes it as an insert-only item handler on every side but the plate's own axis.
     */
    protected final cofh.lib.transfer.IItemHandler insertion = new cofh.lib.transfer.IItemHandler() {

        @Override
        public int getSlots() {

            return 1;
        }

        @Override
        public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {

            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack, boolean simulate) {

            if (stack.isEmpty() || level == null || level.isClientSide) {
                return stack;
            }
            if (!simulate) {
                double[] v = fixVector(getAlignment(), 0, -0.25, 0);
                net.minecraft.world.entity.item.ItemEntity ent = new net.minecraft.world.entity.item.ItemEntity(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, stack.copy());
                ent.setPickUpDelay(10);
                ent.setDeltaMovement(v[0], v[1], v[2]);
                level.addFreshEntity(ent);
            }
            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {

            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {

            return 64;
        }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {

            return true;
        }
    };

    @Override
    public cofh.lib.transfer.IItemHandler getItemHandler(@javax.annotation.Nullable net.minecraft.core.Direction side) {

        if (side != null && side.get3DDataValue() >> 1 == getAlignment() >> 1) {
            return null;
        }
        return insertion;
    }
    // endregion

    @Override
    protected void onDirectionChanged() {

        updateForce();
        super.onDirectionChanged();
    }

    @Override
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        if (action == ContainerPlate.ACTION_SETTINGS) {
            intensity = MathHelper.clamp(buffer.readInt(), MIN_INTENSITY, MAX_INTENSITY);
            angle = MathHelper.clamp(buffer.readInt(), MIN_ANGLE, MAX_ANGLE);
            updateForce();
            setChanged();
            cofh.core.network.packet.client.TileStatePacket.sendToClient(this);
        } else {
            super.handleAction(player, action, buffer);
        }
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeInt(intensity);
        buffer.writeInt(angle);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        intensity = buffer.readInt();
        angle = buffer.readInt();
        updateForce();
    }

    /** Clients launch their own player, so they need the force. */
    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeInt(intensity);
        buffer.writeInt(angle);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        intensity = buffer.readInt();
        angle = buffer.readInt();
        updateForce();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        if (nbt.contains("Int")) {
            intensity = nbt.getInt("Int");
            angle = nbt.getInt("Angle");
        }
        updateForce();
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putInt("Int", intensity);
        nbt.putInt("Angle", angle);
    }
    // endregion

}
