package mekanism.api.chemical;

import java.util.Optional;
import java.util.function.Supplier;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.infuse.InfuseType;
import mekanism.api.chemical.pigment.Pigment;
import mekanism.api.chemical.slurry.Slurry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public class ChemicalTags<CHEMICAL extends Chemical<CHEMICAL>> {

    public static final ChemicalTags<Gas> GAS = new ChemicalTags<>(MekanismAPI::gasRegistryName, MekanismAPI::gasRegistry);
    public static final ChemicalTags<InfuseType> INFUSE_TYPE = new ChemicalTags<>(MekanismAPI::infuseTypeRegistryName, MekanismAPI::infuseTypeRegistry);
    public static final ChemicalTags<Pigment> PIGMENT = new ChemicalTags<>(MekanismAPI::pigmentRegistryName, MekanismAPI::pigmentRegistry);
    public static final ChemicalTags<Slurry> SLURRY = new ChemicalTags<>(MekanismAPI::slurryRegistryName, MekanismAPI::slurryRegistry);

    private final Supplier<Registry<CHEMICAL>> registrySupplier;
    private final Supplier<ResourceKey<? extends Registry<CHEMICAL>>> registryKeySupplier;

    private ChemicalTags(Supplier<ResourceKey<? extends Registry<CHEMICAL>>> registryKeySupplier, Supplier<Registry<CHEMICAL>> registrySupplier) {
        this.registrySupplier = registrySupplier;
        this.registryKeySupplier = registryKeySupplier;
    }

    /**
     * Helper to create a chemical tag.
     *
     * @param name Tag name.
     *
     * @return Tag reference.
     */
    public TagKey<CHEMICAL> tag(ResourceLocation name) {
        return TagKey.create(registryKeySupplier.get(), name);
    }

    /**
     * Gets the registry for this type of tag if it is after the registry has been created. Port: replaces Forge's {@code getManager()};
     * tags are read from the vanilla registry.
     */
    public Optional<Registry<CHEMICAL>> getRegistry() {
        return Optional.ofNullable(registrySupplier.get());
    }
}