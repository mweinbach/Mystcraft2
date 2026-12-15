package cofh.thermalexpansion.block.storage;

import cofh.core.config.IBaseConfig;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.gui.container.storage.ContainerStrongbox;
import cofh.thermalexpansion.init.TEConfig;
import cofh.thermalexpansion.init.TEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_HORIZONTAL;
import static net.minecraft.nbt.Tag.TAG_COMPOUND;

/**
 * Thermal Expansion 1.12's Strongbox ({@code TileStrongbox}): a securable chest of 18 / 36 / 54 / 72 / 90 slots by
 * level (CoFH Core's storage sizes, index 2 x (1 + level)), 9 more per Holding level up to 126, that keeps its contents
 * when broken and opens its lid while players look inside. Automation and comparators only reach a public strongbox.
 * The creative strongbox has one slot that hands out endless copies of what was put in it.
 */
public class TileStrongbox extends AugmentableBlockEntity implements ITickableTile {

    /** CoFH Core 1.12 {@code CoreProps.STORAGE_SIZE}. */
    public static final int[] STORAGE_SIZE = {1, 9, 18, 27, 36, 45, 54, 63, 72, 81, 90, 99, 108, 117, 126};
    public static final int MAX_SLOTS = 126;
    private static final int TIME_CONSTANT = 200;

    public static boolean enableCreative = true;
    public static boolean enableSecurity = true;
    public static boolean enableClassicRecipes = false;
    public static boolean enableUpgradeKitCrafting = false;

    /** Every slot a strongbox can have; only the first {@link #getContainerSize()} are in use. */
    protected final NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
    protected int holding;
    protected final int offset;

    /* CLIENT and SERVER: lid animation (1.12 ran it on both sides). */
    public float prevLidAngle;
    public float lidAngle;
    public int numUsingPlayers;

    protected final StrongboxContainer container = new StrongboxContainer();
    protected final StrongboxItemHandler handler = new StrongboxItemHandler();

    public TileStrongbox(BlockPos pos, BlockState state) {

        super(TEStorage.STRONGBOX_TILE.get(), pos, state);
        offset = MathHelper.RANDOM.nextInt(TIME_CONSTANT);
        updateAugmentState();
    }

    public static int storageIndex(int level, int holding, boolean creative) {

        if (creative) {
            return 0;
        }
        return Math.min(2 * (1 + MathHelper.clamp(level, 0, 4)) + holding, STORAGE_SIZE.length - 1);
    }

    public static int capacity(int level, int holding, boolean creative) {

        return STORAGE_SIZE[storageIndex(level, holding, creative)];
    }

    public int getStorageIndex() {

        return storageIndex(tier, holding, creativeTier);
    }

    public int getContainerSize() {

        return STORAGE_SIZE[getStorageIndex()];
    }

    public boolean hasHolding() {

        return holding > 0;
    }

    public Container getContainer() {

        return container;
    }

    public Direction getFacing() {

        return getBlockState().hasProperty(FACING_HORIZONTAL) ? getBlockState().getValue(FACING_HORIZONTAL) : Direction.SOUTH;
    }

    // region TIERS
    @Override
    public boolean isTierable() {

        return true;
    }

    @Override
    protected boolean tierCreativeAllowed() {

        return enableCreative;
    }

    @Override
    protected boolean tierClassicRecipes() {

        return enableClassicRecipes;
    }

    @Override
    protected void finalizeAttributes(Map<net.minecraft.world.item.enchantment.Enchantment, Integer> enchantmentMap) {

        super.finalizeAttributes(enchantmentMap);
        holding = enchantmentMap.getOrDefault(cofh.core.init.CoreEnchantments.HOLDING.get(), 0);
    }
    // endregion

