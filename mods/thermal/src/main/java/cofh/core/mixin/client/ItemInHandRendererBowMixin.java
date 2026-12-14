package cofh.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's first-person renderer treats every {@link BowItem} and {@link CrossbowItem} like the vanilla bow and
 * crossbow (hand selection while drawing, the charged-crossbow pose); vanilla only checks its own items. CoFH bows and
 * crossbows (Redstone Arsenal's) are drawn like Forge draws them.
 */
@Mixin (ItemInHandRenderer.class)
public abstract class ItemInHandRendererBowMixin {

    @WrapOperation (method = {"isChargedCrossbow", "selectionUsingItemWhileHoldingBowLike", "evaluateWhichHandsToRender"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean cofh$bowLike(ItemStack stack, Item item, Operation<Boolean> original) {

        return original.call(stack, item) || isBowLike(stack, item);
    }

    @WrapOperation (method = "renderArmWithItem", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean cofh$crossbow(ItemStack stack, Item item, Operation<Boolean> original) {

        return original.call(stack, item) || isBowLike(stack, item);
    }

    private static boolean isBowLike(ItemStack stack, Item item) {

        return item == Items.CROSSBOW && stack.getItem() instanceof CrossbowItem || item == Items.BOW && stack.getItem() instanceof BowItem;
    }

}
