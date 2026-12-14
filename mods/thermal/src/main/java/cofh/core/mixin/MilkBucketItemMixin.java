package cofh.core.mixin;

import cofh.lib.api.effect.IMilkImmuneEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MilkBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Port: Forge's curative items. Milk keeps effects implementing {@link IMilkImmuneEffect} (upstream: effects whose
 * curative item list does not contain milk) and removes the rest.
 */
@Mixin (MilkBucketItem.class)
public abstract class MilkBucketItemMixin {

    @WrapOperation (method = "finishUsingItem", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean cofh$keepMilkImmuneEffects(LivingEntity entity, Operation<Boolean> original) {

        boolean immune = false;
        for (MobEffectInstance instance : entity.getActiveEffects()) {
            if (instance.getEffect() instanceof IMilkImmuneEffect) {
                immune = true;
                break;
            }
        }
        if (!immune) {
            return original.call(entity);
        }
        List<MobEffect> cured = new ArrayList<>();
        for (MobEffectInstance instance : entity.getActiveEffects()) {
            if (!(instance.getEffect() instanceof IMilkImmuneEffect)) {
                cured.add(instance.getEffect());
            }
        }
        boolean removed = false;
        for (MobEffect effect : cured) {
            removed |= entity.removeEffect(effect);
        }
        return removed;
    }

}
