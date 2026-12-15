package cofh.thermalexpansion.block.device;

import cofh.core.util.helpers.FluidHelper;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.fluid.FluidStack;
import cofh.lib.fluid.FluidStorageCoFH;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.gui.container.device.ContainerFluidBuffer;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static cofh.lib.api.StorageGroup.INTERNAL;
import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;
import static cofh.lib.transfer.IFluidHandler.FluidAction.SIMULATE;

/**
 * Thermal Expansion 1.12's {@code TileFluidBuffer} (Fluid Allocator): three 8,000 mB tanks, filled in order and drained
 * from the last; when enabled, every 8 ticks it pushes up to {@code amountOutput} mB (default 1,000, 0-8,000) to each
 * output side and pulls up to {@code amountInput} mB from each input side, round-robin. Other blocks fill and drain it
 * through its sides by the same per-operation limits. Each tank can be locked to its fluid.
 */
public class TileFluidBuffer extends TileDeviceBase {

    public static final String TYPE = "fluid_buffer";
    public static final int CAPACITY = 8000;

    public int amountInput = 1000;
    public int amountOutput = 1000;
    /** Client side: lock states to send with the next config packet (the GUI's lock buttons). */
    public boolean[] lockRequest;

    protected final FluidStorageCoFH[] tanks = new FluidStorageCoFH[3];
    /** The fluid each tank is locked to, or empty (1.12 {@code FluidTankCore#setLocked}). */
    protected final FluidStack[] lockedFluids = {FluidStack.EMPTY, FluidStack.EMPTY, FluidStack.EMPTY};

    public TileFluidBuffer(BlockPos pos, BlockState state) {

        super(TEDevices.FLUID_BUFFER_TILE.get(), pos, state, sides(2, 1, 1, 1, 1, 1));

        for (int i = 0; i < tanks.length; ++i) {
            int index = i;
            tanks[i] = new FluidStorageCoFH(CAPACITY, fluid -> lockedFluids[index].isEmpty() || lockedFluids[index].isFluidEqual(fluid));
            // Internal: the buffer exposes its own handler with the 1.12 fill order and amount limits.
            tankInv.addTank(tanks[i], INTERNAL);
        }
        initHandlers();
    }

    public FluidStorageCoFH getBufferTank(int tank) {

        return tanks[tank % tanks.length];
    }

    public boolean isLocked(int tank) {

        return !lockedFluids[tank].isEmpty();
    }

    public FluidStack getLockedFluid(int tank) {

        return lockedFluids[tank];
    }

    /** Locks the tank to its current fluid, or unlocks it (server side). */
    public void setLocked(int tank, boolean lock) {

        if (lock && !tanks[tank].isEmpty()) {
            lockedFluids[tank] = new FluidStack(tanks[tank].getFluidStack(), 1000);
        } else if (!lock) {
            lockedFluids[tank] = FluidStack.EMPTY;
        }
        setChanged();
    }

    @Override
    public void tickServer() {

        if (isActive) {
            if (timeCheck(TIME_CONSTANT_QUARTER)) {
                transferOutput();
                transferInput();
            }
            if (!redstoneEnabled()) {
                setActive(false);
            }
        } else if (redstoneEnabled()) {
            setActive(true);
        }
    }

    @Override
    protected void transferInput() {

        if (!transferControl.getTransferIn() || amountInput <= 0) {
            return;
        }
        for (int i = inputTracker + 1; i <= inputTracker + 6; ++i) {
            int side = i % 6;
            if (!isSideInput(side)) {
                continue;
            }
            Direction dir = Direction.from3DDataValue(side);
            BlockEntity adjTile = BlockHelper.getAdjacentTileEntity(this, dir);
            IFluidHandler handler = adjTile == null ? null : FluidHelper.getFluidHandlerCap(adjTile, dir.getOpposite());
            if (handler == null || handler == IFluidHandler.EMPTY) {
                continue;
            }
            FluidStack input = handler.drain(amountInput, SIMULATE);
            if (input.isEmpty()) {
                continue;
            }
            for (FluidStorageCoFH tank : tanks) {
                if (tank.getSpace() > 0) {
                    int toFill = tank.fill(input, EXECUTE);
                    if (toFill > 0) {
                        handler.drain(new FluidStack(input, toFill), EXECUTE);
                        inputTracker = side;
                        break;
                    }
                }
            }
        }
    }

