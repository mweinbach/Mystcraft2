package cofh.thermalexpansion.block.device;

import cofh.lib.api.block.entity.IAccelerable;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.fluid.FluidStack;
import cofh.lib.fluid.FluidStorageCoFH;
import cofh.lib.util.helpers.BlockHelper;
import cofh.thermalexpansion.gui.container.device.ContainerHeatSink;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.util.managers.device.CoolantManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;

import static cofh.lib.api.StorageGroup.INPUT;
import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;

/**
 * Thermal Expansion 1.12's {@code TileHeatSink} (Thermal Mediator): a 4,000 mB coolant tank. While enabled it draws
 * 100 mB of coolant at a time into a pool of cooling RF (Water 25,000 RF, Gelid Cryotheum 300,000 RF per 100 mB), and
 * each tick, with the coolant's factor as percent chance (Water 20, Cryotheum 60), runs every adjacent accelerable block
 * (Thermal machines and dynamos) for one extra process tick, spending 5 cooling RF for each RF that tick used. Its
 * sides only take coolant in (1.12 side types None and Input).
 */
public class TileHeatSink extends TileDeviceBase {

    public static final String TYPE = "heat_sink";
    public static final int CAPACITY = 4000;
    public static final int FLUID_AMOUNT = 100;
    public static final int USE_FACTOR = 5;

    protected final FluidStorageCoFH tank = new FluidStorageCoFH(CAPACITY, fluid -> CoolantManager.isValidCoolant(fluid.getFluid()));
    protected final IAccelerable[] accelerables = new IAccelerable[6];
    protected boolean cached;

    protected FluidStack coolantFluid = new FluidStack(Fluids.WATER, 1000);
    protected int coolantRF;
    protected int coolantFactor = CoolantManager.WATER_FACTOR;

    public TileHeatSink(BlockPos pos, BlockState state) {

        super(TEDevices.HEAT_SINK_TILE.get(), pos, state, sides(0, 1, 1, 1, 1, 1));
        // 1.12: no auto-input or auto-output (TabConfiguration without transfer toggles).
        transferControl.setEnabled(() -> false);
        tankInv.addTank(tank, INPUT);
        initHandlers();
    }

    public FluidStorageCoFH getCoolantTank() {

        return tank;
    }

    public int getCoolantRF() {

        return coolantRF;
    }

    public int getCoolantFactor() {

        return coolantFactor;
    }

    @Override
    public void tickServer() {

        if (isActive) {
            if (coolantRF <= 0) {
                if (tank.getAmount() >= FLUID_AMOUNT) {
                    FluidStack prev = coolantFluid;
                    coolantRF += CoolantManager.getCoolantRF100mB(tank.getFluidStack().getFluid());
                    coolantFactor = CoolantManager.getCoolantFactor(tank.getFluidStack().getFluid());
                    coolantFluid = new FluidStack(tank.getFluidStack(), 1000);
                    tank.drain(FLUID_AMOUNT, EXECUTE);
                    if (!prev.isFluidEqual(coolantFluid)) {
                        cofh.core.network.packet.client.TileStatePacket.sendToClient(this);
                    }
                    if (level.random.nextInt(100) < coolantFactor) {
                        updateAccelerables();
                    }
                } else {
                    setActive(false);
                }
            } else if (level.random.nextInt(100) < coolantFactor) {
                updateAccelerables();
            }
            if (isActive && !redstoneEnabled()) {
                setActive(false);
            }
        } else if (redstoneEnabled() && canStart()) {
            setActive(true);
        }
        if (!cached) {
            updateAdjacentHandlers();
        }
    }

    protected boolean canStart() {

        return coolantRF > 0 || tank.getAmount() >= FLUID_AMOUNT;
    }

    protected void updateAdjacentHandlers() {

        for (int i = 0; i < 6; ++i) {
            BlockEntity tile = BlockHelper.getAdjacentTileEntity(this, Direction.from3DDataValue(i));
            accelerables[i] = tile instanceof IAccelerable accelerable ? accelerable : null;
        }
        cached = true;
    }

    protected void updateAccelerables() {

        for (IAccelerable accelerable : accelerables) {
            if (accelerable != null && !((BlockEntity) accelerable).isRemoved()) {
                coolantRF -= USE_FACTOR * accelerable.updateAccelerable();
            }
        }
    }

    @Override
    public void neighborChanged(Block blockIn, BlockPos fromPos) {

        super.neighborChanged(blockIn, fromPos);
        cached = false;
    }

    // region SIDES (1.12: None and Input only)
    @Override
    public boolean prevSideConfig(Direction side) {

        return toggleSide(side);
    }

    @Override
    public boolean nextSideConfig(Direction side) {

        return toggleSide(side);
    }

    protected boolean toggleSide(Direction side) {

        SideConfig current = reconfigControl.getSideConfig(side);
        return reconfigControl.setSideConfig(side, current == SideConfig.SIDE_INPUT ? SideConfig.SIDE_NONE : SideConfig.SIDE_INPUT);
    }
    // endregion

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerHeatSink(i, level, worldPosition, inventory, player);
    }

    @Override
    protected FluidStack getModelFluid() {

        return coolantFluid;
    }

    @Override
    public FluidStack getRenderFluid() {

        return coolantFluid;
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeInt(coolantRF);
        buffer.writeInt(coolantFactor);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        coolantRF = buffer.readInt();
        coolantFactor = buffer.readInt();
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        coolantFluid.writeToPacket(buffer);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        coolantFluid = FluidStack.readFromPacket(buffer);
    }

    @Override
    public FriendlyByteBuf getControlPacket(FriendlyByteBuf buffer) {

        super.getControlPacket(buffer);
        coolantFluid.writeToPacket(buffer);
        return buffer;
    }

    @Override
    public void handleControlPacket(FriendlyByteBuf buffer) {

        super.handleControlPacket(buffer);
        coolantFluid = FluidStack.readFromPacket(buffer);
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        coolantRF = nbt.getInt("Coolant");
        coolantFactor = nbt.getInt("CoolantFactor");
        if (coolantFactor <= 0) {
            coolantFactor = CoolantManager.WATER_FACTOR;
        }
        if (nbt.contains("CoolantFluid")) {
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(nbt.getCompound("CoolantFluid"));
            if (!fluid.isEmpty()) {
                coolantFluid = fluid;
            }
        }
        if (!tank.isEmpty() && !CoolantManager.isValidCoolant(tank.getFluidStack().getFluid())) {
            tank.setFluidStack(FluidStack.EMPTY);
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putInt("Coolant", coolantRF);
        nbt.putInt("CoolantFactor", coolantFactor);
        nbt.put("CoolantFluid", coolantFluid.writeToNBT(new CompoundTag()));
    }
    // endregion

}
