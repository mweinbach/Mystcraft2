/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import mekanism.common.base.IModLifecycle;
import mekanism.common.config.MekanismConfigTracker;
import mekanism.common.config.MekanismModConfig;
import mekanism.common.registration.ForgeOnlyRegistries;
import mekanism.common.registration.MekanismDeferredRegister;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Drives the port's mods through their loading stages: construction, registry creation, registration, config loading,
 * then {@link IModLifecycle}'s common setup, client setup and inter-mod messages.
 */
public final class FabricLifecycle {

    private record OwnMod(String modId, Supplier<IModLifecycle> constructor) {
    }

    /**
     * Module ids built from this port. A loaded jar must register before common setup runs.
     */
    public static final List<String> OWN_MODS = List.of("mekanism", "mekanismgenerators", "mekanismtools", "mekanismadditions");

    private static final List<OwnMod> MODS = new ArrayList<>();
    private static final List<String> LOADED = new ArrayList<>();
    private static final List<IModLifecycle> INSTANCES = new ArrayList<>();
    private static final List<Runnable> AFTER_CLIENT_SETUP = new ArrayList<>();
    private static boolean started;

    private FabricLifecycle() {
    }

    /**
     * Adds one of the port's mods. Mods are constructed in module order, once every loaded module has registered.
     */
    public static void addMod(String modId, Supplier<IModLifecycle> constructor) {
        if (started) {
            throw new IllegalStateException("Mod " + modId + " registered after loading started");
        }
        if (MODS.stream().anyMatch(mod -> mod.modId().equals(modId))) {
            throw new IllegalStateException("Mod " + modId + " is already registered");
        }
        MODS.add(new OwnMod(modId, constructor));
    }

    /**
     * Starts common setup once every installed module jar has called {@link #addMod}. Further calls do nothing.
     */
    public static void tryStart() {
        if (started) {
            return;
        }
        long expected = OWN_MODS.stream().filter(id -> FabricLoader.getInstance().isModLoaded(id)).count();
        if (MODS.size() != expected) {
            return;
        }
        // Entrypoints can run in any order. Core has to exist before a module calls Mekanism.addModule.
        MODS.sort(Comparator.comparingInt(mod -> {
            int index = OWN_MODS.indexOf(mod.modId());
            return index < 0 ? OWN_MODS.size() : index;
        }));
        started = true;
        startCommon();
    }

    private static void startCommon() {
        for (OwnMod mod : MODS) {
            INSTANCES.add(mod.constructor().get());
            LOADED.add(mod.modId());
        }
        registerContent();
        FabricFluids.registerAll(MODS.stream().map(OwnMod::modId).collect(Collectors.toSet()));
        FabricTransfer.registerBlockEntityLookups(MODS.stream().map(OwnMod::modId).collect(Collectors.toSet()));
        boolean client = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        if (client) {
            MekanismConfigTracker.INSTANCE.loadConfigs(MekanismModConfig.Type.CLIENT, FabricLoader.getInstance().getConfigDir());
        }
        MekanismConfigTracker.INSTANCE.loadConfigs(MekanismModConfig.Type.COMMON, FabricLoader.getInstance().getConfigDir());
        INSTANCES.forEach(IModLifecycle::commonSetup);
        if (!client) {
            finishLoading();
        }
    }

    public static void startClient() {
        INSTANCES.forEach(IModLifecycle::clientSetup);
        AFTER_CLIENT_SETUP.forEach(Runnable::run);
        AFTER_CLIENT_SETUP.clear();
        finishLoading();
    }

    /**
     * Runs {@code task} on the client once every module's client setup has run.
     */
    public static void afterClientSetup(Runnable task) {
        AFTER_CLIENT_SETUP.add(task);
    }

    /**
     * The ids of the port's modules that are loaded, in module order.
     */
    public static List<String> loadedMods() {
        return List.copyOf(LOADED);
    }

    private static void finishLoading() {
        INSTANCES.forEach(IModLifecycle::enqueueIMC);
        INSTANCES.forEach(IModLifecycle::processIMC);
    }

