package cofh.core.mixin.client;

import cofh.core.event.CoreClientEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Removes invisible keyword markers from item tooltips before drawing (Forge: RenderTooltipEvent.GatherComponents).
 */
@Mixin (Screen.class)
public abstract class ScreenMixin {

    @ModifyExpressionValue (method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V", at = @At (value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;getTooltipFromItem(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private List<Component> cofh$stripInvisibleKeywords(List<Component> tooltip) {

        return CoreClientEvents.stripInvisibleKeywords(tooltip);
    }

}
