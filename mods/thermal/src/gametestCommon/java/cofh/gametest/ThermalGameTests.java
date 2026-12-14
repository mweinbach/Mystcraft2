package cofh.gametest;

import cofh.thermal.dynamics.api.grid.IDuct;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

/**
 * Server checks that the Fabric port registers the suite, loads its data through Fabric's systems and exposes its
 * handlers to other mods.
 */
public class ThermalGameTests implements FabricGameTest {

    private static ResourceLocation id(String path) {

        return new ResourceLocation(path);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void everyModuleRegistersItsContent(GameTestHelper helper) {

        for (String block : List.of("thermal:tin_ore", "thermal:machine_pulverizer", "thermal:dynamo_stirling",
                "thermal:energy_cell", "thermal:fluid_cell", "thermal:energy_duct", "thermal:fluid_duct",
                "thermal:rubberwood_log")) {
            assertTrue(Registry.BLOCK.containsKey(id(block)), "Missing block " + block);
        }
        for (String item : List.of("thermal:tin_ingot", "thermal:wrench", "thermal:rf_coil", "thermal:machine_frame",
                "thermal:servo_attachment")) {
            assertTrue(Registry.ITEM.containsKey(id(item)), "Missing item " + item);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void forgeTagsAreBridged(GameTestHelper helper) {

        TagKey<Item> tinIngots = TagKey.create(Registry.ITEM_REGISTRY, id("forge:ingots/tin"));
        TagKey<Item> conventionTin = TagKey.create(Registry.ITEM_REGISTRY, id("c:tin_ingots"));
        Item tin = Registry.ITEM.get(id("thermal:tin_ingot"));
        assertTrue(tin.builtInRegistryHolder().is(tinIngots), "thermal:tin_ingot is not in #forge:ingots/tin");
        assertTrue(tin.builtInRegistryHolder().is(conventionTin), "thermal:tin_ingot is not in #c:tin_ingots");
        TagKey<Item> ironIngots = TagKey.create(Registry.ITEM_REGISTRY, id("forge:ingots/iron"));
        assertTrue(net.minecraft.world.item.Items.IRON_INGOT.builtInRegistryHolder().is(ironIngots),
                "minecraft:iron_ingot is not in #forge:ingots/iron");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void recipesLoadWithFabricConditions(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        // Gated by the thermal:flag condition, which is on by default.
        assertTrue(recipes.byKey(id("thermal:machine_frame")).isPresent(), "thermal:machine_frame did not load");
        long pulverizer = recipes.getRecipes().stream()
                .map(Recipe::getType)
                .filter(type -> id("thermal:pulverizer").equals(Registry.RECIPE_TYPE.getKey(type)))
                .count();
        assertTrue(pulverizer > 50, "Only " + pulverizer + " pulverizer recipes loaded");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cellsExposeFabricStorages(GameTestHelper helper) {

        BlockPos energy = new BlockPos(1, 2, 1);
        BlockPos fluid = new BlockPos(3, 2, 1);
        helper.setBlock(energy, Registry.BLOCK.get(id("thermal:energy_cell")));
        helper.setBlock(fluid, Registry.BLOCK.get(id("thermal:fluid_cell")));
        helper.succeedWhen(() -> {
            assertTrue(EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(energy), null) != null,
                    "The energy cell exposes no Team Reborn energy storage");
            assertTrue(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(fluid), null) != null,
                    "The fluid cell exposes no Fabric fluid storage");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void adjacentDuctsShareAGrid(GameTestHelper helper) {

        Block duct = Registry.BLOCK.get(id("thermal:energy_duct"));
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(2, 2, 1);
        BlockPos c = new BlockPos(3, 2, 1);
        helper.setBlock(a, duct);
        helper.setBlock(b, duct);
        helper.setBlock(c, duct);
        helper.succeedWhen(() -> {
            IDuct<?, ?> first = duct(helper, a);
            IDuct<?, ?> last = duct(helper, c);
            assertTrue(first.getGrid() != null, "The first duct has no grid");
            assertTrue(first.getGrid() == last.getGrid(), "Connected ducts are on different grids");
        });
    }

    private static IDuct<?, ?> duct(GameTestHelper helper, BlockPos pos) {

        BlockEntity tile = helper.getBlockEntity(pos);
        if (!(tile instanceof IDuct<?, ?> duct)) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("No duct at " + pos);
        }
        return duct;
    }


    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
