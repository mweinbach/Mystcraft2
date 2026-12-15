package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.container.slot.SlotRemoveOnly;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.device.TileMobCatcher;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12 {@code ContainerMobCatcher}: the Morb input at (35, 35) and four output slots from (107, 26).
 */
public class ContainerMobCatcher extends TileCoFHContainer {

    public final TileMobCatcher tile;

    public ContainerMobCatcher(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEDevices.MOB_CATCHER_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileMobCatcher) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());
        addSlot(new SlotCoFH(tileInv, 0, 35, 35));
        addSlot(new SlotRemoveOnly(tileInv, 1, 107, 26));
        addSlot(new SlotRemoveOnly(tileInv, 2, 125, 26));
        addSlot(new SlotRemoveOnly(tileInv, 3, 107, 44));
        addSlot(new SlotRemoveOnly(tileInv, 4, 125, 44));
        bindPlayerInventory(inventory);
    }

}
