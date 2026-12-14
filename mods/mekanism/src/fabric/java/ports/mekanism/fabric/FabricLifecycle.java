/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import mekanism.common.base.IModLifecycle;
import mekanism.common.config.MekanismConfigTracker;
import mekanism.common.config.MekanismModConfig;
import net.fabricmc.api.EnvType;
import mekanism.common.registration.MekanismDeferredRegister;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.resources.ResourceKey;
import ports.mekanism.lib.eventbus.api.Event;
import ports.mekanism.lib.eventbus.api.IEventBus;
import ports.mekanism.lib.fluids.FluidTypes;
import ports.mekanism.lib.eventbus.api.EventBus;
import ports.mekanism.lib.event.entity.EntityAttributeCreationEvent;
import ports.mekanism.lib.registries.ForgeRegistries;
import ports.mekanism.lib.registries.IForgeRegistry;
import ports.mekanism.lib.registries.RegisterEvent;
import ports.mekanism.lib.registries.RegistryManager;
import ports.mekanism.lib.registries.SimpleForgeRegistry;
import ports.mekanism.lib.registries.VanillaForgeRegistry;

/**
 * Drives the port's mods through their loading stages: construction, registry creation, registration, config loading,
 * then {@link IModLifecycle}'s common setup, client setup and inter-mod messages.
 */
public final class FabricLifecycle {

    private record OwnMod(String modId, Function<IEventBus, IModLifecycle> constructor) {
    }

    /**
     * One of the port's loaded modules and its mod event bus.
     *
     * @param namespace The module's mod id.
     * @param eventBus  The module's mod event bus, until the registration and client events move to Fabric APIs.
     */
    public record ModBus(String namespace, IEventBus eventBus) {
    }

    /**
     * Module ids built from this port. A loaded jar must register before common setup runs.
     */
    public static final List<String> OWN_MODS = List.of("mekanism", "mekanismgenerators", "mekanismtools", "mekanismadditions");

    private static final List<OwnMod> MODS = new ArrayList<>();
    private static final List<ModBus> CONTAINERS = new ArrayList<>();
    private static final List<IModLifecycle> INSTANCES = new ArrayList<>();
    private static final List<Runnable> AFTER_CLIENT_SETUP = new ArrayList<>();
    private static boolean started;

    private FabricLifecycle() {
    }

    /**
     * Adds one of the port's mods. Mods are constructed in module order, once every loaded module has registered. The
     * constructor receives the module's mod event bus.
     */
    public static void addMod(String modId, Function<IEventBus, IModLifecycle> constructor) {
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
            ModBus container = new ModBus(mod.modId(), new EventBus(mod.modId()));
            INSTANCES.add(mod.constructor().apply(container.eventBus()));
            CONTAINERS.add(container);
        }
        registerContent();
        FabricFluidPhysics.registerAll(MODS.stream().map(OwnMod::modId).collect(Collectors.toSet()));
        FabricTransfer.registerBlockEntityLookups(MODS.stream().map(OwnMod::modId).collect(Collectors.toSet()));
        postToMods(new EntityAttributeCreationEvent());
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

    public static void postToMods(Event event) {
        for (ModBus container : CONTAINERS) {
            container.eventBus().post(event);
        }
    }

    public static void forEachMod(Consumer<ModBus> action) {
        CONTAINERS.forEach(action);
    }

    /**
     * The mod event bus of one of the port's loaded modules.
     */
    public static IEventBus modBus(String modId) {
        return CONTAINERS.stream().filter(container -> container.namespace().equals(modId)).findFirst()
              .orElseThrow(() -> new IllegalStateException("Mod " + modId + " is not loaded"))
              .eventBus();
    }

    private static void finishLoading() {
        INSTANCES.forEach(IModLifecycle::enqueueIMC);
        INSTANCES.forEach(IModLifecycle::processIMC);
    }

