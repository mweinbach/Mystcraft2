package cofh.thermalexpansion.block.storage;

import cofh.core.config.IBaseConfig;
import cofh.core.network.packet.client.TileStatePacket;
import cofh.lib.client.model.ModelData;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.init.TEConfig;
import cofh.thermalexpansion.init.TEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_HORIZONTAL;

/**
 * Thermal Expansion 1.12's Cache ({@code TileCache}): one item type, 20,000 items x level scale (1, 4, 9, 16, 25) plus
 * half again per Holding level, shown on its front face with a fill meter, and a lock that keeps the item type when it
 * is emptied. Automation sees one slot; extraction gives at most a stack at a time. A creative cache holds a full
 * stock of the item it was given and never runs out. Finished by the port from 1.12's unused {@code GuiCache} and its
 * "Cache Size Limiting" TODOs: a screen with the lock and a limit on how many items the cache accepts, and the
 * Securable option.
 */
public class TileCache extends AugmentableBlockEntity {

    public static int CAPACITY_BASE = 20000;
    public static final int[] SCALE = {1, 4, 9, 16, 25};

    public static boolean enableCreative = true;
    public static boolean enableSecurity = true;
    public static boolean enableClassicRecipes = false;
    public static boolean enableUpgradeKitCrafting = false;

    public static final String TAG_ITEM = "Item";
    public static final String TAG_COUNT = "StoredCount";
    public static final String TAG_LOCK = "Lock";
    public static final String TAG_LIMIT = "CapacityLimit";

    protected final CacheItemHandler handler = new CacheItemHandler(this);
    protected boolean lock;
    /** Finished by the port (1.12 "Cache Size Limiting" TODO): the most items the cache accepts, -1 for its capacity. */
    protected int limit = -1;
    protected int compareTracker;
    protected int meterTracker;

    public TileCache(BlockPos pos, BlockState state) {

        super(TEStorage.CACHE_TILE.get(), pos, state);
        updateAugmentState();
    }

