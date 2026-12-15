package cofh.gametest.client;

import cofh.thermalexpansion.block.ender.TesseractFrequencies;
import cofh.thermalexpansion.block.ender.TesseractRegistry;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.init.TETesseract;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;

/**
 * Tesseracts idle (untuned) and active (tuned: animated frame and starfield core), one tuned but stopped by redstone,
 * the Tesseract screen with a list of named frequencies and its configuration panel, Tesseracts and frames in the
 * hotbar, and (with EMI) the Tesseract information page and recipes.
 */
public class LegacyAutotestTesseract implements LegacyAutotest.Section {

    static final String[] NAMES = {"Base Power", "Mob Farm", "Nether Hub", "Ore Processing", "Reactor", "Storage", "Smeltery",
            "Tree Farm", "Lava Pump", "Water Supply", "End Outpost", "Quarry", "Workshop", "Greenhouse"};
    static final int[] FREQUENCIES = {0, 3, 7, 12, 42, 55, 64, 100, 128, 200, 256, 333, 512, 999};

    static TileTesseract tesseract(ServerLevel level, int x, int z, int frequency) {

        BlockPos pos = new BlockPos(x, Y, z);
        level.setBlock(pos, TETesseract.TESSERACT.get().defaultBlockState(), 3);
        TileTesseract tile = (TileTesseract) level.getBlockEntity(pos);
        tile.setFrequency(frequency);
        return tile;
    }

    @Override
    public void build(ServerLevel level, int z) {

        TesseractFrequencies names = TesseractFrequencies.get(level.getServer());
        for (int i = 0; i < NAMES.length; i++) {
            names.setName(TesseractRegistry.PUBLIC, FREQUENCIES[i], NAMES[i]);
        }
        tesseract(level, 0, z + 2, -1);
        tesseract(level, 2, z + 2, -1);
        tesseract(level, 4, z + 2, 42);
        tesseract(level, 6, z + 2, 42).applySettings(42, TileTesseract.MODE_SEND, TileTesseract.MODE_SENDRECV, TileTesseract.MODE_BLOCKED);
        // Tuned but disabled by redstone (low mode, powered): still frame, starfield core.
        tesseract(level, 8, z + 2, 7);
        level.setBlock(new BlockPos(8, Y + 1, z + 2), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        // A stack of an idle and an active Tesseract.
        tesseract(level, 10, z + 2, -1);
        tesseract(level, 10, z + 3, 42);
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        BlockPos gui = new BlockPos(4, Y, z + 2);
        test.cam("tesseract_overview", l -> {
        }, 5, Y + 3, z + 8, 5, Y + 0.5, z + 2.5, 60);
        test.cam("tesseract_close_idle_active", l -> {
        }, 3.5, Y + 1.4, z + 4.3, 3.5, Y + 0.5, z + 2.5, 20);
        test.cam("tesseract_close_redstone_off", l -> {
        }, 8.5, Y + 1.2, z + 4.0, 8.5, Y + 0.5, z + 2.5, 10);
        test.gui("gui_tesseract", l -> cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), (TileTesseract) l.getBlockEntity(gui), gui), mc -> {
        }, 4.5, Y + 0.5, z + 6.5, 30);
        test.gui("gui_tesseract_config", l -> {
        }, LegacyAutotestTesseract::openConfigPanel, 4.5, Y + 0.5, z + 6.5, 20);
        test.step(new LegacyAutotest.Step("hotbar_tesseracts", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            ItemStack tuned = new ItemStack(TETesseract.TESSERACT_ITEM.get());
            tuned.getOrCreateTag().putInt(TileTesseract.TAG_FREQUENCY, 42);
            inv.setItem(0, new ItemStack(TETesseract.TESSERACT_ITEM.get()));
            inv.setItem(1, tuned);
            inv.setItem(2, new ItemStack(TETesseract.FRAME_EMPTY.get()));
            inv.setItem(3, new ItemStack(TETesseract.FRAME_FULL.get()));
            inv.selected = 1;
        }, mc -> {
        }, 5, Y + 3, z + 8, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test, z);
        }
    }

    /** Clicks the Tesseract configuration panel's tab (right side, below the redstone control panel). */
    static void openConfigPanel(Minecraft mc) {

        if (mc.screen instanceof cofh.thermalexpansion.gui.client.ender.GuiTesseract screen) {
            int x = (screen.width - 176) / 2 + 176 + 11;
            int y = (screen.height - 166) / 2 + 4 + 22 + 11;
            screen.mouseClicked(x, y, 0);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void show(LegacyAutotest test, ResourceLocation id) {

            var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(id);
            if (recipe != null) {
                dev.emi.emi.api.EmiApi.displayRecipe(recipe);
            } else {
                test.report.add("FAIL: no EMI recipe " + id);
            }
        }

        static void add(LegacyAutotest test, int z) {

            test.gui("gui_emi_tesseract_info", l -> {
            }, mc -> {
                var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/tesseract"));
                if (recipe != null) {
                    dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                } else {
                    test.report.add("FAIL: no EMI Tesseract information page");
                }
            }, 5, Y + 3, z + 8, 15);
            for (String id : new String[]{"tesseract_modes", "tesseract_frequencies"}) {
                test.gui("gui_emi_" + id + "_info", l -> {
                }, mc -> show(test, new ResourceLocation("thermalexpansion", "/info/" + id)), 5, Y + 3, z + 8, 15);
            }
            for (String id : new String[]{"tesseract", "frame_tesseract_empty", "frame_tesseract_full"}) {
                test.gui("gui_emi_recipe_" + id, l -> {
                }, mc -> show(test, new ResourceLocation("thermalexpansion", id)), 5, Y + 3, z + 8, 15);
            }
            test.step(new LegacyAutotest.Step("emi_tesseract_done", l -> {
            }, mc -> mc.setScreen(null), 5, Y + 3, z + 8, 180, 30, 5, false));
        }

    }

}
