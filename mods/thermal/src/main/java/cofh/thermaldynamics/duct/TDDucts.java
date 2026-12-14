package cofh.thermaldynamics.duct;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct.Type;
import cofh.thermaldynamics.duct.tiles.TileDuctEnergy;
import cofh.thermaldynamics.duct.tiles.TileDuctEnergySuper;
import cofh.thermaldynamics.duct.tiles.TileDuctFluid;
import cofh.thermaldynamics.duct.light.DuctLight;
import cofh.thermaldynamics.duct.tiles.TileDuctItem;
import cofh.thermaldynamics.duct.tiles.TileDuctItemWarp;
import cofh.thermaldynamics.duct.tiles.TileDuctLight;
import cofh.thermaldynamics.duct.tiles.TileDuctOmni;
import cofh.thermaldynamics.duct.tiles.TileStructuralDuct;
import cofh.thermaldynamics.duct.tiles.TileTransportDuct;

import java.util.ArrayList;
import java.util.List;

/**
 * Every duct of Thermal Dynamics 1.12, in 1.12's id order. Each gets its own block and item,
 * {@code thermaldynamics:<name>}; 1.12 packed them as metadata into four {@code duct_N} blocks.
 */
public class TDDucts {

    static final String REDSTONE_STILL = "thermal:block/fluids/redstone_still";
    static final String GLOWSTONE_STILL = "thermal:block/fluids/glowstone_still";
    static final String CRYOTHEUM_STILL = "thermal:block/fluids/cryotheum_still";
    static final String GREEN_GLASS = "thermaldynamics:block/duct/base/green_glass";
    static final IDuctFactory STRUCTURAL = TileStructuralDuct::new;
    public static ArrayList<Duct> ductList = new ArrayList<>();
    public static ArrayList<Duct> ductListSorted = null;

    public static int OFFSET_ENERGY = 0 * 16;
    public static int OFFSET_FLUID = 1 * 16;
    public static int OFFSET_ITEM = 2 * 16;
    public static int OFFSET_STRUCTURE = 3 * 16;
    public static int OFFSET_TRANSPORT = 4 * 16;

    /* ENERGY */
    public static Duct energyBasic;
    public static Duct energyHardened;
    public static Duct energyReinforced;
    public static Duct energyResonant;
    public static Duct energySignalum;
    public static Duct energySuperCond;

    public static Duct energyReinforcedEmpty;
    public static Duct energyResonantEmpty;
    public static Duct energySignalumEmpty;
    public static Duct energySuperCondEmpty;

    /* FLUID */
    public static Duct fluidBasic;
    public static Duct fluidBasicOpaque;

    public static Duct fluidHardened;
    public static Duct fluidHardenedOpaque;

    public static Duct fluidSuper;
    public static Duct fluidSuperOpaque;

    public static Duct fluidEnergy;
    public static Duct fluidEnergyOpaque;

    /* ITEM */
    public static DuctItem itemBasic;
    public static DuctItem itemBasicOpaque;

    public static DuctItem itemFast;
    public static DuctItem itemFastOpaque;

    public static DuctItem itemEnergy;
    public static DuctItem itemEnergyOpaque;

    public static DuctItem itemEnergyFast;
    public static DuctItem itemEnergyFastOpaque;

    /* ENDER (1.12 kept these commented out: "TODO: Readd Omni/Warp Ducts") */
    public static DuctItem itemOmni;
    public static DuctItem itemOmniOpaque;

    public static DuctItem itemEnder;
    public static DuctItem itemEnderOpaque;

    /* STRUCTURE */
    public static Duct structure;
    public static DuctLight lightDuct;

    /* TRANSPORT */
    public static DuctTransport transportBasic;
    public static DuctTransport transportLongRange;
    public static DuctTransport transportLinking;
    public static DuctTransport transportFrame;

    private TDDucts() {

    }

    static Duct addDuct(int id, String name, boolean opaque, int pathWeight, int type, String unlocalizedName, Type ductType, IDuctFactory factory, String baseTexture, String connectionTexture, String fluidTexture, int fluidTransparency, String frameTexture, String frameFluidTexture, int frameFluidTransparency) {

        return registerDuct(new Duct(id, name, opaque, pathWeight, type, unlocalizedName, ductType, factory, baseTexture, connectionTexture, fluidTexture, fluidTransparency, frameTexture, frameFluidTexture, frameFluidTransparency));
    }

