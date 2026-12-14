package cofh.core.mixin.client;

import cofh.lib.client.TextureStitchCallback;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires {@link TextureStitchCallback} once an atlas has its new sprites (Forge: TextureStitchEvent.Post).
 */
@Mixin (TextureAtlas.class)
public abstract class TextureAtlasMixin {

    @Inject (method = "reload", at = @At ("TAIL"))
    private void cofh$postStitch(TextureAtlas.Preparations preparations, CallbackInfo ci) {

        TextureStitchCallback.firePost((TextureAtlas) (Object) this);
    }

}
