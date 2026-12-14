package cofh.thermaldynamics.gui.slot;

import cofh.thermaldynamics.duct.attachments.filter.IFilterConfig;
import cofh.thermaldynamics.util.FluidHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/**
 * A fluid filter ghost slot (1.12's {@code SlotFilterFluid}): only takes items holding a fluid (buckets, cells, tank
 * items), found through Fabric's item fluid storage lookup.
 */
public class SlotFilterFluid extends SlotFilter {

    public SlotFilterFluid(IFilterConfig filter, int slotIndex, int x, int y) {

        super(filter, slotIndex, x, y);
    }

    public SlotFilterFluid(IFilterConfig filter, @Nullable BlockEntity owner, int slotIndex, int x, int y) {

        super(filter, owner, slotIndex, x, y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {

        return !stack.isEmpty() && FluidHelper.getFluidForFilledItem(stack) != null;
    }

}
