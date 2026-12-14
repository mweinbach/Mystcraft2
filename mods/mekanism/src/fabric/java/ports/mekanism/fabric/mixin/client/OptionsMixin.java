/*
 * Mekanism 1.19.2 port - Fabric client mixins.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin.client;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Earlier builds of the port saved Forge-style key modifiers after the key name ({@code key.keyboard.n:SHIFT}).
 * Mekanism's modifiers are fixed now, so the suffix is dropped when an old options file is read and the key itself
 * is kept.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {

    @ModifyArg(method = "processOptions", at = @At(value = "INVOKE",
          target = "Lcom/mojang/blaze3d/platform/InputConstants;getKey(Ljava/lang/String;)Lcom/mojang/blaze3d/platform/InputConstants$Key;"))
    private String mekanism$dropSavedModifier(String name) {
        int colon = name.indexOf(':');
        return colon == -1 ? name : name.substring(0, colon);
    }
}
