package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.attachments.cover.Cover;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Renders covers: the covering block's model squashed onto one side of the duct, with a hole where the duct or its
 * attachment passes through (1.12's {@code CoverRenderer} and {@code CoverHoleRender}).
 */
@Environment (EnvType.CLIENT)
public final class CoverRenderer {

    private CoverRenderer() {

    }

    public static void render(RenderContext context, Cover cover, DuctRenderData data, BlockAndTintGetter world, BlockPos pos) {

    }

}
