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
    public void innovationCultivationAndLocomotionRecipesLoad(GameTestHelper helper) {

        // Upstream's Innovation, Cultivation and Locomotion modules turn these flags on.
        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : List.of("thermal:armor/diving_helmet", "thermal:armor/hazmat_chestplate",
                "thermal:armor/beekeeper_boots", "thermal:earth_grenade_4", "thermal:fire_tnt", "thermal:phyto_grenade_4",
                "thermal:augments/potion_amplifier_augment", "thermal:charge_bench", "thermal:device_hive_extractor",
                "thermal:device_soil_infuser")) {
            assertTrue(recipes.byKey(id(recipe)).isPresent(), recipe + " did not load");
        }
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
    public void everyItemHasAnEmcDecision(GameTestHelper helper) {

        List<String> failures = EmcAudit.run(helper.getLevel().getServer());
        if (!failures.isEmpty()) {
            helper.fail(EmcAudit.summary(failures));
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void abortedTransfersLeaveHandlersUntouched(GameTestHelper helper) {

        cofh.lib.fluid.FluidStorageCoFH tank = new cofh.lib.fluid.FluidStorageCoFH(4000);
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> fluids =
                cofh.lib.transfer.FabricTransfer.wrap(new cofh.lib.fluid.SimpleFluidHandler(null, java.util.List.of(tank)));
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant water =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;

        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction tx =
                     net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            assertTrue(fluids.insert(water, bucket * 3, tx) == bucket * 3, "First fill was not accepted");
            assertTrue(fluids.insert(water, bucket * 3, tx) == bucket, "Second fill ignored the first one's promise");
        }
        assertTrue(tank.getAmount() == 0, "An aborted fill changed the tank to " + tank.getAmount() + " mB");

        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction tx =
                     net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            fluids.insert(water, bucket * 2, tx);
            try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction nested = tx.openNested()) {
                fluids.insert(water, bucket, nested);
            }
            tx.commit();
        }
        assertTrue(tank.getAmount() == 2000, "Expected 2000 mB after a commit with an aborted nested fill, got " + tank.getAmount());

        cofh.lib.energy.EnergyStorageCoFH cell = new cofh.lib.energy.EnergyStorageCoFH(1000);
        team.reborn.energy.api.EnergyStorage energy = cofh.lib.transfer.FabricTransfer.wrap(cell);
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction tx =
                     net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            energy.insert(500, tx);
        }
        assertTrue(cell.getEnergyStored() == 0, "An aborted energy insert changed the storage");
        helper.succeed();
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

    @GameTest (template = EMPTY_STRUCTURE)
    public void ductGridSurvivesRepeatedPlacementAndRemoval(GameTestHelper helper) {

        Block duct = Registry.BLOCK.get(id("thermal:energy_duct"));
        BlockPos[] positions = {
                new BlockPos(1, 2, 1), new BlockPos(2, 2, 1),
                new BlockPos(1, 2, 2), new BlockPos(2, 2, 2),
                new BlockPos(2, 2, 3)
        };
        for (BlockPos pos : positions) {
            helper.setBlock(pos, duct);
            IDuct<?, ?> host = duct(helper, pos);
            // DuctBlock#onPlace already built the grid; repeat the item callback that used to fire a second time.
            cofh.thermal.dynamics.api.grid.IGridContainer container =
                    cofh.thermal.dynamics.api.grid.IGridContainer.getCapability(helper.getLevel());
            if (container == null) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("No grid container");
            }
            container.onDuctPlaced(host, null);
        }
        IDuct<?, ?> first = duct(helper, positions[0]);
        cofh.thermal.dynamics.grid.Grid<?, ?> grid = (cofh.thermal.dynamics.grid.Grid<?, ?>) first.getGrid();
        assertTrue(grid != null, "The duct has no grid");
        assertTrue(grid.getNodes().size() == positions.length, "Expected one node per duct, got " + grid.getNodes().size());
        assertTrue(grid.nodeGraph.edges().size() == positions.length, "Expected one edge per adjacent pair, got " + grid.nodeGraph.edges().size());
        for (int i = 0; i < positions.length; i++) {
            BlockPos a = helper.absolutePos(positions[i]);
            for (int j = i + 1; j < positions.length; j++) {
                BlockPos b = helper.absolutePos(positions[j]);
                if (a.distManhattan(b) == 1) {
                    assertTrue(grid.isConnectedTo(a, b), "Adjacent ducts are not connected");
                    assertTrue(duct(helper, positions[i]).getGrid() == first.getGrid(), "Connected ducts are on different grids");
                }
            }
        }
        assertTrue(helper.getLevel().destroyBlock(helper.absolutePos(positions[4]), false), "Removing the tail duct failed");
        assertTrue(duct(helper, positions[0]).getGrid() == first.getGrid(), "Removing the tail duct broke the remaining grid");
        helper.succeed();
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
