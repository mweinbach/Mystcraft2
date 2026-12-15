package cofh.thermal.innovation.init;

import cofh.core.block.TileBlockActive;
import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity;
import cofh.thermal.innovation.inventory.container.WirelessChargerContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.constants.ModIds.ID_THERMAL_INNOVATION;
import static cofh.lib.util.helpers.BlockHelper.lightValue;
import static cofh.thermal.core.ThermalCore.*;
import static cofh.thermal.core.util.RegistrationHelper.registerAugmentableBlock;
import static cofh.thermal.innovation.init.TInoIDs.ID_WIRELESS_CHARGER;
import static cofh.thermal.lib.common.ThermalFlags.getFlag;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

public class TInoBlocks {

    private TInoBlocks() {

    }

    public static void register() {

        // Port: upstream ships WirelessChargerBlockEntity unregistered and without a block; finished by the port.
        registerAugmentableBlock(cofh.thermal.lib.util.ThermalTiers.INTEGRAL, ID_WIRELESS_CHARGER, () -> new TileBlockActive(of(Material.METAL).sound(SoundType.LANTERN).strength(2.0F).lightLevel(lightValue(ACTIVE, 7)), WirelessChargerBlockEntity.class, WIRELESS_CHARGER_TILE),
                () -> ThermalCoreConfig.storageAugments, WirelessChargerBlockEntity.AUG_VALIDATOR, getFlag(ID_WIRELESS_CHARGER), ID_THERMAL_INNOVATION);
    }

    public static final RegistryObject<BlockEntityType<?>> WIRELESS_CHARGER_TILE = TILE_ENTITIES.register(ID_WIRELESS_CHARGER, () -> BlockEntityType.Builder.of(WirelessChargerBlockEntity::new, BLOCKS.get(ID_WIRELESS_CHARGER)).build(null));

    public static final RegistryObject<MenuType<WirelessChargerContainer>> WIRELESS_CHARGER_CONTAINER = CONTAINERS.register(ID_WIRELESS_CHARGER, () -> MenuHelper.create((windowId, inv, data) -> new WirelessChargerContainer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

}
