package cofh.thermalexpansion.block.device;

import cofh.core.util.helpers.InventoryHelper;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.thermalexpansion.gui.container.device.ContainerFactorizer;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.util.managers.device.FactorizerManager;
import cofh.thermalexpansion.util.managers.device.FactorizerManager.FactorizerRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

import static cofh.lib.api.StorageGroup.INPUT;
import static cofh.lib.api.StorageGroup.OUTPUT;

/**
 * Thermal Expansion 1.12's {@code TileFactorizer}: every 16 ticks it pulls a stack into its input from an input side,
 * converts one recipe's worth by the Factorizer recipes (Combine, or Split when the mode button is toggled), and
 * pushes its output to an output side. It needs no power.
 */
public class TileFactorizer extends TileDeviceBase {

    public static final String TYPE = "factorizer";

    /** 1.12 {@code recipeMode}: false Combine, true Split. */
    public boolean recipeMode;

    protected final ItemStorageCoFH inputSlot = new ItemStorageCoFH(stack -> FactorizerManager.recipeExists(stack, recipeMode));
    protected final ItemStorageCoFH outputSlot = new ItemStorageCoFH();

    public TileFactorizer(BlockPos pos, BlockState state) {

        super(TEDevices.FACTORIZER_TILE.get(), pos, state, sides(2, 1, 1, 1, 1, 1));
        inventory.addSlot(inputSlot, INPUT);
        inventory.addSlot(outputSlot, OUTPUT);
        initHandlers();
    }

    @Override
    public void tickServer() {

        if (!timeCheck(TIME_CONSTANT_HALF)) {
            return;
        }
        transferInput();
        if (isActive) {
            transmute();
            if (!redstoneEnabled()) {
                setActive(false);
            }
        } else if (redstoneEnabled()) {
            setActive(true);
        }
        transferOutput();
    }

    protected void transmute() {

        if (inputSlot.isEmpty()) {
            return;
        }
        FactorizerRecipe recipe = FactorizerManager.getRecipe(inputSlot.getItemStack(), recipeMode);
        if (recipe == null) {
            return;
        }
        ItemStack input = recipe.getInput();
        if (inputSlot.getItemStack().getCount() < input.getCount()) {
            return;
        }
        ItemStack output = recipe.getOutput();
        ItemStack current = outputSlot.getItemStack();
        if (current.getCount() + output.getCount() > output.getMaxStackSize()) {
            return;
        }
        if (current.isEmpty()) {
            inputSlot.modify(-input.getCount());
            outputSlot.setItemStack(output.copy());
        } else if (ItemStack.isSameItemSameTags(current, output)) {
            inputSlot.modify(-input.getCount());
            outputSlot.modify(output.getCount());
        }
    }

    @Override
    protected void transferInput() {

        if (!transferControl.getTransferIn()) {
            return;
        }
        for (int i = inputTracker + 1; i <= inputTracker + 6; ++i) {
            int side = i % 6;
            if (isSideInput(side) && InventoryHelper.extractFromAdjacent(this, inputSlot, Math.min(64, inputSlot.getSpace()), Direction.from3DDataValue(side))) {
                inputTracker = side;
                break;
            }
        }
    }

    @Override
    protected void transferOutput() {

        if (!transferControl.getTransferOut()) {
            return;
        }
        for (int i = outputTracker + 1; i <= outputTracker + 6; ++i) {
            int side = i % 6;
            if (isSideOutput(side) && InventoryHelper.insertIntoAdjacent(this, outputSlot, 64, Direction.from3DDataValue(side))) {
                outputTracker = side;
                break;
            }
        }
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerFactorizer(i, level, worldPosition, inventory, player);
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeBoolean(recipeMode);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        recipeMode = buffer.readBoolean();
        setChanged();
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(recipeMode);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        recipeMode = buffer.readBoolean();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        recipeMode = nbt.getBoolean("Mode");
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean("Mode", recipeMode);
    }
    // endregion

}
