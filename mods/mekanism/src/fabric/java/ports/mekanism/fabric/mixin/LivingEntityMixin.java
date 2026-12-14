/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import java.util.function.Consumer;
import mekanism.common.event.MekanismCommonEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ports.mekanism.fabric.common.MekanismAttributes;
import ports.mekanism.lib.common.extensions.IForgeItemStack;

/**
 * Equipment slots, elytra flight, the fall-landing sound, and the Mekanism living events at the points Forge posted its living
 * events. Players override hurt, so their attack and hurt hooks live on {@link PlayerMixin}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow
    protected int fallFlyTicks;

    @Shadow
    protected abstract void actuallyHurt(DamageSource source, float amount);

    @Unique
    private boolean mekanism$livingHurtReentry;

    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void mekanism$forgeAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        MekanismAttributes.registerAttributes();
        cir.getReturnValue().add(MekanismAttributes.SWIM_SPEED.get()).add(MekanismAttributes.STEP_HEIGHT_ADDITION.get());
    }

    @Redirect(method = "jumpInLiquid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 mekanism$swimJump(Vec3 motion, double x, double y, double z) {
        return motion.add(x, y * mekanism$swimSpeed(), z);
    }

    @Redirect(method = "travel", slice = @Slice(
          from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"),
          to = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInLava()Z")),
          at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"))
    private void mekanism$swimSpeed(LivingEntity entity, float speed, Vec3 travel) {
        entity.moveRelative(speed * mekanism$swimSpeed(), travel);
    }

    @Unique
    private float mekanism$swimSpeed() {
        AttributeInstance swim = ((LivingEntity) (Object) this).getAttribute(MekanismAttributes.SWIM_SPEED.get());
        return swim == null ? 1.0F : (float) swim.getValue();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void mekanism$livingTick(CallbackInfo ci) {
        MekanismCommonEvents.LIVING_TICK.invoker().onLivingTick((LivingEntity) (Object) this);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void mekanism$livingAttack(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        //Players fire the attack from PlayerMixin, before Player.hurt reaches this method
        if (!(self instanceof Player) && !MekanismCommonEvents.LIVING_ATTACK.invoker().allowAttack(self, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void mekanism$livingHurt(DamageSource source, float amount, CallbackInfo ci) {
        if (this.mekanism$livingHurtReentry) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isInvulnerableTo(source)) {
            return;
        }
        float hurt = MekanismCommonEvents.LIVING_HURT.invoker().onLivingHurt(self, source, amount);
        if (hurt <= 0.0F) {
            ci.cancel();
            return;
        }
        if (hurt != amount) {
            this.mekanism$livingHurtReentry = true;
            try {
                this.actuallyHurt(source, hurt);
            } finally {
                this.mekanism$livingHurtReentry = false;
            }
            ci.cancel();
        }
    }

    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void mekanism$livingJump(CallbackInfo ci) {
        MekanismCommonEvents.LIVING_JUMP.invoker().onLivingJump((LivingEntity) (Object) this);
    }

    @Inject(method = "getEquipmentSlotForItem", at = @At("HEAD"), cancellable = true)
    private static void mekanism$equipmentSlot(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> cir) {
        EquipmentSlot slot = ((IForgeItemStack) (Object) stack).getEquipmentSlot();
        if (slot != null) {
            cir.setReturnValue(slot);
        }
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean mekanism$anyElytra(ItemStack stack, Item item) {
        if (item != Items.ELYTRA) {
            return stack.is(item);
        }
        return true;
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/item/ElytraItem;isFlyEnabled(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean mekanism$elytraTick(ItemStack stack) {
        LivingEntity self = (LivingEntity) (Object) this;
        return ((IForgeItemStack) (Object) stack).canElytraFly(self) && ((IForgeItemStack) (Object) stack).elytraFlightTick(self, this.fallFlyTicks);
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V"))
    private void mekanism$elytraDamageAlreadyApplied(ItemStack stack, int amount, LivingEntity entity, Consumer<LivingEntity> onBroken) {
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/entity/LivingEntity;gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;)V"))
    private void mekanism$elytraGlideAlreadyEmitted(LivingEntity entity, GameEvent event) {
    }

    @Redirect(method = "playBlockFallSound", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/block/state/BlockState;getSoundType()Lnet/minecraft/world/level/block/SoundType;"))
    private SoundType mekanism$fallSound(BlockState state) {
        LivingEntity self = (LivingEntity) (Object) this;
        BlockPos pos = new BlockPos(self.getX(), self.getY() - 0.2D, self.getZ());
        return state.getSoundType(self.level, pos, self);
    }
}
