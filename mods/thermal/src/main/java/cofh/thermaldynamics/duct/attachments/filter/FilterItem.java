package cofh.thermaldynamics.duct.attachments.filter;

import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import cofh.lib.transfer.IItemHandler;
import cofh.thermaldynamics.util.InventoryHelper;

public class FilterItem extends FilterBase {

    public FilterItem(TileGrid tile, byte side, int type) {

        super(tile, side, type);
    }

    public FilterItem(TileGrid tile, byte side) {

        super(tile, side);
    }

    @Override
    public String getInfo() {

        return "tab.thermaldynamics.filterItem";
    }

    IItemHandler inventory;

    @Override
    public void clearCache() {

        inventory = null;
    }

    @Override
    public void cacheTile(BlockEntity tile) {

        inventory = InventoryHelper.getItemHandlerCap(tile, Direction.values()[side ^ 1]);
    }

    @Override
    public boolean isValidTile(BlockEntity tile) {

        return tile != null && InventoryHelper.hasItemHandlerCap(tile, Direction.values()[side ^ 1]);
    }

    @Override
    public ResourceLocation getId() {

        return AttachmentRegistry.FILTER_ITEM;
    }

    @Override
    public FilterLogic createFilterLogic() {

        return new FilterLogic(type, Duct.Type.ITEM, this);
    }

}
