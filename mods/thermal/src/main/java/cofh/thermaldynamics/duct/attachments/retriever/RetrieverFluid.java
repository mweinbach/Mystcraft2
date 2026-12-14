package cofh.thermaldynamics.duct.attachments.retriever;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.attachments.servo.ServoFluid;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.fluid.FluidTankGrid;
import cofh.thermaldynamics.duct.fluid.GridFluid;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.init.TDItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import cofh.lib.fluid.FluidStack;
import cofh.thermaldynamics.util.FluidHelper;
import net.minecraft.core.Direction;
import cofh.lib.transfer.IFluidHandler;

import java.util.Iterator;

public class RetrieverFluid extends ServoFluid {

    public RetrieverFluid(TileGrid tile, byte side) {

        super(tile, side);
    }

    public RetrieverFluid(TileGrid tile, byte side, int type) {

        super(tile, side, type);
    }

    @Override
    public boolean canSend() {

        return false;
    }

    @Override
    public ResourceLocation getId() {

        return AttachmentRegistry.RETRIEVER_FLUID;
    }

    @Override
    public void tick(int pass) {

        GridFluid grid = fluidDuct.getGrid();
        if (pass != 1 || grid == null || !isPowered || !isValidInput) {

            return;
        }
        FluidTankGrid ductGridTank = grid.myTank;
        int maxInput = (int) Math.ceil(ductGridTank.fluidThroughput * throttle[type]);

        if (ductGridTank.getFluid() != null) {
            if (!fluidPassesFiltering(ductGridTank.getFluid())) {
                return;
            }
        }
        for (Iterator<?> iterator = grid.nodeSet.iterator(); iterator.hasNext() && maxInput > 0; ) {
            DuctUnitFluid fluidDuct = (DuctUnitFluid) iterator.next();

            for (int k = 0; k < 6 && maxInput > 0; k++) {
                int i = (k + fluidDuct.internalSideCounter) % 6;

                DuctUnitFluid.Cache cache = fluidDuct.tileCache[i];

                if (cache == null || (!fluidDuct.isOutput(i) && !fluidDuct.isInput(i))) {
                    continue;
                }

                // 1.12 looked up the attachment and handler on this retriever's side instead of side i.
                Attachment attachment = fluidDuct.parent.getAttachment(i);
                if (attachment != null && !attachment.canSend()) {
                    continue;
                }

                IFluidHandler handler = cache.getHandler(Direction.values()[i ^ 1]);

                if (handler == null) {
                    continue;
                }

                int input = ductGridTank.fill(FluidHelper.nullIfEmpty(handler.drain(maxInput, IFluidHandler.FluidAction.SIMULATE)), false);

                if (input == 0) {
                    continue;
                }
                FluidStack fluid = FluidHelper.nullIfEmpty(handler.drain(input, IFluidHandler.FluidAction.SIMULATE));

                if (fluid != null && fluid.getAmount() > 0 && fluidPassesFiltering(fluid)) {

                    fluid = FluidHelper.nullIfEmpty(handler.drain(new FluidStack(fluid, input), IFluidHandler.FluidAction.EXECUTE));

                    maxInput -= ductGridTank.fill(fluid, true);

                    if (this.fluidDuct.getGrid().toDistribute > 0 && this.fluidDuct.getGrid().myTank.getFluid() != null) {
                        GridFluid otherGrid = fluidDuct.getGrid();
                        if (otherGrid != null) {
                            this.fluidDuct.transfer(side, Math.min(otherGrid.myTank.getFluid().getAmount(), otherGrid.toDistribute), false, otherGrid.myTank.getFluid(), true);
                        }
                    }
                }
            }
        }
    }

    @Override
    public ItemStack getPickBlock() {

        return TDItems.itemRetriever == null ? ItemStack.EMPTY : new ItemStack(TDItems.itemRetriever[type % TDItems.itemRetriever.length]);
    }

    @Override
    public String getName() {

        return "item.thermaldynamics.retriever_" + cofh.thermaldynamics.item.ItemAttachment.TIER_NAMES[type % 5];
    }

    @Override
    public boolean allowDuctConnection() {

        return true;
    }


    /* IPortableData */
    @Override
    public void writePortableData(Player player, CompoundTag tag) {

        super.writePortableData(player, tag);
        tag.putString("DisplayType", "item.thermaldynamics.retriever_basic");
    }

}
