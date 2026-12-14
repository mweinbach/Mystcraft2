package cofh.thermaldynamics.duct;

import cofh.lib.util.Utils;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.network.PacketTileInfo;
import cofh.thermaldynamics.util.vec.Cuboid6;
import cofh.thermaldynamics.util.vec.Vector3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Something fixed to one side of a duct: servos, filters, retrievers, relays and covers. Ported from Thermal Dynamics
 * 1.12. Rendering moved to the client-only {@code cofh.thermaldynamics.render.AttachmentRenderer}; GUI data that 1.12
 * sent through container listeners is exposed as indexed values that the menu syncs with data slots.
 */
public abstract class Attachment {

    public final TileGrid baseTile;
    public final byte side;

    public Attachment(TileGrid tile, byte side) {

        this.baseTile = tile;
        this.side = side;
    }

    public abstract String getName();

    public abstract ResourceLocation getId();

    public abstract boolean isNode();

    @Nonnull
    public abstract BlockDuct.ConnectionType getNeighborType();

    public abstract Cuboid6 getCuboid();

    /**
     * Whether or not retrievers can pull from the attached inventory
     */
    public abstract boolean canSend();

    public void addInfo(List<Component> info, Player player, boolean debug) {

    }

    public void checkSignal() {

    }

    public void dropItemStack(ItemStack item) {

        Cuboid6 c = getCuboid();
        Vector3 vec = Vector3.fromBlockPos(baseTile.getBlockPos()).add(c.min);
        Utils.dropItemStackIntoWorld(item, baseTile.getLevel(), vec.vec3());
    }

    public void onNeighborChange() {

    }

    public void postNeighborChange() {

    }

    public void tick(int pass) {

    }

    public DuctToken tickUnit() {

        return null;
    }

    public boolean addToTile() {

        return canAddToTile(baseTile) && baseTile.addAttachment(this);
    }

    public boolean allowDuctConnection() {

        return true;
    }

    public boolean allowEnergyConnection() {

        return true;
    }

    public boolean canAddToTile(TileGrid tile) {

        return tile.getAttachment(side) == null;
    }

    public boolean isUseable(Player player) {

        return baseTile.isUsable(player);
    }

    public boolean makesSideSolid() {

        return false;
    }

    public boolean onWrenched() {

        baseTile.removeAttachment(this);
        for (ItemStack stack : getDrops()) {
            dropItemStack(stack);
        }
        return true;
    }

    public boolean respondsToSignalum() {

        return false;
    }

    public boolean shouldRSConnect() {

        return false;
    }

    public int getRSOutput() {

        return 0;
    }

    public abstract List<ItemStack> getDrops();

    public abstract ItemStack getPickBlock();

    /* NBT METHODS */
    public void readFromNBT(CompoundTag tag) {

    }

    public void writeToNBT(CompoundTag tag) {

    }

    /* NETWORK METHODS */
    public void addDescriptionToPacket(FriendlyByteBuf packet) {

    }

    public void getDescriptionFromPacket(FriendlyByteBuf packet) {

    }

    public void handleInfoPacket(FriendlyByteBuf payload, boolean isServer, Player player) {

    }

    public PacketTileInfo getNewPacket() {

        PacketTileInfo packet = PacketTileInfo.newPacket(baseTile);
        packet.writeByte(1 + side);
        return packet;
    }

    /* GUI METHODS */
    public int getInvSlotCount() {

        return 0;
    }

    public boolean openGui(Player player) {

        return false;
    }

    /** Values the attachment's menu keeps in sync (1.12 sent them through container listeners). */
    public int getGuiDataCount() {

        return 0;
    }

    public int getGuiData(int i) {

        return 0;
    }

    public void receiveGuiNetworkData(int i, int j) {

    }

}
