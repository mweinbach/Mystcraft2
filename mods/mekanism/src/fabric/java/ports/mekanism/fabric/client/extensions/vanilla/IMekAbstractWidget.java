/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Forge's {@code AbstractWidget.getFGColor}, injected into {@link AbstractWidget} on Fabric. Without Forge's packed
 * color override it is vanilla's label color.
 */
public interface IMekAbstractWidget {

    default int getFGColor() {
        return ((AbstractWidget) this).active ? 0xFFFFFF : 0xA0A0A0;
    }
}
