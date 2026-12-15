package cofh.thermalexpansion.gui.container.apparatus;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.thermalexpansion.block.apparatus.TileCollector;
import cofh.thermalexpansion.init.TEApparatus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12 {@code ContainerTileAugmentable} for the Acquisition Apparatus: the charge slot under the energy bar (1.12
 * {@code GuiPoweredBase}) and the augment slots.
 */
public class ContainerCollector extends TileCoFHContainer {

    public final TileCollector tile;

    public ContainerCollector(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEApparatus.COLLECTOR_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileCollector) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());

        addSlot(new SlotCoFH(tileInv, 0, 8, 53));

        bindAugmentSlots(tileInv, 1, this.tile.augSize());
        bindPlayerInventory(inventory);
    }

}
