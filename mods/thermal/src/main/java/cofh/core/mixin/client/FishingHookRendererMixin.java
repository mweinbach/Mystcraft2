package cofh.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge drew the fishing line from the hand holding any item that can cast ({@code ToolActions.FISHING_ROD_CAST});
 * vanilla only from the hand holding the vanilla rod, so a CoFH rod ({@link cofh.lib.item.FishingRodItemCoFH}) in the
 * main hand got its line from the other hand.
 */
@Mixin (FishingHookRenderer.class)
public abstract class FishingHookRendererMixin {

    @WrapOperation (method = "render(Lnet/minecraft/world/entity/projectile/FishingHook;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean cofh$holdingRod(ItemStack stack, Item item, Operation<Boolean> original) {

        return original.call(stack, item) || stack.getItem() instanceof cofh.lib.item.FishingRodItemCoFH;
    }

}
