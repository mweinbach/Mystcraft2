package cofh.uneffectual.mixin;

import cofh.uneffectual.Uneffectual;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Port: Forge filtered the inventory screen's sorted effects with {@code ForgeHooksClient::shouldRenderEffect}
 * (the effect's {@code IClientMobEffectExtensions.isVisibleInInventory}), which upstream turned off for configured
 * effects. The row spacing still counts every active effect, as on Forge.
 */
@Mixin (EffectRenderingInventoryScreen.class)
public abstract class EffectRenderingInventoryScreenMixin {

    @ModifyExpressionValue (
            method = "renderEffects",
            at = @At (value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;", remap = false)
    )
    private List<MobEffectInstance> uneffectual$hideEffects(List<MobEffectInstance> effects) {

        return Uneffectual.filterInventoryEffects(effects);
    }

}
