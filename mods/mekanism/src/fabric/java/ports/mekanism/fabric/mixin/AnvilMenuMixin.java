/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.EnchantedBookItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ports.mekanism.fabric.extensions.vanilla.IMekItem;

/**
 * An enchanted book that the item rejects through {@code mekanism$isBookEnchantable} leaves the anvil result empty, as Forge's
 * anvil patch does after it applies the book. Anvil events stay unwired.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Shadow
    @Final
    private DataSlot cost;

    @Inject(method = "createResult", at = @At("TAIL"))
    private void mekanism$bookEnchantable(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack book = menu.getSlot(1).getItem();
        boolean enchantedBook = book.is(Items.ENCHANTED_BOOK) && !EnchantedBookItem.getEnchantments(book).isEmpty();
        ItemStack result = menu.getSlot(2).getItem();
        if (enchantedBook && !result.isEmpty() && result.getItem().getClass().getName().startsWith("mekanism.") && !((IMekItem) result.getItem()).mekanism$isBookEnchantable(result, book)) {
            menu.getSlot(2).set(ItemStack.EMPTY);
            this.cost.set(0);
        }
    }
}
