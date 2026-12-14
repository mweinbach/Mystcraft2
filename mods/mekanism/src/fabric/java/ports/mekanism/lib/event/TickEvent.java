/*
 * Mekanism 1.19.2 port - Fabric implementation of the Forge API shapes Mekanism uses.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.lib.event;

import ports.mekanism.lib.eventbus.api.Event;
import ports.mekanism.lib.fml.LogicalSide;

/**
 * The client and render ticks still posted on the port's event bus. Server, level and player ticks are Fabric API callbacks and
 * {@code MekanismCommonEvents.PLAYER_TICK_END}.
 */
public class TickEvent extends Event {

    public enum Type {
        LEVEL,
        PLAYER,
        CLIENT,
        SERVER,
        RENDER
    }

    public enum Phase {
        START,
        END
    }

    public final Type type;
    public final LogicalSide side;
    public final Phase phase;

    public TickEvent(Type type, LogicalSide side, Phase phase) {
        this.type = type;
        this.side = side;
        this.phase = phase;
    }

    public static class ClientTickEvent extends TickEvent {

        public ClientTickEvent(Phase phase) {
            super(Type.CLIENT, LogicalSide.CLIENT, phase);
        }
    }

    public static class RenderTickEvent extends TickEvent {

        public final float renderTickTime;

        public RenderTickEvent(Phase phase, float renderTickTime) {
            super(Type.RENDER, LogicalSide.CLIENT, phase);
            this.renderTickTime = renderTickTime;
        }
    }
}
