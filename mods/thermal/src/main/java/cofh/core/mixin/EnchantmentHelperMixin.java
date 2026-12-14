package cofh.core.mixin;

import cofh.lib.api.item.IEnchantmentHooks;
import cofh.lib.api.item.IItemHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets CoFH items and enchantments decide what the enchanting table may offer (Forge: canApplyAtEnchantingTable).
 */
@Mixin (EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {

    @WrapOperation (method = "getAvailableEnchantmentResults", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentCategory;canEnchant(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean cofh$canApplyAtEnchantingTable(EnchantmentCategory category, Item item, Operation<Boolean> original, @Local (argsOnly = true) ItemStack stack, @Local Enchantment enchantment) {

        return IItemHooks.stackCanApplyAtEnchantingTable(stack, enchantment);
    }

    @WrapOperation (method = "getAvailableEnchantmentResults", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;isDiscoverable()Z"))
    private static boolean cofh$allowedOnBooks(Enchantment enchantment, Operation<Boolean> original, @Local (argsOnly = true) ItemStack stack) {

        IEnchantmentHooks hooks = IEnchantmentHooks.of(enchantment);
        return original.call(enchantment) && !(stack.is(Items.BOOK) && hooks != null && !hooks.isAllowedOnBooks());
    }

    @WrapOperation (method = {"getEnchantmentCost", "selectEnchantment"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/Item;getEnchantmentValue()I"))
    private static int cofh$stackEnchantmentValue(Item item, Operation<Integer> original, @Local (argsOnly = true) ItemStack stack) {

        return item instanceof IItemHooks ? IItemHooks.stackEnchantmentValue(stack) : original.call(item);
    }

}
