/*
 * Mekanism 1.19.2 port - native Fabric replacement for Forge's key conflict contexts.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.client.key;

import net.minecraft.client.Minecraft;

/**
 * Where a {@link MekKeyBinding} is active. Upstream used Forge's {@code KeyConflictContext}; vanilla key mappings have no
 * contexts, so only Mekanism's own bindings carry one.
 */
public enum MekKeyConflictContext {
    /**
     * Active everywhere; conflicts with every context.
     */
    UNIVERSAL {
        @Override
        public boolean isActive() {
            return true;
        }

        @Override
        public boolean conflicts(MekKeyConflictContext other) {
            return true;
        }
    },
    /**
     * Active while a screen is open.
     */
    GUI {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen != null;
        }

        @Override
        public boolean conflicts(MekKeyConflictContext other) {
            return this == other;
        }
    },
    /**
     * Active while no screen is open.
     */
    IN_GAME {
        @Override
        public boolean isActive() {
            return !GUI.isActive();
        }

        @Override
        public boolean conflicts(MekKeyConflictContext other) {
            return this == other;
        }
    };

    public abstract boolean isActive();

    public abstract boolean conflicts(MekKeyConflictContext other);
}