    // region TICK
    @Override
    public void tick() {

        if (level == null) {
            return;
        }
        if (!level.isClientSide) {
            recountPlayers();
            if (numUsingPlayers > 0 && level.getGameTime() % 200 == 0) {
                level.blockEvent(worldPosition, getBlockState().getBlock(), 1, numUsingPlayers);
            }
        }
        prevLidAngle = lidAngle;
        lidAngle = (float) approachLinear(lidAngle, numUsingPlayers > 0 ? 1F : 0F, 0.1F);
        if (!level.isClientSide) {
            if (prevLidAngle >= 0.5 && lidAngle < 0.5) {
                level.playSound(null, worldPosition, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
            } else if (prevLidAngle == 0 && lidAngle > 0) {
                level.playSound(null, worldPosition, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
            }
        }
    }

    static double approachLinear(double a, double b, double max) {

        return a > b ? a - b < max ? b : a - max : b - a < max ? b : a + max;
    }

    /** 1.12 {@code getNumPlayers}: every 10 s, count the players within 5 blocks that have this box open. */
    protected void recountPlayers() {

        if (numUsingPlayers != 0 && (level.getGameTime() + offset) % TIME_CONSTANT == 0) {
            int count = 0;
            for (Player player : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(5))) {
                if (player.containerMenu instanceof ContainerStrongbox menu && menu.tile == this) {
                    ++count;
                }
            }
            numUsingPlayers = count;
        }
    }

    @Override
    public boolean triggerEvent(int id, int type) {

        if (id == 1) {
            numUsingPlayers = type;
            return true;
        }
        return super.triggerEvent(id, type);
    }

    public void openInventory(Player player) {

        if (player.isSpectator() || level == null) {
            return;
        }
        numUsingPlayers = Math.max(numUsingPlayers, 0) + 1;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, numUsingPlayers);
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    public void closeInventory(Player player) {

        if (player.isSpectator() || level == null) {
            return;
        }
        --numUsingPlayers;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, numUsingPlayers);
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    /** 1.12 {@code getRadianLidAngle}. */
    public double getRadianLidAngle(float f) {

        float angle = prevLidAngle + (lidAngle - prevLidAngle) * f;
        angle = 1.0F - angle;
        angle = 1.0F - angle * angle * angle;
        return angle * Math.PI * -0.5;
    }
    // endregion

    @Override
    public int getComparatorInputOverride() {

        return getAccess() == cofh.lib.api.control.ISecurable.AccessMode.PUBLIC ? AbstractContainerMenu.getRedstoneSignalFromContainer(container) : 0;
    }

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Override
    protected boolean keepItems() {

        return true;
    }

    /** 1.12 {@code IInventoryRetainer}: contents stay in the box (the item keeps them), nothing drops. */
    @Override
    public void onReplaced(BlockState state, Level worldIn, BlockPos pos, BlockState newState) {

    }

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        CompoundTag nbt = stack.getOrCreateTagElement("BlockEntityTag");
        writeItems(nbt);
        return super.createItemStackTag(stack);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerStrongbox(i, level, worldPosition, inventory, player);
    }

    // region NBT
    public static final String TAG_ITEMS = "Items";

