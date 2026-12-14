package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lightning resistance and shock (Forge's EntityStruckByLightningEvent).
 */
@Mixin (LightningBolt.class)
public abstract class LightningBoltMixin {

    @WrapWithCondition (method = "tick", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;thunderHit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LightningBolt;)V"))
    private boolean cofh$struckByLightning(Entity entity, ServerLevel level, LightningBolt bolt) {

        return EffectEvents.onStruckByLightning(entity);
    }

}
