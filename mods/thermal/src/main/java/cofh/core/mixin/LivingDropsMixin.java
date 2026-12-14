package cofh.core.mixin;

import cofh.core.event.LivingDropsEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Port: Forge's drop capture and {@code LivingDropsEvent} in {@code LivingEntity#dropAllDeathLoot}
 * ({@link LivingDropsEvents}); does nothing when Porting Lib's drop event carries CoFH's.
 */
@Mixin (LivingEntity.class)
public abstract class LivingDropsMixin {

    @Shadow
    protected int lastHurtByPlayerTime;

    @Inject (method = "dropAllDeathLoot", at = @At ("HEAD"))
    private void cofh$startDropCapture(DamageSource source, CallbackInfo ci) {

        LivingDropsEvents.startCapture((LivingEntity) (Object) this);
    }

    @Inject (method = "dropAllDeathLoot", at = @At ("RETURN"))
    private void cofh$livingDrops(DamageSource source, CallbackInfo ci) {

        LivingDropsEvents.finishCapture((LivingEntity) (Object) this, source, lastHurtByPlayerTime > 0);
    }

}