    @Override
    protected void transferOutput() {

        if (!transferControl.getTransferOut() || amountOutput <= 0) {
            return;
        }
        for (int i = outputTracker + 1; i <= outputTracker + 6; ++i) {
            int side = i % 6;
            if (!isSideOutput(side)) {
                continue;
            }
            for (int j = tanks.length - 1; j >= 0; --j) {
                if (tanks[j].getAmount() > 0 && FluidHelper.insertIntoAdjacent(this, tanks[j], amountOutput, Direction.from3DDataValue(side))) {
                    outputTracker = side;
                    break;
                }
            }
        }
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerFluidBuffer(i, level, worldPosition, inventory, player);
    }

    // region CAPABILITIES
    protected static boolean allowInsertion(SideConfig config) {

        return config.isInput() || config == SideConfig.SIDE_ACCESSIBLE;
    }

    protected static boolean allowExtraction(SideConfig config) {

        return config.isOutput() || config == SideConfig.SIDE_ACCESSIBLE;
    }

    @Override
    public IFluidHandler getFluidHandler(@Nullable Direction side) {

        return new BufferHandler(side);
    }

    @Override
    protected IFluidHandler getFluidHandlerCapability(@Nullable Direction side) {

        return new BufferHandler(side);
    }

    /** 1.12 {@code TileFluidBuffer#getCapability}: per-side insertion/extraction rules and amount limits. */
    protected class BufferHandler implements IFluidHandler {

        @Nullable
        private final Direction side;

        BufferHandler(@Nullable Direction side) {

            this.side = side;
        }

        private boolean canFill() {

            return side == null || allowInsertion(reconfigControl.getSideConfig(side));
        }

        private boolean canDrain() {

            return side == null || allowExtraction(reconfigControl.getSideConfig(side));
        }

        @Override
        public int getTanks() {

            return tanks.length;
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {

            return tanks[tank].getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) {

            return tanks[tank].getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {

            return tanks[tank].isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            if (!canFill() || resource.isEmpty()) {
                return 0;
            }
            for (int j = 0; j < tanks.length && tanks[j].getSpace() > 0; ++j) {
                int toFill = tanks[j].fill(new FluidStack(resource, Math.min(resource.getAmount(), amountInput)), action);
                if (toFill > 0) {
                    return toFill;
                }
            }
            return 0;
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            if (!canDrain() || resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            for (int j = tanks.length - 1; j >= 0; --j) {
                if (tanks[j].getAmount() <= 0) {
                    continue;
                }
                return tanks[j].drain(new FluidStack(resource, Math.min(resource.getAmount(), amountOutput)), action);
            }
            return FluidStack.EMPTY;
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            if (!canDrain() || maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            for (int j = tanks.length - 1; j >= 0; --j) {
                if (tanks[j].getAmount() <= 0) {
                    continue;
                }
                return tanks[j].drain(Math.min(maxDrain, amountOutput), action);
            }
            return FluidStack.EMPTY;
        }

    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeInt(MathHelper.clamp(amountInput, 0, CAPACITY));
        buffer.writeInt(MathHelper.clamp(amountOutput, 0, CAPACITY));
        for (int i = 0; i < tanks.length; ++i) {
            buffer.writeBoolean(lockRequest != null ? lockRequest[i] : isLocked(i));
        }
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        amountInput = MathHelper.clamp(buffer.readInt(), 0, CAPACITY);
        amountOutput = MathHelper.clamp(buffer.readInt(), 0, CAPACITY);
        for (int i = 0; i < tanks.length; ++i) {
            boolean lock = buffer.readBoolean();
            if (lock != isLocked(i)) {
                setLocked(i, lock);
            }
        }
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeInt(amountInput);
        buffer.writeInt(amountOutput);
        for (FluidStack locked : lockedFluids) {
            locked.writeToPacket(buffer);
        }
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        amountInput = buffer.readInt();
        amountOutput = buffer.readInt();
        for (int i = 0; i < lockedFluids.length; ++i) {
            lockedFluids[i] = FluidStack.readFromPacket(buffer);
        }
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        amountInput = MathHelper.clamp(nbt.contains("AmountIn") ? nbt.getInt("AmountIn") : 1000, 0, CAPACITY);
        amountOutput = MathHelper.clamp(nbt.contains("AmountOut") ? nbt.getInt("AmountOut") : 1000, 0, CAPACITY);
        for (int i = 0; i < lockedFluids.length; ++i) {
            lockedFluids[i] = nbt.contains("Lock" + i) ? FluidStack.loadFluidStackFromNBT(nbt.getCompound("Lock" + i)) : FluidStack.EMPTY;
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putInt("AmountIn", amountInput);
        nbt.putInt("AmountOut", amountOutput);
        for (int i = 0; i < lockedFluids.length; ++i) {
            if (!lockedFluids[i].isEmpty()) {
                nbt.put("Lock" + i, lockedFluids[i].writeToNBT(new CompoundTag()));
            }
        }
    }
    // endregion

}
