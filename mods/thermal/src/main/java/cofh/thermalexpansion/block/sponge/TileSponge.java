package cofh.thermalexpansion.block.sponge;

import cofh.core.block.entity.TileCoFH;
import cofh.lib.fluid.FluidStack;
import cofh.thermalexpansion.init.TE1710Sponges;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * Thermal Expansion 1.7.10's {@code TileSponge}, {@code TileSpongeMagmatic} and {@code TileSpongeCreative}.
 * <p>
 * When placed dry, a sponge soaks up every source block of one fluid in the 3x3x3 cube around it (1,000 mB each)
 * and fills that cube's air and flowing fluid with invisible barriers, so nothing flows back in while it stands. A
 * Plain Sponge ignores fluids at 1,000 K or hotter (lava); a Magmatic Sponge takes any fluid; a Creative Sponge keeps
 * nothing and simply clears the cube, source blocks included. Broken, a sponge removes its barriers and asks nearby
 * sponges to re-place theirs, and drops with the fluid it holds ("Soaked"); a soaked sponge placed again does
 * nothing until it is drained (its item is an extract-only fluid container).
 */
public class TileSponge extends TileCoFH {

    public static final int MAGMATIC_TEMPERATURE = 1000;
    public static final String TAG_FLUID = "Fluid";

    protected final BlockSponge.Type type;
    protected FluidStack fluid = FluidStack.EMPTY;
    protected boolean full;
    protected boolean fullOnPlace;

    public TileSponge(BlockPos pos, BlockState state) {

        super(TE1710Sponges.SPONGE_TILE.get(), pos, state);
        type = state.getBlock() instanceof BlockSponge sponge ? sponge.type : BlockSponge.Type.BASIC;
    }

    public BlockSponge.Type getSpongeType() {

        return type;
    }

    public FluidStack getFluid() {

        return fluid;
    }

    public boolean isFull() {

        return full;
    }

    /** A soaked sponge item was placed: keep its fluid and never absorb (1.7.10 {@code setFluid}). */
    public void setFluid(FluidStack stack) {

        fluid = stack.copy();
        fullOnPlace = true;
        full = !fluid.isEmpty();
        setChanged();
    }

    public void absorb() {

        placeAir();
    }

    protected boolean accepts(Fluid fluid) {

        return switch (type) {
            case BASIC -> FluidVariantAttributes.getTemperature(FluidVariant.of(fluid)) < MAGMATIC_TEMPERATURE;
            case MAGMATIC -> true;
            case CREATIVE -> false;
        };
    }

    /** 1.7.10 {@code placeAir}: absorb and place barriers in the 3x3x3 cube around the sponge. */
    public void placeAir() {

        if (level == null || level.isClientSide || fullOnPlace) {
            return;
        }
        BlockState barrier = TE1710Sponges.AIR_BARRIER.get().defaultBlockState();
        int buckets = 0;
        boolean absorbed = false;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            FluidState fluidState = state.getFluidState();
            boolean liquid = state.getBlock() instanceof LiquidBlock;
            if (state.is(barrier.getBlock())) {
                continue;
            }
            if (type == BlockSponge.Type.CREATIVE) {
                if (state.isAir() || liquid) {
                    level.setBlock(pos, barrier, 3);
                }
                continue;
            }
            if (liquid && fluidState.isSource()) {
                Fluid source = fluidState.getType();
                if (!full && accepts(source)) {
                    if (fluid.isEmpty()) {
                        fluid = new FluidStack(source, FluidStack.BUCKET_VOLUME);
                        buckets = 1;
                        absorbed = true;
                        level.setBlock(pos, barrier, 3);
                    } else if (fluid.getFluid().isSame(source)) {
                        ++buckets;
                        absorbed = true;
                        level.setBlock(pos, barrier, 3);
                    }
                }
            } else if (state.isAir() || liquid) {
                if (liquid && !accepts(fluidState.getType()) && type == BlockSponge.Type.BASIC) {
                    continue;
                }
                level.setBlock(pos, barrier, 3);
            }
        }
        if (absorbed) {
            fluid.setAmount(buckets * FluidStack.BUCKET_VOLUME);
            full = true;
            setChanged();
            updateSoaked();
        }
    }

    /** 1.7.10 {@code blockBroken}: remove this sponge's barriers and let nearby sponges re-place theirs next tick. */
    public void blockBroken() {

        if (level == null || level.isClientSide) {
            return;
        }
        Block barrier = TE1710Sponges.AIR_BARRIER.get();
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            if (level.getBlockState(pos).is(barrier)) {
                level.removeBlock(pos, false);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-2, -2, -2), worldPosition.offset(2, 2, 2))) {
            if (!pos.equals(worldPosition) && level.getBlockState(pos).getBlock() instanceof BlockSponge sponge) {
                level.scheduleTick(pos.immutable(), sponge, 1);
            }
        }
    }

    protected void updateSoaked() {

        BlockState state = getBlockState();
        boolean soaked = !fluid.isEmpty();
        if (level != null && state.hasProperty(BlockSponge.SOAKED) && state.getValue(BlockSponge.SOAKED) != soaked) {
            level.setBlock(worldPosition, state.setValue(BlockSponge.SOAKED, soaked), 3);
        }
    }

    @Override
    public void onReplaced(BlockState state, Level worldIn, BlockPos pos, BlockState newState) {

        blockBroken();
    }

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        if (!fluid.isEmpty()) {
            stack.getOrCreateTag().put(TAG_FLUID, fluid.writeToNBT(new CompoundTag()));
        }
        return stack;
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        fullOnPlace = nbt.getBoolean("PlaceFull");
        fluid = FluidStack.loadFluidStackFromNBT(nbt.getCompound(TAG_FLUID));
        full = !fluid.isEmpty();
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean("PlaceFull", fullOnPlace);
        if (!fluid.isEmpty()) {
            nbt.put(TAG_FLUID, fluid.writeToNBT(new CompoundTag()));
        }
    }
    // endregion

}
