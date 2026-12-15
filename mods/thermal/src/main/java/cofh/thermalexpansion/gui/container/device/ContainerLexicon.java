package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.container.slot.SlotFalseCopy;
import cofh.lib.inventory.container.slot.SlotRemoveOnly;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.device.TileLexicon;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.12 {@code ContainerLexicon}: input at (26, 35), output at (134, 35) and the 3x3 transmutation array of ghost slots
 * at (62, 17) (1.12 {@code SlotLexicon}: a copy of the item, one per item group).
 */
public class ContainerLexicon extends TileCoFHContainer {

    public final TileLexicon tile;

    public ContainerLexicon(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEDevices.LEXICON_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileLexicon) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());
        addSlot(new SlotCoFH(tileInv, 0, 26, 35));
        addSlot(new SlotRemoveOnly(tileInv, 1, 134, 35));
        InvWrapperCoFH arrayInv = new InvWrapperCoFH(this.tile.getArray());
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addSlot(new SlotLexicon(arrayInv, j + i * 3, 62 + j * 18, 17 + i * 18));
            }
        }
        bindPlayerInventory(inventory);
    }

    @Override
    protected int getMergeableSlotCount() {

        return 2;
    }

    @Override
    protected boolean supportsShiftClick(Player player, int index) {

        return !(slots.get(index) instanceof SlotFalseCopy);
    }

    /** 1.12 {@code SlotLexicon}. */
    public class SlotLexicon extends SlotFalseCopy {

        public SlotLexicon(Container inventoryIn, int index, int xPosition, int yPosition) {

            super(inventoryIn, index, xPosition, yPosition);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {

            return tile.isValidArrayItem(stack);
        }

        @Override
        public void set(ItemStack stack) {

            if (!stack.isEmpty()) {
                if (!tile.isValidArrayItem(stack)) {
                    return;
                }
                stack = stack.copy();
                stack.setCount(1);
            }
            super.set(stack);
        }

    }

}
