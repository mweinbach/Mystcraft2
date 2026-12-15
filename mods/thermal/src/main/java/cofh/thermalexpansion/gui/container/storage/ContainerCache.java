package cofh.thermalexpansion.gui.container.storage;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.thermalexpansion.block.storage.TileCache;
import cofh.thermalexpansion.init.TEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.12's unused {@code ContainerCache}, finished by the port: the player inventory below the cache's
 * screen (the stored item is shown, not a slot, as 1.12 had commented out the slot).
 */
public class ContainerCache extends TileCoFHContainer {

    public final TileCache tile;

    public ContainerCache(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEStorage.CACHE_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileCache) world.getBlockEntity(pos);
        bindPlayerInventory(inventory);
    }

    @Override
    public boolean stillValid(Player player) {

        return super.stillValid(player) && tile.canPlayerChange(player);
    }

}
