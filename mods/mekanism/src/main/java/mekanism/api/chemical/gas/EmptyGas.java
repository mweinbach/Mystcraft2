package mekanism.api.chemical.gas;

import java.util.Optional;
import net.minecraft.core.Holder;
import org.jetbrains.annotations.NotNull;

public final class EmptyGas extends Gas {

    public EmptyGas() {
        super(GasBuilder.builder().hidden());
    }

    @NotNull
    @Override
    protected Optional<Holder<Gas>> getRegistryHolder() {
        //Empty gas is in no tags
        return Optional.empty();
    }
}