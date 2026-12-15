package cofh.thermal.innovation.inventory.container;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import static cofh.thermal.innovation.init.TInoBlocks.WIRELESS_CHARGER_CONTAINER;

/**
 * Port (finished by the port): upstream's Wireless Charger has no menu. This one is the Soil Infuser's: a charge slot
 * for an energy item, the augment slots and the player inventory.
 */
public class WirelessChargerContainer extends TileCoFHContainer {

    public final WirelessChargerBlockEntity tile;

    public WirelessChargerContainer(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(WIRELESS_CHARGER_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (WirelessChargerBlockEntity) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());

        addSlot(new SlotCoFH(tileInv, 0, 8, 53));

        bindAugmentSlots(tileInv, 1, this.tile.augSize());
        bindPlayerInventory(inventory);
    }

}
