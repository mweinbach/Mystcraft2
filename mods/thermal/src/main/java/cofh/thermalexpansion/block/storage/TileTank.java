package cofh.thermalexpansion.block.storage;

import cofh.core.config.IBaseConfig;
import cofh.core.network.packet.client.TileStatePacket;
import cofh.core.util.helpers.FluidHelper;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.client.model.ModelData;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.fluid.FluidStack;
import cofh.lib.fluid.FluidStorageCoFH;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.gui.container.storage.ContainerTank;
import cofh.thermalexpansion.init.TEConfig;
import cofh.thermalexpansion.init.TEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

import static cofh.lib.api.StorageGroup.ACCESSIBLE;
import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;
import static cofh.lib.transfer.IFluidHandler.FluidAction.SIMULATE;

/**
 * Thermal Expansion 1.12's Portable Tank ({@code TileTank}): one fluid, 20,000 mB x level scale (1, 4, 9, 16, 25) plus
 * half again per Holding level, auto-output (toggled with a wrench or the GUI) of up to 1,000 / 1,000 / 3,000 / 6,000 /
 * 10,000 mB/t into the block below, a lock that keeps the fluid type when emptied, and redstone control and security.
 * Tanks stacked on each other pass fluid that does not fit on to the tank above, and a tank placed on another tank
 * turns its auto-output on. A creative tank is an endless source of the fluid it was given.
 */
public class TileTank extends AugmentableBlockEntity implements ITickableTile.IServerTickable {

    public static int CAPACITY_BASE = 20000;
    public static final int[] SCALE = {1, 4, 9, 16, 25};
    /** 1.12 {@code TileAugmentableSecure.FLUID_TRANSFER}. */
    public static final int[] FLUID_TRANSFER = {1000, 1000, 3000, 6000, 10000};
    public static final int RENDER_LEVELS = 100;

    public static boolean enableCreative = true;
    public static boolean enableSecurity = true;
    public static boolean enableClassicRecipes = false;
    public static boolean enableUpgradeKitCrafting = false;

    protected final TankStorage tank = new TankStorage(CAPACITY_BASE);

    protected boolean autoOutput;
    protected boolean lock;
    protected boolean[] adjacentTanks = new boolean[2];
    protected boolean cached;
    protected int compareTracker;
    protected int displayLevel = -1;

    public TileTank(BlockPos pos, BlockState state) {

        super(TEStorage.TANK_TILE.get(), pos, state);
        tankInv.addTank(tank, ACCESSIBLE);
        initHandlers();
        updateAugmentState();
    }

    public static int capacity(int level, int holding) {

        int base = CAPACITY_BASE * SCALE[MathHelper.clamp(level, 0, 4)];
        return (int) Math.max(base + base * (double) holding / 2, 0);
    }

