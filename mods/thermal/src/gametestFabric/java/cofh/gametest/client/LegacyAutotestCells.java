package cofh.gametest.client;

import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.thermalexpansion.block.storage.ItemBlockCell;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.init.TECells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;

/**
 * Energy Cells of every level (empty, half and full), a creative cell, varied side configurations, the cell screen,
 * cells and kits in the hotbar, and (with EMI) the cell information page and kit recipes.
 */
public class LegacyAutotestCells implements LegacyAutotest.Section {

    static TileCell cell(ServerLevel level, int x, int z, int tier, boolean creative, double fill) {

        BlockPos pos = new BlockPos(x, Y, z);
        level.setBlock(pos, TECells.CELL.get().defaultBlockState(), 3);
        TileCell cell = (TileCell) level.getBlockEntity(pos);
        cell.setTier(tier, creative);
        cell.getEnergyStorage().setEnergyStored((int) (cell.getEnergyStorage().getMaxEnergyStored() * fill));
        return cell;
    }

    @Override
    public void build(ServerLevel level, int z) {

        for (int tier = 0; tier <= 4; tier++) {
            cell(level, tier * 2, z + 2, tier, false, 0.0);
            cell(level, tier * 2, z + 4, tier, false, 0.5);
            cell(level, tier * 2, z + 6, tier, false, 1.0);
        }
        cell(level, 10, z + 4, 4, true, 1.0);
        // Side configurations: none, receive, send on the faces seen from the south-east.
        TileCell mixed = cell(level, 12, z + 4, 2, false, 0.75);
        mixed.reconfigControl().setSideConfig(Direction.SOUTH, SideConfig.SIDE_NONE);
        mixed.reconfigControl().setSideConfig(Direction.EAST, SideConfig.SIDE_OUTPUT);
        mixed.reconfigControl().setSideConfig(Direction.UP, SideConfig.SIDE_INPUT);
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("cells_overview", l -> {
        }, 6, Y + 4, z + 11, 6, Y, z + 4, 60);
        test.cam("cells_close_basic_hardened_reinforced", l -> {
        }, 2.5, Y + 2, z + 8.5, 2.5, Y + 0.5, z + 4, 10);
        test.cam("cells_close_signalum_resonant_creative", l -> {
        }, 8.5, Y + 2, z + 8.5, 8.5, Y + 0.5, z + 4, 10);
        test.cam("cells_side_config", l -> {
        }, 14.5, Y + 2.2, z + 6.5, 12.5, Y + 0.5, z + 4.5, 10);
        test.gui("gui_cell", l -> cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (TileCell) l.getBlockEntity(new BlockPos(4, Y, z + 4)), new BlockPos(4, Y, z + 4)), mc -> {
        }, 4.5, Y + 0.5, z + 7.5, 20);
        test.step(new LegacyAutotest.Step("hotbar_cells_and_kits", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            ItemBlockCell item = (ItemBlockCell) TECells.CELL_ITEM.get();
            for (int i = 0; i <= 4; i++) {
                inv.setItem(i, item.create(i, false));
            }
            inv.setItem(5, item.create(4, true));
            inv.setItem(6, new ItemStack(TECells.FRAME_CELL.get()));
            inv.setItem(7, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermalfoundation", "resonant_upgrade_kit"))));
            inv.setItem(8, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermalfoundation", "creative_conversion_kit"))));
            inv.selected = 4;
        }, mc -> {
        }, 6, Y + 2, z + 11, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test) {

            test.gui("gui_emi_cell_info", l -> {
            }, mc -> {
                var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/cell"));
                if (recipe != null) {
                    dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                } else {
                    test.report.add("FAIL: no EMI cell information page");
                }
            }, 6, Y + 2, 11, 15);
            test.gui("gui_emi_cell_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(((ItemBlockCell) TECells.CELL_ITEM.get()).create(2, false))), 6, Y + 2, 11, 15);
            test.gui("gui_emi_kit_uses", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayUses(dev.emi.emi.api.stack.EmiStack.of(Registry.ITEM.get(new ResourceLocation("thermalfoundation", "hardened_upgrade_kit")))), 6, Y + 2, 11, 15);
            test.step(new LegacyAutotest.Step("emi_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, 11, 180, 30, 5, false));
        }

    }

}