    public static int capacity(int level, int holding) {

        int base = CAPACITY_BASE * SCALE[MathHelper.clamp(level, 0, 4)];
        return (int) Math.max(base + base * (double) holding / 2, 0);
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
    protected void finalizeAttributes(java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Integer> enchantmentMap) {

        super.finalizeAttributes(enchantmentMap);
        handler.capacity = capacity(tier, enchantmentMap.getOrDefault(cofh.core.init.CoreEnchantments.HOLDING.get(), 0));
    }

    public int getLimit() {

        return limit < 0 ? handler.capacity : Math.min(limit, handler.capacity);
    }

    public void setLimit(int limit) {

        this.limit = limit >= handler.capacity ? -1 : Math.max(0, limit);
        markChunkUnsaved();
    }

    @Override
    protected void onTierChanged(int prevTier, boolean prevCreative) {

        int prevCapacity = handler.capacity;
        super.onTierChanged(prevTier, prevCreative);
        if (limit >= 0 && prevCapacity > 0) {
            // 1.12's commented-out size limiting kept the limit's share of the capacity when the level changed.
            limit = MathHelper.round((long) limit * handler.capacity / (double) prevCapacity);
        }
        if (creativeTier && !handler.storedInstance.isEmpty()) {
            handler.setItem(handler.storedInstance, handler.capacity);
        }
        updateTrackers();
        if (level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }
    // endregion

    public Direction getFacing() {

        return getBlockState().hasProperty(FACING_HORIZONTAL) ? getBlockState().getValue(FACING_HORIZONTAL) : Direction.NORTH;
    }

    public CacheItemHandler getHandler() {

        return handler;
    }

    public ItemStack getStoredInstance() {

        return handler.storedInstance;
    }

    public int getStoredCount() {

        return handler.count;
    }

    public int getCapacity() {

        return handler.capacity;
    }

    public boolean isLocked() {

        return lock;
    }

    /** 1.12 {@code setLocked}: an empty cache cannot be locked. */
    public void setLocked(boolean lock) {

        if (handler.storedInstance.isEmpty()) {
            lock = false;
        }
        this.lock = lock;
        if (!lock && handler.count <= 0) {
            handler.setItem(ItemStack.EMPTY, 0);
        }
        markChunkUnsaved();
        if (level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }

    public int getScaledItemsStored(int scale) {

        return handler.capacity <= 0 ? 0 : MathHelper.round((double) handler.count * scale / handler.capacity);
    }

    /** 1.12 {@code TileCache#insertItem}: a creative cache takes the item type it is given, consuming nothing. */
    public ItemStack insertItem(ItemStack stack, boolean simulate) {

        if (creativeTier) {
            if (!stack.isEmpty() && !simulate) {
                handler.setItem(stack, handler.capacity);
                TileStatePacket.sendToClient(this);
            }
            return stack;
        }
        return handler.insertItem(0, stack, simulate);
    }

    public ItemStack extractItem(int maxExtract, boolean simulate) {

        return handler.extractItem(0, maxExtract, simulate);
    }

    /** 1.12 {@code updateTrackers}: comparator output and the front meter (sent to clients when it changes). */
    protected void updateTrackers() {

        int curScale = handler.count > 0 ? 1 + getScaledItemsStored(14) : 0;
        if (compareTracker != curScale) {
            compareTracker = curScale;
            if (level != null) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
        curScale = handler.count > 0 ? 1 + Math.min(getScaledItemsStored(8), 7) : 0;
        if (meterTracker != curScale) {
            meterTracker = curScale;
            if (level != null && !level.isClientSide) {
                TileStatePacket.sendToClient(this);
            }
        }
    }

    protected void onContentsChanged(boolean typeChanged) {

        updateTrackers();
        markChunkUnsaved();
        if (typeChanged && level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }

    @Override
    public int getComparatorInputOverride() {

        return compareTracker;
    }

    /** The screen opens only from {@link BlockCache} (empty hand on a side other than the front). */
    @Override
    public boolean canOpenGui() {

        return false;
    }

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new cofh.thermalexpansion.gui.container.storage.ContainerCache(i, level, worldPosition, inventory, player);
    }

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        CompoundTag nbt = stack.getOrCreateTagElement("BlockEntityTag");
        handler.write(nbt);
        nbt.putBoolean(TAG_LOCK, lock);
        if (limit >= 0) {
            nbt.putInt(TAG_LIMIT, limit);
        }
        return super.createItemStackTag(stack);
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        limit = nbt.contains(TAG_LIMIT) ? nbt.getInt(TAG_LIMIT) : -1;
        super.load(nbt);
        handler.read(nbt);
        lock = nbt.getBoolean(TAG_LOCK) && !handler.storedInstance.isEmpty();
        meterTracker = handler.count > 0 ? 1 + Math.min(getScaledItemsStored(8), 7) : 0;
        compareTracker = handler.count > 0 ? 1 + getScaledItemsStored(14) : 0;
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        handler.write(nbt);
        nbt.putBoolean(TAG_LOCK, lock);
        if (limit >= 0) {
            nbt.putInt(TAG_LIMIT, limit);
        }
    }

    // CONFIG (client -> server): lock and limit from the screen.
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeBoolean(lock);
        buffer.writeInt(limit);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        setLocked(buffer.readBoolean());
        setLimit(buffer.readInt());
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(lock);
        buffer.writeInt(limit);
        buffer.writeInt(handler.capacity);
        buffer.writeItem(handler.storedInstance);
        buffer.writeInt(handler.count);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        lock = buffer.readBoolean();
        limit = buffer.readInt();
        handler.capacity = buffer.readInt();
        ItemStack item = buffer.readItem();
        handler.storedInstance = item.isEmpty() ? ItemStack.EMPTY : cofh.core.util.helpers.ItemHelper.cloneStack(item, 1);
        handler.count = buffer.readInt();
    }

    /** Client copy only (the screen sets it around a config packet). */
    public void setClientConfig(boolean lock, int limit) {

        this.lock = lock;
        this.limit = limit;
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeByte(tier);
        buffer.writeBoolean(creativeTier);
        buffer.writeBoolean(lock);
        buffer.writeItem(handler.storedInstance);
        buffer.writeInt(handler.count);
        buffer.writeInt(handler.capacity);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        tier = buffer.readByte();
        creativeTier = buffer.readBoolean();
        lock = buffer.readBoolean();
        ItemStack item = buffer.readItem();
        int count = buffer.readInt();
        handler.capacity = buffer.readInt();
        handler.storedInstance = item.isEmpty() ? ItemStack.EMPTY : cofh.core.util.helpers.ItemHelper.cloneStack(item, 1);
        handler.count = count;
        meterTracker = count > 0 ? 1 + Math.min(getScaledItemsStored(8), 7) : 0;
        ModelData.requestRefresh(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {

        super.onDataPacket(net, pkt);
        if (level != null) {
            ModelData.requestRefresh(this);
        }
    }
    // endregion

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(LegacyModelProps.TIER, creativeTier ? 5 : tier)
                .with(StorageModelProps.CACHE, new StorageModelProps.CacheState(getFacing(), creativeTier ? 9 : MathHelper.clamp(handler.count > 0 ? 1 + getScaledItemsStored(8) : 0, 0, 8), creativeTier))
                .build();
    }

    // region CAPABILITIES
    @Override
    public IItemHandler getItemHandler(@Nullable Direction side) {

        return handler;
    }

    /** 1.12 {@code TileCache.CacheItemHandler}. */
    public static class CacheItemHandler implements IItemHandler {

        protected final TileCache tile;
        protected ItemStack storedInstance = ItemStack.EMPTY;
        protected int count;
        protected int capacity;

        CacheItemHandler(TileCache tile) {

            this.tile = tile;
            this.capacity = capacity(0, 0);
        }

        public void read(CompoundTag nbt) {

            storedInstance = ItemStack.EMPTY;
            count = 0;
            if (nbt.contains(TAG_ITEM)) {
                ItemStack stack = ItemStack.of(nbt.getCompound(TAG_ITEM));
                if (!stack.isEmpty()) {
                    storedInstance = cofh.core.util.helpers.ItemHelper.cloneStack(stack, 1);
                    count = nbt.getInt(TAG_COUNT);
                }
            }
        }

        public CompoundTag write(CompoundTag nbt) {

            if (storedInstance.isEmpty()) {
                nbt.remove(TAG_ITEM);
                nbt.remove(TAG_COUNT);
            } else {
                nbt.put(TAG_ITEM, storedInstance.save(new CompoundTag()));
                nbt.putInt(TAG_COUNT, count);
            }
            return nbt;
        }

        public void setItem(ItemStack stack, int count) {

            boolean typeChanged = !ItemStack.isSameItemSameTags(stack, storedInstance);
            this.storedInstance = stack.isEmpty() ? ItemStack.EMPTY : cofh.core.util.helpers.ItemHelper.cloneStack(stack, 1);
            this.count = stack.isEmpty() ? 0 : count;
            tile.onContentsChanged(typeChanged);
        }

        public int getSpace() {

            return Math.max(tile.getLimit() - count, 0);
        }

        @Override
        public int getSlots() {

            return 1;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {

            return storedInstance.isEmpty() || count <= 0 ? ItemStack.EMPTY : cofh.core.util.helpers.ItemHelper.cloneStack(storedInstance, count);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

            if (stack.isEmpty()) {
                return stack;
            }
            int toInsert = Math.min(stack.getCount(), getSpace());
            ItemStack ret = cofh.core.util.helpers.ItemHelper.cloneStack(stack, stack.getCount() - toInsert);
            if (storedInstance.isEmpty()) {
                if (!simulate) {
                    setItem(stack, toInsert);
                }
                return ret;
            }
            if (!ItemStack.isSameItemSameTags(stack, storedInstance)) {
                return stack;
            }
            if (!simulate && toInsert > 0) {
                count += toInsert;
                tile.onContentsChanged(false);
            }
            return ret;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {

            if (storedInstance.isEmpty() || count <= 0) {
                return ItemStack.EMPTY;
            }
            int toExtract = Math.min(Math.min(amount, storedInstance.getMaxStackSize()), count);
            ItemStack ret = cofh.core.util.helpers.ItemHelper.cloneStack(storedInstance, toExtract);
            if (!simulate && !tile.creativeTier) {
                count -= toExtract;
                if (count <= 0 && !tile.lock) {
                    setItem(ItemStack.EMPTY, 0);
                } else {
                    tile.onContentsChanged(false);
                }
            }
            return ret;
        }

        @Override
        public int getSlotLimit(int slot) {

            return capacity;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

            return storedInstance.isEmpty() || ItemStack.isSameItemSameTags(stack, storedInstance);
        }

    }
    // endregion

    // region CONFIG
    /** 1.12 {@code [Storage.Cache]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> creative;
        private Supplier<Boolean> security;
        private Supplier<Boolean> classic;
        private Supplier<Boolean> kitCrafting;
        private Supplier<Integer> capacity;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Storage").push("Cache");
            creative = builder.comment("If TRUE, Caches may be turned into Creative versions using a Creative Conversion Kit.").define("Creative", true);
            security = builder.comment("If TRUE, Caches are securable. (Commented out in 1.12; finished by the port.)").define("Securable", true);
            classic = builder.comment("If TRUE, 'Classic' Crafting is enabled - Non-Creative Upgrade Kits WILL NOT WORK in a Crafting Grid.").define("ClassicCrafting", false);
            kitCrafting = builder.comment("If TRUE, Caches can be upgraded in a Crafting Grid using Kits. If Classic Crafting is enabled, only the Creative Conversion Kit may be used in this fashion.").define("UpgradeKitCrafting", false);
            capacity = builder.comment("Adjust this value to change the amount of Items stored by a Basic Cache. This base value will scale with block level.").defineInRange("BaseCapacity", 20000, 500, 500000);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            enableCreative = creative.get();
            enableSecurity = security.get();
            enableClassicRecipes = classic.get();
            enableUpgradeKitCrafting = kitCrafting.get();
            CAPACITY_BASE = capacity.get();
        }
    };

    static {
        TEConfig.addCondition("CacheClassicCrafting", () -> enableClassicRecipes);
    }
    // endregion

}
