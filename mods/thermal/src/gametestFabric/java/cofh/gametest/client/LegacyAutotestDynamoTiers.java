package cofh.gametest.client;

import cofh.core.client.gui.element.panel.AugmentPanel;
import cofh.core.client.gui.element.panel.PanelTracker;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;
import static cofh.gametest.client.LegacyAutotestMachineTiers.kinds;
import static cofh.gametest.client.LegacyAutotestMachineTiers.place;

/**
 * Dynamos at every level (Basic to Resonant, then Creative) and the blocks on the Integral Component mapping (devices,
 * benches) at every level, plus a Signalum dynamo's screen with its augment slots.
 */
public class LegacyAutotestDynamoTiers implements LegacyAutotest.Section {

    @Override
    public void build(ServerLevel level, int z) {

        List<BlockItemAugmentable> dynamos = kinds(ThermalTiers.DYNAMO);
        for (int i = 0; i < dynamos.size(); i++) {
            for (int tier = 0; tier <= 5; tier++) {
                place(level, new BlockPos(i * 2, Y, z + 3 + tier), dynamos.get(i), Math.min(tier, 4), tier == 5);
            }
        }
        List<BlockItemAugmentable> devices = kinds(ThermalTiers.INTEGRAL);
        int start = dynamos.size() * 2 + 2;
        for (int i = 0; i < devices.size(); i++) {
            for (int tier = 0; tier <= 4; tier++) {
                place(level, new BlockPos(start + i * 2, Y, z + 3 + tier), devices.get(i), tier, false);
            }
        }
        // The 1.12 Reactant and Enervation Dynamos, fuelled and running, at Reinforced.
        var reactant = place(level, new BlockPos(0, Y, z + 1), cofh.thermalexpansion.init.TEDynamos.DYNAMO_REACTANT_ITEM.get(), 2, false);
        reactant.getSlot(0).setItemStack(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SUGAR, 16));
        reactant.getTank(0).fill(new cofh.lib.fluid.FluidStack(net.minecraft.core.Registry.FLUID.get(new net.minecraft.resources.ResourceLocation("thermal", "redstone")), 4000), cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE);
        var enervation = place(level, new BlockPos(2, Y, z + 1), cofh.thermalexpansion.init.TEDynamos.DYNAMO_ENERVATION_ITEM.get(), 2, false);
        enervation.getSlot(0).setItemStack(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE, 16));
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("tiers_dynamos_devices_overview", l -> {
        }, 17, Y + 9, z + 16, 17, Y, z + 3, 40);
        test.cam("tiers_dynamos_close_1", l -> {
        }, 3.5, Y + 3.5, z + 12, 3.5, Y + 0.3, z + 5.5, 10);
        test.cam("tiers_dynamos_close_2", l -> {
        }, 10.5, Y + 3.5, z + 12, 10.5, Y + 0.3, z + 5.5, 10);
        test.cam("tiers_devices_close_1", l -> {
        }, 21.5, Y + 3.5, z + 11.5, 21.5, Y + 0.5, z + 5, 10);
        test.cam("tiers_devices_close_2", l -> {
        }, 31.5, Y + 3.5, z + 11.5, 31.5, Y + 0.5, z + 5, 10);
        // Camera shots run before any GUI step so no screen is left open over them.
        test.cam("dynamos_reactant_enervation", l -> {
        }, 1.5, Y + 1.6, z - 0.8, 1.5, Y + 0.3, z + 1.5, 20);
        BlockPos dynamo = new BlockPos(2, Y, z + 6);
        test.gui("gui_tiers_dynamo_signalum", l -> {
            serverPlayer(l).closeContainer();
            PanelTracker.setOpenedRight(AugmentPanel.class);
            cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (AugmentableBlockEntity) l.getBlockEntity(dynamo), dynamo);
        }, mc -> {
        }, 2.5, Y + 0.5, z + 9.5, 20);
        BlockPos reactantPos = new BlockPos(0, Y, z + 1);
        test.gui("gui_dynamo_reactant", l -> {
            serverPlayer(l).closeContainer();
            cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (AugmentableBlockEntity) l.getBlockEntity(reactantPos), reactantPos);
        }, mc -> {
        }, 0.5, Y + 0.5, z + 3.5, 20);
        BlockPos enervationPos = new BlockPos(2, Y, z + 1);
        test.gui("gui_dynamo_enervation", l -> {
            serverPlayer(l).closeContainer();
            cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (AugmentableBlockEntity) l.getBlockEntity(enervationPos), enervationPos);
        }, mc -> {
        }, 2.5, Y + 0.5, z + 3.5, 20);
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            for (String fuel : new String[]{"reactant_fuel", "enervation_fuel"}) {
                test.gui("gui_emi_" + fuel, l -> { }, mc -> EmiSteps.show(fuel), 2.5, Y + 0.5, z + 3.5, 15);
            }
        }
        test.step(new LegacyAutotest.Step("tiers_dynamos_done", l -> serverPlayer(l).closeContainer(), mc -> {
        }, 17, Y + 2, z + 12, 180, 30, 5, false));
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void show(String category) {

            for (var c : dev.emi.emi.api.EmiApi.getRecipeManager().getCategories()) {
                if (c.getId().equals(new net.minecraft.resources.ResourceLocation("thermalexpansion", category))) {
                    dev.emi.emi.api.EmiApi.displayRecipeCategory(c);
                    return;
                }
            }
        }

    }

}
