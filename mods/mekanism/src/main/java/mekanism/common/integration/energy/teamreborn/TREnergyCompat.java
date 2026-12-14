package mekanism.common.integration.energy.teamreborn;

import mekanism.common.capabilities.Capabilities;
import mekanism.api.annotations.NothingNullByDefault;
import mekanism.api.energy.IStrictEnergyHandler;
import mekanism.common.integration.energy.IEnergyCompat;
import mekanism.common.util.CapabilityUtils;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.minecraft.core.Direction;
import mekanism.api.capabilities.Capability;
import mekanism.api.capabilities.ICapabilityProvider;
import mekanism.api.capabilities.LazyOptional;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric: Team Reborn Energy takes the place of Forge Energy. One E is one FE, so the configured Joule to FE rate applies.
 */
@NothingNullByDefault
public class TREnergyCompat implements IEnergyCompat {

    @Override
    public Capability<EnergyStorage> getCapability() {
        return Capabilities.ENERGY;
    }

    @Override
    public boolean isUsable() {
        return EnergyUnit.FORGE_ENERGY.isEnabled();
    }

    @Override
    public LazyOptional<EnergyStorage> getHandlerAs(IStrictEnergyHandler handler) {
        return LazyOptional.of(() -> new TREnergyIntegration(handler));
    }

    @Override
    public LazyOptional<IStrictEnergyHandler> getLazyStrictEnergyHandler(ICapabilityProvider provider, @Nullable Direction side) {
        return CapabilityUtils.getCapability(provider, getCapability(), side).lazyMap(TRStrictEnergyHandler::new);
    }
}
