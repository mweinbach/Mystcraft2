package mekanism.common.registration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.NotNull;

/**
 * Port: Mekanism-owned replacement for Forge's {@code DeferredRegister}. Entries are declared up front; {@link #register()} queues
 * the register, and the Fabric loader adapter creates and registers the queued entries one registry at a time, in the order Forge
 * fired its registration events (fluids, blocks and items first, the rest by registry name), with {@link #registerAll}.
 */
public class MekanismDeferredRegister<T> {

    private static final List<MekanismDeferredRegister<?>> QUEUED = new ArrayList<>();
    private static final Set<ResourceKey<? extends Registry<?>>> NAMESPACED_TAG_DIRECTORIES = ConcurrentHashMap.newKeySet();

    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modid;
    private final List<Pending<? extends T>> entries = new ArrayList<>();
    private final List<MekanismRegistryEntry<T>> entriesView = new ArrayList<>();
    private final List<Runnable> afterRegistration = new ArrayList<>();
    private boolean queued;
    private boolean registered;

    private record Pending<I>(MekanismRegistryEntry<I> entry, Supplier<? extends I> supplier) {
    }

    protected MekanismDeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        this.registryKey = Objects.requireNonNull(registryKey);
        this.modid = Objects.requireNonNull(modid);
    }

    public static <T> MekanismDeferredRegister<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        return new MekanismDeferredRegister<>(registryKey, modid);
    }

    public static <T> MekanismDeferredRegister<T> create(Registry<T> registry, String modid) {
        return new MekanismDeferredRegister<>(registry.key(), modid);
    }

    @SuppressWarnings("unchecked")
    public <I extends T> MekanismRegistryEntry<I> register(String name, Supplier<? extends I> supplier) {
        if (registered) {
            throw new IllegalStateException("Cannot declare " + modid + ":" + name + " after " + registryKey.location() + " was registered");
        }
        MekanismRegistryEntry<I> entry = new MekanismRegistryEntry<>((ResourceKey<? extends Registry<I>>) (ResourceKey<?>) registryKey, new ResourceLocation(modid, name));
        if (entriesView.contains(entry)) {
            throw new IllegalArgumentException("Duplicate registration " + entry.getId());
        }
        entries.add(new Pending<>(entry, supplier));
        entriesView.add((MekanismRegistryEntry<T>) entry);
        return entry;
    }

    /**
     * Queues this register's entries to be created and registered during loading. Replaces Forge's {@code register(IEventBus)}.
     */
    public void register() {
        if (queued) {
            throw new IllegalStateException("The " + modid + " entries of " + registryKey.location() + " are already queued");
        }
        queued = true;
        synchronized (QUEUED) {
            QUEUED.add(this);
        }
    }

    /**
     * Runs {@code action} once this register's entries are registered.
     */
    public void whenRegistered(Runnable action) {
        if (registered) {
            action.run();
        } else {
            afterRegistration.add(action);
        }
    }

    @NotNull
    public TagKey<T> createTagKey(@NotNull String path) {
        return TagKey.create(registryKey, new ResourceLocation(modid, path));
    }

    public Collection<MekanismRegistryEntry<T>> getEntries() {
        return Collections.unmodifiableList(entriesView);
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return registryKey;
    }

    private void registerEntries(BiConsumer<ResourceLocation, Object> registrar) {
        if (registered) {
            throw new IllegalStateException("The " + modid + " entries of " + registryKey.location() + " were already registered");
        }
        registered = true;
        for (Pending<? extends T> pending : entries) {
            registerEntry(pending, registrar);
        }
        afterRegistration.forEach(Runnable::run);
        afterRegistration.clear();
    }

    private static <I> void registerEntry(Pending<I> pending, BiConsumer<ResourceLocation, Object> registrar) {
        I value = pending.supplier().get();
        registrar.accept(pending.entry().getId(), value);
        pending.entry().set(value);
    }

    /**
     * Creates and registers the entries of every queued register for {@code registryKey}, in queue order.
     *
     * @param registrar Adds a created value to the registry under its id.
     */
    public static void registerAll(ResourceKey<? extends Registry<?>> registryKey, BiConsumer<ResourceLocation, Object> registrar) {
        List<MekanismDeferredRegister<?>> registers;
        synchronized (QUEUED) {
            registers = List.copyOf(QUEUED);
        }
        for (MekanismDeferredRegister<?> register : registers) {
            if (register.registryKey.equals(registryKey) && !register.registered) {
                register.registerEntries(registrar);
            }
        }
    }

    /**
     * @return The keys of the registries that queued registers add to but whose entries were not registered, so the loader adapter can
     * report a registry it does not fill.
     */
    public static List<ResourceKey<? extends Registry<?>>> unregisteredRegistries() {
        synchronized (QUEUED) {
            return QUEUED.stream().filter(register -> !register.registered)
                  .<ResourceKey<? extends Registry<?>>>map(register -> register.registryKey).distinct().toList();
        }
    }

    /**
     * Forge reads the tags of a modded registry from {@code tags/<namespace>/<path>}, vanilla from {@code tags/<path>}. Registries
     * Mekanism creates keep Forge's layout so upstream's data loads.
     */
    static void useNamespacedTagDirectory(ResourceKey<? extends Registry<?>> registryKey) {
        NAMESPACED_TAG_DIRECTORIES.add(registryKey);
    }

    public static boolean usesNamespacedTagDirectory(ResourceKey<? extends Registry<?>> registryKey) {
        return NAMESPACED_TAG_DIRECTORIES.contains(registryKey);
    }
}
