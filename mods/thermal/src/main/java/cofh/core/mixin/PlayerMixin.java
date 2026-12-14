package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Clarity's experience bonus (Forge's PlayerXpEvent.XpChange) and CoFH items that disable shields (Forge's
 * IForgeItem#canDisableShield, and the disabled shield's cooldown).
 */
@Mixin (Player.class)
public abstract class PlayerMixin {

    @ModifyVariable (method = "giveExperiencePoints", at = @At ("HEAD"), argsOnly = true)
    private int cofh$clarity(int amount) {

        return EffectEvents.modifyXpGain((Player) (Object) this, amount);
    }

    @WrapOperation (method = "blockUsingShield", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canDisableShield()Z"))
    private boolean cofh$canDisableShield(LivingEntity attacker, Operation<Boolean> original) {

        if (original.call(attacker)) {
            return true;
        }
        ItemStack stack = attacker.getMainHandItem();
        Player player = (Player) (Object) this;
        return stack.getItem() instanceof cofh.lib.api.item.IItemHooks hooks && hooks.canDisableShield(stack, player.getUseItem(), player, attacker);
    }

    /**
     * Port: Forge put the disabled shield itself on cooldown; vanilla always uses the vanilla shield. CoFH shields
     * ({@link cofh.lib.api.item.IShieldItem}) get the cooldown, as on Forge.
     */
    @org.spongepowered.asm.mixin.injection.ModifyArg (method = "disableShield", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V"), index = 0)
    private net.minecraft.world.item.Item cofh$disabledShieldCooldown(net.minecraft.world.item.Item item) {

        ItemStack shield = ((Player) (Object) this).getUseItem();
        return shield.getItem() instanceof cofh.lib.api.item.IShieldItem ? shield.getItem() : item;
    }

}
