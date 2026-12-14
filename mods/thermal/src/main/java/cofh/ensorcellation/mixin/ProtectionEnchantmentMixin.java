package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Damage protection of the overridden protection enchantments.
 */
@Mixin (ProtectionEnchantment.class)
public abstract class ProtectionEnchantmentMixin {

    @Inject (method = "getDamageProtection", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$damageProtection(int level, DamageSource source, CallbackInfoReturnable<Integer> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.getDamageProtection(level, source));
        }
    }

}
