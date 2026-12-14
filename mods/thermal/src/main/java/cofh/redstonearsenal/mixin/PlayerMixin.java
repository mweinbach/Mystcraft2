package cofh.redstonearsenal.mixin;

import cofh.redstonearsenal.event.RSAEvents;
import cofh.redstonearsenal.item.FluxSwordItem;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;

/**
 * Port: Forge's {@code LivingHurtEvent} (players override {@code actuallyHurt}), {@code LivingFallEvent} and
 * {@code PlayerFlyableFallEvent} for players, and {@code ToolActions.SWORD_SWEEP} (an uncharged Flux Sword cannot sweep).
 */
@Mixin (Player.class)
public abstract class PlayerMixin {

    @WrapMethod (method = "actuallyHurt")
    private void redstone_arsenal$livingHurt(DamageSource source, float amount, Operation<Void> original) {

        Player player = (Player) (Object) this;
        if (!player.isInvulnerableTo(source)) {
            amount = RSAEvents.handleLivingHurtEvent(player, source, amount);
            if (amount <= 0.0F) {
                return;
            }
        }
        original.call(source, amount);
    }

    @WrapMethod (method = "causeFallDamage")
    private boolean redstone_arsenal$livingFall(float distance, float multiplier, DamageSource source, Operation<Boolean> original) {

        Player player = (Player) (Object) this;
        if (player.getAbilities().mayfly) {
            RSAEvents.handlePlayerFlyableFallEvent(player);
        } else {
            multiplier = RSAEvents.handleLivingFallEvent(player, multiplier);
            if (multiplier < 0.0F) {
                return false;
            }
        }
        return original.call(distance, multiplier, source);
    }

    @WrapOperation (method = "attack", constant = @Constant (classValue = SwordItem.class))
    private boolean redstone_arsenal$canSweep(Object item, Operation<Boolean> original) {

        if (item instanceof FluxSwordItem sword) {
            ItemStack stack = ((Player) (Object) this).getMainHandItem();
            return sword.hasEnergy(stack, false) && original.call(item);
        }
        return original.call(item);
    }

}
