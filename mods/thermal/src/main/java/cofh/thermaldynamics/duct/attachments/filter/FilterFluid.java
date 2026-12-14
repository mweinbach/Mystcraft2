package cofh.thermaldynamics.duct.attachments.filter;

import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import cofh.lib.transfer.IFluidHandler;

public class FilterFluid extends FilterBase {

    public FilterFluid(TileGrid tile, byte side, int type) {

        super(tile, side, type);
    }

    public FilterFluid(TileGrid tile, byte side) {

        super(tile, side);
    }

    IFluidHandler tank;

    @Override
    public void clearCache() {

        tank = null;
    }

    @Override
    public void cacheTile(BlockEntity tile) {

        tank = cofh.lib.transfer.FabricTransfer.getFluidHandler(tile, Direction.values()[side ^ 1]);
    }

    @Override
    public boolean isValidTile(BlockEntity tile) {

        return tile != null && cofh.lib.transfer.FabricTransfer.getFluidHandler(tile, Direction.values()[side ^ 1]) != null;
    }

    @Override
    public ResourceLocation getId() {

        return AttachmentRegistry.FILTER_FLUID;
    }

    @Override
    public FilterLogic createFilterLogic() {

        return new FilterLogic(type, Duct.Type.FLUID, this);
    }

}
