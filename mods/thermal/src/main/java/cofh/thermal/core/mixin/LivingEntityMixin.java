package cofh.thermal.core.mixin;

import cofh.thermal.core.item.DivingArmorItem;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Diving armor speeds up swimming (Forge: SWIM_SPEED attribute).
 */
@Mixin (LivingEntity.class)
public abstract class LivingEntityMixin {

    @ModifyArg (method = "travel", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V", ordinal = 0), index = 0)
    private float thermal$divingSwimSpeed(float speed) {

        return speed * DivingArmorItem.getSwimSpeedMultiplier((LivingEntity) (Object) this);
    }

}
