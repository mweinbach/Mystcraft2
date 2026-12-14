package cofh.redstonearsenal.mixin;

import cofh.redstonearsenal.event.RSAEvents;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Port: where Forge fired {@code LivingAttackEvent}, {@code LivingHurtEvent} and {@code LivingEquipmentChangeEvent},
 * Redstone Arsenal's handlers ({@link RSAEvents}) run: flux shielding, flux armor energy use and the Flux Trident.
 */
@Mixin (LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject (method = "hurt", at = @At ("HEAD"), cancellable = true)
    private void redstone_arsenal$livingAttack(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {

        LivingEntity living = (LivingEntity) (Object) this;
        if (!living.level.isClientSide && !RSAEvents.handleLivingAttackEvent(living, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    @WrapMethod (method = "actuallyHurt")
    private void redstone_arsenal$livingHurt(DamageSource source, float amount, Operation<Void> original) {

        LivingEntity living = (LivingEntity) (Object) this;
        if (!living.isInvulnerableTo(source)) {
            amount = RSAEvents.handleLivingHurtEvent(living, source, amount);
            if (amount <= 0.0F) {
                return;
            }
        }
        original.call(source, amount);
    }

    @WrapOperation (method = "collectEquipmentChanges", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean redstone_arsenal$equipmentChange(ItemStack from, ItemStack to, Operation<Boolean> original, @Local EquipmentSlot slot) {

        boolean matches = original.call(from, to);
        if (!matches) {
            RSAEvents.handleLivingEquipmentChangeEvent((LivingEntity) (Object) this, slot, from, to);
        }
        return matches;
    }

}
