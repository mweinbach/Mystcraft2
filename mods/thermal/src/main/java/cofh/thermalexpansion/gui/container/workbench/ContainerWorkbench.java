package cofh.thermalexpansion.gui.container.workbench;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.core.network.packet.server.ContainerConfigPacket;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.container.slot.SlotFalseCopy;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.workbench.BlockWorkbench;
import cofh.thermalexpansion.block.workbench.TileWorkbench;
import cofh.thermalexpansion.init.TE1710Workbenches;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.7.10's {@code ContainerWorkbench}, with the 1.7.10 slot layout of each tier: schematics,
 * the workbench inventory, the result and the ghost 3x3 grid (clicking a grid slot sets a copy of the held item and
 * uses nothing up), then the player inventory. Clicking a schematic selects it (only the selected one can be taken
 * out); shift + right click on a schematic loads its recipe into the grid.
 */
public class ContainerWorkbench extends TileCoFHContainer {

    public static final int ACTION_GRID = 1;
    public static final int ACTION_CLEAR = 2;
    public static final int ACTION_WRITE = 3;

    public final TileWorkbench tile;
    public final CraftingContainer craftMatrix;
    public final ResultContainer result = new ResultContainer();
    public final boolean[] missing = new boolean[9];
    public final int gridX;
    public final int schematicX;
    public final int schematicsPerRow;
    public final int outputX;
    protected final int numSchematics;
    protected final int numInventory;
    protected int schematicStart;
    protected int outputIndex;
    private boolean syncingGrid;
    private int pendingAction;

    public ContainerWorkbench(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TE1710Workbenches.WORKBENCH_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileWorkbench) world.getBlockEntity(pos);
        BlockWorkbench.Type type = tile.getWorkbenchType();
        numSchematics = type.schematics;
        numInventory = type.inventory;
        InvWrapperCoFH tileInv = new InvWrapperCoFH(tile.getItemInv());

