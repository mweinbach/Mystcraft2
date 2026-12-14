/*
 * Mekanism 1.19.2 port - Mekanism capabilities attached to vanilla objects on Fabric.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.common.capabilities;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mekanism.api.capabilities.ICapabilityProvider;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port: replaces Forge's {@code AttachCapabilitiesEvent}. The port's mixins fire these the first time an entity or block entity is
 * asked for its capabilities; listeners add providers, which {@link AttachedCapabilities} then holds, saves and invalidates.
 */
public final class CapabilityAttachEvents {

    public static final Event<Attach<Entity>> ENTITY = create();
    public static final Event<Attach<BlockEntity>> BLOCK_ENTITY = create();

    private CapabilityAttachEvents() {
    }

    /**
     * Collects the providers every listener of {@code event} attaches to {@code object}.
     */
    public static <T> AttachedCapabilities attach(Event<Attach<T>> event, T object) {
        Attacher attacher = new Attacher();
        event.invoker().attach(object, attacher);
        return new AttachedCapabilities(attacher.providers, attacher.listeners);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> Event<Attach<T>> create() {
        return EventFactory.createArrayBacked((Class<Attach<T>>) (Class) Attach.class, listeners -> (object, attacher) -> {
            for (Attach<T> listener : listeners) {
                listener.attach(object, attacher);
            }
        });
    }

    @FunctionalInterface
    public interface Attach<T> {

        void attach(T object, Attacher attacher);
    }

    /**
     * What one object gets: providers by key, and listeners run when its capabilities are invalidated.
     */
    public static final class Attacher {

        private final Map<ResourceLocation, ICapabilityProvider> providers = new LinkedHashMap<>();
        private final List<Runnable> listeners = new ArrayList<>();

        private Attacher() {
        }

        public void addCapability(ResourceLocation key, ICapabilityProvider provider) {
            if (providers.putIfAbsent(key, provider) != null) {
                throw new IllegalStateException("Duplicate Capability Key: " + key + " " + provider);
            }
        }

        public void addListener(Runnable listener) {
            listeners.add(listener);
        }
    }
}
