package cofh.lib.client.fluid;

import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FluidCoFH;
import cofh.lib.fluid.FluidStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;

import javax.annotation.Nullable;

/**
 * Registers world and GUI rendering for every CoFH fluid from its {@link IFluidRenderInfo}.
 */
@Environment (EnvType.CLIENT)
public final class FluidRenderRegistration {

    private FluidRenderRegistration() {

    }

    public static void registerAll() {

        for (FluidCoFH fluid : FluidCoFH.all()) {
            Fluid still = fluid.still() == null ? null : fluid.still().get();
            Fluid flowing = fluid.flowing() == null ? null : fluid.flowing().get();
            if (still == null) {
                continue;
            }
            IFluidRenderInfo info = FluidAttributes.of(still).getRenderInfo();
            SimpleFluidRenderHandler handler = new SimpleFluidRenderHandler(info.getStillTexture(), info.getFlowingTexture(), info.getOverlayTexture(), info.getTintColor() & 0xFFFFFF);
            FluidVariantRenderHandler variantHandler = new FluidVariantRenderHandler() {

                @Override
                public TextureAtlasSprite[] getSprites(FluidVariant variant) {

                    FluidStack stack = new FluidStack(variant, FluidStack.BUCKET_VOLUME);
                    return new TextureAtlasSprite[]{sprite(info.getStillTexture(stack)), sprite(info.getFlowingTexture(stack))};
                }

                @Override
                public int getColor(FluidVariant variant, @Nullable BlockAndTintGetter view, @Nullable BlockPos pos) {

                    return info.getTintColor(new FluidStack(variant, FluidStack.BUCKET_VOLUME));
                }
            };
            FluidRenderHandlerRegistry.INSTANCE.register(still, handler);
            FluidVariantRendering.register(still, variantHandler);
            if (flowing != null) {
                FluidRenderHandlerRegistry.INSTANCE.register(flowing, handler);
                FluidVariantRendering.register(flowing, variantHandler);
                BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), still, flowing);
            } else {
                BlockRenderLayerMap.INSTANCE.putFluid(still, RenderType.translucent());
            }
        }
    }

    private static TextureAtlasSprite sprite(net.minecraft.resources.ResourceLocation id) {

        return net.minecraft.client.Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

}
