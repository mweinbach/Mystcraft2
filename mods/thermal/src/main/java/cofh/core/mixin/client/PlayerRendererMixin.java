package cofh.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge holds every charged {@link CrossbowItem} in the crossbow arm pose; vanilla only the vanilla crossbow.
 */
@Mixin (PlayerRenderer.class)
public abstract class PlayerRendererMixin {

    @WrapOperation (method = "getArmPose", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean cofh$crossbowPose(ItemStack stack, Item item, Operation<Boolean> original) {

        return original.call(stack, item) || item == Items.CROSSBOW && stack.getItem() instanceof CrossbowItem;
    }

}
