/*
 * Mekanism 1.19.2 port - Fabric client hooks.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Extra bars drawn over an item in a slot, after its count and durability bar, as Forge's item decorators were. The
 * port's {@code ItemRenderer} mixin draws them at the end of {@code renderGuiItemDecorations}.
 */
public final class MekanismItemDecorators {

    private static final Map<Item, List<Decorator>> DECORATORS = new HashMap<>();

    private MekanismItemDecorators() {
    }

    public static synchronized void register(ItemLike item, Decorator decorator) {
        DECORATORS.computeIfAbsent(item.asItem(), i -> new ArrayList<>()).add(decorator);
    }

    public static void render(Font font, ItemStack stack, int xOffset, int yOffset, float blitOffset) {
        if (stack.isEmpty()) {
            return;
        }
        List<Decorator> decorators = DECORATORS.get(stack.getItem());
        if (decorators == null) {
            return;
        }
        for (Decorator decorator : decorators) {
            if (decorator.render(font, stack, xOffset, yOffset, blitOffset)) {
                RenderSystem.enableTexture();
                RenderSystem.enableDepthTest();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
            }
        }
    }

    @FunctionalInterface
    public interface Decorator {

        /**
         * @return {@code true} if the render state was changed and should be reset
         */
        boolean render(Font font, ItemStack stack, int xOffset, int yOffset, float blitOffset);
    }
}
