/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Methods Forge adds to {@link Tier}, injected into it on Fabric. Vanilla tiers have no tag; Mekanism materials
 * override this with the block tag that needs that tier. Fabric mining still uses {@link Tier#getLevel()}.
 */
public interface IMekTier {

    @Nullable
    default TagKey<Block> mekanism$getTag() {
        return null;
    }
}
