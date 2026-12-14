package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.item.enchantment.LootBonusEnchantment;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compatibility rules of the overridden vanilla enchantments whose override changes them (protection types, Frost
 * Walker, Looting); the other overrides keep vanilla's rule.
 */
@Mixin ({ProtectionEnchantment.class, FrostWalkerEnchantment.class, LootBonusEnchantment.class})
public abstract class CompatibilityEnchantmentsMixin {

    @Inject (method = "checkCompatibility", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$checkCompatibility(Enchantment other, CallbackInfoReturnable<Boolean> cir) {

        Enchantment self = (Enchantment) (Object) this;
        Enchantment override = VanillaOverrides.get(self);
        if (override != null) {
            // The override's own identity check compares against itself, not the vanilla enchantment.
            cir.setReturnValue(other != self && ((EnchantmentInvoker) override).ensorcellation$checkCompatibility(other));
        }
    }

}
