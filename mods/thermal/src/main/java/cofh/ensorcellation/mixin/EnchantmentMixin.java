package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.FrostWalkerEnchantmentImp;
import cofh.ensorcellation.enchantment.override.MendingEnchantmentAlt;
import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla enchantments with an Ensorcellation override ({@link VanillaOverrides}): the item check and names, for the
 * enchantments whose class does not declare these methods.
 */
@Mixin (Enchantment.class)
public abstract class EnchantmentMixin {

    @Inject (method = "canEnchant", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.canEnchant(stack));
        }
    }

    @Inject (method = "getDescriptionId", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$descriptionId(CallbackInfoReturnable<String> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override instanceof FrostWalkerEnchantmentImp || override instanceof MendingEnchantmentAlt) {
            cir.setReturnValue(override.getDescriptionId());
        }
    }

}
