package cofh.thermalexpansion.block.device;

import cofh.core.util.filter.FilterHolderType;
import cofh.core.util.filter.ItemFilter;
import cofh.core.util.helpers.InventoryHelper;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.gui.container.device.ContainerItemBuffer;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Map;

import static cofh.lib.api.StorageGroup.ACCESSIBLE;

/**
 * Thermal Expansion 1.12's {@code TileItemBuffer} (Item Allocator): nine slots that every side may fill and empty; when
 * enabled, every 16 ticks it pushes up to {@code amountOutput} items (default 4, 0-64) from its last slots to each
 * output side and pulls up to {@code amountInput} into its first free slot from each input side, round-robin. A 9-slot
 * item filter (sneak-use with an empty hand, or the filter tab) limits what it accepts (1.12 {@code ItemFilter(9)};
 * modern's filter has allow/deny list and NBT options, but no ore-dictionary or metadata options).
 */
public class TileItemBuffer extends TileDeviceBase {

    public static final String TYPE = "item_buffer";

    public int amountInput = 4;
    public int amountOutput = 4;

    protected final ItemStorageCoFH[] slots = new ItemStorageCoFH[9];

    public TileItemBuffer(BlockPos pos, BlockState state) {

        super(TEDevices.ITEM_BUFFER_TILE.get(), pos, state, sides(2, 1, 1, 1, 1, 1));

        for (int i = 0; i < slots.length; ++i) {
            slots[i] = new ItemStorageCoFH(stack -> filter.valid(stack));
            inventory.addSlot(slots[i], ACCESSIBLE);
        }
        filter = new ItemFilter(9, FilterHolderType.TILE, -1, pos);
        initHandlers();
    }

    public ItemStorageCoFH getBufferSlot(int slot) {

        return slots[slot];
    }

    @Override
    public void tickServer() {

        if (isActive) {
            if (timeCheck(TIME_CONSTANT_HALF)) {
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
            if (isSideInput(side)) {
                for (ItemStorageCoFH slot : slots) {
                    if (InventoryHelper.extractFromAdjacent(this, slot, Math.min(amountInput, slot.getSpace()), Direction.from3DDataValue(side))) {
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
            if (isSideOutput(side)) {
                for (int j = slots.length - 1; j >= 0; --j) {
                    if (InventoryHelper.insertIntoAdjacent(this, slots[j], amountOutput, Direction.from3DDataValue(side))) {
                        outputTracker = side;
                        break;
                    }
                }
            }
        }
    }

    /** 1.12 {@code Container.calcRedstoneFromInventory}. */
    @Override
    public int getComparatorInputOverride() {

        int filled = 0;
        float fraction = 0.0F;
        for (ItemStorageCoFH slot : slots) {
            if (!slot.isEmpty()) {
                fraction += (float) slot.getItemStack().getCount() / Math.min(64, slot.getItemStack().getMaxStackSize());
                ++filled;
            }
        }
        fraction /= slots.length;
        return net.minecraft.util.Mth.floor(fraction * 14.0F) + (filled > 0 ? 1 : 0);
    }

    @Override
    public void onInventoryChanged(int slot) {

        super.onInventoryChanged(slot);
        if (level != null) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerItemBuffer(i, level, worldPosition, inventory, player);
    }

    // region AUGMENTS
    @Override
    protected void finalizeAttributes(Map<Enchantment, Integer> enchantmentMap) {

        super.finalizeAttributes(enchantmentMap);
        // The 1.12 filter is built in, not an augment.
        CompoundTag filterNBT = filter.write(new CompoundTag());
        filter = new ItemFilter(9, FilterHolderType.TILE, -1, worldPosition).read(filterNBT);
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeInt(MathHelper.clamp(amountInput, 0, 64));
        buffer.writeInt(MathHelper.clamp(amountOutput, 0, 64));
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        amountInput = MathHelper.clamp(buffer.readInt(), 0, 64);
        amountOutput = MathHelper.clamp(buffer.readInt(), 0, 64);
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeInt(amountInput);
        buffer.writeInt(amountOutput);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        amountInput = buffer.readInt();
        amountOutput = buffer.readInt();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        amountInput = MathHelper.clamp(nbt.contains("AmountIn") ? nbt.getInt("AmountIn") : 4, 0, 64);
        amountOutput = MathHelper.clamp(nbt.contains("AmountOut") ? nbt.getInt("AmountOut") : 4, 0, 64);
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putInt("AmountIn", amountInput);
        nbt.putInt("AmountOut", amountOutput);
    }
    // endregion

}
