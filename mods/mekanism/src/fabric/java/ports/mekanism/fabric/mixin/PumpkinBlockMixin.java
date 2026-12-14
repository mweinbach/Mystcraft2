/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PumpkinBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ports.mekanism.fabric.common.tool.ToolActions;
import ports.mekanism.fabric.extensions.vanilla.IMekItem;

/**
 * Forge lets any item that can {@link ToolActions#SHEARS_CARVE} carve a pumpkin. The vanilla body still carves it.
 */
@Mixin(PumpkinBlock.class)
public abstract class PumpkinBlockMixin {

    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean mekanism$shearsCarve(ItemStack stack, Item item) {
        return stack.is(item) || ((IMekItem) stack.getItem()).canPerformAction(stack, ToolActions.SHEARS_CARVE);
    }
}
