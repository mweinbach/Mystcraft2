package cofh.nonvflash.mixin;

import cofh.nonvflash.NoNVFlash;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Port: upstream cancelled {@code getNightVisionScale} at HEAD and returned its own value; a MixinExtras
 * {@code @WrapMethod} that never calls the original does the same and composes with other wrappers.
 */
@Mixin (GameRenderer.class)
public abstract class GameRendererMixin {

    @WrapMethod (method = "getNightVisionScale")
    private static float nonvflash$getNightVisionScale(LivingEntity living, float partialTicks, Operation<Float> original) {

        return NoNVFlash.getNightVisionScale(living);
    }

}
