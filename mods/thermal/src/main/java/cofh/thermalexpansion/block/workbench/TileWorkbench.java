package cofh.thermalexpansion.block.workbench;

import cofh.lib.inventory.ItemStorageCoFH;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.gui.container.workbench.ContainerWorkbench;
import cofh.thermalexpansion.init.TE1710Workbenches;
import cofh.thermalexpansion.item.ItemSchematic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static cofh.lib.api.StorageGroup.ACCESSIBLE;
import static cofh.lib.api.StorageGroup.INTERNAL;

/**
 * Thermal Expansion 1.7.10's {@code TileWorkbench} (Machinist's Workbench). It holds Schematics (3 / 6 / 9 / 12
 * by tier) and an inventory (18 / 27 / 33 / 36), and keeps a "ghost" 3x3 crafting grid: setting the grid does not use
 * up items; taking the result does, from the workbench's own inventory (containers such as buckets go back into it).
 * An ingredient may be any item the recipe accepts in that place, not just the exact item in the grid (1.7.10 used
 * ore dictionary names). The Creative Workbench crafts whether or not the items are there. The inventory is
 * accessible to automation; the contents stay in the block when it is broken (1.7.10 {@code IInventoryRetainer}).
 */
public class TileWorkbench extends AugmentableBlockEntity {

    public static boolean enableSecurity = true;

    protected final BlockWorkbench.Type type;
    protected final NonNullList<ItemStack> craftingGrid = NonNullList.withSize(9, ItemStack.EMPTY);
    protected final List<ItemStorageCoFH> schematicSlots = new ArrayList<>();
    protected final List<ItemStorageCoFH> storageSlots = new ArrayList<>();
    public int selectedSchematic;

    public TileWorkbench(BlockPos pos, BlockState state) {

        super(TE1710Workbenches.WORKBENCH_TILE.get(), pos, state);
        type = state.getBlock() instanceof BlockWorkbench bench ? bench.type : BlockWorkbench.Type.BASIC;
        for (int i = 0; i < type.schematics; i++) {
            ItemStorageCoFH slot = new ItemStorageCoFH(1, stack -> stack.getItem() instanceof ItemSchematic);
            schematicSlots.add(slot);
            inventory.addSlot(slot, INTERNAL);
        }
        for (int i = 0; i < type.inventory; i++) {
            ItemStorageCoFH slot = new ItemStorageCoFH();
            storageSlots.add(slot);
            inventory.addSlot(slot, ACCESSIBLE);
        }
        initHandlers();
        updateAugmentState();
    }

    public BlockWorkbench.Type getWorkbenchType() {

        return type;
    }

    public NonNullList<ItemStack> getCraftingGrid() {

        return craftingGrid;
    }

    public List<ItemStorageCoFH> getSchematicSlots() {

        return schematicSlots;
    }

    public List<ItemStorageCoFH> getStorageSlots() {

        return storageSlots;
    }

    public ItemStack getSelectedSchematic() {

        return selectedSchematic < schematicSlots.size() ? schematicSlots.get(selectedSchematic).getItemStack() : ItemStack.EMPTY;
    }

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Override
    protected boolean keepItems() {

        return true;
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return false;
    }

