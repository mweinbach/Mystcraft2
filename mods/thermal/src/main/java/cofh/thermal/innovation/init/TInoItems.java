package cofh.thermal.innovation.init;

import cofh.thermal.innovation.item.*;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import cofh.core.reach.ReachHelper;
import cofh.core.util.helpers.AugmentDataHelper;
import cofh.thermal.lib.item.AugmentItem;

import static cofh.lib.util.constants.ModIds.ID_THERMAL_INNOVATION;
import static cofh.thermal.core.util.RegistrationHelper.registerItem;
import static cofh.thermal.innovation.init.TInoIDs.*;
import static cofh.thermal.lib.common.ThermalItemGroups.THERMAL_ITEMS;
import static cofh.thermal.lib.common.ThermalItemGroups.THERMAL_TOOLS;
import static cofh.thermal.core.ThermalCore.ITEMS;
import static cofh.thermal.lib.common.ThermalAugmentRules.flagUniqueAugment;

public class TInoItems {

    private TInoItems() {

    }

    public static void register() {

        registerTools();
        registerArmor();
        registerToolAugments();
    }

    public static void setup() {

        RFDrillItem.setupEnchants();
        RFSawItem.setupEnchants();

        flagUniqueAugment(ITEMS.get(ToolAugments.ID_TOOL_SMELTING_AUGMENT));
        ReachHelper.registerBlockReach(ExcavationBeamItem::getReachBonus);
    }

    // region HELPERS
    private static void registerTools() {

        CreativeModeTab group = THERMAL_TOOLS;

        int energy = 50000;
        int xfer = 1000;
        int fluid = 4000;
        int arrows = 80;

        registerItem(ID_FLUX_DRILL, () -> new RFDrillItem(new Item.Properties().stacksTo(1).tab(group), energy, xfer).setModId(ID_THERMAL_INNOVATION));
        registerItem(ID_EXCAVATION_BEAM, () -> new ExcavationBeamItem(new Item.Properties().stacksTo(1).tab(group), energy, xfer).setModId(ID_THERMAL_INNOVATION));
        registerItem(ID_FLUX_SAW, () -> new RFSawItem(new Item.Properties().stacksTo(1).tab(group), energy, xfer).setModId(ID_THERMAL_INNOVATION));
        // Port: upstream left the Flux Pump unregistered and unfinished; finished (RFPumpItem) and registered.
        registerItem(ID_FLUX_PUMP, () -> new RFPumpItem(new Item.Properties().stacksTo(1).tab(group), energy, xfer).setModId(ID_THERMAL_INNOVATION));
        registerItem(ID_FLUX_CAPACITOR, () -> new RFCapacitorItem(new Item.Properties().stacksTo(1).tab(group), energy * 10, xfer).setModId(ID_THERMAL_INNOVATION));
        registerItem(ID_FLUX_MAGNET, () -> new RFMagnetItem(new Item.Properties().stacksTo(1).tab(group), energy, xfer).setModId(ID_THERMAL_INNOVATION));
        // Port: upstream's commented-out Fluxhook, finished by the port (RFGrappleItem, GrappleHook).
        registerItem(ID_FLUX_GRAPPLE, () -> new RFGrappleItem(new Item.Properties().stacksTo(1).tab(group), energy, xfer).setModId(ID_THERMAL_INNOVATION));

        registerItem(ID_FLUID_RESERVOIR, () -> new FluidReservoirItem(new Item.Properties().stacksTo(1).tab(group), fluid * 4).setModId(ID_THERMAL_INNOVATION));

        registerItem(ID_POTION_INFUSER, () -> new PotionInfuserItem(new Item.Properties().stacksTo(1).tab(group), fluid).setModId(ID_THERMAL_INNOVATION));
        registerItem(ID_POTION_QUIVER, () -> new PotionQuiverItem(new Item.Properties().stacksTo(1).tab(group), fluid, arrows).setModId(ID_THERMAL_INNOVATION));
    }

    private static void registerArmor() {

    }

    /**
     * Port: Thermal Innovation 1.12's Smelting and Insight Fluxbore enchantments, as Fluxbore augments (ToolAugments).
     */
    private static void registerToolAugments() {

        CreativeModeTab group = THERMAL_ITEMS;

        registerItem(ToolAugments.ID_TOOL_SMELTING_AUGMENT, () -> new AugmentItem(new Item.Properties().tab(group),
                AugmentDataHelper.builder()
                        .type(ToolAugments.TAG_AUGMENT_TYPE_TOOL)
                        .mod(ToolAugments.TAG_AUGMENT_TOOL_SMELTING, 1.0F)
                        .build()).setModId(ID_THERMAL_INNOVATION));

        registerItem(ToolAugments.ID_TOOL_INSIGHT_AUGMENT, () -> new AugmentItem(new Item.Properties().tab(group),
                AugmentDataHelper.builder()
                        .type(ToolAugments.TAG_AUGMENT_TYPE_TOOL)
                        .mod(ToolAugments.TAG_AUGMENT_TOOL_INSIGHT, 1.0F)
                        .build()).setModId(ID_THERMAL_INNOVATION));
    }
    // endregion
}
