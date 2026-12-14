package cofh.thermal.expansion.init;

import cofh.lib.util.helpers.MenuHelper;

import cofh.thermal.expansion.inventory.container.dynamo.*;
import cofh.thermal.expansion.inventory.container.machine.*;
import net.minecraft.world.inventory.MenuType;
import cofh.lib.util.RegistryObject;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.thermal.core.ThermalCore.CONTAINERS;
import static cofh.thermal.lib.common.ThermalIDs.*;

public class TExpContainers {

    private TExpContainers() {

    }

    public static void register() {

    }

    public static final RegistryObject<MenuType<MachineFurnaceContainer>> MACHINE_FURNACE_CONTAINER = CONTAINERS.register(ID_MACHINE_FURNACE, () -> MenuHelper.create((windowId, inv, data) -> new MachineFurnaceContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineSawmillContainer>> MACHINE_SAWMILL_CONTAINER = CONTAINERS.register(ID_MACHINE_SAWMILL, () -> MenuHelper.create((windowId, inv, data) -> new MachineSawmillContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachinePulverizerContainer>> MACHINE_PULVERIZER_CONTAINER = CONTAINERS.register(ID_MACHINE_PULVERIZER, () -> MenuHelper.create((windowId, inv, data) -> new MachinePulverizerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineSmelterContainer>> MACHINE_SMELTER_CONTAINER = CONTAINERS.register(ID_MACHINE_SMELTER, () -> MenuHelper.create((windowId, inv, data) -> new MachineSmelterContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineInsolatorContainer>> MACHINE_INSOLATOR_CONTAINER = CONTAINERS.register(ID_MACHINE_INSOLATOR, () -> MenuHelper.create((windowId, inv, data) -> new MachineInsolatorContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineCentrifugeContainer>> MACHINE_CENTRIFUGE_CONTAINER = CONTAINERS.register(ID_MACHINE_CENTRIFUGE, () -> MenuHelper.create((windowId, inv, data) -> new MachineCentrifugeContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachinePressContainer>> MACHINE_PRESS_CONTAINER = CONTAINERS.register(ID_MACHINE_PRESS, () -> MenuHelper.create((windowId, inv, data) -> new MachinePressContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineCrucibleContainer>> MACHINE_CRUCIBLE_CONTAINER = CONTAINERS.register(ID_MACHINE_CRUCIBLE, () -> MenuHelper.create((windowId, inv, data) -> new MachineCrucibleContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineChillerContainer>> MACHINE_CHILLER_CONTAINER = CONTAINERS.register(ID_MACHINE_CHILLER, () -> MenuHelper.create((windowId, inv, data) -> new MachineChillerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineRefineryContainer>> MACHINE_REFINERY_CONTAINER = CONTAINERS.register(ID_MACHINE_REFINERY, () -> MenuHelper.create((windowId, inv, data) -> new MachineRefineryContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachinePyrolyzerContainer>> MACHINE_PYROLYZER_CONTAINER = CONTAINERS.register(ID_MACHINE_PYROLYZER, () -> MenuHelper.create((windowId, inv, data) -> new MachinePyrolyzerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineBottlerContainer>> MACHINE_BOTTLER_CONTAINER = CONTAINERS.register(ID_MACHINE_BOTTLER, () -> MenuHelper.create((windowId, inv, data) -> new MachineBottlerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineBrewerContainer>> MACHINE_BREWER_CONTAINER = CONTAINERS.register(ID_MACHINE_BREWER, () -> MenuHelper.create((windowId, inv, data) -> new MachineBrewerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineCrystallizerContainer>> MACHINE_CRYSTALLIZER_CONTAINER = CONTAINERS.register(ID_MACHINE_CRYSTALLIZER, () -> MenuHelper.create((windowId, inv, data) -> new MachineCrystallizerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<MachineCrafterContainer>> MACHINE_CRAFTER_CONTAINER = CONTAINERS.register(ID_MACHINE_CRAFTER, () -> MenuHelper.create((windowId, inv, data) -> new MachineCrafterContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    public static final RegistryObject<MenuType<DynamoStirlingContainer>> DYNAMO_STIRLING_CONTAINER = CONTAINERS.register(ID_DYNAMO_STIRLING, () -> MenuHelper.create((windowId, inv, data) -> new DynamoStirlingContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<DynamoCompressionContainer>> DYNAMO_COMPRESSION_CONTAINER = CONTAINERS.register(ID_DYNAMO_COMPRESSION, () -> MenuHelper.create((windowId, inv, data) -> new DynamoCompressionContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<DynamoMagmaticContainer>> DYNAMO_MAGMATIC_CONTAINER = CONTAINERS.register(ID_DYNAMO_MAGMATIC, () -> MenuHelper.create((windowId, inv, data) -> new DynamoMagmaticContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<DynamoNumismaticContainer>> DYNAMO_NUMISMATIC_CONTAINER = CONTAINERS.register(ID_DYNAMO_NUMISMATIC, () -> MenuHelper.create((windowId, inv, data) -> new DynamoNumismaticContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<DynamoLapidaryContainer>> DYNAMO_LAPIDARY_CONTAINER = CONTAINERS.register(ID_DYNAMO_LAPIDARY, () -> MenuHelper.create((windowId, inv, data) -> new DynamoLapidaryContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<DynamoDisenchantmentContainer>> DYNAMO_DISENCHANTMENT_CONTAINER = CONTAINERS.register(ID_DYNAMO_DISENCHANTMENT, () -> MenuHelper.create((windowId, inv, data) -> new DynamoDisenchantmentContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<DynamoGourmandContainer>> DYNAMO_GOURMAND_CONTAINER = CONTAINERS.register(ID_DYNAMO_GOURMAND, () -> MenuHelper.create((windowId, inv, data) -> new DynamoGourmandContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

}
