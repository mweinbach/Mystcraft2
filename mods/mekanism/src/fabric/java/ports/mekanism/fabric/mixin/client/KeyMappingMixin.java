/*
 * Mekanism 1.19.2 port - Fabric client mixins.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import mekanism.client.key.MekKeyBinding;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps Mekanism's key bindings out of vanilla's key lookup, so a Mekanism binding never takes a key from a vanilla
 * mapping (boost shares left control with sprint, details shares left shift with sneak). Mekanism's bindings poll
 * their own keys instead, and are told about presses so a tap between two ticks is not lost; see {@link MekKeyBinding}.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @Shadow
    @Final
    private static Map<InputConstants.Key, KeyMapping> MAP;

    @Inject(method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V", at = @At("TAIL"))
    private void mekanism$keepVanillaOwner(CallbackInfo ci) {
        if ((Object) this instanceof MekKeyBinding) {
            MekKeyBinding.keepVanillaOwners(MAP, ALL.values());
        }
    }

    @Inject(method = "set", at = @At("HEAD"))
    private static void mekanism$recordPress(InputConstants.Key key, boolean held, CallbackInfo ci) {
        MekKeyBinding.onKeyEvent(key, held);
    }

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void mekanism$keepVanillaOwners(CallbackInfo ci) {
        MekKeyBinding.keepVanillaOwners(MAP, ALL.values());
    }
}
