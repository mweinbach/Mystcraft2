package cofh.lib.transfer;

import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/** A fluid handler for an item; {@link #getContainer()} is the stack after the operations so far. */
public interface IFluidHandlerItem extends IFluidHandler {

    @Nonnull
    ItemStack getContainer();

}
