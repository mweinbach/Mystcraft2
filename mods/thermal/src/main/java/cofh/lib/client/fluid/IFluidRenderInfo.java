package cofh.lib.client.fluid;

import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FluidStack;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.math.Vector3f;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;

import javax.annotation.Nullable;

/**
 * Client-side description of how a CoFH fluid looks: block textures, tint, overlay and fog. Fluids that CoFH does not
 * own are described through Fabric's {@link FluidVariantRendering}.
 */
public interface IFluidRenderInfo {

    ResourceLocation MISSING = new ResourceLocation("minecraft", "missingno");

    IFluidRenderInfo DEFAULT = new IFluidRenderInfo() {

    };

    static IFluidRenderInfo of(Fluid fluid) {

        if (FluidAttributes.isCoFH(fluid)) {
            return FluidAttributes.of(fluid).getRenderInfo();
        }
        return new IFluidRenderInfo() {

            @Override
            public ResourceLocation getStillTexture() {

                return sprite(fluid, 0);
            }

            @Override
            public ResourceLocation getFlowingTexture() {

                return sprite(fluid, 1);
            }

            @Override
            public int getTintColor() {

                return FluidVariantRendering.getColor(FluidVariant.of(fluid));
            }

            @Override
            public int getTintColor(FluidStack stack) {

                return FluidVariantRendering.getColor(stack.variant());
            }

            @Override
            public ResourceLocation getStillTexture(FluidStack stack) {

                TextureAtlasSprite[] sprites = FluidVariantRendering.getSprites(stack.variant());
                return sprites != null && sprites.length > 0 && sprites[0] != null ? sprites[0].getName() : MISSING;
            }
        };
    }

    private static ResourceLocation sprite(Fluid fluid, int index) {

        TextureAtlasSprite[] sprites = FluidVariantRendering.getSprites(FluidVariant.of(fluid));
        if (sprites == null || sprites.length == 0) {
            return MISSING;
        }
        TextureAtlasSprite sprite = sprites[Math.min(index, sprites.length - 1)];
        return sprite == null ? MISSING : sprite.getName();
    }

    default ResourceLocation getStillTexture() {

        return MISSING;
    }

    default ResourceLocation getFlowingTexture() {

        return getStillTexture();
    }

    @Nullable
    default ResourceLocation getOverlayTexture() {

        return null;
    }

    /**
     * Full-screen texture drawn while the camera is inside the fluid, or null for none.
     */
    @Nullable
    default ResourceLocation getRenderOverlayTexture(Minecraft mc) {

        return null;
    }

    /**
     * ARGB.
     */
    default int getTintColor() {

        return 0xFFFFFFFF;
    }

    default int getTintColor(FluidStack stack) {

        return getTintColor();
    }

    default ResourceLocation getStillTexture(FluidStack stack) {

        return getStillTexture();
    }

    default ResourceLocation getFlowingTexture(FluidStack stack) {

        return getFlowingTexture();
    }

    default Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {

        return fluidFogColor;
    }

    default void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {

    }

}
