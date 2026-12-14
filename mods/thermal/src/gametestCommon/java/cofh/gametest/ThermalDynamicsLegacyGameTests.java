package cofh.gametest;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluidTemperate;
import cofh.thermaldynamics.duct.fluid.GridFluid;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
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
import net.minecraft.world.level.material.Fluids;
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
                "energy_duct_super", "energy_duct_super_empty", "structure_duct", "fluid_duct_basic", "fluid_duct_super_opaque",
                "fluid_duct_energy_3", "fluid_duct_hardened_conversion")) {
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


    private static long stored(Storage<FluidVariant> storage, FluidVariant variant) {

        long amount = 0;
        for (StorageView<FluidVariant> view : storage) {
            if (view.getResource().equals(variant)) {
                amount += view.getAmount();
            }
        }
        return amount;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluiductsOfDifferentTiersShareAGrid(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(2, 2, 1);
        BlockPos c = new BlockPos(3, 2, 1);
        BlockPos d = new BlockPos(4, 2, 1);
        helper.setBlock(a, block("fluid_duct_basic"));
        helper.setBlock(b, block("fluid_duct_hardened_opaque"));
        helper.setBlock(c, block("fluid_duct_energy"));
        helper.setBlock(d, block("fluid_duct_super"));
        helper.succeedWhen(() -> {
            MultiBlockGrid<?> first = grid(helper, a, DuctToken.FLUID);
            assertTrue(first != null && first == grid(helper, b, DuctToken.FLUID) && first == grid(helper, c, DuctToken.FLUID), "Fluiducts did not join");
            assertTrue(grid(helper, d, DuctToken.FLUID) != null && grid(helper, d, DuctToken.FLUID) != first, "A Super-Laminar Fluiduct joined a normal fluid grid");
            assertTrue(grid(helper, c, DuctToken.ENERGY) != null, "The Signalum-Plated Fluiduct has no energy grid");
        });
    }

    /** A Fluid Cell that takes and gives fluid on every side, as a player would configure it. */
    private static void placeOpenFluidCell(GameTestHelper helper, BlockPos pos) {

        helper.setBlock(pos, Registry.BLOCK.get(new ResourceLocation("thermal", "fluid_cell")));
        if (helper.getBlockEntity(pos) instanceof cofh.core.util.control.IReconfigurableTile cell) {
            for (Direction dir : Direction.values()) {
                cell.reconfigControl().setSideConfig(dir, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_BOTH);
            }
        }
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void fluiductCarriesWaterBetweenFluidCells(GameTestHelper helper) {

        BlockPos target = new BlockPos(0, 2, 1);
        BlockPos source = new BlockPos(4, 2, 1);
        BlockPos[] ducts = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        placeOpenFluidCell(helper, target);
        placeOpenFluidCell(helper, source);
        for (BlockPos pos : ducts) {
            helper.setBlock(pos, block("fluid_duct_hardened"));
        }
        FluidVariant water = FluidVariant.of(Fluids.WATER);
        helper.runAfterDelay(5, () -> {
            // As in 1.12, a Fluiduct only takes fluid in on sides that face a block it can output to or a servo.
            assertTrue(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ducts[1]), Direction.UP) == null,
                    "An unconnected Fluiduct side exposes a fluid storage");
            Storage<FluidVariant> input = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ducts[2]), Direction.EAST);
            assertTrue(input != null, "The Fluiduct exposes no Fabric fluid storage towards the cell");
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = input.insert(water, FluidConstants.BUCKET, tx);
                assertTrue(inserted > 0, "The Fluiduct grid accepted no water");
                tx.commit();
            }
        });
        helper.succeedWhen(() -> {
            Storage<FluidVariant> cell = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(target), Direction.EAST);
            assertTrue(cell != null, "The fluid cell exposes no fluid storage");
            assertTrue(stored(cell, water) > 0, "No water reached the fluid cell");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void fluiductContentsSurviveSaveAndLoad(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("fluid_duct_hardened"));
        helper.runAfterDelay(3, () -> {
            TileGrid tile = tile(helper, pos);
            DuctUnitFluid unit = tile.getDuct(DuctToken.FLUID);
            assertTrue(unit != null && unit.getGrid() != null, "No fluid grid");
            GridFluid grid = unit.getGrid();
            assertTrue(grid.myTank.fill(new cofh.lib.fluid.FluidStack(Fluids.WATER, 500), true) == 500, "The grid tank refused water");
            CompoundTag saved = tile.saveWithFullMetadata();
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), saved);
            assertTrue(copy != null, "The saved duct did not load");
            DuctUnitFluid loaded = copy.getDuct(DuctToken.FLUID);
            assertTrue(loaded != null && loaded.getFluidForGrid() != null && loaded.getFluidForGrid().getAmount() == 500,
                    "The loaded duct holds " + (loaded == null ? null : loaded.getFluidForGrid()));
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 800)
    public void basicFluiductBurstsWhenTooHot(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("fluid_duct_basic"));
        helper.runAfterDelay(3, () -> {
            DuctUnitFluid unit = tile(helper, pos).getDuct(DuctToken.FLUID);
            assertTrue(unit instanceof DuctUnitFluidTemperate && unit.getGrid() != null, "No temperate fluid grid");
            unit.getGrid().myTank.fill(new cofh.lib.fluid.FluidStack(Fluids.LAVA, 1000), true);
            ((DuctUnitFluidTemperate) unit).internalTemperature = 900;
        });
        helper.succeedWhen(() -> assertTrue(!(helper.getBlockEntity(pos) instanceof TileGrid), "The basic Fluiduct holding lava did not burst"));
    }

}
