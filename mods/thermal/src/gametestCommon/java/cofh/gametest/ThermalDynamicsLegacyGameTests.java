package cofh.gametest;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

/**
 * Server checks for the classic (1.12) Thermal Dynamics ducts: registration, grid forming, transfer through the
 * Fabric APIs, and grids surviving block changes.
 */
public class ThermalDynamicsLegacyGameTests implements FabricGameTest {

    private static ResourceLocation id(String path) {

        return new ResourceLocation(ThermalDynamics.MOD_ID, path);
    }

    private static Block block(String path) {

        return Registry.BLOCK.get(id(path));
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static TileGrid tile(GameTestHelper helper, BlockPos pos) {

        BlockEntity tile = helper.getBlockEntity(pos);
        if (!(tile instanceof TileGrid grid)) {
            throw new GameTestAssertException("No duct at " + pos);
        }
        return grid;
    }

    private static MultiBlockGrid<?> grid(GameTestHelper helper, BlockPos pos, DuctToken<?, ?, ?> token) {

        DuctUnit<?, ?, ?> unit = tile(helper, pos).getDuct((DuctToken) token);
        return unit == null ? null : unit.getGrid();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void everyClassicDuctIsRegistered(GameTestHelper helper) {

        for (Duct duct : TDDucts.getSortedDucts()) {
            assertTrue(Registry.BLOCK.containsKey(id(duct.name)), "Missing block thermaldynamics:" + duct.name);
            assertTrue(Registry.ITEM.containsKey(id(duct.name)), "Missing item thermaldynamics:" + duct.name);
            assertTrue(Registry.BLOCK_ENTITY_TYPE.containsKey(id(duct.name)), "Missing block entity thermaldynamics:" + duct.name);
        }
        for (String name : List.of("energy_duct_leadstone", "energy_duct_hardened", "energy_duct_reinforced", "energy_duct_signalum",
                "energy_duct_resonant", "energy_duct_super", "energy_duct_reinforced_empty", "structure_duct")) {
            assertTrue(Registry.BLOCK.containsKey(id(name)), "Missing thermaldynamics:" + name);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void classicDuctRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : List.of("energy_duct_leadstone", "energy_duct_hardened_3", "energy_duct_reinforced",
                "energy_duct_super", "energy_duct_super_empty", "structure_duct")) {
            assertTrue(recipes.byKey(id(recipe)).isPresent(), "thermaldynamics:" + recipe + " did not load");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxductsFormOneGrid(GameTestHelper helper) {

        Block duct = block("energy_duct_leadstone");
        BlockPos[] positions = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        for (BlockPos pos : positions) {
            helper.setBlock(pos, duct);
        }
        helper.succeedWhen(() -> {
            MultiBlockGrid<?> first = grid(helper, positions[0], DuctToken.ENERGY);
            assertTrue(first != null, "The first Fluxduct has no grid");
            for (BlockPos pos : positions) {
                assertTrue(grid(helper, pos, DuctToken.ENERGY) == first, "Fluxduct at " + pos + " is on another grid");
            }
            assertTrue(first.size() == 3, "Grid size is " + first.size());
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void differentFluxductTiersDoNotMerge(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(2, 2, 1);
        helper.setBlock(a, block("energy_duct_leadstone"));
        helper.setBlock(b, block("energy_duct_hardened"));
        helper.succeedWhen(() -> {
            MultiBlockGrid<?> first = grid(helper, a, DuctToken.ENERGY);
            MultiBlockGrid<?> second = grid(helper, b, DuctToken.ENERGY);
            assertTrue(first != null && second != null, "Fluxducts have no grid");
            assertTrue(first != second, "Leadstone and Hardened Fluxducts share a grid");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void fluxductCarriesEnergyIntoAMachine(GameTestHelper helper) {

        BlockPos machine = new BlockPos(0, 2, 1);
        BlockPos[] ducts = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        helper.setBlock(machine, Registry.BLOCK.get(new ResourceLocation("thermal", "machine_pulverizer")));
        for (BlockPos pos : ducts) {
            helper.setBlock(pos, block("energy_duct_leadstone"));
        }
        helper.runAfterDelay(5, () -> {
            EnergyStorage input = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ducts[2]), Direction.WEST);
            assertTrue(input != null, "The Fluxduct exposes no Team Reborn energy storage on its connected side");
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = input.insert(1000, tx);
                assertTrue(inserted > 0, "The Fluxduct grid accepted no energy");
                tx.commit();
            }
        });
        helper.succeedWhen(() -> {
            EnergyStorage target = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(machine), Direction.EAST);
            assertTrue(target != null, "The pulverizer exposes no energy storage");
            assertTrue(target.getAmount() > 0, "No energy reached the pulverizer");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void unconnectedFluxductSidesExposeNoEnergy(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("energy_duct_leadstone"));
        helper.succeedWhen(() -> {
            assertTrue(grid(helper, pos, DuctToken.ENERGY) != null, "The Fluxduct has no grid");
            assertTrue(EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP) == null,
                    "A Fluxduct side without a connection exposes energy");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void ductGridsSplitAndRejoinWhenDuctsAreRemovedAndReplaced(GameTestHelper helper) {

        Block duct = block("energy_duct_hardened");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(2, 2, 1);
        BlockPos c = new BlockPos(3, 2, 1);
        helper.setBlock(a, duct);
        helper.setBlock(b, duct);
        helper.setBlock(c, duct);
        helper.runAfterDelay(3, () -> {
            assertTrue(grid(helper, a, DuctToken.ENERGY) == grid(helper, c, DuctToken.ENERGY), "Ducts did not join");
            helper.setBlock(b, Blocks.AIR);
        });
        helper.runAfterDelay(6, () -> {
            assertTrue(grid(helper, a, DuctToken.ENERGY) != null && grid(helper, c, DuctToken.ENERGY) != null, "A duct lost its grid");
            assertTrue(grid(helper, a, DuctToken.ENERGY) != grid(helper, c, DuctToken.ENERGY), "Ducts still share a grid across a gap");
            helper.setBlock(b, duct);
            // Repeat the placement callbacks that can fire more than once on Fabric.
            tile(helper, b).onPlacedBy(null, new ItemStack(duct));
            tile(helper, b).onPlacedBy(null, new ItemStack(duct));
        });
        helper.runAfterDelay(10, () -> {
            MultiBlockGrid<?> first = grid(helper, a, DuctToken.ENERGY);
            assertTrue(first != null && first == grid(helper, b, DuctToken.ENERGY) && first == grid(helper, c, DuctToken.ENERGY), "Ducts did not rejoin");
            assertTrue(first.size() == 3, "Grid holds " + first.size() + " ducts after repeated placement");
            helper.setBlock(a, Blocks.AIR);
            helper.setBlock(b, Blocks.AIR);
            helper.setBlock(c, Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void fluxductEnergySurvivesSaveAndLoad(GameTestHelper helper) {

        BlockPos machine = new BlockPos(0, 2, 1);
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(machine, Registry.BLOCK.get(new ResourceLocation("thermal", "machine_pulverizer")));
        helper.setBlock(pos, block("energy_duct_resonant"));
        helper.runAfterDelay(3, () -> {
            TileGrid tile = tile(helper, pos);
            DuctUnitEnergy unit = tile.getDuct(DuctToken.ENERGY);
            assertTrue(unit != null && unit.getGrid() != null, "No energy grid");
            unit.getGrid().myStorage.setEnergyStored(1234);
            CompoundTag saved = tile.saveWithFullMetadata();
            assertTrue(saved.getCompound("Energy").getInt("Energy") == 1234, "The duct saved " + saved.getCompound("Energy"));

            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), saved);
            assertTrue(copy != null, "The saved duct did not load");
            DuctUnitEnergy loaded = copy.getDuct(DuctToken.ENERGY);
            assertTrue(loaded != null && loaded.getEnergyForGrid() == 1234, "The loaded duct holds " + (loaded == null ? -1 : loaded.getEnergyForGrid()));
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void structuralDuctsFormAGrid(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(1, 3, 1);
        helper.setBlock(a, block("structure_duct"));
        helper.setBlock(b, block("structure_duct"));
        helper.succeedWhen(() -> {
            MultiBlockGrid<?> first = grid(helper, a, DuctToken.STRUCTURAL);
            assertTrue(first != null && first == grid(helper, b, DuctToken.STRUCTURAL), "Structural ducts did not join");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void brokenDuctsDropThemselves(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("energy_duct_signalum"));
        helper.runAfterDelay(2, () -> {
            helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
            helper.assertItemEntityPresent(block("energy_duct_signalum").asItem(), pos, 2.0);
            helper.succeed();
        });
    }

}
