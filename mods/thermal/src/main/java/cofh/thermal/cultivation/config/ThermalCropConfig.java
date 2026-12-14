package cofh.thermal.cultivation.config;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;

import java.util.function.Supplier;

import static cofh.lib.util.Constants.TRUE;

public class ThermalCropConfig implements IBaseConfig {

    @Override
    public void apply(ConfigBuilder builder) {

        builder.push("Crops");

        dropSeedsFromGrass = builder
                .comment("If TRUE, some Thermal Cultivation seeds will be able to drop from grass. Disabling this will ignore any datapack setting using Thermal's 'seeds_from_grass' Global Loot Modifier.")
                .define("Drop Seeds From Grass", dropSeedsFromGrass);

        // Port: the Glowstone/Redstone Mushroom Light options are gone; Fabric caches block light per state at registration.

        redstoneMushroomSignal = builder
                .comment("If TRUE, Fluxtooth Mushrooms emit a redstone signal when fully grown. Disabling this may improve performance.")
                .define("Redstone Mushroom Signal", redstoneMushroomSignal);

        builder.pop();
    }

    // region CONFIG VARIABLES
    public static Supplier<Boolean> dropSeedsFromGrass = TRUE;

    public static Supplier<Boolean> redstoneMushroomSignal = TRUE;
    // endregion
}
