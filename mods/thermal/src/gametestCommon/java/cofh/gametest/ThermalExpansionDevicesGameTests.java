package cofh.gametest;

import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler;
import cofh.thermal.core.util.managers.machine.BottlerRecipeManager;
import cofh.thermal.lib.block.entity.MachineBlockEntity;
import cofh.thermalexpansion.block.device.TileFactorizer;
import cofh.thermalexpansion.block.device.TileFluidBuffer;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.block.device.TileItemBuffer;
import cofh.thermalexpansion.block.device.TileLexicon;
import cofh.thermalexpansion.block.device.TileMobCatcher;
import cofh.thermalexpansion.entity.projectile.EntityFlorb;
import cofh.thermalexpansion.entity.projectile.EntityMorb;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.item.ItemFlorb;
import cofh.thermalexpansion.item.ItemMorb;
import cofh.thermalexpansion.util.managers.device.CoolantManager;
import cofh.thermalexpansion.util.managers.device.FactorizerManager;
import cofh.thermalfoundation.gui.container.ContainerLexiconTransmute;
import cofh.thermalfoundation.init.TFLexicon;
import cofh.thermalfoundation.item.tome.ItemTomeLexicon;
import cofh.thermalfoundation.util.LexiconManager;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;
import static cofh.lib.transfer.IFluidHandler.FluidAction.SIMULATE;

/**
 * Thermal Expansion 1.12's devices (Item and Fluid Allocators, Lexical Transmuter, Factorizer, Creature Encaptulator,
 * Thermal Mediator), Florbs and Morbs, and Thermal Foundation 1.12's Forge Lexicon.
 */
public class ThermalExpansionDevicesGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @SuppressWarnings ("unchecked")
    private static <T> T place(GameTestHelper helper, BlockPos pos, Block block) {

        helper.setBlock(pos, block);
        return (T) helper.getBlockEntity(pos);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void devicesAreRegisteredWithRecipesAndLoot(GameTestHelper helper) {

        for (String type : new String[]{"heat_sink", "item_buffer", "fluid_buffer", "lexicon", "factorizer", "mob_catcher"}) {
            ResourceLocation id = new ResourceLocation("thermalexpansion", "device_" + type);
            assertTrue(Registry.BLOCK.containsKey(id) && Registry.ITEM.containsKey(id), "No device " + id);
            assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(), "No recipe for " + id);
            assertTrue(Registry.BLOCK.get(id).getDescriptionId().equals("tile.thermalexpansion.device." + type + ".name"), "1.12 name key of " + id);
            assertTrue(Registry.BLOCK.get(id).defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), id + " is not mineable with a pickaxe");
        }
        for (String path : new String[]{"frame_device", "florb", "florb_magmatic", "morb", "morb_reusable"}) {
            assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermalexpansion", path)).isPresent(), "No recipe for " + path);
        }
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermalfoundation", "tome_lexicon")).isPresent(), "No Forge Lexicon recipe");
        helper.succeed();
    }

    // region ITEM ALLOCATOR
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void itemBufferMovesFourItemsPerCycle(GameTestHelper helper) {

        BlockPos above = new BlockPos(1, 4, 1);
        BlockPos buffer = new BlockPos(1, 3, 1);
        BlockPos below = new BlockPos(1, 2, 1);
        ChestBlockEntity source = place(helper, above, Blocks.CHEST);
        place(helper, below, Blocks.CHEST);
        TileItemBuffer tile = place(helper, buffer, TEDevices.ITEM_BUFFER.get());
        assertTrue(tile.reconfigControl().getSideConfig(Direction.DOWN) == SideConfig.SIDE_OUTPUT && tile.reconfigControl().getSideConfig(Direction.UP) == SideConfig.SIDE_INPUT, "1.12 default sides");
        source.setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        helper.succeedWhen(() -> {
            ChestBlockEntity target = (ChestBlockEntity) helper.getBlockEntity(below);
            int moved = target.getItem(0).getCount();
            assertTrue(moved % 4 == 0 && moved <= 8, "Moved " + moved);
            assertTrue(moved == 8, "Moved " + moved + " of 8");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void itemBufferFilterLimitsInput(GameTestHelper helper) {

        TileItemBuffer tile = place(helper, new BlockPos(1, 2, 1), TEDevices.ITEM_BUFFER.get());
        cofh.core.util.filter.ItemFilter filter = (cofh.core.util.filter.ItemFilter) tile.getFilter();
        assertTrue(filter.size() == 9, "1.12 filter has 9 slots, not " + filter.size());
        filter.getItems().set(0, new ItemStack(Items.DIAMOND));
        filter.setAllowList(true);
        filter.reset();
        assertTrue(tile.getBufferSlot(0).isItemValid(new ItemStack(Items.DIAMOND)), "Allowed item refused");
        assertTrue(!tile.getBufferSlot(0).isItemValid(new ItemStack(Items.DIRT)), "Filtered item accepted");
        helper.succeed();
    }
    // endregion

    // region FLUID ALLOCATOR
    @GameTest (template = EMPTY_STRUCTURE)
    public void fluidBufferLimitsAndLocks(GameTestHelper helper) {

        TileFluidBuffer tile = place(helper, new BlockPos(1, 2, 1), TEDevices.FLUID_BUFFER.get());
        assertTrue(tile.getTankInv().getTanks() == 3, "The tanks are not in the tile's tank inventory (sync and saving)");
        IFluidHandler top = tile.getFluidHandler(Direction.UP);
        IFluidHandler bottom = tile.getFluidHandler(Direction.DOWN);
        assertTrue(top.fill(new FluidStack(Fluids.WATER, 5000), EXECUTE) == 1000, "Fill is limited to 1,000 mB per operation");
        assertTrue(bottom.fill(new FluidStack(Fluids.WATER, 1000), SIMULATE) == 0, "The output side accepted fluid");
        assertTrue(top.drain(1000, SIMULATE).isEmpty(), "The input side gave fluid");
        assertTrue(bottom.drain(5000, SIMULATE).getAmount() == 1000, "Drain is limited to 1,000 mB per operation");
        tile.setLocked(0, true);
        bottom.drain(1000, EXECUTE);
        assertTrue(tile.getBufferTank(0).isEmpty() && tile.isLocked(0), "Tank 0 stays locked when empty");
        assertTrue(top.fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE) == 1000, "Lava refused");
        assertTrue(tile.getBufferTank(0).isEmpty() && tile.getBufferTank(1).getFluidStack().getFluid() == Fluids.LAVA, "Lava went into the tank locked to water");
        TileFluidBuffer copy = new TileFluidBuffer(tile.getBlockPos(), tile.getBlockState());
        copy.load(tile.saveWithoutMetadata());
        assertTrue(copy.isLocked(0) && copy.getBufferTank(1).getAmount() == 1000, "Locks and contents are not saved");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void fluidBufferPushesToOutputSide(GameTestHelper helper) {

        TileFluidBuffer upper = place(helper, new BlockPos(1, 3, 1), TEDevices.FLUID_BUFFER.get());
        TileFluidBuffer lower = place(helper, new BlockPos(1, 2, 1), TEDevices.FLUID_BUFFER.get());
        upper.getBufferTank(0).fill(new FluidStack(Fluids.WATER, 3000), EXECUTE);
        helper.succeedWhen(() -> assertTrue(lower.getBufferTank(0).getAmount() >= 2000, "Moved " + lower.getBufferTank(0).getAmount()));
    }
    // endregion

    // region THERMAL MEDIATOR
    @GameTest (template = EMPTY_STRUCTURE)
    public void heatSinkTakesOnlyCoolantAndInputSides(GameTestHelper helper) {

        TileHeatSink tile = place(helper, new BlockPos(1, 2, 1), TEDevices.HEAT_SINK.get());
        assertTrue(CoolantManager.getCoolantRF(Fluids.WATER) == 250000 && CoolantManager.getCoolantFactor(Fluids.WATER) == 20, "1.12 Water coolant");
        net.minecraft.world.level.material.Fluid cryotheum = Registry.FLUID.get(new ResourceLocation("thermalfoundation", "cryotheum"));
        assertTrue(cryotheum != Fluids.EMPTY && CoolantManager.getCoolantRF(cryotheum) == 3000000 && CoolantManager.getCoolantFactor(cryotheum) == 60, "1.12 Gelid Cryotheum coolant");
        IFluidHandler handler = tile.getFluidHandler(Direction.UP);
        assertTrue(handler != null, "No coolant handler on the top: side " + tile.reconfigControl().getSideConfig(Direction.UP) + ", tanks " + tile.getTankInv().getTanks() + ", facing " + tile.getFacing());
        assertTrue(handler.fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE) == 0, "Lava accepted as coolant");
        assertTrue(handler.fill(new FluidStack(Fluids.WATER, 5000), EXECUTE) == 4000, "Coolant tank holds 4,000 mB");
        assertTrue(tile.reconfigControl().getSideConfig(Direction.DOWN) == SideConfig.SIDE_NONE, "1.12 default: bottom None");
        tile.nextSideConfig(Direction.UP);
        assertTrue(tile.reconfigControl().getSideConfig(Direction.UP) == SideConfig.SIDE_NONE, "Input -> None");
        tile.nextSideConfig(Direction.UP);
        assertTrue(tile.reconfigControl().getSideConfig(Direction.UP) == SideConfig.SIDE_INPUT, "None -> Input");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void heatSinkAcceleratesAdjacentMachine(GameTestHelper helper) {

        BlockPos machinePos = new BlockPos(1, 2, 1);
        MachineBlockEntity machine = place(helper, machinePos, Registry.BLOCK.get(new ResourceLocation("thermal", "machine_furnace")));
        machine.getEnergyStorage().setEnergyStored(machine.getEnergyStorage().getMaxEnergyStored());
        machine.getItemInv().getSlot(0).setItemStack(new ItemStack(Items.RAW_IRON, 64));
        TileHeatSink sink = place(helper, new BlockPos(2, 2, 1), TEDevices.HEAT_SINK.get());
        sink.getCoolantTank().fill(new FluidStack(Fluids.WATER, 4000), EXECUTE);
        helper.succeedWhen(() -> {
            machine.getEnergyStorage().setEnergyStored(machine.getEnergyStorage().getMaxEnergyStored());
            assertTrue(sink.getCoolantTank().getAmount() < 4000, "No coolant drawn");
            assertTrue(sink.getCoolantRF() > 0 && sink.getCoolantRF() < 25000, "No acceleration yet (cooling " + sink.getCoolantRF() + ")");
        });
    }
    // endregion

    // region FACTORIZER
    @GameTest (template = EMPTY_STRUCTURE)
    public void factorizerRecipesFrom112AndCrafting(GameTestHelper helper) {

        assertTrue(FactorizerManager.getRecipe(new ItemStack(Items.SAND, 4), false).getOutput().is(Items.SANDSTONE), "4 sand -> sandstone");
        assertTrue(FactorizerManager.getRecipe(new ItemStack(Items.SANDSTONE), true) == null, "Sandstone does not split (1.12)");
        FactorizerManager.FactorizerRecipe quartz = FactorizerManager.getRecipe(new ItemStack(Items.QUARTZ_BLOCK), true);
        assertTrue(quartz != null && quartz.getOutput().is(Items.QUARTZ) && quartz.getOutput().getCount() == 4, "Quartz block -> 4 quartz");
        FactorizerManager.FactorizerRecipe iron = FactorizerManager.getRecipe(new ItemStack(Items.IRON_INGOT), false);
        assertTrue(iron != null && iron.getInput().getCount() == 9 && iron.getOutput().is(Items.IRON_BLOCK), "9 iron ingots -> iron block (3x3 crafting scan)");
        FactorizerManager.FactorizerRecipe nugget = FactorizerManager.getRecipe(new ItemStack(Items.IRON_INGOT), true);
        assertTrue(nugget != null && nugget.getOutput().is(Items.IRON_NUGGET) && nugget.getOutput().getCount() == 9, "Iron ingot -> 9 nuggets");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void factorizerCombinesAndSplits(GameTestHelper helper) {

        TileFactorizer combine = place(helper, new BlockPos(1, 2, 1), TEDevices.FACTORIZER.get());
        TileFactorizer split = place(helper, new BlockPos(3, 2, 1), TEDevices.FACTORIZER.get());
        split.recipeMode = true;
        combine.getItemInv().getSlot(0).setItemStack(new ItemStack(Items.GOLD_INGOT, 18));
        split.getItemInv().getSlot(0).setItemStack(new ItemStack(Items.GOLD_BLOCK, 1));
        helper.succeedWhen(() -> {
            assertTrue(combine.getItemInv().getSlot(1).getItemStack().is(Items.GOLD_BLOCK), "No gold block");
            assertTrue(split.getItemInv().getSlot(1).getItemStack().is(Items.GOLD_INGOT) && split.getItemInv().getSlot(1).getItemStack().getCount() == 9, "No 9 gold ingots");
        });
    }
    // endregion

    // region CREATURE ENCAPTULATOR AND MORBS
    @GameTest (template = EMPTY_STRUCTURE)
    public void mobCatcherCapturesByMode(GameTestHelper helper) {

        TileMobCatcher tile = place(helper, new BlockPos(1, 2, 1), TEDevices.MOB_CATCHER.get());
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(3, 2, 3));
        tile.getItemInv().getSlot(0).setItemStack(new ItemStack(TEDevices.MORB.get(), 2));
        assertTrue(!tile.getItemInv().getSlot(0).isItemValid(ItemMorb.setTag(new ItemStack(TEDevices.MORB.get()), "minecraft:pig", true)), "A filled Morb was accepted as input");
        tile.mode = TileMobCatcher.MODE_HOSTILE;
        tile.captureNow();
        assertTrue(pig.isAlive() && tile.getItemInv().getSlot(1).isEmpty(), "Hostile mode caught a pig");
        tile.mode = TileMobCatcher.MODE_ALL;
        tile.captureNow();
        ItemStack captured = tile.getItemInv().getSlot(1).getItemStack();
        assertTrue(!pig.isAlive(), "The pig was not removed");
        assertTrue(captured.is(TEDevices.MORB.get()) && "minecraft:pig".equals(captured.getTag().getString("id")), "Captured " + captured + " " + captured.getTag());
        assertTrue(!captured.getTag().contains("Pos") && !captured.getTag().contains("UUID"), "Position/UUID kept in the Morb");
        assertTrue(tile.getItemInv().getSlot(0).getItemStack().getCount() == 1, "One Morb used");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void thrownMorbCapturesAndReleases(GameTestHelper helper) {

        BlockPos pigPos = new BlockPos(2, 2, 2);
        Pig pig = helper.spawn(EntityType.PIG, pigPos);
        pig.setCustomName(net.minecraft.network.chat.Component.literal("Wilbur"));
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(pigPos));
        EntityMorb morb = new EntityMorb(helper.getLevel(), at.x, at.y + 2, at.z, (byte) 0, null);
        helper.getLevel().addFreshEntity(morb);
        morb.impact(new EntityHitResult(pig));
        assertTrue(!pig.isAlive(), "Pig not captured");
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(8, 8, 8)));
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> ItemMorb.hasEntity(e.getItem()));
        assertTrue(drops.size() == 1, "Expected one filled Morb, found " + drops.size());
        ItemStack filled = drops.get(0).getItem();
        drops.get(0).discard();

        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        EntityMorb release = new EntityMorb(helper.getLevel(), floor.getX() + 0.5, floor.getY() + 3, floor.getZ() + 0.5, (byte) 1, filled.getTag().copy());
        helper.getLevel().addFreshEntity(release);
        release.impact(new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        List<Pig> pigs = helper.getLevel().getEntitiesOfClass(Pig.class, area, p -> p.isAlive() && p.hasCustomName() && "Wilbur".equals(p.getCustomName().getString()));
        assertTrue(pigs.size() == 1, "Released pig with its data not found");
        List<ItemEntity> back = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(TEDevices.MORB_REUSABLE.get()) && !ItemMorb.hasEntity(e.getItem()));
        assertTrue(back.size() == 1, "The Reusable Morb did not come back");
        helper.succeed();
    }
    @GameTest (template = EMPTY_STRUCTURE)
    public void stasisMorbReleasesMobInStasis(GameTestHelper helper) {

        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        CompoundTag sheep = new CompoundTag();
        sheep.putString("id", "minecraft:sheep");
        sheep.putBoolean(ItemMorb.GENERIC, true);
        EntityMorb morb = new EntityMorb(helper.getLevel(), floor.getX() + 0.5, floor.getY() + 3, floor.getZ() + 0.5, (byte) ItemMorb.TYPE_STASIS, sheep);
        helper.getLevel().addFreshEntity(morb);
        morb.impact(new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(8, 8, 8)));
        List<net.minecraft.world.entity.animal.Sheep> sheepList = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Sheep.class, area, net.minecraft.world.entity.Entity::isAlive);
        assertTrue(sheepList.size() == 1, "Expected one released sheep, found " + sheepList.size());
        assertTrue(sheepList.get(0).isNoAi() && sheepList.get(0).isPersistenceRequired(), "The released sheep is not in stasis");
        assertTrue("item.thermalexpansion.morb.stasis.name".equals(TEDevices.MORB_STASIS.get().getDescriptionId()), "Stasis Morb name key");
        sheepList.get(0).discard();
        helper.succeed();
    }
    // endregion

    // region FLORBS
    @GameTest (template = EMPTY_STRUCTURE)
    public void florbPlacesItsFluid(GameTestHelper helper) {

        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        ItemStack florb = ItemFlorb.setTag(new ItemStack(TEDevices.FLORB.get()), Fluids.WATER);
        assertTrue(Fluids.WATER == ItemFlorb.getFluidType(florb), "Florb fluid");
        EntityFlorb entity = new EntityFlorb(helper.getLevel(), floor.getX() + 0.5, floor.getY() + 3, floor.getZ() + 0.5, florb);
        helper.getLevel().addFreshEntity(entity);
        entity.impact(new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        helper.assertBlockPresent(Blocks.WATER, new BlockPos(1, 2, 1));
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void florbFillsAreEncapsulatorRecipes(GameTestHelper helper) {

        assertTrue(ItemFlorb.isHot(Fluids.LAVA) && !ItemFlorb.isHot(Fluids.WATER), "Lava needs a Magmatic Florb");
        assertTrue(BottlerRecipeManager.instance().validItem(new ItemStack(TEDevices.FLORB.get())), "No Florb fill recipes");
        assertTrue(BottlerRecipeManager.instance().validItem(new ItemStack(TEDevices.FLORB_MAGMATIC.get())), "No Magmatic Florb fill recipes");
        boolean water = false;
        boolean lava = false;
        for (var recipe : BottlerRecipeManager.instance().getConvertedRecipes()) {
            ItemStack out = recipe.getOutputItems().get(0);
            water |= out.is(TEDevices.FLORB.get()) && ItemFlorb.getFluidType(out) == Fluids.WATER;
            lava |= out.is(TEDevices.FLORB_MAGMATIC.get()) && ItemFlorb.getFluidType(out) == Fluids.LAVA;
        }
        assertTrue(water && lava, "Water/lava Florb fills missing (" + water + ", " + lava + ")");
        net.minecraft.core.NonNullList<ItemStack> tab = net.minecraft.core.NonNullList.create();
        TEDevices.FLORB.get().fillItemCategory(TEDevices.TAB_FLORBS, tab);
        assertTrue(tab.stream().anyMatch(s -> ItemFlorb.getFluidType(s) == Fluids.WATER), "No water Florb in the Florbs tab");
        net.minecraft.core.NonNullList<ItemStack> morbs = net.minecraft.core.NonNullList.create();
        TEDevices.MORB.get().fillItemCategory(TEDevices.TAB_MORBS, morbs);
        assertTrue(morbs.stream().anyMatch(s -> ItemMorb.hasEntity(s) && "minecraft:pig".equals(s.getTag().getString("id"))), "No pig Morb in the Morbs tab");
        helper.succeed();
    }
    // endregion

    // region LEXICON
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void lexicalTransmuterConvertsToPreferred(GameTestHelper helper) {

        TileLexicon tile = place(helper, new BlockPos(1, 2, 1), TEDevices.LEXICON.get());
        tile.getArray().getSlot(0).setItemStack(new ItemStack(Items.IRON_ORE));
        tile.updatePreferredStacks();
        assertTrue(!tile.isValidArrayItem(new ItemStack(Items.DEEPSLATE_IRON_ORE)), "Two entries for one group allowed");
        assertTrue(!tile.getItemInv().getSlot(0).isItemValid(new ItemStack(Items.IRON_ORE)), "The preferred item itself was accepted");
        tile.getItemInv().getSlot(0).setItemStack(new ItemStack(Items.DEEPSLATE_IRON_ORE, 5));
        helper.succeedWhen(() -> {
            ItemStack out = tile.getItemInv().getSlot(1).getItemStack();
            assertTrue(out.is(Items.IRON_ORE) && out.getCount() == 5, "Output " + out);
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void forgeLexiconPreferencesAndPickup(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        assertTrue(LexiconManager.getOreName(new ItemStack(Items.IRON_ORE)) != null, "forge:ores/iron is not a Lexicon group");
        LexiconManager.setPreferredStack(player, new ItemStack(Items.DEEPSLATE_IRON_ORE));
        ItemStack preferred = LexiconManager.getPreferredStack(player, new ItemStack(Items.IRON_ORE, 3));
        assertTrue(preferred.is(Items.DEEPSLATE_IRON_ORE) && preferred.getCount() == 3, "Preferred " + preferred);
        ItemEntity item = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.IRON_ORE, 2));
        helper.getLevel().addFreshEntity(item);
        ItemTomeLexicon.convertNearbyItems(player);
        assertTrue(item.getItem().is(Items.DEEPSLATE_IRON_ORE) && item.getItem().getCount() == 2, "Picked-up item not converted: " + item.getItem());
        Player respawned = helper.makeMockPlayer();
        LexiconManager.copyData(player, respawned);
        assertTrue(LexiconManager.getPreferredStack(respawned, new ItemStack(Items.IRON_ORE)).is(Items.DEEPSLATE_IRON_ORE), "Preferences lost on respawn");
        item.discard();
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void forgeLexiconTransmutes(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        player.getInventory().setItem(player.getInventory().selected, new ItemStack(TFLexicon.TOME_LEXICON.get()));
        ContainerLexiconTransmute menu = new ContainerLexiconTransmute(1, player.getInventory());
        menu.lexiconInv.setItem(0, new ItemStack(Items.DEEPSLATE_IRON_ORE, 5));
        if (menu.lexiconInv.getItem(2).is(Items.DEEPSLATE_IRON_ORE)) {
            menu.nextOre();
        }
        ItemStack entry = menu.lexiconInv.getItem(2).copy();
        assertTrue(!entry.isEmpty() && !entry.is(Items.DEEPSLATE_IRON_ORE), "Entry " + entry);
        assertTrue(menu.canTransmute() && menu.doTransmute(), "Could not transmute");
        ItemStack out = menu.lexiconInv.getItem(1);
        assertTrue(out.is(entry.getItem()) && out.getCount() == 5 && menu.lexiconInv.getItem(0).isEmpty(), "Transmuted " + out);
        Item tome = TFLexicon.TOME_LEXICON.get();
        ItemStack stack = new ItemStack(tome);
        assertTrue(!((ItemTomeLexicon) tome).isEmpowered(stack) && ((ItemTomeLexicon) tome).incrMode(stack) && ((ItemTomeLexicon) tome).isEmpowered(stack), "Mode key does not empower");
        helper.succeed();
    }
    // endregion

}
