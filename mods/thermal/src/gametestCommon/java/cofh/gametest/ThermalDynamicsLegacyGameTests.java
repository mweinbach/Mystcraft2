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
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.ControlMode;
import cofh.thermaldynamics.duct.attachments.filter.FilterItem;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverItem;
import cofh.thermaldynamics.duct.attachments.servo.ServoFluid;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.item.ItemAttachment;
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
                "fluid_duct_energy_3", "fluid_duct_hardened_conversion", "item_duct_basic", "item_duct_fast", "item_duct_energy_fast_opaque_3",
                "item_duct_fast_opaque_conversion", "item_duct_basic_vacuum", "servo_resonant", "servo_resonant_from_basic", "filter_signalum",
                "retriever_hardened_from_basic", "relay")) {
            assertTrue(recipes.byKey(id(recipe)).isPresent(), "thermaldynamics:" + recipe + " did not load");
        }
        ItemStack dense = recipes.byKey(id("item_duct_energy_dense")).orElseThrow().getResultItem();
        assertTrue(DuctItem.getPathWeightType(dense) == DuctItem.PATHWEIGHT_DENSE, "The dense itemduct recipe makes " + dense + " " + dense.getTag());
        long count = recipes.getRecipeIds().filter(key -> key.getNamespace().equals(ThermalDynamics.MOD_ID)).count();
        assertTrue(count >= 116, "Only " + count + " Thermal Dynamics recipes loaded");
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

        placeFluidCell(helper, pos, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_BOTH);
    }

    /**
     * A Fluid Cell with every side set to {@code config}. Input-only cells do not push their fluid back out into
     * the duct.
     */
    private static void placeFluidCell(GameTestHelper helper, BlockPos pos, cofh.lib.api.control.IReconfigurable.SideConfig config) {

        helper.setBlock(pos, Registry.BLOCK.get(new ResourceLocation("thermal", "fluid_cell")));
        if (helper.getBlockEntity(pos) instanceof cofh.core.util.control.IReconfigurableTile cell) {
            for (Direction dir : Direction.values()) {
                cell.reconfigControl().setSideConfig(dir, config);
            }
        }
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void fluiductCarriesWaterBetweenFluidCells(GameTestHelper helper) {

        BlockPos target = new BlockPos(0, 2, 1);
        BlockPos source = new BlockPos(4, 2, 1);
        BlockPos[] ducts = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        placeFluidCell(helper, target, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_INPUT);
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
            assertTrue(stored(cell, water) >= FluidConstants.BUCKET / 2, "Only " + stored(cell, water) + " droplets of water reached the fluid cell");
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


    // region ITEMDUCTS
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

    /** Attaches what {@code item} places on the duct at {@code pos}, on side {@code side}, as a player would. */
    private static Attachment attach(GameTestHelper helper, BlockPos pos, Direction side, Item item) {

        TileGrid tile = tile(helper, pos);
        Attachment attachment = ((ItemAttachment) item).getAttachment(side.getOpposite(), new ItemStack(item), tile);
        assertTrue(attachment != null, item + " made no attachment for " + pos);
        assertTrue(attachment.addToTile(), item + " could not be attached to " + pos);
        if (attachment instanceof ConnectionBase connection) {
            // Servos and retrievers need a redstone signal by default; as a player would, switch that off.
            connection.setControl(ControlMode.DISABLED);
            connection.checkSignal();
        }
        return attachment;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void itemductsOfEveryKindShareAGrid(GameTestHelper helper) {

        String[] names = {"item_duct_basic", "item_duct_basic_opaque", "item_duct_fast", "item_duct_fast_opaque", "item_duct_energy", "item_duct_energy_opaque", "item_duct_energy_fast", "item_duct_energy_fast_opaque"};
        BlockPos[] positions = new BlockPos[names.length];
        for (int i = 0; i < names.length; i++) {
            positions[i] = new BlockPos(i % 4, 2 + i / 4, 1);
            helper.setBlock(positions[i], block(names[i]));
        }
        helper.succeedWhen(() -> {
            MultiBlockGrid<?> first = grid(helper, positions[0], DuctToken.ITEMS);
            assertTrue(first != null, "The Itemduct formed no grid");
            for (int i = 1; i < names.length; i++) {
                assertTrue(grid(helper, positions[i], DuctToken.ITEMS) == first, names[i] + " did not join the item grid");
            }
            assertTrue(grid(helper, positions[4], DuctToken.ENERGY) != null, "The Signalum-Plated Itemduct has no energy grid");
            assertTrue(tile(helper, positions[2]).getDuct(DuctToken.ITEMS).getDuctLength() < tile(helper, positions[0]).getDuct(DuctToken.ITEMS).getDuctLength(),
                    "The Impulse Itemduct is not faster");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void servoMovesItemsBetweenChestsThroughItemducts(GameTestHelper helper) {

        BlockPos source = new BlockPos(0, 2, 1);
        BlockPos target = new BlockPos(4, 2, 1);
        ChestBlockEntity sourceChest = chest(helper, source);
        ChestBlockEntity targetChest = chest(helper, target);
        sourceChest.setItem(0, new ItemStack(Items.COBBLESTONE, 16));
        for (int x = 1; x <= 3; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block("item_duct_basic"));
        }
        helper.runAfterDelay(3, () -> assertTrue(attach(helper, new BlockPos(1, 2, 1), Direction.WEST, TDItems.itemServo[4]) instanceof ServoItem, "The servo is not an item servo"));
        helper.succeedWhen(() -> {
            assertTrue(count(targetChest, Items.COBBLESTONE) == 16, "The target chest holds " + count(targetChest, Items.COBBLESTONE) + " cobblestone");
            assertTrue(count(sourceChest, Items.COBBLESTONE) == 0, "Cobblestone is left in the source chest");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void filterOnlyLetsListedItemsIntoItsInventory(GameTestHelper helper) {

        BlockPos source = new BlockPos(0, 2, 1);
        BlockPos target = new BlockPos(4, 2, 1);
        ChestBlockEntity sourceChest = chest(helper, source);
        ChestBlockEntity targetChest = chest(helper, target);
        sourceChest.setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        sourceChest.setItem(1, new ItemStack(Items.DIRT, 8));
        for (int x = 1; x <= 3; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block("item_duct_basic"));
        }
        helper.runAfterDelay(3, () -> {
            FilterItem filter = (FilterItem) attach(helper, new BlockPos(3, 2, 1), Direction.EAST, TDItems.itemFilter[0]);
            filter.filter.getFilterStacks()[0] = new ItemStack(Items.COBBLESTONE);
            filter.filter.setFlag(0, false); // whitelist
            filter.filter.onChange();
            attach(helper, new BlockPos(1, 2, 1), Direction.WEST, TDItems.itemServo[4]);
        });
        helper.runAfterDelay(200, () -> {
            assertTrue(count(targetChest, Items.COBBLESTONE) == 8, "The target chest holds " + count(targetChest, Items.COBBLESTONE) + " cobblestone");
            assertTrue(count(targetChest, Items.DIRT) == 0, "Dirt passed the whitelist filter");
            assertTrue(count(sourceChest, Items.DIRT) == 8, "Dirt left the source chest with nowhere to go");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void retrieverPullsItemsFromTheNetwork(GameTestHelper helper) {

        BlockPos home = new BlockPos(0, 2, 1);
        BlockPos remote = new BlockPos(4, 2, 1);
        ChestBlockEntity homeChest = chest(helper, home);
        ChestBlockEntity remoteChest = chest(helper, remote);
        remoteChest.setItem(0, new ItemStack(Items.IRON_INGOT, 12));
        for (int x = 1; x <= 3; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block("item_duct_fast"));
        }
        helper.runAfterDelay(3, () -> assertTrue(attach(helper, new BlockPos(1, 2, 1), Direction.WEST, TDItems.itemRetriever[4]) instanceof RetrieverItem, "The retriever is not an item retriever"));
        helper.succeedWhen(() -> assertTrue(count(homeChest, Items.IRON_INGOT) == 12, "The retriever's chest holds " + count(homeChest, Items.IRON_INGOT) + " iron"));
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void itemductAcceptsFabricInsertionAndTravellingItemsSurviveSaving(GameTestHelper helper) {

        BlockPos side = new BlockPos(0, 2, 1);
        BlockPos target = new BlockPos(6, 2, 1);
        chest(helper, side);
        ChestBlockEntity targetChest = chest(helper, target);
        for (int x = 1; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block("item_duct_basic"));
        }
        boolean[] checked = {false};
        long[] inserted = {0};
        // As in 1.12, an Itemduct works out its routes over the ticks after the first insertion attempt; until then
        // it refuses items.
        Runnable insertGold = () -> {
            if (inserted[0] >= 8 || helper.getTick() < 3) {
                return;
            }
            Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), Direction.WEST);
            assertTrue(storage != null, "The Itemduct exposes no item storage towards the chest");
            try (Transaction tx = Transaction.openOuter()) {
                inserted[0] += storage.insert(ItemVariant.of(Items.GOLD_INGOT), 8 - inserted[0], tx);
                tx.commit();
            }
        };
        helper.onEachTick(() -> {
            insertGold.run();
            if (checked[0]) {
                return;
            }
            for (int x = 1; x <= 5; x++) {
                BlockEntity be = helper.getBlockEntity(new BlockPos(x, 2, 1));
                if (be instanceof TileGrid tile && tile.getDuct(DuctToken.ITEMS) != null && !tile.getDuct(DuctToken.ITEMS).myItems.isEmpty()) {
                    int travelling = tile.getDuct(DuctToken.ITEMS).myItems.size();
                    TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), tile.saveWithFullMetadata());
                    assertTrue(copy != null && copy.getDuct(DuctToken.ITEMS).myItems.size() == travelling, "Travelling items were lost on saving");
                    checked[0] = true;
                    return;
                }
            }
        });
        helper.succeedWhen(() -> {
            assertTrue(checked[0], "No travelling item was seen");
            assertTrue(count(targetChest, Items.GOLD_INGOT) == 8, "The target chest holds " + count(targetChest, Items.GOLD_INGOT) + " gold");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void attachmentsAndDenseWeightSurviveSaving(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("item_duct_basic"));
        helper.setBlock(pos.west(), Blocks.CHEST);
        helper.runAfterDelay(3, () -> {
            attach(helper, pos, Direction.WEST, TDItems.itemServo[2]);
            TileGrid tile = tile(helper, pos);
            tile.getDuct(DuctToken.ITEMS).pathWeightType = DuctItem.PATHWEIGHT_DENSE;
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), tile.saveWithFullMetadata());
            assertTrue(copy != null, "The duct did not load");
            Attachment loaded = copy.getAttachment(Direction.WEST.ordinal());
            assertTrue(loaded instanceof ServoItem servo && servo.type == 2 && servo.rsMode == ControlMode.DISABLED, "The servo was not restored: " + loaded);
            assertTrue(copy.getDuct(DuctToken.ITEMS).pathWeightType == DuctItem.PATHWEIGHT_DENSE, "The dense weight was not restored");
            assertTrue(DuctItem.getPathWeightType(tile.getDrop()) == DuctItem.PATHWEIGHT_DENSE, "The dropped duct is not dense");
            assertTrue(loaded.getDrops().stream().anyMatch(stack -> stack.is(TDItems.itemServo[2])), "The servo does not drop itself");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void fluidServoPumpsFromAFluidCell(GameTestHelper helper) {

        BlockPos source = new BlockPos(0, 2, 1);
        BlockPos target = new BlockPos(4, 2, 1);
        placeOpenFluidCell(helper, source);
        placeFluidCell(helper, target, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_INPUT);
        for (int x = 1; x <= 3; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), block("fluid_duct_hardened"));
        }
        FluidVariant water = FluidVariant.of(Fluids.WATER);
        helper.runAfterDelay(3, () -> {
            Storage<FluidVariant> cell = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(source), Direction.EAST);
            assertTrue(cell != null, "The source cell exposes no fluid storage");
            try (Transaction tx = Transaction.openOuter()) {
                long ins = cell.insert(water, FluidConstants.BUCKET, tx);
                assertTrue(ins == FluidConstants.BUCKET, "The source cell took " + ins + " of a bucket of water");
                tx.commit();
            }
            assertTrue(attach(helper, new BlockPos(1, 2, 1), Direction.WEST, TDItems.itemServo[1]) instanceof ServoFluid, "The servo is not a fluid servo");
        });
        helper.succeedWhen(() -> {
            Storage<FluidVariant> cell = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(target), Direction.WEST);
            assertTrue(cell != null && stored(cell, water) >= FluidConstants.BUCKET / 2, "The fluid servo moved " + (cell == null ? 0 : stored(cell, water)) + " of a bucket of water");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void usingAServoOnAChestAttachesItToTheDuctBeside(GameTestHelper helper) {

        BlockPos chestPos = new BlockPos(1, 2, 1);
        BlockPos ductPos = new BlockPos(2, 2, 1);
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(ductPos, block("item_duct_basic"));
        helper.runAfterDelay(3, () -> {
            net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(TDItems.itemServo[0]));
            BlockPos abs = helper.absolutePos(chestPos);
            net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs).add(0.5, 0, 0), Direction.EAST, abs, false);
            var result = player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
            assertTrue(result.consumesAction(), "Using the servo did nothing: " + result);
            Attachment attachment = tile(helper, ductPos).getAttachment(Direction.WEST.ordinal());
            assertTrue(attachment instanceof ServoItem servo && servo.type == 0, "No basic servo on the duct's chest side: " + attachment);
            helper.succeed();
        });
    }
    // endregion

    // region COVERS
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void coversAreCraftedPlacedAndSaved(GameTestHelper helper) {

        net.minecraft.world.inventory.CraftingContainer grid = new net.minecraft.world.inventory.CraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {

            @Override
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player player) {

                return true;
            }
        }, 3, 3);
        grid.setItem(0, TDDucts.structure.getItemStack());
        grid.setItem(1, new ItemStack(Items.OAK_PLANKS));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel());
        assertTrue(recipe.isPresent(), "A Structuralduct and planks make no covers");
        ItemStack covers = recipe.get().assemble(grid);
        assertTrue(covers.is(TDItems.itemCover) && covers.getCount() == 6, "The cover recipe made " + covers);
        assertTrue(cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverState(covers).is(Blocks.OAK_PLANKS), "The covers are not oak planks");
        grid.setItem(1, new ItemStack(Items.CHEST));
        assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel()).isEmpty(), "A chest (block entity) made covers");
        grid.setItem(1, new ItemStack(Items.TORCH));
        assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel()).isEmpty(), "A blacklisted torch made covers");

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("item_duct_basic"));
        helper.runAfterDelay(3, () -> {
            TileGrid tile = tile(helper, pos);
            Attachment cover = ((ItemAttachment) TDItems.itemCover).getAttachment(Direction.DOWN, covers, tile);
            assertTrue(cover != null && cover.addToTile(), "The cover did not attach");
            assertTrue(tile.getCover(Direction.UP.ordinal()) != null, "No cover on the top side");
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), tile.saveWithFullMetadata());
            assertTrue(copy != null && copy.getCover(Direction.UP.ordinal()) != null && copy.getCover(Direction.UP.ordinal()).state.is(Blocks.OAK_PLANKS), "The cover was not saved");
            assertTrue(copy.getCover(Direction.UP.ordinal()).getDrops().get(0).is(TDItems.itemCover), "The cover does not drop itself");
            helper.succeed();
        });
    }
    // endregion

    // region RELAYS AND CRYO-STABILIZED FLUXDUCTS
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void redstoneRelaysCarryASignalAlongStructuralducts(GameTestHelper helper) {

        BlockPos source = new BlockPos(0, 2, 1);
        BlockPos lamp = new BlockPos(4, 2, 1);
        BlockPos[] ducts = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        for (BlockPos pos : ducts) {
            helper.setBlock(pos, block("structure_duct"));
        }
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        helper.runAfterDelay(3, () -> {
            Attachment input = attach(helper, ducts[0], Direction.WEST, TDItems.itemRelay);
            Attachment output = attach(helper, ducts[2], Direction.EAST, TDItems.itemRelay);
            assertTrue(input instanceof cofh.thermaldynamics.duct.attachments.relay.Relay relayIn && relayIn.isInput(), "The first relay is not an input");
            ((cofh.thermaldynamics.duct.attachments.relay.Relay) output).type = 1;
            output.onNeighborChange();
            helper.setBlock(source, Blocks.REDSTONE_BLOCK);
        });
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(lamp, net.minecraft.world.level.block.RedstoneLampBlock.LIT, true);
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void cryoStabilizedFluxductDeliversEnergy(GameTestHelper helper) {

        BlockPos machine = new BlockPos(0, 2, 1);
        BlockPos[] ducts = {new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1)};
        helper.setBlock(machine, Registry.BLOCK.get(new ResourceLocation("thermal", "machine_pulverizer")));
        for (BlockPos pos : ducts) {
            helper.setBlock(pos, block("energy_duct_super"));
        }
        helper.runAfterDelay(5, () -> {
            EnergyStorage input = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ducts[2]), Direction.WEST);
            assertTrue(input != null, "The Cryo-Stabilized Fluxduct exposes no energy storage on its connected side");
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = input.insert(1000, tx);
                assertTrue(inserted > 0, "The Cryo-Stabilized Fluxduct grid accepted no energy");
                tx.commit();
            }
        });
        helper.succeedWhen(() -> {
            EnergyStorage target = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(machine), Direction.EAST);
            assertTrue(target != null && target.getAmount() > 0, "No energy reached the pulverizer");
        });
    }
    // endregion

    // region NEIGHBOUR BLOCK ENTITY CHANGES
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void ductsNoticeNeighbourBlockEntityChangesWithoutABlockUpdate(GameTestHelper helper) {

        BlockPos duct = new BlockPos(2, 2, 1);
        BlockPos chestPos = new BlockPos(1, 2, 1);
        helper.setBlock(duct, block("item_duct_basic"));
        helper.runAfterDelay(3, () -> {
            // No neighbour or shape updates: the duct cannot see the chest yet.
            helper.getLevel().setBlock(helper.absolutePos(chestPos), Blocks.CHEST.defaultBlockState(), 2 | 16);
            DuctUnitItem unit = tile(helper, duct).getDuct(DuctToken.ITEMS);
            assertTrue(unit.tileCache[Direction.WEST.ordinal()] == null, "The duct saw a chest placed without a block update");
            // A block entity change (Forge's onNeighborChange path) makes ducts refresh their cache of it.
            helper.getBlockEntity(chestPos).setChanged();
            assertTrue(unit.tileCache[Direction.WEST.ordinal()] != null, "The duct did not notice the changed chest");
            helper.succeed();
        });
    }
    // endregion

}
