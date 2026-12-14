package cofh.redstonearsenal.mixin.client;

import cofh.redstonearsenal.item.FluxElytraItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: vanilla's cape layer only hides the cape under the vanilla elytra; the Flux Elytra hides it too, as on Forge.
 */
@Mixin (CapeLayer.class)
public abstract class CapeLayerMixin {

    @WrapOperation (method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean redstone_arsenal$fluxElytraHidesCape(ItemStack chest, Item item, Operation<Boolean> original) {

        return original.call(chest, item) || item == Items.ELYTRA && FluxElytraItem.hidesCape(chest);
    }

}
