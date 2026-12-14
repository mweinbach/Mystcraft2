package cofh.lib.transfer;

import net.fabricmc.fabric.api.lookup.v1.entity.EntityApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.resources.ResourceLocation;
import team.reborn.energy.api.EnergyStorage;

/**
 * Entity lookups for the storages upstream exposed as entity capabilities (Forge's {@code IEnergyStorage} and
 * {@code IFluidHandler} on the energy and fluid minecarts). Fabric's Transfer API and Team Reborn Energy define block
 * and item lookups only, so these are Thermal's own: {@code thermal:energy_storage} (Team Reborn Energy) and
 * {@code thermal:fluid_storage} (Fabric fluid storage). The context is unused ({@code Void}; upstream's carts ignored the
 * side). Only mods that query these lookups see the storages.
 */
public final class EntityTransfer {

    public static final EntityApiLookup<EnergyStorage, Void> ENERGY = EntityApiLookup.get(new ResourceLocation("thermal", "energy_storage"), EnergyStorage.class, Void.class);
    public static final EntityApiLookup<Storage<FluidVariant>, Void> FLUID = EntityApiLookup.get(new ResourceLocation("thermal", "fluid_storage"), Storage.asClass(), Void.class);

    private EntityTransfer() {

    }

}
