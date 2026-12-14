package cofh.core.mixin.client;

import cofh.lib.client.model.SeparateTransformsModel;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Port: Forge's {@code forge:separate_transforms} models pick a model per display perspective; here
 * {@link SeparateTransformsModel.Baked} models are swapped for the perspective's model before rendering.
 */
@Mixin (ItemRenderer.class)
public abstract class ItemRendererMixin {

    @ModifyVariable (method = "render", at = @At ("HEAD"), argsOnly = true)
    private BakedModel cofh$separateTransforms(BakedModel model, @Local (argsOnly = true) ItemTransforms.TransformType transformType) {

        return model instanceof SeparateTransformsModel.Baked separate ? separate.forPerspective(transformType) : model;
    }

}
