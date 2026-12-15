package cofh.thermal.innovation;

import cofh.thermal.innovation.config.TInoToolConfig;
import cofh.thermal.innovation.event.TInoClientSetupEvents;
import cofh.thermal.innovation.init.TInoBlocks;
import cofh.thermal.innovation.init.TInoEntities;
import cofh.thermal.innovation.init.TInoItems;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import static cofh.thermal.core.ThermalCore.CONFIG_MANAGER;
import static cofh.thermal.lib.common.ThermalFlags.*;
import static cofh.thermal.lib.common.ThermalIDs.ID_CHARGE_BENCH;
import static cofh.thermal.lib.common.ThermalIDs.ID_DEVICE_POTION_DIFFUSER;

/**
 * Thermal Innovation. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader.
 */
public class ThermalInnovation {

    public ThermalInnovation() {

        setFeatureFlags();

        CONFIG_MANAGER.addServerConfig(new TInoToolConfig());

        TInoBlocks.register();
        TInoItems.register();
        TInoEntities.register();
    }

    private void setFeatureFlags() {

        setFlag(FLAG_DIVING_ARMOR, true);
        setFlag(FLAG_HAZMAT_ARMOR, true);

        setFlag(FLAG_AREA_AUGMENTS, true);
        setFlag(FLAG_POTION_AUGMENTS, true);

        setFlag(FLAG_TOOL_COMPONENTS, true);

        setFlag(FLAG_BASIC_EXPLOSIVES, true);
        setFlag(FLAG_ELEMENTAL_EXPLOSIVES, true);

        setFlag(ID_DEVICE_POTION_DIFFUSER, true);
        setFlag(ID_CHARGE_BENCH, true);
        // Port: the Wireless Charger (finished by the port).
        setFlag(cofh.thermal.innovation.init.TInoIDs.ID_WIRELESS_CHARGER, true);
    }

    // region INITIALIZATION
    public void commonSetup() {

        TInoItems.setup();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        TInoClientSetupEvents.register();
        net.minecraft.client.gui.screens.MenuScreens.register(cofh.thermal.innovation.init.TInoBlocks.WIRELESS_CHARGER_CONTAINER.get(), cofh.thermal.innovation.client.gui.WirelessChargerScreen::new);
    }
    // endregion
}
