package cofh.core.mixin;

import cofh.lib.api.item.ISecurableItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes dropped secured items permanent and invulnerable (Forge: Item#createEntity).
 */
@Mixin (ItemEntity.class)
public abstract class ItemEntityMixin {

    @Inject (method = "setItem", at = @At ("TAIL"))
    private void cofh$secureItem(ItemStack stack, CallbackInfo ci) {

        ISecurableItem.secureEntity((ItemEntity) (Object) this);
    }

}
