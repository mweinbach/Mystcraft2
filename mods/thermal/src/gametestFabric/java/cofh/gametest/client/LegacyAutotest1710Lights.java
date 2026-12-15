package cofh.gametest.client;

import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.block.light.BlockLight;
import cofh.thermalexpansion.block.light.ItemBlockLight;
import cofh.thermalexpansion.block.light.LightShapes;
import cofh.thermalexpansion.block.light.TileLight;
import cofh.thermalexpansion.init.TE1710Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;

/**
 * Thermal Expansion 1.7.10 lights: every type in every style on the floor (lit, in several colours), styles on a
 * wall and a ceiling, unlit lights, a night shot, the light screen and (with EMI) the light page and style recipes.
 */
public class LegacyAutotest1710Lights implements LegacyAutotest.Section {

    static final int[] COLORS = {-1, 0xFF4040, 0x40FF40, 0x4080FF, 0xFFD040, 0xC040FF, 0x40FFFF, 0xFF8020, 0xFFFFFF};

    static TileLight light(ServerLevel level, BlockPos pos, BlockLight.Type type, int style, int alignment, int color, int mode) {

        level.setBlock(pos, TE1710Lights.LIGHTS.get(type).get().defaultBlockState(), 3);
        TileLight tile = (TileLight) level.getBlockEntity(pos);
        ItemStack stack = ItemBlockLight.setDefaultTag(new ItemStack(TE1710Lights.LIGHT_ITEMS.get(type).get()), style);
        tile.onPlacedBy(level, pos, level.getBlockState(pos), null, stack);
        tile.alignment = (byte) alignment;
        if (color >= 0) {
            tile.setColor(color);
        }
        tile.setMode(mode);
        return tile;
    }

    @Override
    public void build(ServerLevel level, int z) {

        BlockLight.Type[] types = BlockLight.Type.values();
        for (int t = 0; t < types.length; t++) {
            for (int style = 0; style < LightShapes.STYLES; style++) {
                light(level, new BlockPos(style * 2, Y, z + 1 + t * 2), types[t], style, LightShapes.alignmentFor(style, 0, false), COLORS[style], 5);
            }
        }
        // Wall (on the north face of a brick wall) and ceiling styles, then unlit ones.
        for (int x = 0; x <= 18; x++) {
            for (int y = 0; y < 4; y++) {
                level.setBlock(new BlockPos(x, Y + y, z + 8), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            }
            level.setBlock(new BlockPos(x, Y + 3, z + 7), Blocks.STONE_BRICKS.defaultBlockState(), 2);
        }
        for (int style = 1; style < LightShapes.STYLES; style++) {
            light(level, new BlockPos(style * 2, Y + 1, z + 7), BlockLight.Type.ILLUMINATOR, style, LightShapes.alignmentFor(style, 3, false), -1, 5);
            light(level, new BlockPos(style * 2, Y + 2, z + 7), BlockLight.Type.RADIANT_LAMP, style, LightShapes.alignmentFor(style, 1, false), COLORS[style], 5);
        }
        for (int t = 0; t < types.length; t++) {
            light(level, new BlockPos(20 + t * 2, Y, z + 1), types[t], 0, 0, COLORS[t + 1], 4);
            light(level, new BlockPos(20 + t * 2, Y, z + 3), types[t], 0, 0, COLORS[t + 1], 5).setDim(true);
        }
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("l1710_lights_overview", l -> {
        }, 9, Y + 6, z + 1, 9, Y, z + 4, 40);
        test.cam("l1710_lights_close_illuminators", l -> {
        }, 8, Y + 2.2, z + 3.2, 8, Y + 0.2, z + 0.8, 20);
        test.cam("l1710_lights_close_lamps", l -> {
        }, 11, Y + 2.2, z + 0.5, 11, Y + 0.3, z + 4, 20);
        test.cam("l1710_lights_wall_ceiling", l -> {
        }, 9, Y + 1.8, z + 2.5, 9, Y + 1.5, z + 7, 20);
        test.cam("l1710_lights_unlit_dim", l -> {
        }, 22, Y + 2.5, z - 1, 22, Y, z + 2, 20);
        test.cam("l1710_lights_night", l -> l.setDayTime(18000), 9, Y + 6, z + 1, 9, Y, z + 4, 40);
        test.cam("l1710_lights_night_close", l -> {
        }, 11, Y + 2.2, z + 0.5, 11, Y + 0.3, z + 4, 20);
        test.step(new LegacyAutotest.Step("l1710_day", l -> l.setDayTime(6000), mc -> {
        }, 9, Y + 6, z + 1, 180, 30, 5, false));
        BlockPos colored = new BlockPos(2, Y, z + 1);
        test.gui("gui_l1710_light", l -> MenuHelper.openScreen(serverPlayer(l), (TileLight) l.getBlockEntity(colored), colored), mc -> {
        }, 2.5, Y + 1, z + 0.5, 20);
        BlockPos lamp = new BlockPos(4, Y, z + 3);
        test.gui("gui_l1710_lamp", l -> MenuHelper.openScreen(serverPlayer(l), (TileLight) l.getBlockEntity(lamp), lamp), mc -> {
        }, 4.5, Y + 1, z + 2.5, 20);
        test.step(new LegacyAutotest.Step("l1710_hotbar", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            for (int i = 0; i < 9; i++) {
                inv.setItem(i, ItemBlockLight.setDefaultTag(new ItemStack(TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.values()[i % 3]).get()), i));
            }
            inv.selected = 4;
        }, mc -> {
        }, 9, Y + 2, z + 6, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            test.gui("gui_emi_l1710_light", l -> {
            }, mc -> {
                var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new net.minecraft.resources.ResourceLocation("thermalexpansion", "/info/light"));
                if (recipe != null) {
                    dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                } else {
                    test.report.add("FAIL: no EMI light page");
                }
            }, 6, Y + 2, 11, 15);
            test.gui("gui_emi_l1710_light_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(ItemBlockLight.setDefaultTag(new ItemStack(TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.ILLUMINATOR).get()), 4))), 6, Y + 2, 11, 15);
            test.step(new LegacyAutotest.Step("emi_l1710_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, 11, 180, 30, 5, false));
        }
    }

}
