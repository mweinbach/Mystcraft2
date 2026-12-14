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

    /**
     * Port: Forge kept a hook alive for any item that can cast ({@code ToolActions.FISHING_ROD_CAST}); vanilla only for
     * the vanilla rod. CoFH rods ({@link cofh.lib.item.FishingRodItemCoFH}) keep their hooks too.
     */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation (method = "shouldStopFishing", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean cofh$holdingRod(ItemStack stack, net.minecraft.world.item.Item item, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original) {

        return original.call(stack, item) || stack.getItem() instanceof cofh.lib.item.FishingRodItemCoFH;
    }

}