    /**
     * Fills the registries Mekanism's registers add to. Fluids, blocks and items go first, in that order, because the port's
     * buckets and liquid blocks look their fluid up when they are created; the rest follow sorted by name, as Forge fired its
     * registration events. Configured and placed features live in {@link BuiltinRegistries}; they are filled after the static
     * registries and opened only if something already froze them.
     */
    private static void registerContent() {
        Map<ResourceKey<? extends Registry<?>>, BiConsumer<ResourceLocation, Object>> registrars = new LinkedHashMap<>();
        registrars.put(Registry.FLUID_REGISTRY, vanilla(Registry.FLUID));
        registrars.put(Registry.BLOCK_REGISTRY, vanilla(Registry.BLOCK));
        registrars.put(Registry.ITEM_REGISTRY, vanilla(Registry.ITEM));

        Map<ResourceKey<? extends Registry<?>>, BiConsumer<ResourceLocation, Object>> rest = new LinkedHashMap<>();
        for (Registry<?> registry : Registry.REGISTRY) {
            rest.putIfAbsent(registry.key(), vanilla(registry));
        }
        BiConsumer<ResourceLocation, Object> serializers = forgeOnly(ForgeOnlyRegistries.ENTITY_DATA_SERIALIZERS);
        rest.put(ForgeOnlyRegistries.ENTITY_DATA_SERIALIZERS, (name, value) -> {
            serializers.accept(name, value);
            EntityDataSerializers.registerSerializer((EntityDataSerializer<?>) value);
        });
        rest.put(ForgeOnlyRegistries.BIOME_MODIFIER_SERIALIZERS, forgeOnly(ForgeOnlyRegistries.BIOME_MODIFIER_SERIALIZERS));
        rest.put(ForgeOnlyRegistries.STRUCTURE_MODIFIER_SERIALIZERS, forgeOnly(ForgeOnlyRegistries.STRUCTURE_MODIFIER_SERIALIZERS));
        rest.keySet().removeAll(registrars.keySet());
        rest.entrySet().stream()
              .sorted(Comparator.comparing(entry -> entry.getKey().location().toString()))
              .forEachOrdered(entry -> registrars.put(entry.getKey(), entry.getValue()));

        registrars.forEach(MekanismDeferredRegister::registerAll);
        registerWorldgen();
        List<ResourceKey<? extends Registry<?>>> missed = MekanismDeferredRegister.unregisteredRegistries();
        if (!missed.isEmpty()) {
            throw new IllegalStateException("Mekanism queued entries for registries that were never filled: " + missed);
        }
    }

    /**
     * Configured and placed features are not in {@link Registry#REGISTRY}. Forge still fired their registration events.
     * Configured features are registered first: a placed feature holds the configured feature's registry holder.
     */
    private static void registerWorldgen() {
        registerWorldgen(BuiltinRegistries.CONFIGURED_FEATURE);
        registerWorldgen(BuiltinRegistries.PLACED_FEATURE);
    }

    private static void registerWorldgen(Registry<?> registry) {
        whileWritable(registry, () -> MekanismDeferredRegister.registerAll(registry.key(), vanilla(registry)));
    }

    /**
     * Runs {@code action} with {@code registry} writable, then restores its previous frozen state. The worldgen registries
     * may still be open here: other mods initialised after Mekanism register their own features into them, and in
     * Tekxit 4 freezing them unconditionally crashed every later mod with "Registry is already frozen".
     */
    public static void whileWritable(Registry<?> registry, Runnable action) {
        if (!(registry instanceof MappedRegistry<?> mapped) || !mapped.frozen) {
            action.run();
            return;
        }
        mapped.frozen = false;
        try {
            action.run();
        } finally {
            mapped.freeze();
        }
    }

    private static BiConsumer<ResourceLocation, Object> vanilla(Registry<?> registry) {
        return (name, value) -> Registry.register(FabricLifecycle.<Registry<Object>>cast(registry), name, value);
    }

    /**
     * Registries Forge adds that have no vanilla counterpart. Their entries are only checked for duplicates: Mekanism reads
     * them through its own registry entries.
     */
    private static BiConsumer<ResourceLocation, Object> forgeOnly(ResourceKey<? extends Registry<?>> key) {
        Map<ResourceLocation, Object> entries = new HashMap<>();
        return (name, value) -> {
            if (entries.putIfAbsent(name, value) != null) {
                throw new IllegalStateException("Duplicate registration " + name + " in " + key.location());
            }
        };
    }

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object value) {
        return (T) value;
    }
}
