package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.item.enchantment.MendingEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The configurable treasure status of the Frost Walker and Mending overrides.
 */
@Mixin ({FrostWalkerEnchantment.class, MendingEnchantment.class})
public abstract class TreasureEnchantmentsMixin {

    @Inject (method = "isTreasureOnly", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$treasure(CallbackInfoReturnable<Boolean> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.isTreasureOnly());
        }
    }

}
