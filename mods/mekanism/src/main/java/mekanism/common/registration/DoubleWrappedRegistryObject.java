package mekanism.common.registration;

import mekanism.api.annotations.NothingNullByDefault;

@NothingNullByDefault
public class DoubleWrappedRegistryObject<PRIMARY, SECONDARY> implements INamedEntry {

    protected final MekanismRegistryEntry<PRIMARY> primaryRO;
    protected final MekanismRegistryEntry<SECONDARY> secondaryRO;

    public DoubleWrappedRegistryObject(MekanismRegistryEntry<PRIMARY> primaryRO, MekanismRegistryEntry<SECONDARY> secondaryRO) {
        this.primaryRO = primaryRO;
        this.secondaryRO = secondaryRO;
    }

    public PRIMARY getPrimary() {
        return primaryRO.get();
    }

    public SECONDARY getSecondary() {
        return secondaryRO.get();
    }

    @Override
    public String getInternalRegistryName() {
        return primaryRO.getId().getPath();
    }
}