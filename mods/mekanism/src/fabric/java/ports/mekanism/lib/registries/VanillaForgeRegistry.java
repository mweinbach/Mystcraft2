/*
 * Mekanism 1.19.2 port - Fabric implementation of the Forge API shapes Mekanism uses.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.lib.registries;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A view of a vanilla {@link Registry}, including its tags.
 */
public class VanillaForgeRegistry<V> implements IForgeRegistry<V> {

    private final Registry<V> registry;

    @SuppressWarnings("unchecked")
    public VanillaForgeRegistry(Registry<?> registry) {
        this.registry = (Registry<V>) registry;
    }

    public Registry<V> vanilla() {
        return registry;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ResourceKey<Registry<V>> getRegistryKey() {
        return (ResourceKey<Registry<V>>) registry.key();
    }

    @Override
    public boolean containsKey(ResourceLocation key) {
        return registry.containsKey(key);
    }

    @Override
    public boolean containsValue(V value) {
        return registry.getResourceKey(value).isPresent();
    }

    @Override
    public boolean isEmpty() {
        return registry.keySet().isEmpty();
    }

    @Nullable
    @Override
    public V getValue(ResourceLocation key) {
        return registry.get(key);
    }

    @Nullable
    @Override
    public ResourceLocation getKey(V value) {
        return registry.getKey(value);
    }

    @Nullable
    @Override
    public ResourceLocation getDefaultKey() {
        return registry instanceof DefaultedRegistry<V> defaulted ? defaulted.getDefaultKey() : null;
    }

    @NotNull
    @Override
    public Optional<ResourceKey<V>> getResourceKey(V value) {
        return registry.getResourceKey(value);
    }

    @NotNull
    @Override
    public Set<ResourceLocation> getKeys() {
        return registry.keySet();
    }

    @NotNull
    @Override
    public Collection<V> getValues() {
        return registry.stream().toList();
    }

    @NotNull
    @Override
    public Set<Map.Entry<ResourceKey<V>, V>> getEntries() {
        return registry.entrySet();
    }

    @NotNull
    @Override
    @SuppressWarnings("unchecked")
    public Optional<Holder<V>> getHolder(ResourceKey<V> key) {
        return (Optional) registry.getHolder(key);
    }

    @NotNull
    @Override
    public Optional<Holder<V>> getHolder(ResourceLocation location) {
        return getHolder(ResourceKey.create(getRegistryKey(), location));
    }

    @NotNull
    @Override
    public Optional<Holder<V>> getHolder(V value) {
        return registry.getResourceKey(value).flatMap(this::getHolder);
    }

    @NotNull
    @Override
    @SuppressWarnings("unchecked")
    public Holder.Reference<V> getDelegateOrThrow(V value) {
        //Registered values are always held by references
        return (Holder.Reference<V>) registry.getHolderOrThrow(registry.getResourceKey(value).orElseThrow(() -> new IllegalArgumentException("Unregistered " + value)));
    }

    @NotNull
    @Override
    public Iterator<V> iterator() {
        return registry.iterator();
    }
}
