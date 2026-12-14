package mekanism.common.capabilities;

import mekanism.api.IAlloyInteraction;
import mekanism.api.MekanismAPI;
import mekanism.api.fluid.IFluidHandler;
import mekanism.api.fluid.IFluidHandlerItem;
import mekanism.api.inventory.IItemHandler;
import net.minecraft.resources.ResourceLocation;
import team.reborn.energy.api.EnergyStorage;
import mekanism.api.IConfigCardAccess;
import mekanism.api.IConfigurable;
import mekanism.api.IEvaporationSolar;
import mekanism.api.chemical.gas.IGasHandler;
import mekanism.api.chemical.infuse.IInfusionHandler;
import mekanism.api.chemical.pigment.IPigmentHandler;
import mekanism.api.chemical.slurry.ISlurryHandler;
import mekanism.api.energy.IStrictEnergyHandler;
import mekanism.api.heat.IHeatHandler;
import mekanism.api.lasers.ILaserDissipation;
import mekanism.api.lasers.ILaserReceptor;
import mekanism.api.radiation.capability.IRadiationEntity;
import mekanism.api.radiation.capability.IRadiationShielding;
import mekanism.api.security.IOwnerObject;
import mekanism.api.security.ISecurityObject;
import mekanism.api.capabilities.Capability;

public class Capabilities {

    private Capabilities() {
    }

    //Fabric: the item, fluid and energy handlers Forge defined in ForgeCapabilities. Other mods' blocks and items answer them
    // through the Transfer API and Team Reborn Energy (see ports.mekanism.fabric.FabricTransfer and FabricEnergy). Energy is
    // Team Reborn Energy's own storage type in place of Forge Energy.
    public static final Capability<IItemHandler> ITEM_HANDLER = Capability.create(rl("item_handler"), IItemHandler.class);
    public static final Capability<IFluidHandler> FLUID_HANDLER = Capability.create(rl("fluid_handler"), IFluidHandler.class);
    public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM = Capability.create(rl("fluid_handler_item"), IFluidHandlerItem.class);
    public static final Capability<EnergyStorage> ENERGY = Capability.create(rl("energy"), EnergyStorage.class);

    public static final Capability<IGasHandler> GAS_HANDLER = Capability.create(rl("gas_handler"), IGasHandler.class);
    public static final Capability<IInfusionHandler> INFUSION_HANDLER = Capability.create(rl("infusion_handler"), IInfusionHandler.class);
    public static final Capability<IPigmentHandler> PIGMENT_HANDLER = Capability.create(rl("pigment_handler"), IPigmentHandler.class);
    public static final Capability<ISlurryHandler> SLURRY_HANDLER = Capability.create(rl("slurry_handler"), ISlurryHandler.class);

    public static final Capability<IHeatHandler> HEAT_HANDLER = Capability.create(rl("heat_handler"), IHeatHandler.class);

    public static final Capability<IStrictEnergyHandler> STRICT_ENERGY = Capability.create(rl("strict_energy"), IStrictEnergyHandler.class);

    public static final Capability<IConfigurable> CONFIGURABLE = Capability.create(rl("configurable"), IConfigurable.class);

    public static final Capability<IAlloyInteraction> ALLOY_INTERACTION = Capability.create(rl("alloy_interaction"), IAlloyInteraction.class);

    public static final Capability<IConfigCardAccess> CONFIG_CARD = Capability.create(rl("config_card"), IConfigCardAccess.class);

    public static final Capability<IEvaporationSolar> EVAPORATION_SOLAR = Capability.create(rl("evaporation_solar"), IEvaporationSolar.class);

    public static final Capability<ILaserReceptor> LASER_RECEPTOR = Capability.create(rl("laser_receptor"), ILaserReceptor.class);

    public static final Capability<ILaserDissipation> LASER_DISSIPATION = Capability.create(rl("laser_dissipation"), ILaserDissipation.class);

    public static final Capability<IRadiationShielding> RADIATION_SHIELDING = Capability.create(rl("radiation_shielding"), IRadiationShielding.class);

    public static final Capability<IRadiationEntity> RADIATION_ENTITY = Capability.create(rl("radiation_entity"), IRadiationEntity.class);

    public static final Capability<IOwnerObject> OWNER_OBJECT = Capability.create(rl("owner_object"), IOwnerObject.class);
    public static final Capability<ISecurityObject> SECURITY_OBJECT = Capability.create(rl("security_object"), ISecurityObject.class);

    private static ResourceLocation rl(String path) {
        return new ResourceLocation(MekanismAPI.MEKANISM_MODID, path);
    }
}