    /**
     * Fires one {@link RegisterEvent} per registry. Fluid types, fluids, blocks and items go first, in that order,
     * because the port's buckets and liquid blocks look their fluid up when they are created; the rest follow sorted
     * by name, as on Forge. Configured and placed features live in {@link BuiltinRegistries}; they are filled after the
     * static registries and opened only if something already froze them.
     */
    private static void registerContent() {
        Map<ResourceKey<? extends Registry<?>>, RegisterEvent.Registrar> registrars = new LinkedHashMap<>();
        registrars.put(ForgeRegistries.Keys.FLUID_TYPES, (name, value) -> FluidTypes.REGISTRY.register(name, cast(value)));
        registrars.put(Registry.FLUID_REGISTRY, vanilla(Registry.FLUID));
        registrars.put(Registry.BLOCK_REGISTRY, vanilla(Registry.BLOCK));
        registrars.put(Registry.ITEM_REGISTRY, vanilla(Registry.ITEM));

        Map<ResourceKey<? extends Registry<?>>, RegisterEvent.Registrar> rest = new LinkedHashMap<>();
        for (Registry<?> registry : Registry.REGISTRY) {
            rest.putIfAbsent(registry.key(), vanilla(registry));
        }
        RegisterEvent.Registrar serializers = forgeOnly(ForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS);
        rest.put(ForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, (name, value) -> {
            serializers.register(name, value);
            EntityDataSerializers.registerSerializer((EntityDataSerializer<?>) value);
        });
        rest.put(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, forgeOnly(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS));
        rest.put(ForgeRegistries.Keys.STRUCTURE_MODIFIER_SERIALIZERS, forgeOnly(ForgeRegistries.Keys.STRUCTURE_MODIFIER_SERIALIZERS));
        rest.keySet().removeAll(registrars.keySet());
        rest.entrySet().stream()
              .sorted(Comparator.comparing(entry -> entry.getKey().location().toString()))
              .forEachOrdered(entry -> registrars.put(entry.getKey(), entry.getValue()));

        registrars.forEach(FabricLifecycle::register);
        registerWorldgen();
        List<ResourceKey<? extends Registry<?>>> missed = MekanismDeferredRegister.unregisteredRegistries();
        if (!missed.isEmpty()) {
            throw new IllegalStateException("Mekanism queued entries for registries that were never filled: " + missed);
        }
    }

    /**
     * Configured and placed features are not in {@link Registry#REGISTRY}. Forge still fires their registration events.
     * Configured features are registered first: a placed feature holds the configured feature's registry holder.
     */
    private static void registerWorldgen() {
        registerWorldgen(BuiltinRegistries.CONFIGURED_FEATURE);
        registerWorldgen(BuiltinRegistries.PLACED_FEATURE);
    }

    private static void registerWorldgen(Registry<?> registry) {
        RegistryManager.ACTIVE.add(new VanillaForgeRegistry<>(registry));
        whileWritable(registry, () -> register(registry.key(), vanilla(registry)));
    }

    /**
     * Fills one registry: first Mekanism's own registers in the order the mods queued them, then the {@link RegisterEvent}
     * for the Forge-style registers and listeners still on the port's mirror. Listeners such as screen registration read
     * the entries Mekanism just registered, as Forge's low-priority listeners did.
     */
    private static void register(ResourceKey<? extends Registry<?>> key, RegisterEvent.Registrar registrar) {
        MekanismDeferredRegister.registerAll(key, registrar::register);
        postToMods(new RegisterEvent(key, registrar));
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

    private static RegisterEvent.Registrar vanilla(Registry<?> registry) {
        return (name, value) -> Registry.register(FabricLifecycle.<Registry<Object>>cast(registry), name, value);
    }

    /**
     * Registries Forge adds that have no vanilla counterpart; the port keeps their entries for its own adapters.
     */
    private static <T> RegisterEvent.Registrar forgeOnly(ResourceKey<Registry<T>> key) {
        IForgeRegistry<T> registry = RegistryManager.ACTIVE.getRegistry(key);
        if (registry == null) {
            registry = new SimpleForgeRegistry<>(key, null, null);
            RegistryManager.ACTIVE.add(registry);
        }
        SimpleForgeRegistry<T> simple = (SimpleForgeRegistry<T>) registry;
        return (name, value) -> simple.register(name, cast(value));
    }

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object value) {
        return (T) value;
    }
}
