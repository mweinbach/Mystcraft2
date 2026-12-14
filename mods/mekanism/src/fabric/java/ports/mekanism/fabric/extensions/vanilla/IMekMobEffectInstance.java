/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Forge's curative items for {@link net.minecraft.world.effect.MobEffectInstance}, injected into it on Fabric. Fabric
 * has no per-effect cure list, so milk, the only cure vanilla knows, cures every effect.
 */
public interface IMekMobEffectInstance {

    default boolean mekanism$isCurativeItem(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET);
    }
}
