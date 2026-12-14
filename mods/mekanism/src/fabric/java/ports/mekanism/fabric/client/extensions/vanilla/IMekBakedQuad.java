/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

/**
 * Forge's per-quad ambient occlusion flag, injected into {@link net.minecraft.client.renderer.block.model.BakedQuad}
 * on Fabric. Vanilla quads are always occluded by the model's own setting.
 */
public interface IMekBakedQuad {

    default boolean hasAmbientOcclusion() {
        return true;
    }
}
