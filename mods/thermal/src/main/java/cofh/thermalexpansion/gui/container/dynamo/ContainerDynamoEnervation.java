package cofh.thermalexpansion.gui.container.dynamo;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermal.lib.block.entity.DynamoBlockEntity;
import cofh.thermalexpansion.init.TEDynamos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.12's {@code ContainerDynamoEnervation}: the fuel slot at (44, 35), augment slots and the player
 * inventory.
 */
public class ContainerDynamoEnervation extends TileCoFHContainer {

    public final DynamoBlockEntity tile;

    public ContainerDynamoEnervation(int windowId, Level level, BlockPos pos, Inventory inventory, Player player) {

        super(TEDynamos.DYNAMO_ENERVATION_CONTAINER.get(), windowId, level, pos, inventory, player);
        this.tile = (DynamoBlockEntity) level.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());

        addSlot(new SlotCoFH(tileInv, 0, 44, 35));

        bindAugmentSlots(tileInv, 1, this.tile.augSize());
        bindPlayerInventory(inventory);
    }

}
