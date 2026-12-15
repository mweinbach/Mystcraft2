package cofh.thermalexpansion.block.device;

import cofh.core.util.helpers.InventoryHelper;
import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.transfer.IItemHandler;
import cofh.thermalexpansion.gui.container.device.ContainerDevice1710;
import cofh.thermalexpansion.init.TE1710Devices;
import cofh.thermalexpansion.util.FakePlayer1710;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import static cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_NONE;
import static cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_OUTPUT;

/**
 * Thermal Expansion 1.7.10's {@code TileBreaker} (Terrain Smasher): every 16 ticks, while its redstone control allows,
 * it first pushes the items it holds into the inventories on its output sides (the back by default) and, once it holds
 * nothing, breaks the block in front as the "[CoFH]" fake player, keeping the drops (and the items the break knocks
 * loose nearby, as CoFH Lib's {@code BlockHelper.breakBlock} did) to push out. It needs no energy. With nowhere to put
 * its items it stops breaking. Blocks that cannot be broken (bedrock, barriers) are left alone, and Fabric's
 * block-break events fire, so claim mods can stop it.
 * <p>
 * Finished by the port: 1.7.10 declared a fluid mode ({@code augmentFluid}) that nothing ever switched on. A fluid
 * source in front is now picked up when a fluid handler on an output side takes the whole bucket, and left in place
 * otherwise (1.7.10 deleted fluids it "broke").
 */
public class TileBreaker extends TileDevice1710Base {

    public static final int TIME_CONSTANT_HALF = 16;

    public static final java.util.function.BiPredicate<ItemStack, List<ItemStack>> AUG_VALIDATOR = cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator(cofh.lib.util.constants.NBTTags.TAG_AUGMENT_TYPE_AREA_EFFECT);

    protected LinkedList<ItemStack> stuffedItems = new LinkedList<>();
    /** 1.12 apparatus {@code radius}/{@code depth}: Radial and Axial Enhancements widen and deepen the area broken. */
    public int radius;
    public int depth;

    public TileBreaker(BlockPos pos, BlockState state) {

        super(TE1710Devices.BREAKER_TILE.get(), pos, state);
        addAugmentSlots(cofh.thermal.core.config.ThermalCoreConfig.deviceAugments);
        initHandlers();
        updateAugmentState();
        updateHandlers();
    }

    @Override
    protected List<SideConfig> allowedSides() {

        return List.of(SIDE_NONE, SIDE_OUTPUT);
    }

    @Override
    protected SideConfig defaultSide() {

        return SIDE_NONE;
    }

    @Override
    protected SideConfig backSide() {

        return SIDE_OUTPUT;
    }

    public List<ItemStack> getBuffer() {

        return stuffedItems;
    }

    public boolean isEmpty() {

        return stuffedItems.isEmpty();
    }

    @Override
    public void tickServer() {

        if (level.getGameTime() % TIME_CONSTANT_HALF == 0 && redstoneControl.getState()) {
            if (!isEmpty()) {
                outputBuffer();
            }
            if (isEmpty()) {
                breakBlock();
            }
            updateActive(isEmpty() || hasOutput());
        } else if (!redstoneControl.getState()) {
            updateActive(false);
        }
    }

    protected boolean hasOutput() {

        for (Direction dir : Direction.values()) {
            if (dir != getFacing() && reconfigControl.getSideConfig(dir) == SIDE_OUTPUT && FabricTransfer.getItemHandler(level, worldPosition.relative(dir), dir.getOpposite()) != null) {
                return true;
            }
        }
        return false;
    }

    // region AUGMENTS
    @Override
    protected java.util.function.Predicate<ItemStack> augValidator() {

        return item -> cofh.core.util.helpers.AugmentDataHelper.hasAugmentData(item) && AUG_VALIDATOR.test(item, getAugmentsAsList());
    }

    @Override
    protected void resetAttributes() {

        super.resetAttributes();
        radius = 0;
        depth = 0;
    }

    @Override
    protected void setAttributesFromAugment(CompoundTag augmentData) {

        super.setAttributesFromAugment(augmentData);
        radius += (int) cofh.core.util.helpers.AugmentableHelper.getAttributeMod(augmentData, cofh.lib.util.constants.NBTTags.TAG_AUGMENT_RADIUS);
        depth += (int) cofh.core.util.helpers.AugmentableHelper.getAttributeMod(augmentData, cofh.lib.util.constants.NBTTags.TAG_AUGMENT_DEPTH);
    }
    // endregion

