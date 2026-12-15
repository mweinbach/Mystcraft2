package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
import cofh.thermalexpansion.block.ender.TileTesseract;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Function;

/**
 * Thermal Expansion 4 (1.7.10)'s {@code RenderTesseract}: a frame cube with the Tesseract texture outside and inner
 * walls 0.1875 in (animated "active" textures when the Tesseract is tuned and enabled), and a core of still Resonant
 * Ender (0.15 - 0.85) while it is not tuned. A tuned Tesseract's core is the starfield drawn by
 * {@link RenderTesseract}. The Tesseract Frame items are the frame without a core (empty) or with the Ender core (full),
 * as 1.7.10's {@code BlockFrame} drew them.
 */
@Environment (EnvType.CLIENT)
public class TesseractModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/ender/";
    private static final float INSET = 0.1875F;
    private static final int WHITE = 0xFFFFFFFF;

    public enum Kind {
        BLOCK, FRAME_EMPTY, FRAME_FULL
    }

    private final TextureAtlasSprite frame;
    private final TextureAtlasSprite inner;
    private final TextureAtlasSprite frameActive;
    private final TextureAtlasSprite innerActive;
    private final TextureAtlasSprite ender;
    private final Kind kind;

    public static List<ResourceLocation> sprites() {

        return List.of(new ResourceLocation(TEX + "tesseract"), new ResourceLocation(TEX + "tesseract_inner"),
                new ResourceLocation(TEX + "tesseract_active"), new ResourceLocation(TEX + "tesseract_inner_active"),
                new ResourceLocation("thermal:block/fluids/ender_still"));
    }

    public static LegacyModels.Factory factory(Kind kind) {

        return (sprites, transforms) -> new TesseractModel(sprites, transforms, kind);
    }

    private TesseractModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, Kind kind) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "tesseract")));
        frame = sprites.apply(new ResourceLocation(TEX + "tesseract"));
        inner = sprites.apply(new ResourceLocation(TEX + "tesseract_inner"));
        frameActive = sprites.apply(new ResourceLocation(TEX + "tesseract_active"));
        innerActive = sprites.apply(new ResourceLocation(TEX + "tesseract_inner_active"));
        ender = sprites.apply(new ResourceLocation("thermal:block/fluids/ender_still"));
        this.kind = kind;
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        boolean frameOn = false;
        boolean coreOn = false;
        if (stack == null) {
            Boolean f = data.get(TileTesseract.FRAME_ACTIVE);
            Boolean c = data.get(TileTesseract.CORE_ACTIVE);
            if (f == null) {
                return;
            }
            frameOn = f;
            coreOn = c != null && c;
        }
        for (Direction d : Direction.values()) {
            face(emitter, d, 0, 1, frameOn ? frameActive : frame, cutout(), WHITE);
            innerWall(emitter, d, INSET, frameOn ? innerActive : inner, cutout(), WHITE);
        }
        if (kind == Kind.FRAME_EMPTY || coreOn) {
            return;
        }
        cube(emitter, 0.15F, 0.85F, ender, translucent(false), WHITE);
    }

}
