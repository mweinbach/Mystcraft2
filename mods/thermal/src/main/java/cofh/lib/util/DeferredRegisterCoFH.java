package cofh.lib.util;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Supplier;

import static cofh.lib.util.helpers.StringHelper.decompose;

/**
 * Queues registry entries and registers them into the vanilla registries when {@link #registerAll()} runs, in vanilla's
 * registry order (sounds, fluids, blocks, items, ... ), so a supplier may look up anything from an earlier registry.
 */
public class DeferredRegisterCoFH<T> {

    private static final List<DeferredRegisterCoFH<?>> ALL = new ArrayList<>();
    private static final List<ResourceKey<?>> ORDER = List.of(
            Registry.SOUND_EVENT_REGISTRY, Registry.FLUID_REGISTRY, Registry.MOB_EFFECT_REGISTRY, Registry.BLOCK_REGISTRY,
            Registry.ENCHANTMENT_REGISTRY, Registry.ENTITY_TYPE_REGISTRY, Registry.ITEM_REGISTRY, Registry.POTION_REGISTRY,
            Registry.PARTICLE_TYPE_REGISTRY, Registry.BLOCK_ENTITY_TYPE_REGISTRY, Registry.MENU_REGISTRY,
            Registry.RECIPE_TYPE_REGISTRY, Registry.RECIPE_SERIALIZER_REGISTRY);
    private static boolean registered;

    private final String modid;
    private final ResourceKey<? extends Registry<T>> key;
    @Nullable
    private Registry<T> customRegistry;
    private final Map<ResourceLocation, RegistryObject<T>> registryObjects = new LinkedHashMap<>();
    private boolean done;

    private DeferredRegisterCoFH(ResourceKey<? extends Registry<T>> key, String modid) {

        this.modid = modid;
        this.key = key;
        synchronized (ALL) {
            ALL.add(this);
        }
    }

    public static <B> DeferredRegisterCoFH<B> create(ResourceKey<? extends Registry<B>> key, String modid) {

        return new DeferredRegisterCoFH<>(key, modid);
    }

    /** For a registry this mod creates itself (see {@link #setRegistry(Registry)}). */
    public static <B> DeferredRegisterCoFH<B> create(ResourceLocation registryName, String modid) {

        return new DeferredRegisterCoFH<>(ResourceKey.createRegistryKey(registryName), modid);
    }

    public DeferredRegisterCoFH<T> setRegistry(Registry<T> registry) {

        this.customRegistry = registry;
        return this;
    }

    @SuppressWarnings ("unchecked")
    public synchronized <I extends T> RegistryObject<I> register(final String name, final Supplier<? extends I> sup) {

        if (done) {
            throw new IllegalStateException("Cannot add " + modid + ":" + name + " to " + key.location() + " after registration");
        }
        RegistryObject<I> ret = new RegistryObject<>(new ResourceLocation(modid, name), sup);
        registryObjects.put(ret.getId(), (RegistryObject<T>) ret);
        return ret;
    }

    @SuppressWarnings ("unchecked")
    private Registry<T> registry() {

        if (customRegistry != null) {
            return customRegistry;
        }
        Registry<T> registry = (Registry<T>) Registry.REGISTRY.get(key.location());
        if (registry == null) {
            throw new IllegalStateException("Unknown registry " + key.location());
        }
        return registry;
    }

    private void registerEntries() {

        if (done) {
            return;
        }
        done = true;
        Registry<T> registry = registry();
        for (RegistryObject<T> entry : registryObjects.values()) {
            Registry.register(registry, entry.getId(), entry.create());
        }
    }

    /** Registers every queued entry of every register. Called once, after all modules have queued their content. */
    public static void registerAll() {

        if (registered) {
            return;
        }
        registered = true;
        List<DeferredRegisterCoFH<?>> sorted = new ArrayList<>(ALL);
        sorted.sort(Comparator.comparingInt(r -> {
            int i = ORDER.indexOf(r.key);
            return i < 0 ? ORDER.size() : i;
        }));
        for (DeferredRegisterCoFH<?> register : sorted) {
            register.registerEntries();
        }
    }

    public Collection<RegistryObject<T>> getEntries() {

        return Collections.unmodifiableCollection(registryObjects.values());
    }

    // region OBJECT RETRIEVAL
    public T get(final String resourceLoc) {

        return get(decompose(modid, resourceLoc, ':'));
    }

    private T get(final String[] resourceLoc) {

        return get(resourceLoc[0], resourceLoc[1]);
    }

    public T get(final String modid, final String name) {

        return get(new ResourceLocation(modid, name));
    }

    public T get(final ResourceLocation resourceLoc) {

        RegistryObject<T> reg = registryObjects.get(resourceLoc);
        return reg == null ? null : reg.get();
    }
    // endregion

    // region SUPPLIER RETRIEVAL
    public RegistryObject<T> getSup(final String resourceLoc) {

        return getSup(decompose(modid, resourceLoc, ':'));
    }

    private RegistryObject<T> getSup(final String[] resourceLoc) {

        return getSup(resourceLoc[0], resourceLoc[1]);
    }

    public RegistryObject<T> getSup(final String modid, final String name) {

        return getSup(new ResourceLocation(modid, name));
    }

    @Nullable
    public RegistryObject<T> getSup(final ResourceLocation resourceLoc) {

        return registryObjects.get(resourceLoc);
    }
    // endregion
}
