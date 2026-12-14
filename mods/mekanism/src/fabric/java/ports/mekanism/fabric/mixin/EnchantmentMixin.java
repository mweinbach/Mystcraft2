/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ports.mekanism.fabric.extensions.vanilla.IMekItem;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void mekanism$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        // Only Mekanism's items answer: for any other item the default would replace the enchantment's own canEnchant
        // (Sharpness on axes) and cancel other mods' answers for their items (ProjectE's matter tools).
        if (stack.getItem().getClass().getName().startsWith("mekanism.")) {
            cir.setReturnValue(((IMekItem) stack.getItem()).mekanism$canApplyAtEnchantingTable(stack, (Enchantment) (Object) this));
        }
    }
}
