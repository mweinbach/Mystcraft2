package cofh.thermalexpansion.init;

/**
 * The Thermal Expansion 1.7.10 blocks that 1.10-1.12 dropped (Sponges, Plates, Illuminators, Machinist's Workbenches,
 * the Autonomous Activator and the Terrain Smasher), ported from Team CoFH's 1.7.10 branch under the
 * {@code thermalexpansion} namespace. See PARITY.md, "Thermal Expansion 1.7.10 blocks".
 */
public final class TE1710 {

    private TE1710() {

    }

    public static void register() {

        net.minecraft.core.Registry.register(net.minecraft.core.Registry.RECIPE_SERIALIZER, new net.minecraft.resources.ResourceLocation(cofh.thermalexpansion.ThermalExpansionLegacy.MOD_ID, "crafting_shaped_nbt"), cofh.thermalexpansion.util.ShapedNBTRecipe.Serializer.INSTANCE);
        TE1710Sponges.register();
        TE1710Plates.register();
        TE1710Lights.register();
        TE1710Workbenches.register();
        TE1710Devices.register();
        cofh.thermalexpansion.compat.emi.TE1710EmiInfo.register();
    }

}
