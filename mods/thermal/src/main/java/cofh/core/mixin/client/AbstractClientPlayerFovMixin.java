package cofh.core.mixin.client;

import cofh.lib.api.item.IFOVUpdateItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CoFH Core 1.12's FOV handler for {@link IFOVUpdateItem}s (1.12 Forge's FOVUpdateEvent): the item in use lowers the
 * final field of view modifier.
 */
@Mixin (AbstractClientPlayer.class)
public abstract class AbstractClientPlayerFovMixin {

    @ModifyExpressionValue (method = "getFieldOfViewModifier", at = @At (value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
    private float cofh$fovUpdateItem(float fovModifier) {

        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        ItemStack stack = player.getUseItem();
        if (player.isUsingItem() && stack.getItem() instanceof IFOVUpdateItem item) {
            return fovModifier - item.getFOVMod(stack, player);
        }
        return fovModifier;
    }

}
