package cofh.thermalexpansion.init;

import cofh.thermalexpansion.ThermalExpansionLegacy;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * The parts of the Thermal Expansion 1.12 module, in registration order. Each part adds one line to {@link #register}.
 */
public final class TELegacyParts {

    public static final CreativeModeTab TAB = FabricItemGroupBuilder.create(new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "creative_tab"))
            .icon(() -> new ItemStack(TECells.CELL_ITEM.get()))
            .build();

    private TELegacyParts() {

    }

    public static void register() {

        TECells.register();
        TEStorage.register();
        TETesseract.register();
        TETiers.register();
        TE1710.register();
        TEDynamos.register();
        TEEnchanter.register();
        TEDevices.register();
        TEApparatus.register();
    }

}
