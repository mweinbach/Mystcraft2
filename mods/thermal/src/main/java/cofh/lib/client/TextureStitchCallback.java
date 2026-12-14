package cofh.lib.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.TextureAtlas;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Fired on the render thread after an atlas has been (re)stitched, so cached sprites can be looked up again.
 * Fired by {@code cofh.core.mixin.client.TextureAtlasMixin}.
 */
@Environment (EnvType.CLIENT)
public final class TextureStitchCallback {

    private static final List<Consumer<TextureAtlas>> POST = new CopyOnWriteArrayList<>();

    private TextureStitchCallback() {

    }

    public static void registerPost(Consumer<TextureAtlas> listener) {

        POST.add(listener);
    }

    public static void firePost(TextureAtlas atlas) {

        for (Consumer<TextureAtlas> listener : POST) {
            listener.accept(atlas);
        }
    }

}
