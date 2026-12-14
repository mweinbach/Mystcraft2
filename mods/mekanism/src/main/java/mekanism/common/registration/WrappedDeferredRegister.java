package mekanism.common.registration;

import java.util.function.Function;
import java.util.function.Supplier;
import mekanism.common.Mekanism;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class WrappedDeferredRegister<T> {

    protected final MekanismDeferredRegister<T> internal;

    protected WrappedDeferredRegister(MekanismDeferredRegister<T> internal) {
        this.internal = internal;
    }

    protected WrappedDeferredRegister(String modid, Registry<T> registry) {
        this(MekanismDeferredRegister.create(registry, modid));
    }

    /**
     * @apiNote For use with vanilla or custom registries
     */
    protected WrappedDeferredRegister(String modid, ResourceKey<? extends Registry<T>> registryName) {
        this(MekanismDeferredRegister.create(registryName, modid));
    }

    protected <I extends T, W extends WrappedRegistryObject<I>> W register(String name, Supplier<? extends I> sup, Function<MekanismRegistryEntry<I>, W> objectWrapper) {
        return objectWrapper.apply(internal.register(name, sup));
    }

    public void register() {
        internal.register();
    }

    /**
     * Only call this from mekanism and for custom registries
     */
    public void createAndRegister() {
        createAndRegister(null, false);
    }

    /**
     * Only call this from mekanism and for custom chemical registries
     */
    public void createAndRegisterChemical() {
        createAndRegister(Mekanism.rl("empty"), true);
    }

    /**
     * Only call this from mekanism and for custom registries. Port: creates the registry with Fabric's registry builder instead of
     * Forge's {@code NewRegistryEvent}; it is synced and saved, as Forge registries are by default.
     *
     * @param defaultKey Key of the registry's default entry, or {@code null} for a registry without one.
     * @param hasTags    Whether the registry reads tags, from {@code tags/<namespace>/<path>} as on Forge.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void createAndRegister(@Nullable ResourceLocation defaultKey, boolean hasTags) {
        ResourceLocation name = internal.getRegistryKey().location();
        FabricRegistryBuilder<T, ? extends MappedRegistry<T>> builder = defaultKey == null
              ? FabricRegistryBuilder.createSimple((Class) Object.class, name)
              : (FabricRegistryBuilder) FabricRegistryBuilder.createDefaulted((Class) Object.class, name, defaultKey);
        builder.attribute(RegistryAttribute.SYNCED).attribute(RegistryAttribute.PERSISTED).buildAndRegister();
        if (hasTags) {
            MekanismDeferredRegister.useNamespacedTagDirectory(internal.getRegistryKey());
        }
        register();
    }
}
