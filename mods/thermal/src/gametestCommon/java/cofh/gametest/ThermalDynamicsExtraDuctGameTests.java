package cofh.gametest;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergyOmni;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import cofh.thermaldynamics.duct.energy.GridEnergyWarp;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluidOmni;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.duct.item.DuctUnitItemWarp;
import cofh.thermaldynamics.duct.light.DuctUnitLight;
import cofh.thermaldynamics.duct.light.GridLight;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.init.TDProps;
import cofh.thermaldynamics.item.ItemAttachment;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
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
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

/**
 * Server checks for the ducts Thermal Dynamics 1.12 never registered: the Warp Itemduct, the Omniduct and the
 * Luxduct.
 */
public class ThermalDynamicsExtraDuctGameTests implements FabricGameTest {

    static final String[] EXTRA_DUCTS = {"item_duct_ender", "item_duct_ender_opaque", "item_duct_omni", "item_duct_omni_opaque", "light_duct"};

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

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {

        helper.setBlock(pos, Blocks.CHEST);
        return (ChestBlockEntity) helper.getBlockEntity(pos);
    }

    private static int count(Container container, Item item) {

        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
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

    /** Inserts through the Fabric item API on {@code side} of the duct at {@code pos}; returns the amount taken. */
    private static long insert(GameTestHelper helper, BlockPos pos, Direction side, Item item, long amount) {

        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), side);
        assertTrue(storage != null, "The duct at " + pos + " exposes no item storage on its " + side + " side");
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(item), amount, tx);
            tx.commit();
            return inserted;
        }
    }

    // region REGISTRATION
    @GameTest (template = EMPTY_STRUCTURE)
    public void extraDuctsAreRegistered(GameTestHelper helper) {

        for (String name : EXTRA_DUCTS) {
            assertTrue(Registry.BLOCK.containsKey(id(name)), "Missing block thermaldynamics:" + name);
            assertTrue(Registry.ITEM.containsKey(id(name)), "Missing item thermaldynamics:" + name);
            assertTrue(Registry.BLOCK_ENTITY_TYPE.containsKey(id(name)), "Missing block entity thermaldynamics:" + name);
        }
        assertTrue(DuctToken.TOKENS[5] == DuctToken.LIGHT && DuctToken.LIGHT.getId() == 5, "The light token does not keep 1.12's id 5");
        assertTrue(TDDucts.itemEnder instanceof DuctItem && TDDucts.itemOmni instanceof DuctItem, "Warp and Omni ducts are not item ducts");
        assertTrue(TDDucts.getSortedDucts().contains(TDDucts.lightDuct), "The Luxduct is not in the duct list");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void extraDuctRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : List.of("item_duct_ender", "item_duct_ender_6", "item_duct_ender_opaque", "item_duct_ender_opaque_6",
                "item_duct_ender_conversion", "item_duct_ender_opaque_conversion", "item_duct_ender_dense", "item_duct_ender_vacuum",
                "item_duct_omni", "item_duct_omni_6", "item_duct_omni_opaque", "item_duct_omni_opaque_6", "item_duct_omni_conversion",
                "item_duct_omni_opaque_dense", "light_duct")) {
            assertTrue(recipes.byKey(id(recipe)).isPresent(), "thermaldynamics:" + recipe + " did not load");
        }
        ItemStack lux = recipes.byKey(id("light_duct")).orElseThrow().getResultItem();
        assertTrue(lux.is(TDDucts.lightDuct.block.asItem()) && lux.getCount() == 6, "The Luxduct recipe makes " + lux);
        ItemStack dense = recipes.byKey(id("item_duct_ender_dense")).orElseThrow().getResultItem();
        assertTrue(DuctItem.getPathWeightType(dense) == DuctItem.PATHWEIGHT_DENSE, "The dense Warp Itemduct recipe makes " + dense);
        helper.succeed();
    }
    // endregion

    // region WARP ITEMDUCT
    @GameTest (template = EMPTY_STRUCTURE)
    public void warpItemductsFormItemAndEnergyGrids(GameTestHelper helper) {

        BlockPos[] warp = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        BlockPos basic = new BlockPos(4, 2, 1);
        BlockPos flux = new BlockPos(2, 3, 1);
        helper.setBlock(warp[0], block("item_duct_ender"));
        helper.setBlock(warp[1], block("item_duct_ender_opaque"));
        helper.setBlock(warp[2], block("item_duct_ender"));
        helper.setBlock(basic, block("item_duct_basic"));
        helper.setBlock(flux, block("energy_duct_leadstone"));
        helper.succeedWhen(() -> {
            MultiBlockGrid<?> items = grid(helper, warp[0], DuctToken.ITEMS);
            MultiBlockGrid<?> energy = grid(helper, warp[0], DuctToken.ENERGY);
            assertTrue(items != null && energy != null, "The Warp Itemduct formed no item or energy grid");
            assertTrue(energy instanceof GridEnergyWarp, "The Warp Itemduct energy grid is a " + energy.getClass().getSimpleName());
            for (BlockPos pos : warp) {
                assertTrue(grid(helper, pos, DuctToken.ITEMS) == items, "Warp Itemduct at " + pos + " is on another item grid");
                assertTrue(grid(helper, pos, DuctToken.ENERGY) == energy, "Warp Itemduct at " + pos + " is on another energy grid");
                assertTrue(tile(helper, pos).getDuct(DuctToken.ITEMS) instanceof DuctUnitItemWarp, "No warp item unit at " + pos);
            }
            assertTrue(grid(helper, basic, DuctToken.ITEMS) == items, "A plain Itemduct did not join the Warp Itemducts' item grid");
            assertTrue(grid(helper, flux, DuctToken.ENERGY) != energy, "A Fluxduct joined the Warp Itemducts' energy grid");
            // The Fluxduct is an energy neighbour of the Warp Itemduct, so the warp grid has a node to store energy in.
            assertTrue(((GridEnergy) energy).myStorage.getMaxEnergyStored() > 0, "The Warp Itemduct grid cannot store energy from a Fluxduct");
        });
    }

    /** Chest - five Warp Itemducts - chest, with a Fluxduct above the middle duct as the energy input. */
    private static void warpLine(GameTestHelper helper, String duct) {

        for (int x = 1; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block(duct));
        }
        helper.setBlock(new BlockPos(3, 3, 1), block("energy_duct_leadstone"));
    }

    private static GridEnergy warpEnergy(GameTestHelper helper) {

        MultiBlockGrid<?> grid = grid(helper, new BlockPos(3, 2, 1), DuctToken.ENERGY);
        assertTrue(grid instanceof GridEnergyWarp, "The Warp Itemducts have no warp energy grid");
        return (GridEnergy) grid;
    }

    /** Fills the warp grid as a Fluxduct (or dynamo) would, through the Team Reborn energy API on the Fluxduct side. */
    private static void chargeWarp(GameTestHelper helper) {

        EnergyStorage input = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 1)), Direction.UP);
        assertTrue(input != null, "The Warp Itemduct takes no energy on its Fluxduct side");
        try (Transaction tx = Transaction.openOuter()) {
            input.insert(cofh.thermaldynamics.duct.energy.DuctUnitEnergyWarp.CAPACITY, tx);
            tx.commit();
        }
    }

    private static void assertNothingTravels(GameTestHelper helper, int fromX) {

        for (int x = fromX; x <= 5; x++) {
            DuctUnitItem unit = tile(helper, new BlockPos(x, 2, 1)).getDuct(DuctToken.ITEMS);
            assertTrue(unit.myItems.isEmpty() && unit.itemsToAdd.isEmpty(), "Items are travelling in the Warp Itemduct at x=" + x);
        }
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void warpItemductMovesItemsInstantlyWithEnergy(GameTestHelper helper) {

        chest(helper, new BlockPos(0, 2, 1));
        ChestBlockEntity target = chest(helper, new BlockPos(6, 2, 1));
        warpLine(helper, "item_duct_ender");
        long[] insertedAt = {-1};
        int[] energyAtInsert = {0};
        helper.onEachTick(() -> {
            if (helper.getTick() < 3) {
                return;
            }
            GridEnergy energy = warpEnergy(helper);
            if (insertedAt[0] < 0) {
                chargeWarp(helper);
                DuctUnitItemWarp warp = (DuctUnitItemWarp) tile(helper, new BlockPos(1, 2, 1)).getDuct(DuctToken.ITEMS);
                if (!warp.isPowered()) {
                    return;
                }
                // The first insertion attempts may be refused while the duct works out its routes. Items inserted
                // inside a Fabric transaction warp on the duct's next tick.
                long inserted = insert(helper, new BlockPos(1, 2, 1), Direction.WEST, Items.DIAMOND, 8);
                if (inserted > 0) {
                    assertTrue(inserted == 8, "The Warp Itemduct took " + inserted + " of 8 diamonds");
                    insertedAt[0] = helper.getTick();
                    energyAtInsert[0] = energy.myStorage.getEnergyStored();
                }
                return;
            }
            // The items never travel along the line: they jump from the first duct into the target chest.
            assertNothingTravels(helper, 2);
            if (count(target, Items.DIAMOND) == 8) {
                assertTrue(helper.getTick() - insertedAt[0] <= 2, "The diamonds took " + (helper.getTick() - insertedAt[0]) + " ticks to cross five Warp Itemducts");
                assertTrue(energy.myStorage.getEnergyStored() <= energyAtInsert[0] - TDProps.ENDER_TRANSMIT_COST, "Warping used no energy");
                helper.succeed();
            } else {
                assertTrue(helper.getTick() - insertedAt[0] <= 2, "The diamonds did not warp within two ticks; the target chest holds " + count(target, Items.DIAMOND));
            }
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void servoFedWarpItemductWarpsAtOnce(GameTestHelper helper) {

        ChestBlockEntity source = chest(helper, new BlockPos(0, 2, 1));
        ChestBlockEntity target = chest(helper, new BlockPos(6, 2, 1));
        source.setItem(0, new ItemStack(Items.REDSTONE, 16));
        warpLine(helper, "item_duct_ender");
        boolean[] attached = {false};
        helper.onEachTick(() -> {
            if (helper.getTick() < 3) {
                return;
            }
            chargeWarp(helper);
            if (!attached[0]) {
                TileGrid tile = tile(helper, new BlockPos(1, 2, 1));
                var servo = ((ItemAttachment) TDItems.itemServo[4]).getAttachment(Direction.EAST, new ItemStack(TDItems.itemServo[4]), tile);
                assertTrue(servo != null && servo.addToTile(), "The servo did not attach");
                if (servo instanceof cofh.thermaldynamics.duct.attachments.ConnectionBase connection) {
                    connection.setControl(cofh.thermaldynamics.duct.attachments.ControlMode.DISABLED);
                    connection.checkSignal();
                }
                attached[0] = true;
            }
            assertNothingTravels(helper, 2);
            if (count(target, Items.REDSTONE) == 16) {
                helper.succeed();
            }
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void warpItemductWarpingCostsEnergy(GameTestHelper helper) {

        chest(helper, new BlockPos(0, 2, 1));
        ChestBlockEntity target = chest(helper, new BlockPos(6, 2, 1));
        warpLine(helper, "item_duct_ender");
        boolean[] inserted = {false};
        helper.onEachTick(() -> {
            if (helper.getTick() < 3) {
                return;
            }
            GridEnergy energy = warpEnergy(helper);
            if (!inserted[0]) {
                if (energy.myStorage.getMaxEnergyStored() < 2 * TDProps.ENDER_TRANSMIT_COST) {
                    return;
                }
                energy.myStorage.setEnergyStored(TDProps.ENDER_TRANSMIT_COST * 2);
                inserted[0] = insert(helper, new BlockPos(1, 2, 1), Direction.WEST, Items.EMERALD, 4) > 0;
                return;
            }
            if (count(target, Items.EMERALD) > 0) {
                assertTrue(energy.myStorage.getEnergyStored() == TDProps.ENDER_TRANSMIT_COST, "One warp left " + energy.myStorage.getEnergyStored() + " RF of " + 2 * TDProps.ENDER_TRANSMIT_COST);
                helper.succeed();
            }
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void warpItemductWithoutEnergyIsASlowItemduct(GameTestHelper helper) {

        chest(helper, new BlockPos(0, 2, 1));
        ChestBlockEntity target = chest(helper, new BlockPos(6, 2, 1));
        warpLine(helper, "item_duct_ender");
        int[] insertedAt = {-1};
        helper.onEachTick(() -> {
            if (helper.getTick() < 3) {
                return;
            }
            DuctUnitItemWarp warp = (DuctUnitItemWarp) tile(helper, new BlockPos(1, 2, 1)).getDuct(DuctToken.ITEMS);
            assertTrue(!warp.isPowered(), "The Warp Itemduct is powered without energy");
            assertTrue(warp.getDuctLength() == 60, "The unpowered Warp Itemduct has length " + warp.getDuctLength());
            if (insertedAt[0] < 0 && insert(helper, new BlockPos(1, 2, 1), Direction.WEST, Items.GOLD_INGOT, 4) > 0) {
                insertedAt[0] = (int) helper.getTick();
                assertTrue(count(target, Items.GOLD_INGOT) == 0, "Gold warped without energy");
            }
            if (insertedAt[0] >= 0 && helper.getTick() == insertedAt[0] + 40) {
                assertTrue(count(target, Items.GOLD_INGOT) == 0, "Gold crossed five unpowered Warp Itemducts in 40 ticks");
                boolean travelling = false;
                for (int x = 1; x <= 5; x++) {
                    DuctUnitItem unit = tile(helper, new BlockPos(x, 2, 1)).getDuct(DuctToken.ITEMS);
                    travelling |= !unit.myItems.isEmpty() || !unit.itemsToAdd.isEmpty();
                }
                assertTrue(travelling, "The gold is not travelling through the unpowered ducts");
                helper.succeed();
            }
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void warpItemductEnergyAndItemsSurviveSaving(GameTestHelper helper) {

        warpLine(helper, "item_duct_ender_opaque");
        helper.runAfterDelay(5, () -> {
            TileGrid tile = tile(helper, new BlockPos(3, 2, 1));
            GridEnergy energy = warpEnergy(helper);
            assertTrue(energy.myStorage.getMaxEnergyStored() >= 600, "The warp grid stores only " + energy.myStorage.getMaxEnergyStored());
            energy.myStorage.setEnergyStored(600);
            tile.getDuct(DuctToken.ITEMS).pathWeightType = DuctItem.PATHWEIGHT_VACUUM;
            CompoundTag saved = tile.saveWithFullMetadata();
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), saved);
            assertTrue(copy != null, "The Warp Itemduct did not load");
            DuctUnitEnergy loaded = copy.getDuct(DuctToken.ENERGY);
            assertTrue(loaded != null && loaded.getEnergyForGrid() == 600, "The loaded Warp Itemduct holds " + (loaded == null ? -1 : loaded.getEnergyForGrid()) + " RF");
            assertTrue(copy.getDuct(DuctToken.ITEMS) instanceof DuctUnitItemWarp warp && warp.pathWeightType == DuctItem.PATHWEIGHT_VACUUM, "The vacuum Warp Itemduct was not restored");
            helper.succeed();
        });
    }
    // endregion

    // region OMNIDUCT
    @GameTest (template = EMPTY_STRUCTURE)
    public void omniductsCarryItemsFluidsAndEnergy(GameTestHelper helper) {

        BlockPos[] omni = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        BlockPos flux = new BlockPos(4, 2, 1);
        BlockPos fluiduct = new BlockPos(2, 3, 1);
        BlockPos itemduct = new BlockPos(2, 2, 2);
        helper.setBlock(omni[0], block("item_duct_omni"));
        helper.setBlock(omni[1], block("item_duct_omni_opaque"));
        helper.setBlock(omni[2], block("item_duct_omni"));
        helper.setBlock(flux, block("energy_duct_leadstone"));
        helper.setBlock(fluiduct, block("fluid_duct_hardened"));
        helper.setBlock(itemduct, block("item_duct_basic"));
        helper.succeedWhen(() -> {
            for (DuctToken<?, ?, ?> token : List.of(DuctToken.ITEMS, DuctToken.FLUID, DuctToken.ENERGY)) {
                MultiBlockGrid<?> first = grid(helper, omni[0], token);
                assertTrue(first != null, "The Omniduct formed no " + token + " grid");
                for (BlockPos pos : omni) {
                    assertTrue(grid(helper, pos, token) == first, "Omniduct at " + pos + " is on another " + token + " grid");
                }
            }
            TileGrid tile = tile(helper, omni[0]);
            assertTrue(tile.getDuct(DuctToken.ENERGY) instanceof DuctUnitEnergyOmni, "No Omniduct energy unit");
            assertTrue(tile.getDuct(DuctToken.FLUID) instanceof DuctUnitFluidOmni, "No Omniduct fluid unit");
            assertTrue(grid(helper, fluiduct, DuctToken.FLUID) == grid(helper, omni[1], DuctToken.FLUID), "A Hardened Fluiduct did not join the Omniducts' fluid grid");
            assertTrue(grid(helper, itemduct, DuctToken.ITEMS) == grid(helper, omni[1], DuctToken.ITEMS), "An Itemduct did not join the Omniducts' item grid");
            assertTrue(grid(helper, flux, DuctToken.ENERGY) != grid(helper, omni[2], DuctToken.ENERGY), "A Leadstone Fluxduct joined the Omniducts' energy grid");
        });
    }

    private static void placeFluidCell(GameTestHelper helper, BlockPos pos, cofh.lib.api.control.IReconfigurable.SideConfig config) {

        helper.setBlock(pos, Registry.BLOCK.get(new ResourceLocation("thermal", "fluid_cell")));
        if (helper.getBlockEntity(pos) instanceof cofh.core.util.control.IReconfigurableTile cell) {
            for (Direction dir : Direction.values()) {
                cell.reconfigControl().setSideConfig(dir, config);
            }
        }
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void omniductMovesItemsFluidsAndEnergy(GameTestHelper helper) {

        // Items: chest (0,2,1) - Omniducts x=1..3 - chest (4,2,1). Fluid: an open fluid cell above the first duct, an
        // input-only cell above the last. The cells are placed (and configured) before the ducts, as a player would.
        BlockPos sourceCell = new BlockPos(1, 3, 1);
        BlockPos targetCell = new BlockPos(3, 3, 1);
        placeFluidCell(helper, sourceCell, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_BOTH);
        placeFluidCell(helper, targetCell, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_INPUT);
        chest(helper, new BlockPos(0, 2, 1));
        ChestBlockEntity target = chest(helper, new BlockPos(4, 2, 1));
        for (int x = 1; x <= 3; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block("item_duct_omni"));
        }
        // Energy: a pulverizer below the last duct.
        BlockPos machine = new BlockPos(3, 1, 1);
        helper.setBlock(machine, Registry.BLOCK.get(new ResourceLocation("thermal", "machine_pulverizer")));
        FluidVariant water = FluidVariant.of(Fluids.WATER);
        boolean[] started = {false};
        long[] items = {0};
        helper.onEachTick(() -> {
            if (helper.getTick() < 5) {
                return;
            }
            if (items[0] < 16) {
                items[0] += insert(helper, new BlockPos(1, 2, 1), Direction.WEST, Items.FEATHER, 16 - items[0]);
            }
            if (started[0]) {
                return;
            }
            started[0] = true;
            Storage<FluidVariant> fluidIn = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), Direction.UP);
            assertTrue(fluidIn != null, "The Omniduct exposes no fluid storage towards the fluid cell");
            try (Transaction tx = Transaction.openOuter()) {
                assertTrue(fluidIn.insert(water, FluidConstants.BUCKET, tx) > 0, "The Omniduct took no water");
                tx.commit();
            }
            EnergyStorage energyIn = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 1)), Direction.DOWN);
            assertTrue(energyIn != null, "The Omniduct exposes no energy storage towards the pulverizer");
            try (Transaction tx = Transaction.openOuter()) {
                assertTrue(energyIn.insert(1000, tx) > 0, "The Omniduct took no energy");
                tx.commit();
            }
        });
        helper.succeedWhen(() -> {
            assertTrue(count(target, Items.FEATHER) == 16, "The target chest holds " + count(target, Items.FEATHER) + " feathers");
            Storage<FluidVariant> cell = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(targetCell), Direction.DOWN);
            assertTrue(cell != null && stored(cell, water) > 0, "No water reached the target fluid cell");
            EnergyStorage energy = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(machine), Direction.UP);
            assertTrue(energy != null && energy.getAmount() > 0, "No energy reached the pulverizer");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void omniductContentsSurviveSaving(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("item_duct_omni"));
        helper.setBlock(pos.below(), Registry.BLOCK.get(new ResourceLocation("thermal", "machine_pulverizer")));
        helper.runAfterDelay(4, () -> {
            TileGrid tile = tile(helper, pos);
            DuctUnitFluid fluid = tile.getDuct(DuctToken.FLUID);
            DuctUnitEnergy energy = tile.getDuct(DuctToken.ENERGY);
            assertTrue(fluid != null && fluid.getGrid() != null && energy != null && energy.getGrid() != null, "The Omniduct has no fluid or energy grid");
            assertTrue(fluid.getGrid().myTank.fill(new cofh.lib.fluid.FluidStack(Fluids.LAVA, 300), true) == 300, "The Omniduct refused lava");
            energy.getGrid().myStorage.setEnergyStored(700);
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), tile.saveWithFullMetadata());
            assertTrue(copy != null, "The Omniduct did not load");
            DuctUnitFluid loadedFluid = copy.getDuct(DuctToken.FLUID);
            DuctUnitEnergy loadedEnergy = copy.getDuct(DuctToken.ENERGY);
            assertTrue(loadedFluid != null && loadedFluid.getFluidForGrid() != null && loadedFluid.getFluidForGrid().getAmount() == 300, "The loaded Omniduct holds " + (loadedFluid == null ? null : loadedFluid.getFluidForGrid()));
            assertTrue(loadedEnergy != null && loadedEnergy.getEnergyForGrid() == 700, "The loaded Omniduct holds " + (loadedEnergy == null ? -1 : loadedEnergy.getEnergyForGrid()) + " RF");
            helper.succeed();
        });
    }
    // endregion

    // region LUXDUCT
    private static int blockLight(GameTestHelper helper, BlockPos pos) {

        return helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos));
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void luxductsLightUpWhenPowered(GameTestHelper helper) {

        BlockPos[] lux = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1), new BlockPos(4, 2, 1)};
        BlockPos power = new BlockPos(0, 2, 1);
        for (BlockPos pos : lux) {
            helper.setBlock(pos, block("light_duct"));
        }
        int[] phase = {0};
        helper.runAtTickTime(190, () -> {
            DuctUnitLight first = tile(helper, lux[0]).getDuct(DuctToken.LIGHT);
            DuctUnitLight last = tile(helper, lux[3]).getDuct(DuctToken.LIGHT);
            throw new GameTestAssertException("Luxducts stuck in phase " + phase[0] + ": grid " + grid(helper, lux[0], DuctToken.LIGHT)
                    + ", first powered " + first.isPoweredDirectly() + " lit " + first.isLit() + " light " + tile(helper, lux[0]).getLightValue()
                    + " block light " + blockLight(helper, lux[0]) + "; last lit " + last.isLit() + " light " + tile(helper, lux[3]).getLightValue()
                    + " block light " + blockLight(helper, lux[3]) + " above " + blockLight(helper, lux[3].above()));
        });
        helper.onEachTick(() -> {
            if (helper.getTick() < 3) {
                return;
            }
            MultiBlockGrid<?> grid = grid(helper, lux[0], DuctToken.LIGHT);
            switch (phase[0]) {
                case 0 -> {
                    if (grid == null) {
                        return;
                    }
                    assertTrue(grid instanceof GridLight, "The Luxduct grid is a " + grid.getClass().getSimpleName());
                    for (BlockPos pos : lux) {
                        assertTrue(grid(helper, pos, DuctToken.LIGHT) == grid, "Luxduct at " + pos + " is on another grid");
                        assertTrue(tile(helper, pos).getLightValue() == 0, "An unpowered Luxduct glows");
                    }
                    helper.setBlock(power, Blocks.REDSTONE_BLOCK);
                    phase[0] = 1;
                }
                case 1 -> {
                    // The whole grid lights up, not only the duct next to the redstone block.
                    if (tile(helper, lux[3]).getLightValue() == 15 && blockLight(helper, lux[3]) == 15 && blockLight(helper, lux[0]) == 15) {
                        assertTrue(blockLight(helper, lux[3].above()) == 14, "Light did not spread from the lit Luxduct");
                        helper.setBlock(power, Blocks.AIR);
                        phase[0] = 2;
                    }
                }
                case 2 -> {
                    // Other tests' light sources can reach this area, so "dark" means no Luxduct (or a lit Luxduct
                    // beside it) emits here any more: below 14.
                    if (tile(helper, lux[3]).getLightValue() == 0 && blockLight(helper, lux[3]) < 14 && blockLight(helper, lux[0]) < 14) {
                        helper.succeed();
                    }
                }
                default -> {
                }
            }
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void redstoneRelayLightsLuxducts(GameTestHelper helper) {

        // Redstone block - Structuralduct with an input relay - Luxducts: the relay's signal on the structural
        // network lights the Luxducts, which are not next to the redstone block themselves.
        BlockPos source = new BlockPos(0, 2, 1);
        BlockPos structure = new BlockPos(1, 2, 1);
        BlockPos[] lux = {new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        helper.setBlock(structure, block("structure_duct"));
        for (BlockPos pos : lux) {
            helper.setBlock(pos, block("light_duct"));
        }
        helper.runAfterDelay(3, () -> {
            TileGrid tile = tile(helper, structure);
            var relay = ((ItemAttachment) TDItems.itemRelay).getAttachment(Direction.EAST, new ItemStack(TDItems.itemRelay), tile);
            assertTrue(relay != null && relay.addToTile(), "The relay did not attach");
            helper.setBlock(source, Blocks.REDSTONE_BLOCK);
        });
        helper.succeedWhen(() -> {
            DuctUnitLight lamp = tile(helper, lux[1]).getDuct(DuctToken.LIGHT);
            assertTrue(lamp != null && !lamp.isPoweredDirectly(), "The far Luxduct is powered directly");
            assertTrue(lamp.isLit() && blockLight(helper, lux[1]) == 15, "The relay's signal did not light the Luxducts");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void luxductStateSurvivesSaving(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.west(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(pos, block("light_duct"));
        helper.succeedWhen(() -> {
            TileGrid tile = tile(helper, pos);
            DuctUnitLight lamp = tile.getDuct(DuctToken.LIGHT);
            assertTrue(lamp != null && lamp.isPoweredDirectly() && lamp.isLit(), "The Luxduct next to a redstone block is not lit");
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), tile.saveWithFullMetadata());
            assertTrue(copy != null, "The Luxduct did not load");
            DuctUnitLight loaded = copy.getDuct(DuctToken.LIGHT);
            assertTrue(loaded != null && loaded.isPoweredDirectly(), "The loaded Luxduct forgot it was powered");
        });
    }
    // endregion

}