    protected void writeItems(CompoundTag nbt) {

        ListTag list = new ListTag();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (!items.get(i).isEmpty()) {
                CompoundTag tag = new CompoundTag();
                tag.putShort("Slot", (short) i);
                items.get(i).save(tag);
                tag.putInt("Count", items.get(i).getCount());
                list.add(tag);
            }
        }
        nbt.put(TAG_ITEMS, list);
    }

    protected void readItems(CompoundTag nbt) {

        if (!nbt.contains(TAG_ITEMS)) {
            return;
        }
        java.util.Collections.fill(items, ItemStack.EMPTY);
        ListTag list = nbt.getList(TAG_ITEMS, TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            int slot = tag.getShort("Slot");
            if (slot >= 0 && slot < MAX_SLOTS) {
                ItemStack stack = ItemStack.of(tag);
                stack.setCount(tag.getInt("Count"));
                items.set(slot, stack);
            }
        }
    }

    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        readItems(nbt);
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        writeItems(nbt);
    }

    /** Clients only need the level, Holding and security for the lid and the screen, not the contents. */
    @Override
    public CompoundTag getUpdateTag() {

        CompoundTag tag = super.getUpdateTag();
        tag.remove(TAG_ITEMS);
        return tag;
    }
    // endregion

    // region CAPABILITIES
    @Override
    public IItemHandler getItemHandler(@Nullable Direction side) {

        return getAccess() == cofh.lib.api.control.ISecurable.AccessMode.PUBLIC ? handler : null;
    }

    /** The menu's view of the slots in use; a creative box gives copies and keeps a full stack (1.12 TileStrongbox). */
    protected class StrongboxContainer implements Container {

        @Override
        public int getContainerSize() {

            return TileStrongbox.this.getContainerSize();
        }

        @Override
        public boolean isEmpty() {

            for (int i = 0; i < getContainerSize(); i++) {
                if (!items.get(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {

            if (slot < 0 || slot >= getContainerSize()) {
                return ItemStack.EMPTY;
            }
            return creativeTier ? items.get(slot).copy() : items.get(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {

            if (slot < 0 || slot >= getContainerSize() || items.get(slot).isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (creativeTier) {
                return cofh.core.util.helpers.ItemHelper.cloneStack(items.get(slot), amount);
            }
            ItemStack ret = items.get(slot).split(amount);
            setChanged();
            return ret;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {

            if (creativeTier) {
                return getItem(slot);
            }
            ItemStack ret = items.get(slot);
            items.set(slot, ItemStack.EMPTY);
            return ret;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {

            if (slot < 0 || slot >= getContainerSize()) {
                return;
            }
            if (creativeTier) {
                if (stack.isEmpty()) {
                    return;
                }
                stack = stack.copy();
                stack.setCount(stack.getMaxStackSize());
            }
            items.set(slot, stack);
            setChanged();
        }

        @Override
        public void setChanged() {

            TileStrongbox.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {

            return !isRemoved() && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64 && canPlayerChange(player);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {

            return StorageHelper.canStore(stack);
        }

        @Override
        public void clearContent() {

            java.util.Collections.fill(items, ItemStack.EMPTY);
        }

    }

    /** Automation access to a public strongbox (1.12 {@code ISidedInventory} through Forge's wrapper). */
    protected class StrongboxItemHandler implements IItemHandler {

        @Override
        public int getSlots() {

            return getContainerSize();
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {

            return container.getItem(slot);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

            if (stack.isEmpty() || slot >= getSlots() || !StorageHelper.canStore(stack)) {
                return stack;
            }
            ItemStack cur = items.get(slot);
            if (creativeTier) {
                return stack;
            }
            int limit = Math.min(stack.getMaxStackSize(), 64);
            if (!cur.isEmpty() && !ItemStack.isSameItemSameTags(cur, stack)) {
                return stack;
            }
            int space = limit - cur.getCount();
            if (space <= 0) {
                return stack;
            }
            int move = Math.min(space, stack.getCount());
            if (!simulate) {
                if (cur.isEmpty()) {
                    items.set(slot, cofh.core.util.helpers.ItemHelper.cloneStack(stack, move));
                } else {
                    cur.grow(move);
                }
                setChanged();
            }
            return cofh.core.util.helpers.ItemHelper.cloneStack(stack, stack.getCount() - move);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {

            if (slot >= getSlots() || items.get(slot).isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack cur = items.get(slot);
            int move = Math.min(amount, cur.getCount());
            ItemStack ret = cofh.core.util.helpers.ItemHelper.cloneStack(cur, move);
            if (!simulate && !creativeTier) {
                cur.shrink(move);
                if (cur.isEmpty()) {
                    items.set(slot, ItemStack.EMPTY);
                }
                setChanged();
            }
            return ret;
        }

        @Override
        public int getSlotLimit(int slot) {

            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

            return StorageHelper.canStore(stack);
        }

    }
    // endregion

    // region CONFIG
    /** 1.12 {@code [Storage.Strongbox]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> creative;
        private Supplier<Boolean> security;
        private Supplier<Boolean> classic;
        private Supplier<Boolean> kitCrafting;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Storage").push("Strongbox");
            creative = builder.comment("If TRUE, Strongboxes may be turned into Creative versions using a Creative Conversion Kit.").define("Creative", true);
            security = builder.comment("If TRUE, Strongboxes are securable.").define("Securable", true);
            classic = builder.comment("If TRUE, 'Classic' Crafting is enabled - Non-Creative Upgrade Kits WILL NOT WORK in a Crafting Grid.").define("ClassicCrafting", false);
            kitCrafting = builder.comment("If TRUE, Strongboxes can be upgraded in a Crafting Grid using Kits. If Classic Crafting is enabled, only the Creative Conversion Kit may be used in this fashion.").define("UpgradeKitCrafting", false);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            enableCreative = creative.get();
            enableSecurity = security.get();
            enableClassicRecipes = classic.get();
            enableUpgradeKitCrafting = kitCrafting.get();
        }
    };

    static {
        TEConfig.addCondition("StrongboxClassicCrafting", () -> enableClassicRecipes);
    }
    // endregion

}
