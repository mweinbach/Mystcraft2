/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.common;

import java.util.function.Supplier;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge adds a {@link Supplier} constructor to {@link StairBlock} so a stair can name its base block before that
 * block's registry object is created. The supplier is resolved when the stair is constructed, which is during block
 * registration, after the base block in the same register.
 */
public class SupplierStairBlock extends StairBlock {

    public SupplierStairBlock(Supplier<BlockState> state, BlockBehaviour.Properties properties) {
        super(state.get(), properties);
    }
}