    // region CRAFTING
    public CraftingContainer gridContainer() {

        CraftingContainer grid = new CraftingContainer(new AbstractContainerMenu(null, -1) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return false;
            }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            grid.setItem(i, craftingGrid.get(i).copy());
        }
        return grid;
    }

    public Optional<CraftingRecipe> findRecipe(CraftingContainer grid) {

        return level == null ? Optional.empty() : level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
    }

    public ItemStack getResult() {

        CraftingContainer grid = gridContainer();
        return findRecipe(grid).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
    }

    /**
     * 1.7.10 {@code createItem}/{@code createItemClient}: whether the inventory holds the grid's ingredients
     * ({@code missing} marks the grid slots without one), taking them (and returning containers) if {@code doCreate}.
     */
    public boolean createItem(boolean doCreate, @Nullable boolean[] missing) {

        CraftingContainer grid = gridContainer();
        Optional<CraftingRecipe> recipe = findRecipe(grid);
        if (recipe.isEmpty()) {
            return false;
        }
        ItemStack output = recipe.get().assemble(grid);
        List<ItemStack> inv = new ArrayList<>(storageSlots.size());
        for (ItemStorageCoFH slot : storageSlots) {
            inv.add(slot.getItemStack().copy());
        }
        boolean creative = type == BlockWorkbench.Type.CREATIVE;
        boolean all = true;
        for (int i = 0; i < 9; i++) {
            ItemStack ghost = craftingGrid.get(i);
            if (ghost.isEmpty()) {
                continue;
            }
            int found = find(inv, ghost, i, grid, recipe.get(), output);
            if (found < 0) {
                all = false;
                if (missing != null) {
                    missing[i] = true;
                }
                continue;
            }
            ItemStack used = inv.get(found);
            ItemStack remainder = used.getItem().hasCraftingRemainingItem() ? new ItemStack(used.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
            used.shrink(1);
            if (!remainder.isEmpty()) {
                if (used.isEmpty()) {
                    inv.set(found, remainder);
                } else if (!insert(inv, remainder)) {
                    all = false;
                    if (missing != null) {
                        missing[i] = true;
                    }
                }
            }
        }
        if (!all && !creative) {
            return false;
        }
        if (doCreate) {
            for (int i = 0; i < storageSlots.size(); i++) {
                storageSlots.get(i).setItemStack(inv.get(i).isEmpty() ? ItemStack.EMPTY : inv.get(i));
            }
            setChanged();
        }
        return true;
    }

    /** The inventory slot whose item can stand in grid slot {@code index}: the same item first, then any the recipe accepts. */
    protected int find(List<ItemStack> inv, ItemStack ghost, int index, CraftingContainer grid, CraftingRecipe recipe, ItemStack output) {

        for (int j = 0; j < inv.size(); j++) {
            if (!inv.get(j).isEmpty() && ItemStack.isSameItemSameTags(inv.get(j), ghost)) {
                return j;
            }
        }
        for (int j = 0; j < inv.size(); j++) {
            ItemStack candidate = inv.get(j);
            if (candidate.isEmpty() || candidate.getItem() == ghost.getItem() && ItemStack.tagMatches(candidate, ghost)) {
                continue;
            }
            grid.setItem(index, candidate.copy().split(1));
            boolean ok = recipe.matches(grid, level) && ItemStack.isSameItemSameTags(recipe.assemble(grid), output);
            grid.setItem(index, ghost.copy());
            if (ok) {
                return j;
            }
        }
        return -1;
    }

    protected static boolean insert(List<ItemStack> inv, ItemStack stack) {

        for (int j = 0; j < inv.size(); j++) {
            ItemStack cur = inv.get(j);
            if (cur.isEmpty()) {
                inv.set(j, stack.copy());
                return true;
            }
            if (ItemStack.isSameItemSameTags(cur, stack) && cur.getCount() + stack.getCount() <= cur.getMaxStackSize()) {
                cur.grow(stack.getCount());
                return true;
            }
        }
        return false;
    }

    public void setGrid(int slot, ItemStack stack) {

        craftingGrid.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy().split(1));
        setChanged();
    }

    /** 1.7.10 {@code clearCraftingGrid}. */
    public void clearGrid() {

        for (int i = 0; i < 9; i++) {
            craftingGrid.set(i, ItemStack.EMPTY);
        }
        setChanged();
    }

    /** 1.7.10 {@code setCraftingGrid}: copy the selected schematic's recipe into the grid. */
    public boolean setGridFromSchematic() {

        ItemStack schematic = getSelectedSchematic();
        if (!ItemSchematic.isWritten(schematic)) {
            return false;
        }
        for (int i = 0; i < 9; i++) {
            craftingGrid.set(i, ItemSchematic.getSlot(schematic, i));
        }
        setChanged();
        return true;
    }

    /** 1.7.10 {@code writeSchematic}: write the grid's recipe to the selected schematic. */
    public boolean writeSchematic() {

        ItemStack schematic = getSelectedSchematic();
        ItemStack result = getResult();
        if (schematic.isEmpty() || result.isEmpty()) {
            return false;
        }
        schematicSlots.get(selectedSchematic).setItemStack(ItemSchematic.write(schematic, gridContainer(), result));
        setChanged();
        return true;
    }

    public void selectSchematic(int slot) {

        if (slot >= 0 && slot < schematicSlots.size()) {
            selectedSchematic = slot;
            setChanged();
        }
    }
    // endregion

    // region GUI
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerWorkbench(i, level, worldPosition, inventory, player);
    }
    // endregion

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        super.createItemStackTag(stack);
        CompoundTag tag = stack.getOrCreateTagElement(cofh.lib.util.constants.NBTTags.TAG_BLOCK_ENTITY);
        writeGrid(tag);
        tag.putByte("Mode", (byte) selectedSchematic);
        tag.putByte("Schems", (byte) type.schematics);
        return stack;
    }

    protected void writeGrid(CompoundTag nbt) {

        ListTag list = new ListTag();
        for (int i = 0; i < 9; i++) {
            if (!craftingGrid.get(i).isEmpty()) {
                CompoundTag tag = craftingGrid.get(i).save(new CompoundTag());
                tag.putInt("Slot", i);
                list.add(tag);
            }
        }
        nbt.put("Crafting", list);
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        if (nbt.contains("Items", Tag.TAG_LIST)) {
            importStrongbox(nbt.getList("Items", Tag.TAG_COMPOUND));
        }
        int oldSchematics = nbt.contains("Schems") ? nbt.getByte("Schems") : type.schematics;
        if (oldSchematics != type.schematics) {
            remapInventory(nbt, oldSchematics);
        }
        selectedSchematic = Math.max(0, Math.min(type.schematics - 1, nbt.getByte("Mode")));
        for (int i = 0; i < 9; i++) {
            craftingGrid.set(i, ItemStack.EMPTY);
        }
        ListTag list = nbt.getList("Crafting", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            int slot = tag.getInt("Slot");
            if (slot >= 0 && slot < 9) {
                craftingGrid.set(slot, ItemStack.of(tag));
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte("Mode", (byte) selectedSchematic);
        nbt.putByte("Schems", (byte) type.schematics);
        writeGrid(nbt);
    }

    /**
     * A Basic Workbench made from a Basic Strongbox (1.7.10 {@code RecipeUpgrade(7, ...)}) gets the Strongbox's items,
     * in slot order, in its inventory; the recipe only matches when they fit.
     */
    protected void importStrongbox(ListTag items) {

        int next = 0;
        for (int i = 0; i < items.size() && next < storageSlots.size(); i++) {
            CompoundTag tag = items.getCompound(i);
            ItemStack stack = ItemStack.of(tag);
            if (tag.contains("Count", Tag.TAG_INT)) {
                stack.setCount(tag.getInt("Count"));
            }
            while (next < storageSlots.size() && !storageSlots.get(next).isEmpty()) {
                next++;
            }
            if (!stack.isEmpty() && next < storageSlots.size()) {
                storageSlots.get(next++).setItemStack(stack);
            }
        }
    }

    /** Contents saved by another tier (an upgrade): schematics stay schematics, the rest fills the inventory in order. */
    protected void remapInventory(CompoundTag nbt, int oldSchematics) {

        for (ItemStorageCoFH slot : schematicSlots) {
            slot.setItemStack(ItemStack.EMPTY);
        }
        for (ItemStorageCoFH slot : storageSlots) {
            slot.setItemStack(ItemStack.EMPTY);
        }
        ListTag list = nbt.getList(cofh.lib.util.constants.NBTTags.TAG_ITEM_INV, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag slotTag = list.getCompound(i);
            int slot = slotTag.getByte(cofh.lib.util.constants.NBTTags.TAG_SLOT);
            ItemStorageCoFH tmp = new ItemStorageCoFH();
            tmp.read(slotTag);
            ItemStack stack = tmp.getItemStack();
            if (slot < oldSchematics && slot < schematicSlots.size()) {
                schematicSlots.get(slot).setItemStack(stack);
            } else if (slot >= oldSchematics && slot - oldSchematics < storageSlots.size()) {
                storageSlots.get(slot - oldSchematics).setItemStack(stack);
            }
        }
    }
    // endregion

}
