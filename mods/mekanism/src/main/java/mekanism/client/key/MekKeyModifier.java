/*
 * Mekanism 1.19.2 port - native Fabric replacement for Forge's key modifiers.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * A modifier key a {@link MekKeyBinding} needs held, as Forge's {@code KeyModifier} did. The modifier is fixed when the
 * binding is built: the vanilla controls screen can rebind the key but not the modifier.
 */
public enum MekKeyModifier {
    CONTROL("mekanism.key.modifier.control") {
        @Override
        public boolean matches(InputConstants.Key key) {
            int keyCode = key.getValue();
            if (Minecraft.ON_OSX) {
                return keyCode == GLFW.GLFW_KEY_LEFT_SUPER || keyCode == GLFW.GLFW_KEY_RIGHT_SUPER;
            }
            return keyCode == GLFW.GLFW_KEY_LEFT_CONTROL || keyCode == GLFW.GLFW_KEY_RIGHT_CONTROL;
        }

        @Override
        public boolean isActive(@Nullable MekKeyConflictContext conflictContext) {
            return Screen.hasControlDown();
        }
    },
    SHIFT("mekanism.key.modifier.shift") {
        @Override
        public boolean matches(InputConstants.Key key) {
            int keyCode = key.getValue();
            return keyCode == GLFW.GLFW_KEY_LEFT_SHIFT || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT;
        }

        @Override
        public boolean isActive(@Nullable MekKeyConflictContext conflictContext) {
            return Screen.hasShiftDown();
        }
    },
    ALT("mekanism.key.modifier.alt") {
        @Override
        public boolean matches(InputConstants.Key key) {
            int keyCode = key.getValue();
            return keyCode == GLFW.GLFW_KEY_LEFT_ALT || keyCode == GLFW.GLFW_KEY_RIGHT_ALT;
        }

        @Override
        public boolean isActive(@Nullable MekKeyConflictContext conflictContext) {
            return Screen.hasAltDown();
        }
    },
    NONE(null) {
        @Override
        public boolean matches(InputConstants.Key key) {
            return false;
        }

        @Override
        public boolean isActive(@Nullable MekKeyConflictContext conflictContext) {
            //Outside the game (in a screen) an unmodified binding is inactive while any modifier is held, as with Forge
            if (conflictContext != null && !conflictContext.conflicts(MekKeyConflictContext.IN_GAME)) {
                for (MekKeyModifier modifier : MODIFIER_VALUES) {
                    if (modifier.isActive(conflictContext)) {
                        return false;
                    }
                }
            }
            return true;
        }
    };

    private static final MekKeyModifier[] MODIFIER_VALUES = {SHIFT, CONTROL, ALT};

    @Nullable
    private final String translationKey;

    MekKeyModifier(@Nullable String translationKey) {
        this.translationKey = translationKey;
    }

    public static boolean isKeyCodeModifier(InputConstants.Key key) {
        for (MekKeyModifier modifier : MODIFIER_VALUES) {
            if (modifier.matches(key)) {
                return true;
            }
        }
        return false;
    }

    public abstract boolean matches(InputConstants.Key key);

    public abstract boolean isActive(@Nullable MekKeyConflictContext conflictContext);

    public Component getCombinedName(Component keyName) {
        if (translationKey == null) {
            return keyName;
        }
        return Component.translatable(this == CONTROL && Minecraft.ON_OSX ? translationKey + ".mac" : translationKey, keyName);
    }
}
