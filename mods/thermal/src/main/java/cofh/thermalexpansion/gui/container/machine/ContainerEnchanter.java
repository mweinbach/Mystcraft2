package cofh.thermalexpansion.gui.container.machine;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.container.slot.SlotRemoveOnly;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.machine.TileEnchanter;
import cofh.thermalexpansion.init.TEEnchanter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.12's {@code ContainerEnchanter}: arcana slot (32, 26), reagent slot (56, 26), output (116, 35),
 * energy charge slot (8, 53), augment slots and the player inventory.
 */
public class ContainerEnchanter extends TileCoFHContainer {

    public final TileEnchanter tile;

    public ContainerEnchanter(int windowId, Level level, BlockPos pos, Inventory inventory, Player player) {

        super(TEEnchanter.MACHINE_ENCHANTER_CONTAINER.get(), windowId, level, pos, inventory, player);
        this.tile = (TileEnchanter) level.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());

        addSlot(new SlotCoFH(tileInv, 0, 32, 26));
        addSlot(new SlotCoFH(tileInv, 1, 56, 26));
        addSlot(new SlotRemoveOnly(tileInv, 2, 116, 35));
        addSlot(new SlotCoFH(tileInv, 3, 8, 53));

        bindAugmentSlots(tileInv, 4, this.tile.augSize());
        bindPlayerInventory(inventory);
    }

}
