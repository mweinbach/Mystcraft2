package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.container.slot.SlotRemoveOnly;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.device.TileFactorizer;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12 {@code ContainerFactorizer}: input at (44, 26) (only items with a recipe in the current mode), output at (116, 26).
 */
public class ContainerFactorizer extends TileCoFHContainer {

    public final TileFactorizer tile;

    public ContainerFactorizer(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEDevices.FACTORIZER_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileFactorizer) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());
        addSlot(new SlotCoFH(tileInv, 0, 44, 26));
        addSlot(new SlotRemoveOnly(tileInv, 1, 116, 26));
        bindPlayerInventory(inventory);
    }

}
