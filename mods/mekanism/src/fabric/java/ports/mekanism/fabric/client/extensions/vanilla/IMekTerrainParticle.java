/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge's {@code TerrainParticle.mekanism$updateSprite}, injected into {@link TerrainParticle} on Fabric: the particle takes
 * the sprite of the given block.
 */
public interface IMekTerrainParticle {

    default TerrainParticle mekanism$updateSprite(BlockState state, BlockPos pos) {
        TerrainParticle self = (TerrainParticle) this;
        self.setSprite(Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state));
        return self;
    }
}
