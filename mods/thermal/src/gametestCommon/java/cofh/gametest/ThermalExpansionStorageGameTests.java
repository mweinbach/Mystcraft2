package cofh.gametest;

import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler.FluidAction;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.*;
import cofh.thermalexpansion.compat.emi.TELegacyEmiInfo;
import cofh.thermalexpansion.init.TEStorage;
import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemCapacitor;
import cofh.thermalexpansion.item.ItemLegacyMulti;
import cofh.thermalexpansion.item.ItemReservoir;
import cofh.thermalexpansion.item.ItemSatchel;
import cofh.thermalexpansion.item.SatchelFilter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;
import java.util.Optional;

import static cofh.gametest.ThermalExpansionLegacyGameTests.kit;
import static cofh.gametest.ThermalExpansionLegacyGameTests.useKit;

/**
 * Thermal Expansion 1.12 tiered storage: Portable Tanks, Caches, Strongboxes, Flux Capacitors, Reservoirs and Satchels.
 */
public class ThermalExpansionStorageGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static <T> T place(GameTestHelper helper, BlockPos pos, Block block) {

        helper.setBlock(pos, block);
        @SuppressWarnings ("unchecked")
        T tile = (T) helper.getBlockEntity(pos);
        return tile;
    }

    static CraftingContainer grid() {

        return new CraftingContainer(new AbstractContainerMenu(null, 0) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return true;
            }
        }, 3, 3);
    }

    static Optional<CraftingRecipe> craft(GameTestHelper helper, CraftingContainer grid) {

        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
    }

    // region TANK
    @GameTest (template = EMPTY_STRUCTURE)
    public void tankLevelsHave112Capacities(GameTestHelper helper) {

        TileTank tank = place(helper, new BlockPos(1, 2, 1), TEStorage.TANK.get());
        int[] scale = {1, 4, 9, 16, 25};
        int[] xfer = {1000, 1000, 3000, 6000, 10000};
        for (int level = 0; level <= 4; level++) {
            tank.setTier(level, false);
            assertTrue(tank.getTank().getCapacity() == 20000 * scale[level], "Level " + level + " tank holds " + tank.getTank().getCapacity());
            assertTrue(TileTank.transfer(level) == xfer[level], "Level " + level + " tank outputs " + TileTank.transfer(level));
        }
        assertTrue(TileTank.capacity(4, 4) == 500000 * 3, "Holding IV does not triple a Resonant tank: " + TileTank.capacity(4, 4));
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tankKitsKeepFluidAndBreakingKeepsEverything(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileTank tank = place(helper, pos, TEStorage.TANK.get());
        tank.getTank().fill(new FluidStack(Fluids.WATER, 15000), FluidAction.EXECUTE);
        assertTrue(useKit(helper, pos, kit("hardened_upgrade_kit")).consumesAction() && tank.getTier() == 1, "The Hardened kit did not upgrade the tank");
        assertTrue(tank.getTankFluid().getAmount() == 15000 && tank.getTank().getCapacity() == 80000, "Upgrading lost fluid or capacity: " + tank.getTankFluid().getAmount() + "/" + tank.getTank().getCapacity());
        tank.setLocked(true);
        tank.setTransferOut(true);
        ItemStack drop = tank.createItemStackTag(new ItemStack(TEStorage.TANK_ITEM.get()));
        ItemBlockTank item = (ItemBlockTank) drop.getItem();
        assertTrue(Levels.getLevel(drop) == 1 && item.getFluid(drop).getAmount() == 15000 && ItemBlockTank.isLocked(drop), "The dropped tank lost its level, fluid or lock: " + drop.getTag());
        assertTrue(drop.getHoverName().getString().contains("Hardened"), "The dropped tank is named " + drop.getHoverName().getString());
        BlockPos other = new BlockPos(3, 2, 1);
        TileTank placed = place(helper, other, TEStorage.TANK.get());
        placed.load(drop.getTagElement("BlockEntityTag"));
        placed.onPlacedBy(helper.getLevel(), helper.absolutePos(other), helper.getBlockState(other), null, drop);
        assertTrue(placed.getTier() == 1 && placed.getTankFluid().getAmount() == 15000 && placed.isLocked() && placed.getTransferOut(), "The placed tank is level " + placed.getTier() + " with " + placed.getTankFluid().getAmount());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tankTransferApiAndLock(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileTank tank = place(helper, pos, TEStorage.TANK.get());
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.NORTH);
        assertTrue(storage != null, "The tank exposes no fluid storage");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 30, tx) == FluidConstants.BUCKET * 20, "A Basic tank took more or less than 20 buckets");
            tx.commit();
        }
        tank.setLocked(true);
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.extract(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 20, tx) == FluidConstants.BUCKET * 20, "Could not drain the tank");
            tx.commit();
        }
        assertTrue(tank.isLocked() && tank.getTankFluid().isEmpty(), "The tank did not stay locked when emptied");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, tx) == 0, "A tank locked to water took lava");
            assertTrue(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "A tank locked to water refused water");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tankOnTankOutputsDownAndPassesSurplusUp(GameTestHelper helper) {

        BlockPos lower = new BlockPos(1, 2, 1);
        BlockPos upper = new BlockPos(1, 3, 1);
        TileTank bottom = place(helper, lower, TEStorage.TANK.get());
        TileTank top = place(helper, upper, TEStorage.TANK.get());
        helper.runAfterDelay(25, () -> {
            assertTrue(top.getTransferOut(), "A tank placed on a tank did not turn its auto-output on");
            // Surplus offered to the lower tank goes on to the upper one (1.12 adjacentTanks).
            int filled = bottom.getFluidHandler(Direction.NORTH).fill(new FluidStack(Fluids.WATER, 25000), FluidAction.EXECUTE);
            assertTrue(filled == 25000 && bottom.getTankFluid().getAmount() == 20000 && top.getTankFluid().getAmount() == 5000, "Surplus did not pass up: " + bottom.getTankFluid().getAmount() + "/" + top.getTankFluid().getAmount());
            helper.runAfterDelay(4, () -> {
                // The upper tank's auto-output sends its water back down as the lower tank has room... it is full, so nothing moves.
                bottom.getTank().drain(5000, FluidAction.EXECUTE);
                helper.runAfterDelay(6, () -> {
                    assertTrue(top.getTankFluid().getAmount() < 5000, "The upper tank did not output down: " + top.getTankFluid().getAmount());
                    assertTrue(bottom.getTankFluid().getAmount() + top.getTankFluid().getAmount() == 20000, "Fluid was created or lost");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void creativeTankIsAnEndlessSource(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileTank tank = place(helper, pos, TEStorage.TANK.get());
        tank.getTank().fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE);
        assertTrue(useKit(helper, pos, kit("creative_conversion_kit")).consumesAction() && tank.isCreativeTier(), "The Creative Conversion Kit did not apply");
        assertTrue(tank.getTankFluid().getAmount() == tank.getTank().getCapacity(), "A creative tank is not full");
        FluidStack drained = tank.getFluidHandler(Direction.UP).drain(100000, FluidAction.EXECUTE);
        assertTrue(drained.getAmount() == 100000 && tank.getTankFluid().getAmount() == tank.getTank().getCapacity(), "A creative tank drained");
        assertTrue(tank.getFluidHandler(Direction.UP).fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0 && tank.getTankFluid().getFluid() == Fluids.WATER, "A creative tank did not take the fluid it was given");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tankItemIsAFluidContainer(GameTestHelper helper) {

        ItemBlockTank item = (ItemBlockTank) TEStorage.TANK_ITEM.get();
        ItemStack stack = item.create(2, false);
        ContainerItemContext ctx = ContainerItemContext.withInitial(stack);
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ctx);
        assertTrue(storage != null, "The tank item is no fluid container");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 200, tx) == FluidConstants.BUCKET * 180, "A Reinforced tank item did not take 180 buckets");
            tx.commit();
        }
        ItemStack result = ctx.getItemVariant().toStack((int) ctx.getAmount());
        assertTrue(item.getFluid(result).getAmount() == 180000, "The tank item holds " + item.getFluid(result).getAmount());
        ItemStack creative = item.create(4, true, new FluidStack(Fluids.LAVA, 1000));
        assertTrue(item.fill(creative, new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0, "A creative tank item was filled");
        assertTrue(item.drain(creative, 5000, FluidAction.EXECUTE).getAmount() == 5000 && item.getFluid(creative).getAmount() == item.getCapacity(creative), "A creative tank item drained");
        helper.succeed();
    }
    // endregion

    // region CACHE
    @GameTest (template = EMPTY_STRUCTURE)
    public void cacheLevelsAndOneItemType(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileCache cache = place(helper, pos, TEStorage.CACHE.get());
        int[] scale = {1, 4, 9, 16, 25};
        for (int level = 4; level >= 0; level--) {
            cache.setTier(level, false);
            assertTrue(cache.getCapacity() == 20000 * scale[level], "Level " + level + " cache holds " + cache.getCapacity());
        }
        ItemStack rem = cache.insertItem(new ItemStack(Items.COBBLESTONE, 64), false);
        assertTrue(rem.isEmpty() && cache.getStoredCount() == 64, "The cache did not take 64 cobblestone");
        assertTrue(cache.insertItem(new ItemStack(Items.DIRT, 10), false).getCount() == 10, "The cache took a second item type");
        for (int i = 0; i < 400; i++) {
            cache.insertItem(new ItemStack(Items.COBBLESTONE, 64), false);
        }
        assertTrue(cache.getStoredCount() == 20000, "A Basic cache holds " + cache.getStoredCount());
        assertTrue(cache.extractItem(1000, false).getCount() == 64, "Extraction is not limited to a stack");
        cache.setLocked(true);
        cache.extractItem(64, true);
        while (cache.getStoredCount() > 0) {
            cache.extractItem(64, false);
        }
        assertTrue(cache.getStoredInstance().is(Items.COBBLESTONE), "A locked cache forgot its item when emptied");
        assertTrue(cache.insertItem(new ItemStack(Items.DIRT), false).getCount() == 1, "A locked cache took another item");
        cache.setLocked(false);
        assertTrue(cache.getStoredInstance().isEmpty(), "An unlocked empty cache kept its item");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cacheTransferApiLimitAndKeepOnBreak(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileCache cache = place(helper, pos, TEStorage.CACHE.get());
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        assertTrue(storage != null, "The cache exposes no item storage");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(ItemVariant.of(Items.IRON_INGOT), 300, tx) == 300, "The cache refused 300 iron");
            tx.commit();
        }
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.extract(ItemVariant.of(Items.IRON_INGOT), 100, tx) > 0, "Could not extract iron");
        }
        assertTrue(cache.getStoredCount() == 300, "An aborted extraction changed the cache: " + cache.getStoredCount());
        cache.setLimit(310);
        assertTrue(cache.insertItem(new ItemStack(Items.IRON_INGOT, 64), false).getCount() == 54, "The limit of 310 was not kept");
        assertTrue(useKit(helper, pos, kit("hardened_upgrade_kit")).consumesAction() && cache.getLimit() == 1240, "Upgrading did not keep the limit's share: " + cache.getLimit());
        cache.setLocked(true);
        ItemStack drop = cache.createItemStackTag(new ItemStack(TEStorage.CACHE_ITEM.get()));
        ItemBlockCache item = (ItemBlockCache) drop.getItem();
        assertTrue(Levels.getLevel(drop) == 1 && item.getStoredCount(drop) == 310 && item.getStored(drop).is(Items.IRON_INGOT), "The dropped cache lost its contents: " + drop.getTag());
        BlockPos other = new BlockPos(3, 2, 1);
        TileCache placed = place(helper, other, TEStorage.CACHE.get());
        placed.load(drop.getTagElement("BlockEntityTag"));
        placed.onPlacedBy(helper.getLevel(), helper.absolutePos(other), helper.getBlockState(other), null, drop);
        assertTrue(placed.getStoredCount() == 310 && placed.isLocked() && placed.getTier() == 1 && placed.getLimit() == 1240, "The placed cache is " + placed.getStoredCount() + " locked " + placed.isLocked());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void creativeCacheHandsOutCopies(GameTestHelper helper) {

        TileCache cache = place(helper, new BlockPos(1, 2, 1), TEStorage.CACHE.get());
        cache.setTier(4, true);
        cache.insertItem(new ItemStack(Items.DIAMOND), false);
        assertTrue(cache.getStoredCount() == cache.getCapacity(), "A creative cache is not full");
        assertTrue(cache.extractItem(64, false).getCount() == 64 && cache.getStoredCount() == cache.getCapacity(), "A creative cache ran down");
        helper.succeed();
    }
    // endregion

    // region STRONGBOX
    @GameTest (template = EMPTY_STRUCTURE)
    public void strongboxSizesKitsAndKeepOnBreak(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileStrongbox box = place(helper, pos, TEStorage.STRONGBOX.get());
        int[] sizes = {18, 36, 54, 72, 90};
        for (int level = 0; level <= 4; level++) {
            assertTrue(TileStrongbox.capacity(level, 0, false) == sizes[level], "Level " + level + " box has " + TileStrongbox.capacity(level, 0, false));
        }
        assertTrue(TileStrongbox.capacity(4, 4, false) == 126 && TileStrongbox.capacity(4, 0, true) == 1, "Holding or creative sizes are wrong");
        assertTrue(box.getContainerSize() == 18, "A Basic box has " + box.getContainerSize());
        box.getContainer().setItem(17, new ItemStack(Items.GOLD_INGOT, 10));
        assertTrue(useKit(helper, pos, kit("signalum_conversion_kit")).consumesAction() && box.getContainerSize() == 72, "The Signalum Conversion Kit did not raise the box to 72 slots");
        assertTrue(box.getContainer().getItem(17).getCount() == 10, "Upgrading lost the contents");
        box.getContainer().setItem(70, new ItemStack(Items.EMERALD, 3));
        assertTrue(!box.getContainer().canPlaceItem(0, new ItemStack(TEStorage.CACHE_ITEM.get())) && !box.getContainer().canPlaceItem(0, ((ItemSatchel) TEStorageItems.SATCHEL.get()).create(0, false)),
                "A strongbox accepts items that hold inventories");
        ItemStack drop = box.createItemStackTag(new ItemStack(TEStorage.STRONGBOX_ITEM.get()));
        helper.destroyBlock(pos);
        assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(3)).stream().noneMatch(e -> e.getItem().is(Items.GOLD_INGOT)),
                "Breaking a strongbox spilled its contents");
        BlockPos other = new BlockPos(3, 2, 1);
        TileStrongbox placed = place(helper, other, TEStorage.STRONGBOX.get());
        placed.load(drop.getTagElement("BlockEntityTag"));
        placed.onPlacedBy(helper.getLevel(), helper.absolutePos(other), helper.getBlockState(other), null, drop);
        assertTrue(placed.getContainerSize() == 72 && placed.getContainer().getItem(17).is(Items.GOLD_INGOT) && placed.getContainer().getItem(70).getCount() == 3, "The placed box lost its contents");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void strongboxAutomationOnlyWhenPublic(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileStrongbox box = place(helper, pos, TEStorage.STRONGBOX.get());
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        assertTrue(storage != null, "A public strongbox exposes no item storage");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(ItemVariant.of(Items.APPLE), 100, tx) == 100, "The strongbox refused 100 apples");
            tx.commit();
        }
        assertTrue(box.getComparatorInputOverride() > 0, "A public strongbox gives no comparator signal");
        box.setOwner(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "owner"));
        box.setAccess(cofh.lib.api.control.ISecurable.AccessMode.PRIVATE);
        assertTrue(ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP) == null, "A private strongbox exposes its items");
        assertTrue(box.getComparatorInputOverride() == 0, "A private strongbox gives a comparator signal");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void creativeStrongboxCopies(GameTestHelper helper) {

        TileStrongbox box = place(helper, new BlockPos(1, 2, 1), TEStorage.STRONGBOX.get());
        box.setTier(4, true);
        assertTrue(box.getContainerSize() == 1, "A creative box has " + box.getContainerSize() + " slots");
        box.getContainer().setItem(0, new ItemStack(Items.ENDER_PEARL));
        assertTrue(box.getContainer().getItem(0).getCount() == 16, "A creative slot is not a full stack");
        assertTrue(box.getContainer().removeItem(0, 16).getCount() == 16 && box.getContainer().getItem(0).getCount() == 16, "A creative slot ran down");
        helper.succeed();
    }
    // endregion

    // region CAPACITOR
    @GameTest (template = EMPTY_STRUCTURE)
    public void capacitorLevelsAndEnergyItemStorage(GameTestHelper helper) {

        ItemCapacitor item = (ItemCapacitor) TEStorageItems.CAPACITOR.get();
        int[] scale = {1, 4, 9, 16, 25};
        for (int level = 0; level <= 4; level++) {
            ItemStack stack = item.create(level, false, false);
            assertTrue(item.getMaxEnergyStored(stack) == 1000000 * scale[level] && item.getReceive(stack) == 2000 * scale[level] && item.getExtract(stack) == 1000 * scale[level],
                    "Level " + level + " capacitor: " + item.getMaxEnergyStored(stack) + " " + item.getReceive(stack) + "/" + item.getExtract(stack));
            assertTrue(stack.getHoverName().getString().contains(new String[]{"Basic", "Hardened", "Reinforced", "Signalum", "Resonant"}[level]), "Capacitor named " + stack.getHoverName().getString());
        }
        ItemStack stack = item.create(0, false, false);
        ContainerItemContext ctx = ContainerItemContext.withInitial(stack);
        EnergyStorage energy = EnergyStorage.ITEM.find(stack, ctx);
        assertTrue(energy != null, "The capacitor is no Team Reborn Energy item");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(energy.insert(5000, tx) == 2000, "A Basic capacitor took more than 2,000 RF/t");
            tx.commit();
        }
        ItemStack creative = item.create(4, true, true);
        assertTrue(item.receiveEnergy(creative, 1000, false) == 0 && item.extractEnergy(creative, 250000, false) == 250000 && item.getEnergyStored(creative) == item.getMaxEnergyStored(creative),
                "The creative capacitor is not an endless 250,000 RF/t source");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capacitorChargesTheChosenItems(GameTestHelper helper) {

        ItemCapacitor item = (ItemCapacitor) TEStorageItems.CAPACITOR.get();
        Player player = helper.makeMockPlayer();
        ItemStack capacitor = item.create(1, false, true);
        assertTrue(item.setActiveState(capacitor, true), "A charged capacitor did not activate");
        ItemStack held = item.create(0, false, false);
        ItemStack carried = item.create(0, false, false);
        player.getInventory().setItem(0, capacitor);
        player.getInventory().selected = 1;
        player.getInventory().setItem(1, held);
        player.getInventory().setItem(10, carried);
        item.charge(capacitor, player);
        assertTrue(item.getEnergyStored(held) == 2000 && item.getEnergyStored(carried) == 0, "Equipment mode charged " + item.getEnergyStored(held) + "/" + item.getEnergyStored(carried));
        item.setMode(capacitor, ItemCapacitor.INVENTORY);
        item.charge(capacitor, player);
        assertTrue(item.getEnergyStored(carried) == 2000, "Inventory mode did not charge the inventory: " + item.getEnergyStored(carried));
        assertTrue(item.getEnergyStored(capacitor) == item.getMaxEnergyStored(capacitor) - 2000 * 3, "Energy was created or lost: " + item.getEnergyStored(capacitor));
        ItemStack empty = item.create(0, false, false);
        assertTrue(!item.setActiveState(empty, true) && !item.isActive(empty), "An empty capacitor activated");
        helper.succeed();
    }
    // endregion

    // region RESERVOIR
    @GameTest (template = EMPTY_STRUCTURE)
    public void reservoirLevelsAndFluidItemStorage(GameTestHelper helper) {

        ItemReservoir item = (ItemReservoir) TEStorageItems.RESERVOIR.get();
        int[] scale = {1, 4, 9, 16, 25};
        for (int level = 0; level <= 4; level++) {
            assertTrue(item.getCapacity(item.create(level, false)) == 10000 * scale[level], "Level " + level + " reservoir holds " + item.getCapacity(item.create(level, false)));
        }
        ItemStack stack = item.create(1, false);
        ContainerItemContext ctx = ContainerItemContext.withInitial(stack);
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ctx);
        assertTrue(storage != null, "The reservoir is no fluid container");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 50, tx) == FluidConstants.BUCKET * 40, "A Hardened reservoir did not take 40 buckets");
            tx.commit();
        }
        ItemStack creative = item.create(4, true);
        item.fill(creative, new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE);
        assertTrue(item.drain(creative, 100000, FluidAction.EXECUTE).getAmount() == 100000 && item.getFluid(creative).getFluid() == Fluids.LAVA, "The creative reservoir is no endless source");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void reservoirRefillsHeldContainers(GameTestHelper helper) {

        ItemReservoir item = (ItemReservoir) TEStorageItems.RESERVOIR.get();
        Player player = helper.makeMockPlayer();
        ItemStack reservoir = item.create(2, false, new FluidStack(Fluids.WATER, 50000));
        assertTrue(item.setActiveState(reservoir, true), "A filled reservoir did not activate");
        ItemStack tank = ((ItemBlockTank) TEStorage.TANK_ITEM.get()).create(0, false);
        player.getInventory().setItem(9, reservoir);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, tank);
        item.refill(reservoir, player);
        int got = ((ItemBlockTank) TEStorage.TANK_ITEM.get()).getFluid(player.getMainHandItem()).getAmount();
        assertTrue(got == 1000 && item.getFluid(reservoir).getAmount() == 49000, "Refilling moved " + got + " mB");
        helper.succeed();
    }
    // endregion

    // region SATCHEL
    @GameTest (template = EMPTY_STRUCTURE)
    public void satchelSizesAndPickup(GameTestHelper helper) {

        ItemSatchel item = (ItemSatchel) TEStorageItems.SATCHEL.get();
        int[] sizes = {9, 18, 27, 36, 45};
        int[] filters = {3, 6, 9, 12, 15};
        for (int level = 0; level <= 4; level++) {
            ItemStack stack = item.create(level, false);
            assertTrue(ItemSatchel.getSizeInventory(stack) == sizes[level] && ItemSatchel.getFilterSize(stack) == filters[level], "Level " + level + " satchel: " + ItemSatchel.getSizeInventory(stack));
        }
        assertTrue(ItemSatchel.getSizeInventory(item.createVoid()) == 1 && ItemSatchel.getSizeInventory(item.create(4, true)) == 1, "Void or creative satchels are not one slot");

        Player player = helper.makeMockPlayer();
        ItemStack satchel = item.create(0, false);
        player.getInventory().setItem(5, satchel);
        ItemEntity apples = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.APPLE, 20));
        helper.getLevel().addFreshEntity(apples);
        assertTrue(!ItemSatchel.handlePickup(player, apples) && ItemSatchel.readInventory(satchel).get(0).isEmpty(), "A satchel with auto-collect off collected");
        item.setMode(satchel, 1);
        assertTrue(ItemSatchel.handlePickup(player, apples) && ItemSatchel.readInventory(satchel).get(0).getCount() == 20, "The satchel did not collect the apples");
        // Whitelist of sticks: apples are left alone.
        SatchelFilter filter = new SatchelFilter(satchel, ItemSatchel.getFilterSize(satchel));
        filter.setItem(0, new ItemStack(Items.STICK));
        filter.setFlag(SatchelFilter.FLAG_WHITELIST, true);
        ItemEntity more = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.APPLE, 5));
        helper.getLevel().addFreshEntity(more);
        assertTrue(!ItemSatchel.handlePickup(player, more) && more.getItem().getCount() == 5, "A stick whitelist collected apples");
        ItemEntity sticks = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.STICK, 7));
        helper.getLevel().addFreshEntity(sticks);
        assertTrue(ItemSatchel.handlePickup(player, sticks), "A stick whitelist refused sticks");

        ItemStack voidSatchel = item.createVoid();
        item.setMode(voidSatchel, 1);
        player.getInventory().setItem(5, voidSatchel);
        ItemEntity dirt = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.DIRT, 64));
        helper.getLevel().addFreshEntity(dirt);
        assertTrue(ItemSatchel.handlePickup(player, dirt) && dirt.isRemoved(), "The void satchel did not destroy the dirt");
        helper.succeed();
    }
    // endregion

    // region RECIPES
    @GameTest (template = EMPTY_STRUCTURE)
    public void storageRecipesAndUpgradeCrafting(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("tank", "cache", "strongbox", "capacitor", "capacitor_resonant", "reservoir", "reservoir_resonant", "satchel", "satchel_rockwool", "satchel_resonant", "satchel_void", "color")) {
            assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", id)).isPresent(), "No recipe thermalexpansion:" + id);
        }
        for (String id : List.of("tank_upgrade_hardened", "cache_hardened_classic", "strongbox_upgrade_resonant")) {
            assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", id)).isEmpty(), "Classic recipe " + id + " loaded with ClassicCrafting off");
        }
        // A charged Basic capacitor surrounded by the Hardened materials keeps its charge and colour.
        ItemCapacitor item = (ItemCapacitor) TEStorageItems.CAPACITOR.get();
        ItemStack basic = item.create(0, false, true);
        ItemLegacyMulti.setColor(basic, 0x112233, 0);
        CraftingContainer grid = grid();
        grid.setItem(1, new ItemStack(Items.REDSTONE));
        grid.setItem(3, new ItemStack(net.minecraft.core.Registry.ITEM.get(new ResourceLocation("thermal", "invar_ingot"))));
        grid.setItem(4, basic);
        grid.setItem(5, new ItemStack(net.minecraft.core.Registry.ITEM.get(new ResourceLocation("thermal", "invar_ingot"))));
        grid.setItem(6, new ItemStack(Items.REDSTONE));
        grid.setItem(7, new ItemStack(net.minecraft.core.Registry.ITEM.get(new ResourceLocation("thermal", "tin_ingot"))));
        grid.setItem(8, new ItemStack(Items.REDSTONE));
        ItemStack out = craft(helper, grid).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
        assertTrue(out.getItem() == item && Levels.getLevel(out) == 1 && item.getEnergyStored(out) == 1000000 && ItemLegacyMulti.getColor(out, 0) == 0x112233,
                "The Hardened capacitor recipe made " + out + " " + out.getTag());
        grid.setItem(4, item.create(1, false, false));
        assertTrue(craft(helper, grid).isEmpty(), "The Hardened recipe accepted a Hardened capacitor");
        // Dye a satchel, then wash it.
        CraftingContainer dye = grid();
        ItemStack satchel = ((ItemSatchel) TEStorageItems.SATCHEL.get()).create(2, false);
        dye.setItem(0, new ItemStack(Items.RED_DYE));
        dye.setItem(1, satchel);
        dye.setItem(2, new ItemStack(Items.BLUE_DYE));
        ItemStack dyed = craft(helper, dye).map(r -> r.assemble(dye)).orElse(ItemStack.EMPTY);
        assertTrue(ItemLegacyMulti.hasColor(dyed, 0) && ItemLegacyMulti.hasColor(dyed, 1) && Levels.getLevel(dyed) == 2, "Dyeing a satchel made " + dyed.getTag());
        CraftingContainer wash = grid();
        wash.setItem(4, dyed);
        ItemStack washed = craft(helper, wash).map(r -> r.assemble(wash)).orElse(ItemStack.EMPTY);
        assertTrue(!washed.isEmpty() && !ItemLegacyMulti.hasColor(washed, 0) && !ItemLegacyMulti.hasColor(washed, 1), "Washing a satchel made " + washed.getTag());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void storageInformationPages(GameTestHelper helper) {

        List<String> ids = TELegacyEmiInfo.pages().stream().map(p -> p.id().toString()).toList();
        for (String page : List.of("tank", "cache", "strongbox", "capacitor", "reservoir", "satchel")) {
            assertTrue(ids.contains("thermalexpansion:/info/" + page) && ids.contains("thermalexpansion:/info/" + page + "_levels") && ids.contains("thermalexpansion:/info/" + page + "_upgrades"), "No information pages for " + page + ": " + ids);
        }
        helper.succeed();
    }
    // endregion

}