    public static int transfer(int level) {

        return FLUID_TRANSFER[MathHelper.clamp(level, 0, 4)];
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
    protected void resetAttributes() {

        super.resetAttributes();
        augmentNBT.putFloat(cofh.lib.util.constants.NBTTags.TAG_AUGMENT_BASE_MOD, SCALE[tier]);
        creativeTanks = creativeTier;
    }

    @Override
    protected void onTierChanged(int prevTier, boolean prevCreative) {

        super.onTierChanged(prevTier, prevCreative);
        displayLevel = -1;
        if (level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }
    // endregion

    @Override
    public void tickServer() {

        if (!cached) {
            // 1.12 checked its neighbours when placed and on every neighbour change; the first tick does the former.
            updateAdjacentHandlers(false);
            level.getChunkSource().getLightEngine().checkBlock(worldPosition);
            TileStatePacket.sendToClient(this);
        }
        if (redstoneControl.getState()) {
            transferFluid();
        }
        if (Utils.timeCheck()) {
            int curScale = tank.getAmount() > 0 ? 1 + getScaledFluidStored(14) : 0;
            if (curScale != compareTracker) {
                compareTracker = curScale;
                setChanged();
            }
        }
        if (Utils.timeCheckQuarter()) {
            updateRender();
        }
    }

    @Override
    public int getComparatorInputOverride() {

        return compareTracker;
    }

    @Override
    public int getLightValue() {

        return tank.isEmpty() ? 0 : FluidHelper.luminosity(tank.getFluidStack());
    }

    @Override
    public void neighborChanged(Block blockIn, BlockPos fromPos) {

        super.neighborChanged(blockIn, fromPos);
        updateAdjacentHandlers(true);
    }

    /** 1.12 {@code transferFluid}: push into the block below; a creative tank does not drain. */
    protected void transferFluid() {

        if (!autoOutput || tank.getAmount() <= 0) {
            return;
        }
        BlockEntity below = BlockHelper.getAdjacentTileEntity(this, Direction.DOWN);
        IFluidHandler handler = below == null ? null : FabricTransfer.getFluidHandler(below, Direction.UP);
        if (handler == null) {
            return;
        }
        int filled = handler.fill(new FluidStack(tank.getFluidStack(), Math.min(transfer(tier), tank.getAmount())), EXECUTE);
        if (filled > 0 && !creativeTier) {
            tank.drain(filled, EXECUTE);
        }
    }

    /** 1.12 {@code updateAdjacentHandlers}: a tank on another tank turns auto-output on while it is empty and unlocked. */
    protected void updateAdjacentHandlers(boolean packet) {

        if (level == null || level.isClientSide) {
            return;
        }
        boolean prevOutput = autoOutput;
        adjacentTanks[0] = BlockHelper.getAdjacentTileEntity(this, Direction.DOWN) instanceof TileTank;
        adjacentTanks[1] = BlockHelper.getAdjacentTileEntity(this, Direction.UP) instanceof TileTank;
        if (!lock && tank.isEmpty()) {
            autoOutput |= adjacentTanks[0];
        }
        if (packet && prevOutput != autoOutput) {
            TileStatePacket.sendToClient(this);
        }
        cached = true;
    }

    /** 1.12 {@code updateRender}: tell clients when the fluid surface moves to another of the 100 render levels. */
    protected void updateRender() {

        int cur = tank.getAmount() <= 0 ? 0 : (int) Math.max(1, tank.getAmount() / (float) tank.getCapacity() * (RENDER_LEVELS - 1));
        if (cur != displayLevel) {
            displayLevel = cur;
            level.getChunkSource().getLightEngine().checkBlock(worldPosition);
            TileStatePacket.sendToClient(this);
        }
    }

    public FluidStorageCoFH getTank() {

        return tank;
    }

    public FluidStack getTankFluid() {

        return tank.getFluidStack();
    }

    public int getScaledFluidStored(int scale) {

        return tank.isEmpty() ? 0 : (int) ((long) tank.getAmount() * scale / tank.getCapacity());
    }

    public boolean isLocked() {

        return lock;
    }

    /** 1.12 {@code setLocked}: a tank without a fluid cannot be locked; a locked tank keeps its fluid type when emptied. */
    public void setLocked(boolean lock) {

        Fluid type = !tank.isEmpty() ? tank.getFluidStack().getFluid() : tank.lockedFluid;
        CompoundTag typeTag = !tank.isEmpty() ? tank.getFluidStack().getTag() : tank.lockedTag;
        if (type == Fluids.EMPTY) {
            lock = false;
        }
        this.lock = lock;
        tank.lockedFluid = lock ? type : Fluids.EMPTY;
        tank.lockedTag = lock && typeTag != null ? typeTag.copy() : null;
        markChunkUnsaved();
        if (level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }

    public boolean getTransferOut() {

        return autoOutput;
    }

    public void setTransferOut(boolean output) {

        autoOutput = output;
        markChunkUnsaved();
        if (level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }

    /** Client copy only (the GUI sets it around a config packet, as 1.12's toggleLock did). */
    public void setClientConfig(boolean output, boolean lock) {

        this.autoOutput = output;
        this.lock = lock;
    }

    /** The screen opens only from {@link BlockTank} (empty hand), never as the fallback of other right clicks. */
    @Override
    public boolean canOpenGui() {

        return false;
    }

    @Override
    protected boolean keepFluids() {

        return true;
    }

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        CompoundTag nbt = stack.getOrCreateTagElement("BlockEntityTag");
        writeLock(nbt);
        nbt.putBoolean(TAG_OUTPUT, autoOutput);
        return super.createItemStackTag(stack);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerTank(i, level, worldPosition, inventory, player);
    }

    // region NBT
    public static final String TAG_LOCK = "Lock";
    public static final String TAG_OUTPUT = "EnableOut";

    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        autoOutput = nbt.getBoolean(TAG_OUTPUT);
        lock = nbt.getBoolean(TAG_LOCK);
        Fluid type = nbt.contains(TAG_LOCKED_FLUID) ? Registry.FLUID.get(new ResourceLocation(nbt.getString(TAG_LOCKED_FLUID))) : tank.getFluidStack().getFluid();
        if (type == Fluids.EMPTY) {
            lock = false;
        }
        tank.lockedFluid = lock ? type : Fluids.EMPTY;
        tank.lockedTag = lock ? (nbt.contains(TAG_LOCKED_TAG) ? nbt.getCompound(TAG_LOCKED_TAG) : tank.getFluidStack().getTag()) : null;
    }

    public static final String TAG_LOCKED_FLUID = "LockedFluid";
    public static final String TAG_LOCKED_TAG = "LockedTag";

    protected void writeLock(CompoundTag nbt) {

        nbt.putBoolean(TAG_LOCK, lock);
        if (lock && tank.lockedFluid != Fluids.EMPTY) {
            nbt.putString(TAG_LOCKED_FLUID, Registry.FLUID.getKey(tank.lockedFluid).toString());
            if (tank.lockedTag != null) {
                nbt.put(TAG_LOCKED_TAG, tank.lockedTag.copy());
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean(TAG_OUTPUT, autoOutput);
        writeLock(nbt);
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeBoolean(autoOutput);
        buffer.writeBoolean(lock);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        setTransferOut(buffer.readBoolean());
        setLocked(buffer.readBoolean());
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(autoOutput);
        buffer.writeBoolean(lock);
        buffer.writeInt(tank.getCapacity());
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        autoOutput = buffer.readBoolean();
        lock = buffer.readBoolean();
        tank.setCapacity(buffer.readInt());
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeByte(tier);
        buffer.writeBoolean(creativeTier);
        buffer.writeBoolean(autoOutput);
        buffer.writeBoolean(lock);
        buffer.writeInt(tank.getCapacity());
        tank.getFluidStack().writeToPacket(buffer);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        tier = buffer.readByte();
        creativeTier = buffer.readBoolean();
        autoOutput = buffer.readBoolean();
        lock = buffer.readBoolean();
        tank.setCapacity(buffer.readInt());
        tank.setFluidStack(FluidStack.readFromPacket(buffer));
        ModelData.requestRefresh(this);
        if (level != null) {
            level.getChunkSource().getLightEngine().checkBlock(worldPosition);
        }
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {

        super.onDataPacket(net, pkt);
        if (level != null) {
            level.getChunkSource().getLightEngine().checkBlock(worldPosition);
            ModelData.requestRefresh(this);
        }
    }
    // endregion

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(LegacyModelProps.TIER, creativeTier ? 5 : tier)
                .with(StorageModelProps.TANK, new StorageModelProps.TankState(tank.getFluidStack().copy(), tank.getCapacity(), autoOutput, lock, creativeTier))
                .build();
    }

    // region CAPABILITIES
    protected final IFluidHandler[] sidedHandlers = new IFluidHandler[7];

    @Override
    protected IFluidHandler getFluidHandlerCapability(@Nullable Direction side) {

        int i = side == null ? 6 : side.get3DDataValue();
        if (sidedHandlers[i] == null) {
            sidedHandlers[i] = new SidedHandler(side);
        }
        return sidedHandlers[i];
    }

    /** 1.12 {@code TileTank#getCapability}: fill from below is refused while auto-output is on, surplus goes up. */
    protected class SidedHandler implements IFluidHandler {

        @Nullable
        final Direction from;

        SidedHandler(@Nullable Direction from) {

            this.from = from;
        }

        @Override
        public int getTanks() {

            return 1;
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int t) {

            return tank.getFluidStack();
        }

        @Override
        public int getTankCapacity(int t) {

            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int t, @Nonnull FluidStack stack) {

            return tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            if (resource.isEmpty() || from == Direction.DOWN && !adjacentTanks[0] && autoOutput) {
                return 0;
            }
            if (creativeTier) {
                // 1.12: a creative tank takes the fluid type it is offered (and keeps it full), consuming nothing.
                if (!resource.isFluidEqual(tank.getFluidStack()) && action.execute() && tank.isFluidValid(resource)) {
                    tank.setFluidStack(new FluidStack(resource, tank.getCapacity()));
                    TileStatePacket.sendToClient(TileTank.this);
                }
                return 0;
            }
            int amount = tank.fill(resource, action);
            if (adjacentTanks[1] && from != Direction.UP && amount != resource.getAmount()) {
                BlockEntity above = BlockHelper.getAdjacentTileEntity(TileTank.this, Direction.UP);
                if (above instanceof TileTank upper) {
                    amount += upper.getFluidHandlerCapability(Direction.DOWN).fill(new FluidStack(resource, resource.getAmount() - amount), action);
                }
            }
            return amount;
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            if (creativeTier) {
                return resource.isFluidEqual(tank.getFluidStack()) ? resource.copy() : FluidStack.EMPTY;
            }
            return tank.drain(resource, action);
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            if (creativeTier) {
                return tank.isEmpty() ? FluidStack.EMPTY : new FluidStack(tank.getFluidStack(), maxDrain);
            }
            return tank.drain(maxDrain, action);
        }

    }

    /** 1.12 {@code FluidTankCore} with its lock: a locked tank only accepts its fluid. */
    public static class TankStorage extends FluidStorageCoFH {

        public Fluid lockedFluid = Fluids.EMPTY;
        @Nullable
        public CompoundTag lockedTag;

        public TankStorage(int capacity) {

            super(capacity);
        }

        @Override
        public boolean isFluidValid(@Nonnull FluidStack stack) {

            if (lockedFluid != Fluids.EMPTY && (stack.getFluid() != lockedFluid || !java.util.Objects.equals(stack.getTag(), lockedTag))) {
                return false;
            }
            return super.isFluidValid(stack);
        }

        public boolean simulateFits(FluidStack stack) {

            return fill(stack, SIMULATE) > 0;
        }

    }
    // endregion

    // region CONFIG
    /** 1.12 {@code [Storage.Tank]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> creative;
        private Supplier<Boolean> security;
        private Supplier<Boolean> classic;
        private Supplier<Boolean> kitCrafting;
        private Supplier<Integer> capacity;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Storage").push("Tank");
            creative = builder.comment("If TRUE, Tanks may be turned into Creative versions using a Creative Conversion Kit.").define("Creative", true);
            security = builder.comment("If TRUE, Tanks are securable.").define("Securable", true);
            classic = builder.comment("If TRUE, 'Classic' Crafting is enabled - Non-Creative Upgrade Kits WILL NOT WORK in a Crafting Grid.").define("ClassicCrafting", false);
            kitCrafting = builder.comment("If TRUE, Tanks can be upgraded in a Crafting Grid using Kits. If Classic Crafting is enabled, only the Creative Conversion Kit may be used in this fashion.").define("UpgradeKitCrafting", false);
            capacity = builder.comment("Adjust this value to change the amount of Fluid (in mB) stored by a Basic Tank. This base value will scale with block level.").defineInRange("BaseCapacity", 20000, 2000, 1000000);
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
        TEConfig.addCondition("TankClassicCrafting", () -> enableClassicRecipes);
    }
    // endregion

}
