package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.MobCaptureEnchantment;
import cofh.ensorcellation.event.CommonEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Angler and Insight, where Forge fired ItemFishedEvent: when the rod reels in loot. Mob Capture (finished by the
 * port): when the rod reels in a hooked mob, it may be caught in a spawn egg instead of pulled.
 */
@Mixin (FishingHook.class)
public abstract class FishingHookMixin {

    @Inject (method = "retrieve", at = @At (value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/FishingRodHookedTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/projectile/FishingHook;Ljava/util/Collection;)V", ordinal = 1))
    private void ensorcellation$itemFished(ItemStack rod, CallbackInfoReturnable<Integer> cir) {

        CommonEvents.handleItemFishedEvent((FishingHook) (Object) this);
    }

    @WrapOperation (method = "retrieve", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;pullEntity(Lnet/minecraft/world/entity/Entity;)V"))
    private void ensorcellation$mobCapture(FishingHook hook, Entity hooked, Operation<Void> original, @Local (argsOnly = true) ItemStack rod) {

        Player angler = hook.getPlayerOwner();
        Enchantment mobCapture = cofh.lib.util.Utils.getEnchantment(cofh.lib.util.constants.ModIds.ID_ENSORCELLATION, cofh.core.util.references.EnsorcIDs.ID_MOB_CAPTURE);
        int level = mobCapture == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(mobCapture, rod);
        if (angler != null && level > 0 && MobCaptureEnchantment.tryCapture(hooked, angler, level)) {
            return;
        }
        original.call(hook, hooked);
    }

}