    static DuctItem addDuctItem(int id, String name, boolean opaque, int pathWeight, int type, String unlocalizedName, Type ductType, IDuctFactory factory, String baseTexture, String connectionTexture, String fluidTexture, int fluidTransparency, String frameTexture, String frameFluidTexture, int frameFluidTransparency) {

        return registerDuct(new DuctItem(id, name, opaque, pathWeight, type, unlocalizedName, ductType, factory, baseTexture, connectionTexture, fluidTexture, fluidTransparency, frameTexture, frameFluidTexture, frameFluidTransparency));
    }

    static DuctTransport addDuctTransport(int id, String name, boolean opaque, int pathWeight, int type, String unlocalizedName, Type ductType, IDuctFactory factory, String baseTexture, String connectionTexture, String fluidTexture, int fluidTransparency, String frameTexture, String frameFluidTexture, int frameFluidTransparency) {

        return registerDuct(new DuctTransport(id, name, opaque, pathWeight, type, unlocalizedName, ductType, factory, baseTexture, connectionTexture, fluidTexture, fluidTransparency, frameTexture, frameFluidTexture, frameFluidTransparency));
    }

    static <T extends Duct> T registerDuct(T newDuct) {

        int id = newDuct.id;
        while (id >= ductList.size()) {
            ductList.add(null);
        }
        Duct oldDuct = ductList.set(id, newDuct);
        if (oldDuct != null) {
            ThermalDynamics.LOG.info("Replacing " + oldDuct.name + " with " + newDuct.name);
        }
        return newDuct;
    }

    public static Duct getDuct(int id) {

        if (isValid(id)) {
            return ductList.get(id);
        } else {
            return structure;
        }
    }

    public static List<Duct> getSortedDucts() {

        if (ductListSorted == null) {
            ductListSorted = new ArrayList<>();
            for (Duct duct : ductList) {
                if (duct != null) {
                    ductListSorted.add(duct);
                }
            }
            ductListSorted.sort((o1, o2) -> {
                int i = o1.ductType.compareTo(o2.ductType);
                if (i == 0) {
                    i = o1.compareTo(o2);
                }
                return i;
            });
        }
        return ductListSorted;
    }

    public static boolean isValid(int id) {

        return id >= 0 && id < ductList.size() && ductList.get(id) != null;
    }

    public static Duct getType(int id) {

        return isValid(id) ? ductList.get(id) : structure;
    }

    public static void addDucts() {

        if (structure != null) {
            return;
        }
        addEnergyDucts();
        addFluidDucts();
        addItemDucts();
        addSupportDucts();
        addTransportDucts();
    }

    static void addEnergyDucts() {

        final int redstoneFluidTransparency = 192;

        energyBasic = addDuct(OFFSET_ENERGY, "energy_duct_leadstone", false, 1, 0, "energyBasic", Type.ENERGY, TileDuctEnergy::new, "lead", "lead", Duct.REDSTONE_BLOCK, 255, null, null, 0);
        energyHardened = addDuct(OFFSET_ENERGY + 1, "energy_duct_hardened", false, 1, 1, "energyHardened", Type.ENERGY, TileDuctEnergy::new, "invar", "invar", Duct.REDSTONE_BLOCK, 255, null, null, 0);
        energyReinforced = addDuct(OFFSET_ENERGY + 2, "energy_duct_reinforced", false, 1, 2, "energyReinforced", Type.ENERGY, TileDuctEnergy::new, "electrum", "electrum", REDSTONE_STILL, redstoneFluidTransparency, null, null, 0);
        energySignalum = addDuct(OFFSET_ENERGY + 3, "energy_duct_signalum", false, 1, 3, "energySignalum", Type.ENERGY, TileDuctEnergy::new, "signalum", "signalum", REDSTONE_STILL, redstoneFluidTransparency, null, null, 0);
        energyResonant = addDuct(OFFSET_ENERGY + 4, "energy_duct_resonant", false, 1, 4, "energyResonant", Type.ENERGY, TileDuctEnergy::new, "enderium", "enderium", REDSTONE_STILL, redstoneFluidTransparency, null, null, 0);
        energySuperCond = addDuct(OFFSET_ENERGY + 5, "energy_duct_super", false, 1, 5, "energySuper", Type.ENERGY, TileDuctEnergySuper::new, "enderium", "enderium", REDSTONE_STILL, 255, "electrum", CRYOTHEUM_STILL, 96);

        energyReinforcedEmpty = addDuct(OFFSET_ENERGY + 6, "energy_duct_reinforced_empty", false, 1, -1, "energyReinforcedEmpty", Type.CRAFTING, STRUCTURAL, "electrum", "electrum", null, 0, null, null, 0);
        energySignalumEmpty = addDuct(OFFSET_ENERGY + 7, "energy_duct_signalum_empty", false, 1, -1, "energySignalumEmpty", Type.CRAFTING, STRUCTURAL, "signalum", "signalum", null, 0, null, null, 0);
        energyResonantEmpty = addDuct(OFFSET_ENERGY + 8, "energy_duct_resonant_empty", false, 1, -1, "energyResonantEmpty", Type.CRAFTING, STRUCTURAL, "enderium", "enderium", null, 0, null, null, 0);
        energySuperCondEmpty = addDuct(OFFSET_ENERGY + 9, "energy_duct_super_empty", false, 1, -1, "energySuperEmpty", Type.CRAFTING, STRUCTURAL, "enderium", "enderium", REDSTONE_STILL, 192, "electrum", null, 0);

        energyReinforced.setRarity(1);
        energySignalum.setRarity(1);
        energyResonant.setRarity(2);
        energySuperCond.setRarity(2);

        energyReinforcedEmpty.setRarity(1);
        energySignalumEmpty.setRarity(1);
        energyResonantEmpty.setRarity(2);
        energySuperCondEmpty.setRarity(2);
    }