        int playerX, playerY, invCols, invRows;
        switch (type.gui) {
            case 1 -> {
                playerX = 8;
                playerY = 128;
                schematicX = 17;
                schematicsPerRow = 1;
                invRows = 2;
                invCols = 9;
                outputX = 143;
                gridX = 44;
            }
            case 2 -> {
                playerX = 8;
                playerY = 146;
                schematicX = 10;
                schematicsPerRow = 2;
                invRows = 3;
                invCols = 9;
                outputX = 143;
                gridX = 54;
            }
            case 3 -> {
                playerX = 26;
                playerY = 146;
                schematicX = 16;
                schematicsPerRow = 3;
                invRows = 3;
                invCols = 11;
                outputX = 179;
                gridX = 80;
            }
            default -> {
                playerX = 35;
                playerY = 146;
                schematicX = 16;
                schematicsPerRow = 4;
                invRows = 3;
                invCols = 12;
                outputX = 197;
                gridX = 98;
            }
        }
        // Schematics (1.7.10: 19 pixels apart).
        schematicStart = slots.size();
        for (int i = 0; i < numSchematics; i++) {
            int index = i;
            addSlot(new SlotCoFH(tileInv, i, schematicX + (i % schematicsPerRow) * 19, 18 + (i / schematicsPerRow) * 19) {

                @Override
                public boolean mayPickup(Player player) {

                    return tile.selectedSchematic == index;
                }
            });
        }
        // Workbench inventory.
        for (int i = 0; i < invRows; i++) {
            for (int j = 0; j < invCols && i * invCols + j < numInventory; j++) {
                addSlot(new SlotCoFH(tileInv, numSchematics + j + i * invCols, 8 + j * 18, 79 + i * 18));
            }
        }
        // Result.
        outputIndex = slots.size();
        addSlot(new Slot(result, 0, outputX, 37) {

            @Override
            public boolean mayPlace(ItemStack stack) {

                return false;
            }

            @Override
            public boolean mayPickup(Player player) {

                return !getItem().isEmpty() && tile.createItem(false, null);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {

                tile.createItem(true, null);
                stack.onCraftedBy(player.level, player, stack.getCount());
                updateResult();
                super.onTake(player, stack);
            }
        });
        // Ghost grid.
        craftMatrix = new CraftingContainer(this, 3, 3);
        syncingGrid = true;
        for (int i = 0; i < 9; i++) {
            craftMatrix.setItem(i, tile.getCraftingGrid().get(i).copy());
        }
        syncingGrid = false;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                addSlot(new SlotFalseCopy(craftMatrix, j + i * 3, gridX + j * 18, 19 + i * 18));
            }
        }
        // Player inventory last (cofh.core's shift-click layout).
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                addSlot(new Slot(inventory, j + i * 9 + 9, playerX + j * 18, playerY + i * 18));
            }
        }
        for (int i = 0; i < 9; ++i) {
            addSlot(new Slot(inventory, i, playerX + i * 18, playerY + 58));
        }
        updateResult();
    }

    @Override
    protected int getMergeableSlotCount() {

        return numSchematics + numInventory;
    }

    @Override
    protected boolean supportsShiftClick(Player player, int index) {

        return index < outputIndex || index >= outputIndex + 10;
    }

    /** The result of the grid, and which grid slots the inventory cannot fill (1.7.10 missingItem). */
    public void updateResult() {

        result.setItem(0, tile.getResult());
    }

    /** Client: refreshes {@link #missing} for the screen. */
    public void updateMissing() {

        java.util.Arrays.fill(missing, false);
        tile.createItem(false, missing);
    }

    @Override
    public void slotsChanged(Container container) {

        if (container == craftMatrix && !syncingGrid && tile != null) {
            for (int i = 0; i < 9; i++) {
                tile.setGrid(i, craftMatrix.getItem(i));
            }
            updateResult();
        }
        super.slotsChanged(container);
    }

    /** Copies the block's grid into the menu (after a schematic was loaded or the grid cleared). */
    protected void syncGrid() {

        syncingGrid = true;
        for (int i = 0; i < 9; i++) {
            craftMatrix.setItem(i, tile.getCraftingGrid().get(i).copy());
        }
        syncingGrid = false;
        updateResult();
    }

    @Override
    public void clicked(int index, int dragType, ClickType clickType, Player player) {

        if (index >= schematicStart && index < schematicStart + numSchematics) {
            int schematic = index - schematicStart;
            if (slots.get(index).hasItem()) {
                if (clickType == ClickType.QUICK_MOVE && dragType == 1) {
                    tile.selectSchematic(schematic);
                    if (tile.setGridFromSchematic()) {
                        syncGrid();
                    }
                    return;
                }
                if (tile.selectedSchematic != schematic) {
                    tile.selectSchematic(schematic);
                    return;
                }
            } else if (!getCarried().isEmpty()) {
                tile.selectSchematic(schematic);
            }
        }
        super.clicked(index, dragType, clickType, player);
        if (index >= numSchematics + schematicStart && index < outputIndex) {
            updateResult();
        }
    }

    @Override
    public void broadcastChanges() {

        if (tile != null && !syncingGrid) {
            updateResult();
        }
        super.broadcastChanges();
    }

    // region NETWORK
    public void sendAction(int action) {

        pendingAction = action;
        ContainerConfigPacket.sendToServer(this);
    }

    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        buffer.writeByte(pendingAction);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        int action = buffer.readByte();
        if (tile == null || !tile.canPlayerChange(player)) {
            return;
        }
        switch (action) {
            case ACTION_GRID -> {
                if (tile.setGridFromSchematic()) {
                    syncGrid();
                }
            }
            case ACTION_CLEAR -> {
                tile.clearGrid();
                syncGrid();
            }
            case ACTION_WRITE -> tile.writeSchematic();
            default -> {
            }
        }
    }
    // endregion

}
