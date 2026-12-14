package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ThornsEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Thorns override: items (shields, horse armor) and the configurable effect chance.
 */
@Mixin (ThornsEnchantment.class)
public abstract class ThornsEnchantmentMixin {

    @Inject (method = "canEnchant", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.canEnchant(stack));
        }
    }

    @Inject (method = "doPostHurt", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$doPostHurt(LivingEntity user, Entity attacker, int level, CallbackInfo ci) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            override.doPostHurt(user, attacker, level);
            ci.cancel();
        }
    }

}
