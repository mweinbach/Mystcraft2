package cofh.gametest;

import cofh.thermalexpansion.block.light.BlockLight;
import cofh.thermalexpansion.block.light.ItemBlockLight;
import cofh.thermalexpansion.block.light.LightShapes;
import cofh.thermalexpansion.block.light.TileLight;
import cofh.thermalexpansion.init.TE1710Lights;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Thermal Expansion 1.7.10 lights: redstone modes, dim, colour, styles and style recipes.
 */
public class ThermalExpansion1710LightGameTests implements FabricGameTest {

    static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static TileLight light(GameTestHelper helper, BlockPos pos, BlockLight.Type type, ItemStack stack) {

        helper.setBlock(pos, TE1710Lights.LIGHTS.get(type).get());
        TileLight tile = (TileLight) helper.getBlockEntity(pos);
        helper.getLevel().getBlockState(helper.absolutePos(pos)).getBlock().setPlacedBy(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos), null, stack);
        return tile;
    }

    static int stateLight(GameTestHelper helper, BlockPos pos) {

        return helper.getBlockState(pos).getValue(BlockLight.LIGHT);
    }

    @GameTest (template = EMPTY_STRUCTURE, batch = "te1710_lights")
    public void lightsFollowTheirRedstoneMode(GameTestHelper helper) {

        BlockPos pos = new BlockPos(2, 2, 2);
        TileLight tile = light(helper, pos, BlockLight.Type.ILLUMINATOR, new ItemStack(TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.ILLUMINATOR).get()));
        assertTrue(stateLight(helper, pos) == 0, "Mode 0 unpowered should be dark");
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.REDSTONE_BLOCK);
        assertTrue(stateLight(helper, pos) == 15, "Mode 0 powered should be lit: " + stateLight(helper, pos));
        int[] expected = {15, 0, 15, 0, 0, 15};
        for (int mode = 0; mode < 6; mode++) {
            tile.setMode(mode);
            assertTrue(stateLight(helper, pos) == expected[mode], "Mode " + mode + " powered gives " + stateLight(helper, pos));
        }
        tile.setMode(0);
        tile.setDim(true);
        assertTrue(stateLight(helper, pos) == 0 && tile.getInternalLight() == 15, "A dim light should render lit without light");
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.AIR);
        tile.setDim(false);
        tile.setMode(1);
        assertTrue(stateLight(helper, pos) == 15, "Mode 1 unpowered should be lit");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, batch = "te1710_lights")
    public void dyesRecolourLights(GameTestHelper helper) {

        BlockPos pos = new BlockPos(2, 2, 2);
        TileLight tile = light(helper, pos, BlockLight.Type.RADIANT_LAMP, new ItemStack(TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.RADIANT_LAMP).get()));
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE, 4));
        BlockPos abs = helper.absolutePos(pos);
        helper.getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        assertTrue(tile.modified && tile.color == DyeColor.BLUE.getTextColor(), "The lamp was not dyed blue: " + Integer.toHexString(tile.color));
        assertTrue(player.getMainHandItem().getCount() == 3, "The dye was not used up");
        ItemStack drop = tile.createItemStackTag(new ItemStack(TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.RADIANT_LAMP).get()));
        assertTrue(drop.getTag().getInt("Color") == DyeColor.BLUE.getTextColor(), "The dropped lamp lost its colour");
        tile.resetColor();
        assertTrue(!tile.modified, "The colour did not reset");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, batch = "te1710_lights")
    public void stylesHaveTheir1710Shapes(GameTestHelper helper) {

        AABB flatOnCeiling = LightShapes.bounds(1, 1);
        assertTrue(Math.abs(flatOnCeiling.minY - 14 / 16D) < 1e-6 && flatOnCeiling.maxY == 1, "A flat light on a ceiling: " + flatOnCeiling);
        AABB flatOnNorthWall = LightShapes.bounds(1, 2);
        assertTrue(flatOnNorthWall.minZ == 0 && Math.abs(flatOnNorthWall.maxZ - 2 / 16D) < 1e-6, "A flat light on a north wall: " + flatOnNorthWall);
        AABB wide = LightShapes.bounds(4, 0), wideTurned = LightShapes.bounds(4, 8);
        assertTrue(wide.getZsize() == 1 && wideTurned.getXsize() == 1, "Wide lights turn with bit 3: " + wide + " " + wideTurned);
        AABB torchOnWestWall = LightShapes.bounds(5, 4);
        assertTrue(torchOnWestWall.minX == 0 && torchOnWestWall.minY > 0.1, "A wall torch leans from the wall: " + torchOnWestWall);
        assertTrue(!LightShapes.collides(5) && !LightShapes.collides(2) && LightShapes.collides(7), "Buttons and torches have no collision");
        BlockPos pos = new BlockPos(2, 2, 2);
        TileLight pole = light(helper, pos, BlockLight.Type.LUMIUM_LAMP, ItemBlockLight.setDefaultTag(new ItemStack(TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.LUMIUM_LAMP).get()), 7));
        assertTrue(pole.style == 7, "The placed lamp is style " + pole.style);
        AABB shape = helper.getBlockState(pos).getShape(helper.getLevel(), helper.absolutePos(pos)).bounds();
        assertTrue(Math.abs(shape.getXsize() - 4 / 16D) < 1e-6 && shape.getYsize() == 1, "The pole lamp's shape is " + shape);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, batch = "te1710_lights")
    public void styleRecipesTurnLightsIntoOtherStyles(GameTestHelper helper) {

        CraftingContainer grid = new CraftingContainer(new AbstractContainerMenu(null, 0) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return true;
            }
        }, 3, 3);
        net.minecraft.world.item.Item illuminator = TE1710Lights.LIGHT_ITEMS.get(BlockLight.Type.ILLUMINATOR).get();
        // Two block lights side by side make two flat lights (no tag counts as the block style).
        grid.setItem(0, new ItemStack(illuminator));
        grid.setItem(1, ItemBlockLight.setDefaultTag(new ItemStack(illuminator), 0));
        ItemStack out = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
        assertTrue(out.is(illuminator) && out.getCount() == 2 && ItemBlockLight.getStyle(out) == 1, "Two illuminators made " + out + " " + out.getTag());
        // Flat lights do not count as block lights.
        grid.setItem(0, ItemBlockLight.setDefaultTag(new ItemStack(illuminator), 1));
        grid.setItem(1, ItemBlockLight.setDefaultTag(new ItemStack(illuminator), 1));
        assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).isEmpty(), "Flat lights made something");
        // Three poles in a row make three wide lights.
        for (int i = 0; i < 3; i++) {
            grid.setItem(i, ItemBlockLight.setDefaultTag(new ItemStack(illuminator), 7));
        }
        out = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
        assertTrue(out.getCount() == 3 && ItemBlockLight.getStyle(out) == 4, "Three poles made " + out + " " + out.getTag());
        helper.succeed();
    }

}
