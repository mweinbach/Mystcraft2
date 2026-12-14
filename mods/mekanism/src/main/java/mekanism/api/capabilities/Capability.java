/*
 * Mekanism 1.19.2 port - Mekanism's own capability API on Fabric.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.api.capabilities;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraft.resources.ResourceLocation;

/**
 * A key for one kind of handler that Mekanism's block entities, items and entities answer for. Mekanism's own objects
 * answer through {@link ICapabilityProvider}; other mods' objects are asked through the Fabric API lookup that stands for
 * the capability (the Transfer API for items and fluids, Team Reborn Energy for energy, and
 * {@code ports.mekanism.fabric.api.MekanismChemicalLookups} for chemicals and heat).
 */
public final class Capability<T> {

    private final ResourceLocation id;
    private final Class<T> type;

    private Capability(ResourceLocation id, Class<T> type) {
        this.id = id;
        this.type = type;
    }

    public static <T> Capability<T> create(ResourceLocation id, Class<T> type) {
        return new Capability<>(id, type);
    }

    public ResourceLocation getId() {
        return id;
    }

    public Class<T> getType() {
        return type;
    }

    public String getName() {
        return id.toString();
    }

    public boolean isRegistered() {
        return true;
    }

    public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, LazyOptional<T> instance) {
        return this == toCheck ? instance.cast() : LazyOptional.empty();
    }

    @NotNull
    public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, @Nullable T instance) {
        return this == toCheck && instance != null ? LazyOptional.of(() -> instance).cast() : LazyOptional.empty();
    }

    @Override
    public String toString() {
        return "Capability[" + id + "]";
    }
}
