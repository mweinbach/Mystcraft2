/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * Forge's {@code IShapedRecipe} dimensions, injected into {@link ShapedRecipe} on Fabric.
 */
public interface IMekShapedRecipe {

    default int getRecipeWidth() {
        return ((ShapedRecipe) this).getWidth();
    }

    default int getRecipeHeight() {
        return ((ShapedRecipe) this).getHeight();
    }
}
