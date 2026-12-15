package cofh.gametest.client;

import cofh.core.client.gui.element.panel.AugmentPanel;
import cofh.core.client.gui.element.panel.PanelTracker;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_HORIZONTAL;

/**
 * Thermal Expansion 1.12 levels on modern machines and dynamos: every machine kind at every level (Basic to Resonant,
 * then Creative) with 1.12's level overlays, the machine screen's augment slots at Basic, Hardened and Resonant, dynamos
 * and devices at every level, leveled items in the hotbar, and (with EMI) the level pages and kit recipes.
 */
public class LegacyAutotestMachineTiers implements LegacyAutotest.Section {

    /** Items of one level kind, in registry order. */
    static List<BlockItemAugmentable> kinds(ThermalTiers.Profile profile) {

        List<BlockItemAugmentable> items = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (item instanceof BlockItemAugmentable block && block.getTierProfile() == profile) {
                items.add(block);
            }
        }
        return items;
    }

    static AugmentableBlockEntity place(ServerLevel level, BlockPos pos, Item item, int tier, boolean creative) {

        BlockState state = Block.byItem(item).defaultBlockState();
        if (state.hasProperty(FACING_HORIZONTAL)) {
            state = state.setValue(FACING_HORIZONTAL, Direction.SOUTH);
        }
        if (state.hasProperty(FACING_ALL)) {
            state = state.setValue(FACING_ALL, Direction.UP);
        }
        level.setBlock(pos, state, 3);
        AugmentableBlockEntity tile = (AugmentableBlockEntity) level.getBlockEntity(pos);
        if (tile != null) {
            tile.setTier(tier, creative);
        }
        return tile;
    }

    @Override
    public void build(ServerLevel level, int z) {

        // Machines (17 kinds) along x, levels Basic..Resonant and Creative along z.
        List<BlockItemAugmentable> machines = kinds(ThermalTiers.MACHINE);
        for (int i = 0; i < machines.size(); i++) {
            for (int tier = 0; tier <= 5; tier++) {
                place(level, new BlockPos(i * 2, Y, z + 1 + tier), machines.get(i), Math.min(tier, 4), tier == 5);
            }
        }
        // Front faces: a furnace and a pulverizer of every level side by side.
        for (int tier = 0; tier <= 5; tier++) {
            place(level, new BlockPos(tier * 2, Y, z + 8), item("machine_furnace"), Math.min(tier, 4), tier == 5);
            place(level, new BlockPos(14 + tier * 2, Y, z + 8), item("machine_pulverizer"), Math.min(tier, 4), tier == 5);
        }
        // The Arcane Ensorcellator (1.12, ported as a new machine) enchanting a book, Signalum with a Recombinant Focus.
        var enchanter = (cofh.thermalexpansion.block.machine.TileEnchanter) place(level, new BlockPos(28, Y, z + 8), cofh.thermalexpansion.init.TEEnchanter.MACHINE_ENCHANTER_ITEM.get(), 3, false);
        enchanter.getSlot(enchanter.invSize() - enchanter.augSize()).setItemStack(new ItemStack(cofh.thermalexpansion.init.TEEnchanter.EMPOWERED_AUGMENT.get()));
        enchanter.load(enchanter.saveWithoutMetadata());
        enchanter.getEnergyStorage().setEnergyStored(enchanter.getEnergyStorage().getMaxEnergyStored());
        enchanter.getSlot(0).setItemStack(new ItemStack(net.minecraft.world.item.Items.BOOK, 8));
        enchanter.getSlot(1).setItemStack(new ItemStack(net.minecraft.world.item.Items.QUARTZ, 8));
        enchanter.getTank(0).fill(new cofh.lib.fluid.FluidStack(Registry.FLUID.get(new ResourceLocation("cofh_core", "experience")), 16000), cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE);
    }

    static Item item(String path) {

        return Registry.ITEM.get(new ResourceLocation("thermal", path));
    }

    /** x of a machine kind's column. */
    static int column(String path) {

        return kinds(ThermalTiers.MACHINE).indexOf((BlockItemAugmentable) item(path)) * 2;
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("tiers_machines_overview", l -> {
        }, 17, Y + 14, z + 12, 17, Y, z + 3, 60);
        test.cam("tiers_machines_close_1", l -> {
        }, 4.5, Y + 4, z + 9.5, 4.5, Y + 0.3, z + 3.5, 10);
        test.cam("tiers_machines_close_2", l -> {
        }, 14.5, Y + 4, z + 9.5, 14.5, Y + 0.3, z + 3.5, 10);
        test.cam("tiers_machines_close_3", l -> {
        }, 24.5, Y + 4, z + 9.5, 24.5, Y + 0.3, z + 3.5, 10);
        test.cam("tiers_machines_close_4", l -> {
        }, 31.5, Y + 4, z + 9.5, 31.5, Y + 0.3, z + 3.5, 10);
        test.cam("tiers_furnace_pulverizer_fronts", l -> {
        }, 12.5, Y + 1.6, z + 11.5, 12.5, Y + 0.5, z + 8, 10);
        test.cam("tiers_furnace_fronts_close", l -> {
        }, 5.5, Y + 1.2, z + 10.6, 5.5, Y + 0.5, z + 8, 10);
        // The furnace's screen: no augment slots at Basic, one at Hardened, four at Resonant (1.12 NUM_AUGMENTS).
        String[] names = {"gui_tiers_furnace_basic", "gui_tiers_furnace_hardened", "gui_tiers_furnace_resonant"};
        int[] tiers = {0, 1, 4};
        for (int i = 0; i < names.length; i++) {
            BlockPos pos = new BlockPos(column("machine_furnace"), Y, z + 1 + tiers[i]);
            test.gui(names[i], l -> {
                serverPlayer(l).closeContainer();
                PanelTracker.setOpenedRight(AugmentPanel.class);
                cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (AugmentableBlockEntity) l.getBlockEntity(pos), pos);
            }, mc -> {
            }, pos.getX() + 0.5, Y + 0.5, pos.getZ() + 2.5, 20);
        }
        test.cam("enchanter_front", l -> {
        }, 28.5, Y + 1.2, z + 10.6, 28.5, Y + 0.5, z + 8, 30);
        BlockPos enchanterPos = new BlockPos(28, Y, z + 8);
        test.gui("gui_enchanter", l -> {
            serverPlayer(l).closeContainer();
            PanelTracker.setOpenedRight(AugmentPanel.class);
            cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (AugmentableBlockEntity) l.getBlockEntity(enchanterPos), enchanterPos);
        }, mc -> {
        }, 28.5, Y + 0.5, z + 10.5, 40);
        test.step(new LegacyAutotest.Step("hotbar_tiered_machines", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            BlockItemAugmentable furnace = (BlockItemAugmentable) Registry.ITEM.get(new ResourceLocation("thermal", "machine_furnace"));
            BlockItemAugmentable magmatic = (BlockItemAugmentable) Registry.ITEM.get(new ResourceLocation("thermal", "dynamo_magmatic"));
            for (int i = 0; i <= 4; i++) {
                inv.setItem(i, furnace.create(i, false));
            }
            inv.setItem(5, magmatic.create(2, false));
            inv.setItem(6, magmatic.create(4, true));
            inv.setItem(7, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermalfoundation", "signalum_upgrade_kit"))));
            inv.setItem(8, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermalfoundation", "resonant_conversion_kit"))));
            inv.selected = 4;
        }, mc -> {
        }, 17, Y + 2, z + 12, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test, z);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test, int z) {

            for (String category : new String[]{"enchanter", "enchanter_empowered"}) {
                test.gui("gui_emi_" + category, l -> { }, mc -> LegacyAutotestDynamoTiers.EmiSteps.show(category), 17, Y + 2, z + 12, 15);
            }
            for (String kind : new String[]{"machine", "dynamo", "integral"}) {
                test.gui("gui_emi_tiers_" + kind, l -> {
                }, mc -> {
                    var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/tiers/" + kind));
                    if (recipe != null) {
                        dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                    } else {
                        test.report.add("FAIL: no EMI " + kind + " level page");
                    }
                }, 17, Y + 2, z + 12, 15);
            }
            test.gui("gui_emi_furnace_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(((BlockItemAugmentable) Registry.ITEM.get(new ResourceLocation("thermal", "machine_furnace"))).create(3, false))), 17, Y + 2, z + 12, 15);
            test.step(new LegacyAutotest.Step("emi_tiers_done", l -> {
            }, mc -> mc.setScreen(null), 17, Y + 2, z + 12, 180, 30, 5, false));
        }

    }

}
