/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import mekanism.common.event.MekanismCommonEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ports.mekanism.fabric.common.MekanismGameHooks;
import ports.mekanism.fabric.common.MekanismAttributes;
import ports.mekanism.fabric.common.tool.ToolActions;
import ports.mekanism.lib.common.extensions.IForgeItemStack;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Shadow
    protected abstract void actuallyHurt(DamageSource source, float amount);

    @Unique
    private boolean mekanism$playerHurtReentry;

    @Inject(method = "createAttributes", at = @At("RETURN"))
    private static void mekanism$reach(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        MekanismAttributes.registerAttributes();
        cir.getReturnValue().add(MekanismAttributes.REACH_DISTANCE.get());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void mekanism$playerTickEnd(CallbackInfo ci) {
        MekanismCommonEvents.PLAYER_TICK_END.invoker().onPlayerTick((Player) (Object) this);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void mekanism$playerAttack(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!MekanismCommonEvents.LIVING_ATTACK.invoker().allowAttack((Player) (Object) this, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void mekanism$playerHurt(DamageSource source, float amount, CallbackInfo ci) {
        if (this.mekanism$playerHurtReentry) {
            return;
        }
        Player self = (Player) (Object) this;
        if (self.isInvulnerableTo(source)) {
            return;
        }
        float hurt = MekanismCommonEvents.LIVING_HURT.invoker().onLivingHurt(self, source, amount);
        if (hurt <= 0.0F) {
            ci.cancel();
            return;
        }
        if (hurt != amount) {
            this.mekanism$playerHurtReentry = true;
            try {
                this.actuallyHurt(source, hurt);
            } finally {
                this.mekanism$playerHurtReentry = false;
            }
            ci.cancel();
        }
    }

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void mekanism$breakSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        cir.setReturnValue(MekanismCommonEvents.BREAK_SPEED.invoker().getBreakSpeed(self, state, MekanismGameHooks.pollBreakPos(), cir.getReturnValueF()));
    }

    /**
     * Forge's 1.19.2 player patch damages any stack that can {@code SHIELD_BLOCK}. Vanilla only damages
     * {@link Items#SHIELD}, so a Mekanism shield would block without losing durability.
     */
    @Redirect(method = "hurtCurrentlyUsedShield", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean mekanism$shieldBlock(ItemStack stack, Item item) {
        if (item == Items.SHIELD) {
            return ((IForgeItemStack) (Object) stack).canPerformAction(ToolActions.SHIELD_BLOCK);
        }
        return stack.is(item);
    }

    @Redirect(method = "tryToStartFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean mekanism$anyElytra(ItemStack stack, Item item) {
        if (item == Items.ELYTRA) {
            return true;
        }
        return stack.is(item);
    }

    @Redirect(method = "tryToStartFallFlying", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/item/ElytraItem;isFlyEnabled(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean mekanism$canElytraFly(ItemStack stack) {
        return ((IForgeItemStack) (Object) stack).canElytraFly((Player) (Object) this);
    }
}
