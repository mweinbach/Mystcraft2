package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ChorusFruitItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Enderference stops chorus fruit teleports (Forge's EntityTeleportEvent.ChorusFruit).
 */
@Mixin (ChorusFruitItem.class)
public abstract class ChorusFruitItemMixin {

    @WrapOperation (method = "finishUsingItem", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZ)Z"))
    private boolean cofh$enderference(LivingEntity entity, double x, double y, double z, boolean particles, Operation<Boolean> original) {

        return EffectEvents.canTeleport(entity) && original.call(entity, x, y, z, particles);
    }

}
