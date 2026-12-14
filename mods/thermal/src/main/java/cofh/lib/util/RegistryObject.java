package cofh.lib.util;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * A registry entry that {@link DeferredRegisterCoFH} has queued and later registers into the vanilla registry.
 */
public final class RegistryObject<T> implements Supplier<T> {

    private final ResourceLocation id;
    private Supplier<? extends T> factory;
    private T value;

    RegistryObject(ResourceLocation id, Supplier<? extends T> factory) {

        this.id = id;
        this.factory = factory;
    }

    T create() {

        if (value == null) {
            value = Objects.requireNonNull(factory.get(), () -> "Registry supplier for " + id + " returned null");
            factory = null;
        }
        return value;
    }

    public ResourceLocation getId() {

        return id;
    }

    public boolean isPresent() {

        return value != null;
    }

    @Override
    public T get() {

        if (value == null) {
            throw new IllegalStateException("Registry object " + id + " is not registered yet");
        }
        return value;
    }

}
