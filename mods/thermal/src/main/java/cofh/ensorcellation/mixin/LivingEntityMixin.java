package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.CommonEvents;
import cofh.ensorcellation.event.HorseEnchEvents;
import cofh.ensorcellation.event.ShieldEnchEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Ensorcellation's living entity hooks, where Forge fired its living events (see {@code CommonEvents}).
 */
@Mixin (LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow
    protected int lastHurtByPlayerTime;

    @Shadow
    protected Player lastHurtByPlayer;

    @Shadow
    protected int useItemRemaining;

    /**
     * LivingAttackEvent: Magic Edge, Frost Walker horse armor, shield enchantments.
     */
    @Inject (method = "hurt", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$livingAttack(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {

        LivingEntity living = (LivingEntity) (Object) this;
        if (living.level.isClientSide) {
            return;
        }
        CommonEvents.handleLivingAttackEvent(living, source);
        if (!HorseEnchEvents.handleLivingAttackEvent(living, source)) {
            cir.setReturnValue(false);
            return;
        }
        ShieldEnchEvents.handleLivingAttackEvent(living, source);
    }

    /**
     * LivingHurtEvent: damage before armor.
     */
    @ModifyArg (method = "actuallyHurt", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"), index = 1)
    private float ensorcellation$livingHurt(DamageSource source, float amount) {

        return CommonEvents.handleLivingHurtEvent((LivingEntity) (Object) this, source, amount);
    }

    /**
     * LivingDamageEvent: damage after armor and absorption, before health is lowered.
     */
    @ModifyVariable (method = "actuallyHurt", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getHealth()F", ordinal = 0), argsOnly = true)
    private float ensorcellation$livingDamage(float amount, @Local (argsOnly = true) DamageSource source) {

        return CommonEvents.handleLivingDamageEvent((LivingEntity) (Object) this, source, amount);
    }

    /**
     * LivingDropsEvent: extra death drops.
     */
    @Inject (method = "dropAllDeathLoot", at = @At ("TAIL"))
    private void ensorcellation$livingDrops(DamageSource source, CallbackInfo ci) {

        CommonEvents.handleLivingDropsEvent((LivingEntity) (Object) this, source, lastHurtByPlayerTime > 0);
    }

    /**
     * LivingExperienceDropEvent.
     */
    @ModifyExpressionValue (method = "dropExperience", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward()I"))
    private int ensorcellation$experienceDrop(int experience) {

        return CommonEvents.handleLivingExperienceDropEvent((LivingEntity) (Object) this, lastHurtByPlayer, experience);
    }

    /**
     * LivingEquipmentChangeEvent.
     */
    @Inject (method = "collectEquipmentChanges", at = @At ("RETURN"))
    private void ensorcellation$equipmentChange(CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {

        Map<EquipmentSlot, ItemStack> changes = cir.getReturnValue();
        if (changes != null && !changes.isEmpty()) {
            CommonEvents.handleLivingEquipmentChangeEvent((LivingEntity) (Object) this);
        }
    }

    /**
     * LivingTickEvent.
     */
    @Inject (method = "tick", at = @At ("HEAD"))
    private void ensorcellation$livingTick(CallbackInfo ci) {

        LivingEntity living = (LivingEntity) (Object) this;
        CommonEvents.handleLivingUpdateEvent(living);
        HorseEnchEvents.handleLivingUpdateEvent(living);
        ShieldEnchEvents.handleLivingUpdateEvent(living);
    }

    /**
     * LivingEntityUseItemEvent.Finish.
     */
    @WrapOperation (method = "completeUsingItem", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ensorcellation$itemUseFinish(ItemStack stack, Level level, LivingEntity entity, Operation<ItemStack> original) {

        ItemStack copy = stack.copy();
        ItemStack result = original.call(stack, level, entity);
        CommonEvents.handleItemUseFinish(entity, copy);
        return result;
    }

    /**
     * LivingEntityUseItemEvent.Tick: Quickdraw.
     */
    @Inject (method = "updateUsingItem", at = @At ("HEAD"))
    private void ensorcellation$itemUseTick(ItemStack stack, CallbackInfo ci) {

        if (!stack.isEmpty()) {
            useItemRemaining = CommonEvents.handleItemUseTick((LivingEntity) (Object) this, stack, useItemRemaining);
        }
    }

}
