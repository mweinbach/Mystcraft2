package mekanism.common.registration;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port: Mekanism-owned replacement for Forge's {@code RegistryObject}. Its id is known when it is declared, its value once
 * {@link MekanismDeferredRegister} has created and registered it.
 */
public final class MekanismRegistryEntry<T> implements Supplier<T> {

    private final ResourceKey<? extends Registry<T>> registryKey;
    private final ResourceLocation id;
    @Nullable
    private T value;

    MekanismRegistryEntry(ResourceKey<? extends Registry<T>> registryKey, ResourceLocation id) {
        this.registryKey = registryKey;
        this.id = id;
    }

    public ResourceLocation getId() {
        return id;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public ResourceKey<T> getKey() {
        return ResourceKey.create((ResourceKey) registryKey, id);
    }

    public boolean isPresent() {
        return value != null;
    }

    @NotNull
    @Override
    public T get() {
        return Objects.requireNonNull(value, () -> "Registry entry " + id + " is not registered yet");
    }

    /**
     * @return The registry's holder for this entry. Looks in the static registries, then in the builtin worldgen registries.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Optional<Holder<T>> getHolder() {
        Registry<T> registry = (Registry<T>) Registry.REGISTRY.get((ResourceKey) registryKey);
        if (registry == null) {
            registry = (Registry<T>) BuiltinRegistries.REGISTRY.get((ResourceKey) registryKey);
        }
        return registry == null ? Optional.empty() : (Optional) registry.getHolder(getKey());
    }

    void set(T value) {
        if (this.value != null) {
            throw new IllegalStateException("Registry entry " + id + " is already registered");
        }
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof MekanismRegistryEntry<?> other && id.equals(other.id) && registryKey.equals(other.registryKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(registryKey, id);
    }

    @Override
    public String toString() {
        return "MekanismRegistryEntry[" + registryKey.location() + " / " + id + "]";
    }
}