    static void addFluidDucts() {

        fluidBasic = addDuct(OFFSET_FLUID, "fluid_duct_basic", false, 1, 0, "fluidBasic", Type.FLUID, TileDuctFluid::basic, "copper", "copper", null, 0, null, null, 0);
        fluidBasicOpaque = addDuct(OFFSET_FLUID + 1, "fluid_duct_basic_opaque", true, 1, 0, "fluidBasic", Type.FLUID, TileDuctFluid::basic, "copper", "copper", null, 0, null, null, 0);

        fluidHardened = addDuct(OFFSET_FLUID + 2, "fluid_duct_hardened", false, 1, 1, "fluidHardened", Type.FLUID, TileDuctFluid::hardened, "invar", "invar", null, 0, null, null, 0);
        fluidHardenedOpaque = addDuct(OFFSET_FLUID + 3, "fluid_duct_hardened_opaque", true, 1, 1, "fluidHardened", Type.FLUID, TileDuctFluid::hardened, "invar", "invar", null, 0, null, null, 0);

        fluidEnergy = addDuct(OFFSET_FLUID + 4, "fluid_duct_energy", false, 1, 2, "fluidEnergy", Type.FLUID, TileDuctFluid::energy, "invar_signalum", "invar", null, 0, null, null, 0);
        fluidEnergyOpaque = addDuct(OFFSET_FLUID + 5, "fluid_duct_energy_opaque", true, 1, 2, "fluidEnergy", Type.FLUID, TileDuctFluid::energy, "invar_signalum", "invar", null, 0, null, null, 0);

        fluidSuper = addDuct(OFFSET_FLUID + 6, "fluid_duct_super", false, 1, 3, "fluidSuper", Type.FLUID, TileDuctFluid::superLaminar, "invar", "invar", null, 0, "bronze_large", null, 0);
        fluidSuperOpaque = addDuct(OFFSET_FLUID + 7, "fluid_duct_super_opaque", true, 1, 3, "fluidSuper", Type.FLUID, TileDuctFluid::superLaminar, "invar", "invar", null, 0, "bronze_large", null, 0);

        fluidHardened.setRarity(1);
        fluidHardenedOpaque.setRarity(1);

        fluidEnergy.setRarity(1);
        fluidEnergyOpaque.setRarity(1);

        fluidSuper.setRarity(2);
        fluidSuperOpaque.setRarity(2);
    }

