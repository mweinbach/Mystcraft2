package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
import cofh.thermalexpansion.block.light.BlockLight;
import cofh.thermalexpansion.block.light.ItemBlockLight;
import cofh.thermalexpansion.block.light.LightShapes;
import cofh.thermalexpansion.block.light.TileLight;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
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
 * Thermal Expansion 1.7.10's {@code RenderLight}: the Illuminator is a frame around a glowing core (Energized
 * Glowstone while uncoloured, the tinted Illuminator effect once coloured); the Lumium Lamps are a tinted lamp body,
 * the Radiant one with a translucent halo while lit. Lit parts glow (emissive). Each style's box is turned to the
 * light's alignment by {@link LightShapes}.
 */
@Environment (EnvType.CLIENT)
public class LightModel extends LegacyBakedModel {

    private static final ResourceLocation FRAME = new ResourceLocation("thermalexpansion:block/light/illuminator_frame");
    private static final ResourceLocation EFFECT = new ResourceLocation("thermalexpansion:block/light/illuminator_effect");
    private static final ResourceLocation LAMP = new ResourceLocation("thermalexpansion:block/light/lamp_effect");
    private static final ResourceLocation HALO = new ResourceLocation("thermalexpansion:block/light/lamp_halo");
    private static final ResourceLocation GLOWSTONE = new ResourceLocation("thermal:block/fluids/glowstone_still");
    private static final double D = 1 / 1024D;

    private static RenderMaterial cutoutEmissive;

    private final BlockLight.Type type;
    private final TextureAtlasSprite frame, effect, lamp, halo, glowstone;

    public static void register(ResourceLocation id, BlockLight.Type type) {

        LegacyModels.register(id, List.of(FRAME, EFFECT, LAMP, HALO, GLOWSTONE), (sprites, transforms) -> new LightModel(sprites, transforms, type));
    }

    public LightModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, BlockLight.Type type) {

        super(transforms, sprites.apply(type == BlockLight.Type.ILLUMINATOR ? FRAME : LAMP));
        this.type = type;
        frame = sprites.apply(FRAME);
        effect = sprites.apply(EFFECT);
        lamp = sprites.apply(LAMP);
        halo = sprites.apply(HALO);
        glowstone = sprites.apply(GLOWSTONE);
    }

    private static RenderMaterial cutoutEmissive() {

        if (cutoutEmissive == null) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer != null) {
                cutoutEmissive = renderer.materialFinder().blendMode(0, BlendMode.CUTOUT).emissive(0, true).disableAo(0, true).disableDiffuse(0, true).find();
            }
        }
        return cutoutEmissive;
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        int style, alignment, color, light;
        if (stack != null) {
            style = ItemBlockLight.getStyle(stack);
            alignment = 0;
            color = stack.getTag() != null && stack.getTag().contains("Color") ? stack.getTag().getInt("Color") & 0xFFFFFF : -1;
            light = 15;
        } else {
            Integer s = data.get(TileLight.STYLE);
            if (s == null) {
                return;
            }
            style = s;
            alignment = data.get(TileLight.ALIGNMENT) == null ? 0 : data.get(TileLight.ALIGNMENT);
            color = data.get(TileLight.COLOR) == null ? -1 : data.get(TileLight.COLOR);
            light = data.get(TileLight.LIGHT) == null ? 0 : data.get(TileLight.LIGHT);
        }
        style = Math.floorMod(style, LightShapes.STYLES);
        double[] m = LightShapes.MODELS[style];
        boolean lit = light > 0;
        int tint = TileLight.renderColor(color == -1 ? TileLight.WHITE : color, light);
        switch (type) {
            case ILLUMINATOR -> {
                // Core (1.7.10 renderCenter), then the frame around it.
                TextureAtlasSprite core = color == -1 ? glowstone : effect;
                int coreColor = color == -1 ? 0xFFFFFFFF : tint;
                box(emitter, style, alignment, m, -2 * D, core, lit ? translucent(true) : translucent(false), coreColor);
                box(emitter, style, alignment, m, 0, frame, cutout(), 0xFFFFFFFF);
            }
            case LUMIUM_LAMP, RADIANT_LAMP -> {
                box(emitter, style, alignment, m, 0, lamp, lit ? cutoutEmissive() : cutout(), tint);
                if (type == BlockLight.Type.RADIANT_LAMP && lit && stack == null) {
                    box(emitter, style, alignment, m, 2 * D + 1 / 16D - D, halo, translucent(true), (tint & 0x00FFFFFF) | 0x7F000000);
                }
            }
        }
    }

    /** One style box grown by {@code grow} (negative shrinks), each face turned by {@link LightShapes#transform}. */
    private static void box(QuadEmitter emitter, int style, int alignment, double[] m, double grow, TextureAtlasSprite sprite, RenderMaterial material, int color) {

        float x0 = (float) (m[0] - grow), y0 = (float) (m[1] - grow), z0 = (float) (m[2] - grow);
        float x1 = (float) (m[3] + grow), y1 = (float) (m[4] + grow), z1 = (float) (m[5] + grow);
        for (Direction face : Direction.values()) {
            switch (face) {
                case DOWN -> emitter.square(face, x0, z0, x1, z1, y0);
                case UP -> emitter.square(face, x0, 1 - z1, x1, 1 - z0, 1 - y1);
                case WEST -> emitter.square(face, z0, y0, z1, y1, x0);
                case EAST -> emitter.square(face, 1 - z1, y0, 1 - z0, y1, 1 - x1);
                case NORTH -> emitter.square(face, 1 - x1, y0, 1 - x0, y1, z0);
                case SOUTH -> emitter.square(face, x0, y0, x1, y1, 1 - z1);
            }
            emitter.spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV);
            for (int i = 0; i < 4; i++) {
                double[] p = LightShapes.transform(style, alignment, emitter.x(i), emitter.y(i), emitter.z(i));
                emitter.pos(i, (float) p[0], (float) p[1], (float) p[2]);
            }
            double[] o = LightShapes.transform(style, alignment, 0.5, 0.5, 0.5);
            double[] n = LightShapes.transform(style, alignment, 0.5 + face.getStepX(), 0.5 + face.getStepY(), 0.5 + face.getStepZ());
            emitter.nominalFace(Direction.getNearest((float) (n[0] - o[0]), (float) (n[1] - o[1]), (float) (n[2] - o[2])));
            emitter.cullFace(null);
            emitter.spriteColor(0, color, color, color, color);
            if (material != null) {
                emitter.material(material);
            }
            emitter.emit();
        }
    }

}
