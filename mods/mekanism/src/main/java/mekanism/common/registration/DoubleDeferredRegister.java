package mekanism.common.registration;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class DoubleDeferredRegister<PRIMARY, SECONDARY> {

    private final MekanismDeferredRegister<PRIMARY> primaryRegister;
    private final MekanismDeferredRegister<SECONDARY> secondaryRegister;

    public DoubleDeferredRegister(MekanismDeferredRegister<PRIMARY> primaryRegistry, MekanismDeferredRegister<SECONDARY> secondaryRegistry) {
        this.primaryRegister = primaryRegistry;
        this.secondaryRegister = secondaryRegistry;
    }

    public DoubleDeferredRegister(String modid, Registry<PRIMARY> primaryRegistry, Registry<SECONDARY> secondaryRegistry) {
        this(MekanismDeferredRegister.create(primaryRegistry, modid), MekanismDeferredRegister.create(secondaryRegistry, modid));
    }

    protected DoubleDeferredRegister(String modid, ResourceKey<? extends Registry<PRIMARY>> primaryRegistryName,
          ResourceKey<? extends Registry<SECONDARY>> secondaryRegistryName) {
        this(MekanismDeferredRegister.create(primaryRegistryName, modid), MekanismDeferredRegister.create(secondaryRegistryName, modid));
    }

    public <P extends PRIMARY, S extends SECONDARY, W extends DoubleWrappedRegistryObject<P, S>> W register(String name, Supplier<? extends P> primarySupplier,
          Supplier<? extends S> secondarySupplier, BiFunction<MekanismRegistryEntry<P>, MekanismRegistryEntry<S>, W> objectWrapper) {
        return objectWrapper.apply(primaryRegister.register(name, primarySupplier), secondaryRegister.register(name, secondarySupplier));
    }

    public <P extends PRIMARY, S extends SECONDARY, W extends DoubleWrappedRegistryObject<P, S>> W register(String name, Supplier<? extends P> primarySupplier,
          Function<P, S> secondarySupplier, BiFunction<MekanismRegistryEntry<P>, MekanismRegistryEntry<S>, W> objectWrapper) {
        return registerAdvanced(name, primarySupplier, secondarySupplier.compose(MekanismRegistryEntry::get), objectWrapper);
    }

    public <P extends PRIMARY, S extends SECONDARY, W extends DoubleWrappedRegistryObject<P, S>> W registerAdvanced(String name, Supplier<? extends P> primarySupplier,
          Function<MekanismRegistryEntry<P>, S> secondarySupplier, BiFunction<MekanismRegistryEntry<P>, MekanismRegistryEntry<S>, W> objectWrapper) {
        MekanismRegistryEntry<P> primaryObject = primaryRegister.register(name, primarySupplier);
        return objectWrapper.apply(primaryObject, secondaryRegister.register(name, () -> secondarySupplier.apply(primaryObject)));
    }

    public void register() {
        primaryRegister.register();
        secondaryRegister.register();
    }
}