    static void addItemDucts() {

        itemBasic = addDuctItem(OFFSET_ITEM, "item_duct_basic", false, 1, 0, "itemBasic", Type.ITEM, TileDuctItem::basic, "tin", "tin", null, 0, null, null, 0);
        itemBasicOpaque = addDuctItem(OFFSET_ITEM + 1, "item_duct_basic_opaque", true, 1, 0, "itemBasic", Type.ITEM, TileDuctItem::basic, "tin", "tin", null, 0, null, null, 0);

        itemFast = addDuctItem(OFFSET_ITEM + 2, "item_duct_fast", false, 1, 1, "itemFast", Type.ITEM, TileDuctItem::basic, "tin", "tin", GLOWSTONE_STILL, 80, null, null, 0);
        itemFastOpaque = addDuctItem(OFFSET_ITEM + 3, "item_duct_fast_opaque", true, 1, 1, "itemFast", Type.ITEM, TileDuctItem::basic, "tin_alt", "tin", null, 0, null, null, 0);

        itemEnergy = addDuctItem(OFFSET_ITEM + 4, "item_duct_energy", false, 1, 2, "itemEnergy", Type.ITEM, TileDuctItem::energy, "tin_signalum", "tin", null, 0, null, null, 0);
        itemEnergyOpaque = addDuctItem(OFFSET_ITEM + 5, "item_duct_energy_opaque", true, 1, 2, "itemEnergy", Type.ITEM, TileDuctItem::energy, "tin_signalum", "tin", null, 0, null, null, 0);

        itemEnergyFast = addDuctItem(OFFSET_ITEM + 6, "item_duct_energy_fast", false, 1, 3, "itemEnergyFast", Type.ITEM, TileDuctItem::energy, "tin_signalum", "tin", GLOWSTONE_STILL, 80, null, null, 0);
        itemEnergyFastOpaque = addDuctItem(OFFSET_ITEM + 7, "item_duct_energy_fast_opaque", true, 1, 3, "itemEnergyFast", Type.ITEM, TileDuctItem::energy, "tin_alt_signalum", "tin", null, 0, null, null, 0);

        itemFast.setRarity(1);
        itemFastOpaque.setRarity(1);

        itemEnergy.setRarity(1);
        itemEnergyOpaque.setRarity(1);

        itemEnergyFast.setRarity(1);
        itemEnergyFastOpaque.setRarity(1);

        // Warp Itemduct: 1.12's commented entries used OFFSET_ITEM + 4/5, which the Signalum-Plated Itemducts took.
        itemEnder = addDuctItem(OFFSET_ITEM + 10, "item_duct_ender", false, 0, 2, "itemEnder", Type.ITEM, TileDuctItemWarp::new, "enderium", "enderium", null, 48, null, null, 0);
        itemEnderOpaque = addDuctItem(OFFSET_ITEM + 11, "item_duct_ender_opaque", true, 0, 2, "itemEnder", Type.ITEM, TileDuctItemWarp::new, "enderium", "enderium", null, 48, null, null, 0);

        itemOmni = addDuctItem(OFFSET_ITEM + 8, "item_duct_omni", false, 0, 0, "itemOmni", Type.ITEM, TileDuctOmni::new, "enderium", "enderium", null, 48, "enderium_trans_large", null, 0);
        itemOmniOpaque = addDuctItem(OFFSET_ITEM + 9, "item_duct_omni_opaque", true, 0, 0, "itemOmni", Type.ITEM, TileDuctOmni::new, "enderium", "enderium", null, 48, "enderium_large", null, 0);

        itemEnder.setRarity(2);
        itemEnderOpaque.setRarity(2);

        itemOmni.setRarity(2);
        itemOmniOpaque.setRarity(2);
    }

    static void addSupportDucts() {

        structure = addDuct(OFFSET_STRUCTURE, "structure_duct", true, 1, -1, "structure", Type.STRUCTURAL, STRUCTURAL, "structure", null, null, 0, null, null, 0);
        lightDuct = registerDuct(new DuctLight(OFFSET_STRUCTURE + 1, "light_duct", 0, "structureLight", Type.STRUCTURAL, TileDuctLight::new, "lumium", "lumium", null, 0));
    }

    static void addTransportDucts() {

        transportBasic = addDuctTransport(OFFSET_TRANSPORT, "transport_duct_basic", false, 1, 0, "transportBasic", Type.TRANSPORT, TileTransportDuct::new, null, null, null, 255, "copper", GREEN_GLASS, 96);
        transportLongRange = addDuctTransport(OFFSET_TRANSPORT + 1, "transport_duct_long_range", false, 1, 1, "transportLongRange", Type.TRANSPORT, TileTransportDuct.LongRange::new, null, null, null, 255, "lead", GREEN_GLASS, 80);
        transportLinking = addDuctTransport(OFFSET_TRANSPORT + 2, "transport_duct_linking", false, 1, 2, "transportLinking", Type.TRANSPORT, TileTransportDuct.Linking::new, null, null, null, 255, "enderium", GREEN_GLASS, 128);
        transportFrame = addDuctTransport(OFFSET_TRANSPORT + 3, "transport_duct_frame", false, 1, 0, "transportFrame", Type.TRANSPORT, STRUCTURAL, null, null, null, 255, "copper", null, 128);

        transportBasic.setRarity(1);
        transportLongRange.setRarity(1);
        transportLinking.setRarity(1);
        transportFrame.setRarity(1);
    }

}
