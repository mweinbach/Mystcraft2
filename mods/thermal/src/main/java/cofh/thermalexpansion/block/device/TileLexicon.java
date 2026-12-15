package cofh.thermalexpansion.block.device;

import cofh.core.util.helpers.InventoryHelper;
import cofh.lib.api.IStorageCallback;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.inventory.SimpleItemInv;
import cofh.thermalexpansion.gui.container.device.ContainerLexicon;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalfoundation.util.LexiconManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

import static cofh.lib.api.StorageGroup.INPUT;
import static cofh.lib.api.StorageGroup.OUTPUT;

/**
 * Thermal Expansion 1.12's {@code TileLexicon} (Lexical Transmuter): nine "transmutation array" ghost slots name the
 * preferred form of an item group (one per group: the Forge Lexicon's tag groups, 1.12 ore dictionary names); every
 * 16 ticks, while enabled, it pulls items into its input, converts them to the preferred form and pushes them out.
 * Only items with a preferred form that differs from them are accepted. The ghost items are copies and never drop.
 */
public class TileLexicon extends TileDeviceBase {

    public static final String TYPE = "lexicon";
    public static final String TAG_ARRAY = "LexiconArray";

    protected final ItemStorageCoFH inputSlot = new ItemStorageCoFH(this::isValidInput);
    protected final ItemStorageCoFH outputSlot = new ItemStorageCoFH();
    /** 1.12 inventory slots 2-10 (not part of the accessible inventory). */
    protected final SimpleItemInv array;
    protected final Map<TagKey<Item>, ItemStack> preferredStacks = new LinkedHashMap<>();

    public TileLexicon(BlockPos pos, BlockState state) {

        super(TEDevices.LEXICON_TILE.get(), pos, state, sides(2, 1, 1, 1, 1, 1));
        inventory.addSlot(inputSlot, INPUT);
        inventory.addSlot(outputSlot, OUTPUT);
        array = new SimpleItemInv(new IStorageCallback() {

            @Override
            public void onInventoryChanged(int slot) {

                updatePreferredStacks();
                setChanged();
            }
        }, TAG_ARRAY);
        for (int i = 0; i < 9; ++i) {
            array.addSlot(new ItemStorageCoFH(1));
        }
        initHandlers();
    }

    public SimpleItemInv getArray() {

        return array;
    }

    protected boolean isValidInput(ItemStack stack) {

        return LexiconManager.validOre(stack) && hasPreferredStack(stack) && !ItemStack.isSameItemSameTags(stack, getPreferredStack(stack));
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

        if (inputSlot.isEmpty() || !hasPreferredStack(inputSlot.getItemStack())) {
            return;
        }
        ItemStack input = inputSlot.getItemStack();
        ItemStack transmuteStack = getPreferredStack(input).copy();
        transmuteStack.setCount(input.getCount());
        ItemStack output = outputSlot.getItemStack();
        if (output.isEmpty()) {
            inputSlot.setItemStack(ItemStack.EMPTY);
            outputSlot.setItemStack(transmuteStack);
        } else if (ItemStack.isSameItemSameTags(output, transmuteStack)) {
            int total = output.getCount() + transmuteStack.getCount();
            if (total <= output.getMaxStackSize()) {
                inputSlot.setItemStack(ItemStack.EMPTY);
                outputSlot.modify(transmuteStack.getCount());
            } else {
                inputSlot.modify(output.getCount() - output.getMaxStackSize());
                outputSlot.modify(output.getMaxStackSize() - output.getCount());
            }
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

    // region PREFERRED STACKS
    public void updatePreferredStacks() {

        preferredStacks.clear();
        for (int i = 0; i < array.getSlots(); ++i) {
            ItemStack stack = array.getStackInSlot(i);
            TagKey<Item> oreName = LexiconManager.getOreName(stack);
            if (oreName != null) {
                preferredStacks.put(oreName, stack);
            }
        }
    }

    public boolean hasPreferredStack(ItemStack stack) {

        TagKey<Item> oreName = LexiconManager.getOreName(stack);
        return oreName != null && preferredStacks.containsKey(oreName);
    }

    public ItemStack getPreferredStack(ItemStack stack) {

        TagKey<Item> oreName = LexiconManager.getOreName(stack);
        return oreName == null ? ItemStack.EMPTY : preferredStacks.getOrDefault(oreName, ItemStack.EMPTY);
    }

    /** 1.12 {@code SlotLexicon#isItemValid}: an item with a group that the array does not name yet. */
    public boolean isValidArrayItem(ItemStack stack) {

        return stack.isEmpty() || LexiconManager.validOre(stack) && !hasPreferredStack(stack);
    }

    // endregion

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerLexicon(i, level, worldPosition, inventory, player);
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        array.read(nbt);
        updatePreferredStacks();
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        array.write(nbt);
    }
    // endregion

}