    /** 1.12 apparatus {@code breakBlocksInArea}: the blocks in front, {@code radius} to each side and {@code depth} further out. */
    public List<BlockPos> area() {

        Direction facing = getFacing();
        BlockPos first = worldPosition.relative(facing);
        BlockPos last = worldPosition.relative(facing, 1 + depth);
        int rx = facing.getAxis() == Direction.Axis.X ? 0 : radius;
        int ry = facing.getAxis() == Direction.Axis.Y ? 0 : radius;
        int rz = facing.getAxis() == Direction.Axis.Z ? 0 : radius;
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(first.offset(-rx, -ry, -rz), last.offset(rx, ry, rz))) {
            list.add(pos.immutable());
        }
        // Nearest first, so a deep area clears from the face outwards.
        list.sort(java.util.Comparator.comparingInt(p -> p.distManhattan(first)));
        return list;
    }

    /** 1.7.10 {@code breakBlock}, over the 1.12 area. */
    public void breakBlock() {

        for (BlockPos pos : area()) {
            breakBlock(pos);
        }
    }

    protected void breakBlock(BlockPos pos) {

        ServerLevel level = (ServerLevel) this.level;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return;
        }
        FluidState fluid = level.getFluidState(pos);
        if (fluid.isSource() && state.getBlock() instanceof BucketPickup pickup) {
            collectFluid(level, pos, state, fluid, pickup);
            return;
        }
        if (!fluid.isEmpty() && state.getCollisionShape(level, pos).isEmpty() && state.getMaterial().isReplaceable()) {
            return;
        }
        if (state.getDestroySpeed(level, pos) < 0) {
            return;
        }
        FakePlayer1710 player = fakePlayer();
        if (player == null) {
            return;
        }
        player.getInventory().clearContent();
        BlockEntity tile = level.getBlockEntity(pos);
        if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, tile)) {
            PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(level, player, pos, state, tile);
            return;
        }
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, tile, player, ItemStack.EMPTY));
        state.getBlock().playerWillDestroy(level, pos, state, player);
        level.levelEvent(2001, pos, Block.getId(state));
        if (!level.removeBlock(pos, false)) {
            return;
        }
        state.getBlock().destroy(level, pos, state);
        PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, state, tile);
        // CoFH Lib's breakBlock also took the items lying within two blocks (contents, attached blocks that popped off).
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2), e -> e.isAlive() && !e.getItem().isEmpty())) {
            drops.add(item.getItem().copy());
            item.discard();
        }
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                stuffedItems.add(drop);
            }
        }
        setChanged();
    }

    protected void collectFluid(ServerLevel level, BlockPos pos, BlockState state, FluidState fluid, BucketPickup pickup) {

        FluidStack stack = new FluidStack(fluid.getType(), FluidStack.BUCKET_VOLUME);
        for (Direction dir : Direction.values()) {
            if (dir == getFacing() || reconfigControl.getSideConfig(dir) != SIDE_OUTPUT) {
                continue;
            }
            IFluidHandler handler = FabricTransfer.getFluidHandler(level, worldPosition.relative(dir), dir.getOpposite());
            if (handler != null && handler.fill(stack, IFluidHandler.FluidAction.SIMULATE) == FluidStack.BUCKET_VOLUME) {
                if (!pickup.pickupBlock(level, pos, state).isEmpty()) {
                    handler.fill(stack, IFluidHandler.FluidAction.EXECUTE);
                }
                return;
            }
        }
    }

    /** 1.7.10 {@code outputBuffer}: everything that fits goes into the inventories on the output sides. */
    public void outputBuffer() {

        for (Direction dir : Direction.values()) {
            if (dir == getFacing() || reconfigControl.getSideConfig(dir) != SIDE_OUTPUT) {
                continue;
            }
            IItemHandler handler = FabricTransfer.getItemHandler(level, worldPosition.relative(dir), dir.getOpposite());
            if (handler == null) {
                continue;
            }
            LinkedList<ItemStack> left = new LinkedList<>();
            for (ItemStack stack : stuffedItems) {
                ItemStack rest = InventoryHelper.insertStackIntoInventory(handler, stack, false);
                if (!rest.isEmpty()) {
                    left.add(rest);
                }
            }
            stuffedItems = left;
        }
        setChanged();
    }

    @Override
    public void onReplaced(BlockState state, net.minecraft.world.level.Level worldIn, BlockPos pos, BlockState newState) {

        super.onReplaced(state, worldIn, pos, newState);
        // Port: the buffer drops with the block (1.7.10 lost it unless the block was dismantled with its NBT).
        for (ItemStack stack : stuffedItems) {
            cofh.lib.util.Utils.dropItemStackIntoWorldWithRandomness(stack, worldIn, pos);
        }
        stuffedItems.clear();
    }

    // region GUI
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerDevice1710(i, level, worldPosition, inventory, player);
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        stuffedItems.clear();
        ListTag list = nbt.getList("StuffedInv", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (!stack.isEmpty()) {
                stuffedItems.add(stack);
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        ListTag list = new ListTag();
        for (ItemStack stack : stuffedItems) {
            list.add(stack.save(new CompoundTag()));
        }
        nbt.put("StuffedInv", list);
    }
    // endregion

    // region CONFIG
    public static boolean requireDiamondPickaxe = false;

    /** 1.7.10 {@code [Device.Breaker]} options. */
    public static final cofh.core.config.IBaseConfig CONFIG = new cofh.core.config.IBaseConfig() {

        private java.util.function.Supplier<Boolean> diamond;

        @Override
        public void apply(cofh.lib.config.ConfigBuilder builder) {

            builder.push("Device").push("Breaker");
            diamond = builder.comment("If enabled, The Terrain Smasher will require a Diamond Pickaxe instead of an Invar Pickaxe.").define("Recipe.RequireDiamondPickaxe", false);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            requireDiamondPickaxe = diamond.get();
        }
    };
    // endregion

}
