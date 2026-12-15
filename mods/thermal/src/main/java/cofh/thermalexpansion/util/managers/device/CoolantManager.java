package cofh.thermalexpansion.util.managers.device;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

/**
 * Thermal Expansion 1.12's {@code CoolantManager}: coolants of the Thermal Mediator, as RF of cooling per 1,000 mB and a
 * "factor" (the percent chance per tick to accelerate its neighbours; Water is 20). 1.12 keyed coolants by Forge fluid
 * name; here they are fluid ids, matched against a fluid's source form, and an id that no installed mod registers is
 * skipped. 1.12's Forestry ({@code ice}) and IndustrialCraft 2 ({@code ic2distilled_water}, {@code ic2coolant}) entries
 * have no Fabric 1.19.2 counterparts and are not listed.
 */
public final class CoolantManager {

    public static final int WATER_RF = 250000;
    public static final int WATER_FACTOR = 20;

    private static final Object2IntOpenHashMap<ResourceLocation> COOLANT_RF = new Object2IntOpenHashMap<>();
    private static final Object2IntOpenHashMap<ResourceLocation> COOLANT_FACTOR = new Object2IntOpenHashMap<>();

    static {
        addCoolant(new ResourceLocation("minecraft", "water"), WATER_RF, WATER_FACTOR);
        // Thermal Foundation 1.12's Gelid Cryotheum (ported by the thermalfoundation module when present).
        addCoolant(new ResourceLocation("thermalfoundation", "cryotheum"), 3000000, 60);
    }

    private CoolantManager() {

    }

    private static ResourceLocation key(Fluid fluid) {

        if (fluid instanceof FlowingFluid flowing) {
            fluid = flowing.getSource();
        }
        return Registry.FLUID.getKey(fluid);
    }

    public static boolean isValidCoolant(Fluid fluid) {

        return fluid != null && fluid != Fluids.EMPTY && COOLANT_RF.containsKey(key(fluid));
    }

    /** RF of cooling for 1,000 mB. */
    public static int getCoolantRF(Fluid fluid) {

        return isValidCoolant(fluid) ? COOLANT_RF.getInt(key(fluid)) : 0;
    }

    /** RF of cooling for 100 mB. */
    public static int getCoolantRF100mB(Fluid fluid) {

        return getCoolantRF(fluid) / 10;
    }

    /** A rough measure of the coolant's power relative to Water (20); higher is better. */
    public static int getCoolantFactor(Fluid fluid) {

        return isValidCoolant(fluid) ? COOLANT_FACTOR.getInt(key(fluid)) : 0;
    }

    /** The registered coolant fluids (source forms) that exist in this game. */
    public static List<Fluid> getCoolantFluids() {

        List<Fluid> fluids = new ArrayList<>();
        for (ResourceLocation id : COOLANT_RF.keySet()) {
            if (Registry.FLUID.containsKey(id)) {
                fluids.add(Registry.FLUID.get(id));
            }
        }
        return fluids;
    }

    public static boolean addCoolant(ResourceLocation fluid, int coolantRF, int coolantFactor) {

        if (coolantRF < 0 || coolantFactor < 1 || coolantFactor > 100) {
            return false;
        }
        COOLANT_RF.put(fluid, coolantRF);
        COOLANT_FACTOR.put(fluid, coolantFactor);
        return true;
    }

    public static boolean removeCoolant(ResourceLocation fluid) {

        COOLANT_FACTOR.removeInt(fluid);
        return COOLANT_RF.removeInt(fluid) != 0;
    }

}
