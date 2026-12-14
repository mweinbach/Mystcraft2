package cofh.thermaldynamics.duct.attachments.cover;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.util.vec.Cuboid6;
import cofh.thermaldynamics.util.vec.Rotation;
import cofh.thermaldynamics.util.vec.Vector3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.util.LinkedList;
import java.util.List;

/**
 * A cover (facade): a 1/16 block slab of any full block on one side of a duct. Rendering is in
 * {@code cofh.thermaldynamics.render.CoverRenderer}. 1.12 stored the block id and metadata; the port stores the block
 * state ({@code NbtUtils}).
 */
public class Cover extends Attachment {

    //@formatter:off
    private static final Cuboid6 bound = new Cuboid6(0, 0, 0, 1, 0.0625, 1);
    public static Cuboid6[] bounds = { bound,
            bound.copy().apply(Rotation.SIDE_ROTATIONS[1].at(Vector3.CENTER)),
            bound.copy().apply(Rotation.SIDE_ROTATIONS[2].at(Vector3.CENTER)),
            bound.copy().apply(Rotation.SIDE_ROTATIONS[3].at(Vector3.CENTER)),
            bound.copy().apply(Rotation.SIDE_ROTATIONS[4].at(Vector3.CENTER)),
            bound.copy().apply(Rotation.SIDE_ROTATIONS[5].at(Vector3.CENTER))
    };
    //@formatter:on

    public BlockState state;

    public Cover(TileGrid tile, byte side, BlockState state) {

        super(tile, side);
        this.state = state;
    }

    public Cover(TileGrid tile, byte side) {

        super(tile, side);
        this.state = Blocks.AIR.defaultBlockState();
    }

    @Override
    public String getName() {

        return "item.thermaldynamics.cover";
    }

    @Override
    public ResourceLocation getId() {

        return AttachmentRegistry.FACADE;
    }

    @Override
    public Cuboid6 getCuboid() {

        return bounds[side].copy();
    }

    @Override
    public boolean canSend() {

        return false;
    }

    @Override
    public boolean onWrenched() {

        baseTile.removeCover(side);
        for (ItemStack stack : getDrops()) {
            dropItemStack(stack);
        }
        return true;
    }

    @Nonnull
    @Override
    public BlockDuct.ConnectionType getNeighborType() {

        return BlockDuct.ConnectionType.NONE;
    }

    @Override
    public boolean isNode() {

        return false;
    }

    @Override
    public boolean makesSideSolid() {

        return true;
    }

    @Override
    public ItemStack getPickBlock() {

        return CoverHelper.getCoverStack(state);
    }

    @Override
    public List<ItemStack> getDrops() {

        LinkedList<ItemStack> itemStacks = new LinkedList<>();
        ItemStack stack = getPickBlock();
        if (!stack.isEmpty()) {
            itemStacks.add(stack);
        }
        return itemStacks;
    }

    @Override
    public boolean addToTile() {

        return baseTile.addCover(this);
    }

    @Override
    public void addDescriptionToPacket(FriendlyByteBuf packet) {

        packet.writeVarInt(Block.getId(state));
    }

    @Override
    public void getDescriptionFromPacket(FriendlyByteBuf packet) {

        state = Block.stateById(packet.readVarInt());
    }

    @Override
    public void writeToNBT(CompoundTag tag) {

        super.writeToNBT(tag);
        tag.put("state", NbtUtils.writeBlockState(state));
    }

    @Override
    public boolean canAddToTile(TileGrid tile) {

        return tile.getCover(side) == null;
    }

    @Override
    public void readFromNBT(CompoundTag tag) {

        super.readFromNBT(tag);
        state = tag.contains("state") ? NbtUtils.readBlockState(tag.getCompound("state")) : Blocks.AIR.defaultBlockState();
        if (state.isAir()) {
            state = null;
        }
    }

}
