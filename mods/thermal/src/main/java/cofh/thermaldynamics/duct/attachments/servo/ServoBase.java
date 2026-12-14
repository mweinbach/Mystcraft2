package cofh.thermaldynamics.duct.attachments.servo;

import net.minecraft.network.FriendlyByteBuf;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.ControlMode;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.init.TDItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

public abstract class ServoBase extends ConnectionBase {

    public static final String[] NAMES = { "basic", "hardened", "reinforced", "signalum", "resonant" };
    static boolean[] redstoneControl = { true, true, true, true, true };

    protected BlockEntity myTile;

    /** 1.12's {@code Attachment.Servo.<Tier>.RedstoneControl} config value. */
    public static void setCanAlterRS(int type, boolean value) {

        redstoneControl[type % redstoneControl.length] = value;
    }

    public static boolean canAlterRS(int type) {

        return redstoneControl[type % redstoneControl.length];
    }

    public ServoBase(TileGrid tile, byte side) {

        super(tile, side);
    }

    public ServoBase(TileGrid tile, byte side, int type) {

        super(tile, side, type);
    }

    @Override
    public boolean isServo() {

        return true;
    }

    @Override
    public boolean isFilter() {

        return false;
    }

    @Override
    public boolean canSend() {

        return true;
    }

    @Override
    public String getName() {

        return "item.thermaldynamics.servo_" + NAMES[type % NAMES.length];
    }

    @Override
    public boolean allowDuctConnection() {

        return false;
    }

    @Override
    public boolean canAlterRS() {

        return canAlterRS(type);
    }

    @Override
    public ItemStack getPickBlock() {

        return TDItems.itemServo == null ? ItemStack.EMPTY : new ItemStack(TDItems.itemServo[type % TDItems.itemServo.length]);
    }

    /* NBT METHODS */
    @Override
    public void readFromNBT(CompoundTag tag) {

        super.readFromNBT(tag);
        isPowered = tag.getBoolean("power");

        if (canAlterRS()) {
            rsMode = ControlMode.fromOrdinal(tag.getByte("rsMode"));
        }
    }

    @Override
    public void writeToNBT(CompoundTag tag) {

        super.writeToNBT(tag);
        tag.putBoolean("power", isPowered);
        if (canAlterRS()) {
            tag.putByte("rsMode", (byte) rsMode.ordinal());
        }
    }

    /* NETWORK METHODS */
    @Override
    public void addDescriptionToPacket(FriendlyByteBuf packet) {

        super.addDescriptionToPacket(packet);
        packet.writeBoolean(isPowered);
        if (canAlterRS()) {
            packet.writeByte(rsMode.ordinal());
        }
    }

    @Override
    public void getDescriptionFromPacket(FriendlyByteBuf packet) {

        super.getDescriptionFromPacket(packet);
        isPowered = packet.readBoolean();
        if (canAlterRS()) {
            rsMode = ControlMode.fromOrdinal(packet.readByte());
        }
    }

    /* IPortableData */
    @Override
    public void writePortableData(Player player, CompoundTag tag) {

        super.writePortableData(player, tag);
        tag.putString("DisplayType", "item.thermaldynamics.servo_basic");
    }

}
