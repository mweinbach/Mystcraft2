package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.CommonEvents;
import cofh.ensorcellation.event.SoulboundEvents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Ensorcellation's player hooks: Player overrides {@code actuallyHurt}, so the hurt and damage events are fired here
 * too; Air Affinity (BreakSpeed) and Soulbound's death drops.
 */
@Mixin (Player.class)
public abstract class PlayerMixin {

    @ModifyArg (method = "actuallyHurt", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"), index = 1)
    private float ensorcellation$playerHurt(DamageSource source, float amount) {

        return CommonEvents.handleLivingHurtEvent((Player) (Object) this, source, amount);
    }

    @ModifyVariable (method = "actuallyHurt", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getHealth()F", ordinal = 0), argsOnly = true)
    private float ensorcellation$playerDamage(float amount, @Local (argsOnly = true) DamageSource source) {

        return CommonEvents.handleLivingDamageEvent((Player) (Object) this, source, amount);
    }

    @ModifyReturnValue (method = "getDestroySpeed", at = @At ("RETURN"))
    private float ensorcellation$airAffinity(float speed) {

        return CommonEvents.handleBreakSpeedEvent((Player) (Object) this, speed);
    }

    @WrapOperation (method = "dropEquipment", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
    private void ensorcellation$soulbound(Inventory inventory, Operation<Void> original) {

        SoulboundEvents.handlePlayerDrops((Player) (Object) this, inventory, () -> original.call(inventory));
    }

}
