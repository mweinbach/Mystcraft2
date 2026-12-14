package mekanism.common.registration;

import java.util.function.Supplier;
import mekanism.api.annotations.NothingNullByDefault;

@NothingNullByDefault
public class WrappedRegistryObject<T> implements Supplier<T>, INamedEntry {

    protected MekanismRegistryEntry<T> registryObject;

    protected WrappedRegistryObject(MekanismRegistryEntry<T> registryObject) {
        this.registryObject = registryObject;
    }

    @Override
    public T get() {
        return registryObject.get();
    }

    @Override
    public String getInternalRegistryName() {
        return registryObject.getId().getPath();
    }
}