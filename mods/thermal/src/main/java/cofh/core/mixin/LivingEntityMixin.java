package cofh.core.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import cofh.core.event.ArmorEvents;
import cofh.core.event.CoreCommonEvents;
import cofh.core.event.EffectEvents;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.alchemy.PotionUtils;
import java.util.Collection;
import java.util.OptionalInt;
import cofh.lib.api.event.ShieldBlockCallback;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static cofh.core.init.CoreMobEffects.*;

/**
 * @author King Lemming and Hek
 */
@Mixin (LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow
    public abstract ItemStack getUseItem();

    @Inject (
            method = "canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
            at = @At ("HEAD"),
            cancellable = true
    )
    private void cancelEffectApplication(MobEffectInstance effectInstance, CallbackInfoReturnable<Boolean> callback) {

        LivingEntity living = (LivingEntity) (Object) this;

        if (!ArmorEvents.isEffectApplicable(living, effectInstance)) {
            callback.setReturnValue(false);
            return;
        }
        if (effectInstance.getEffect() == CHILLED.get() && living.hasEffect(COLD_RESISTANCE.get())) {
            callback.setReturnValue(false);
        }
        if (effectInstance.getEffect() == SHOCKED.get() && living.hasEffect(LIGHTNING_RESISTANCE.get())) {
            callback.setReturnValue(false);
        }
    }

    @Inject (
            method = "canFreeze()Z",
            at = @At ("HEAD"),
            cancellable = true
    )
    private void cancelFreeze(CallbackInfoReturnable<Boolean> callback) {

        LivingEntity living = (LivingEntity) (Object) this;

        if (living.hasEffect(COLD_RESISTANCE.get())) {
            callback.setReturnValue(false);
        }
    }

    @Inject (
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At ("HEAD"),
            cancellable = true
    )
    private void cancelHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> callback) {

        LivingEntity living = (LivingEntity) (Object) this;

        if (!living.level.isClientSide && !ArmorEvents.onLivingAttack(living, source, amount)) {
            callback.setReturnValue(false);
            return;
        }
        if (source.isFire()) {
            living.removeEffect(CHILLED.get());
            //MobEffectInstance instance = living.getEffect(CHILLED.get());
            //if (instance != null) {
            //    living.removeEffect(CHILLED.get());
            //    int amplifier = instance.getAmplifier() - 1;
            //    if (amplifier >= 0) {
            //        MobEffectInstance hidden = instance.hiddenEffect;
            //        int duration = instance.getDuration();
            //        while (hidden != null && hidden.getAmplifier() >= amplifier) {
            //            duration = Math.max(duration, hidden.getDuration());
            //            hidden = hidden.hiddenEffect;
            //        }
            //        living.addEffect(new MobEffectInstance(CHILLED.get(), duration, amplifier, instance.isAmbient(), instance.isVisible(), instance.showIcon(), hidden, instance.getFactorData()));
            //    }
            //}
        }
        if (!source.isBypassMagic()) {
            if (source.isExplosion() && living.hasEffect(EXPLOSION_RESISTANCE.get())) {
                callback.setReturnValue(false);
            }
            if (source.isMagic() && living.hasEffect(MAGIC_RESISTANCE.get())) {
                callback.setReturnValue(false);
            }
            if (source == DamageSource.FREEZE && living.hasEffect(COLD_RESISTANCE.get())) {
                callback.setReturnValue(false);
            }
            if (source == DamageSource.LIGHTNING_BOLT && living.hasEffect(LIGHTNING_RESISTANCE.get())) {
                callback.setReturnValue(false);
            }
        }
    }

    @Inject (
            method = "updateInvisibilityStatus()V",
            at = @At ("HEAD"),
            cancellable = true
    )
    private void trueInvisibility(CallbackInfo callback) {

        LivingEntity living = (LivingEntity) (Object) this;
        if (living.hasEffect(TRUE_INVISIBILITY.get())) {
            living.removeEffectParticles();
            living.setInvisible(true);
            callback.cancel();
        }
    }

    // region EFFECT EVENTS
    @Inject (method = "onEffectAdded", at = @At ("TAIL"))
    private void cofh$effectAdded(MobEffectInstance effect, Entity source, CallbackInfo ci) {

        EffectEvents.onEffectAdded((LivingEntity) (Object) this, effect);
    }

    @Inject (method = "onEffectRemoved", at = @At ("TAIL"))
    private void cofh$effectRemoved(MobEffectInstance effect, CallbackInfo ci) {

        EffectEvents.onEffectRemoved((LivingEntity) (Object) this, effect);
    }

    @ModifyReturnValue (method = "getVisibilityPercent", at = @At ("RETURN"))
    private double cofh$visibility(double visibility) {

        return EffectEvents.modifyVisibility((LivingEntity) (Object) this, visibility);
    }

    @WrapOperation (method = "updateInvisibilityStatus", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/alchemy/PotionUtils;getColor(Ljava/util/Collection;)I"))
    private int cofh$potionColor(Collection<MobEffectInstance> effects, Operation<Integer> original) {

        OptionalInt color = EffectEvents.potionColor(effects);
        return color.isPresent() ? color.getAsInt() : original.call(effects);
    }

    /**
     * Where Forge fired LivingFallEvent: slime bounces and armor fall resistance.
     */
    @WrapMethod (method = "causeFallDamage")
    private boolean cofh$fall(float distance, float multiplier, DamageSource source, Operation<Boolean> original) {

        LivingEntity living = (LivingEntity) (Object) this;
        if (!CoreCommonEvents.onLivingFall(living, distance)) {
            return false;
        }
        return original.call(ArmorEvents.modifyFallDistance(living, distance), multiplier, source);
    }
    // endregion

    /**
     * Port: Forge's {@code IForgeItem#onEntitySwing}; CoFH items may cancel the swing (powered tools animate instead).
     */
    @Inject (method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At ("HEAD"), cancellable = true)
    private void cofh$onEntitySwing(net.minecraft.world.InteractionHand hand, boolean updateSelf, CallbackInfo ci) {

        LivingEntity living = (LivingEntity) (Object) this;
        ItemStack stack = living.getItemInHand(hand);
        if (!stack.isEmpty() && stack.getItem() instanceof cofh.lib.api.item.IItemHooks hooks && hooks.onEntitySwing(stack, living)) {
            ci.cancel();
        }
    }


    // region SHIELDS
    /**
     * Port: upstream CoFH Core's shield capability check; CoFH shields implement {@link cofh.lib.api.item.IShieldItem}.
     */
    @Inject (method = "isDamageSourceBlocked", at = @At ("HEAD"), cancellable = true)
    private void cofh$shieldCanBlock(DamageSource source, CallbackInfoReturnable<Boolean> cir) {

        ItemStack shield = this.getUseItem();
        if (shield.getItem() instanceof cofh.lib.api.item.IShieldItem item) {
            cir.setReturnValue(item.canBlock(shield, (LivingEntity) (Object) this, source));
        }
    }

    /**
     * Port: where Forge fired {@code ShieldBlockEvent}: CoFH's {@link ShieldBlockCallback} (CoFH shields answer it through
     * {@code ShieldEvents}). A cancelled block lets the whole hit through, as if the shield were not raised.
     */
    @WrapOperation (method = "hurt", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isDamageSourceBlocked(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean cofh$shieldBlock(LivingEntity living, DamageSource source, Operation<Boolean> original, @Local (argsOnly = true) float amount, @Share ("cofh$shieldBlock") LocalRef<ShieldBlockCallback.ShieldBlock> shared) {

        if (!original.call(living, source)) {
            return false;
        }
        ShieldBlockCallback.ShieldBlock block = ShieldBlockCallback.fire(living, source, amount);
        if (block.isCanceled()) {
            return false;
        }
        shared.set(block);
        return true;
    }

    /**
     * Port: Forge's {@code ShieldBlockEvent#shieldTakesDamage}.
     */
    @WrapOperation (method = "hurt", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurtCurrentlyUsedShield(F)V"))
    private void cofh$shieldTakesDamage(LivingEntity living, float amount, Operation<Void> original, @Share ("cofh$shieldBlock") LocalRef<ShieldBlockCallback.ShieldBlock> shared) {

        ShieldBlockCallback.ShieldBlock block = shared.get();
        if (block == null || block.shieldTakesDamage()) {
            original.call(living, amount);
        }
    }

    /**
     * Port: Forge's {@code ShieldBlockEvent#getBlockedDamage}. Vanilla zeroes the damage of a blocked hit; the part the
     * shield did not block goes through. Applied right after the block (at {@code animationSpeed = 1.5F}).
     */
    @ModifyVariable (method = "hurt", argsOnly = true, at = @At (value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;animationSpeed:F", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private float cofh$partialShieldBlock(float amount, @Share ("cofh$shieldBlock") LocalRef<ShieldBlockCallback.ShieldBlock> shared) {

        ShieldBlockCallback.ShieldBlock block = shared.get();
        return block == null ? amount : amount + block.getOriginalBlockedDamage() - block.getBlockedDamage();
    }
    // endregion

}
