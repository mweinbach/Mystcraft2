package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enchanting costs and max level of the vanilla enchantments Ensorcellation overrides ({@link VanillaOverrides}).
 * {@code LootBonusEnchantment} and {@code ProtectionEnchantment} also back enchantments without an override (Fortune,
 * Luck of the Sea), which keep vanilla's values.
 */
@Mixin ({ProtectionEnchantment.class, FireAspectEnchantment.class, FrostWalkerEnchantment.class, KnockbackEnchantment.class, LootBonusEnchantment.class, ThornsEnchantment.class, MendingEnchantment.class})
public abstract class VanillaEnchantmentsMixin {

    @Inject (method = "getMinCost", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$minCost(int level, CallbackInfoReturnable<Integer> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.getMinCost(level));
        }
    }

    @Inject (method = "getMaxCost", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$maxCost(int level, CallbackInfoReturnable<Integer> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.getMaxCost(level));
        }
    }

    @Inject (method = "getMaxLevel", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$maxLevel(CallbackInfoReturnable<Integer> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.getMaxLevel());
        }
    }

}
