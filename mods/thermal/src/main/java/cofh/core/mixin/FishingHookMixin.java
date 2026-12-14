package cofh.core.mixin;

import cofh.core.event.CoreCommonEvents;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fishing exhaustion, where Forge fired ItemFishedEvent: when the rod reels in loot.
 */
@Mixin (FishingHook.class)
public abstract class FishingHookMixin {

    @Inject (method = "retrieve", at = @At (value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/FishingRodHookedTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/projectile/FishingHook;Ljava/util/Collection;)V", ordinal = 1))
    private void cofh$itemFished(ItemStack rod, CallbackInfoReturnable<Integer> cir) {

        CoreCommonEvents.onItemFished((FishingHook) (Object) this);
    }

}
