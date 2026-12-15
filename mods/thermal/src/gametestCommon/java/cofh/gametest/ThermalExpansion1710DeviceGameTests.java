package cofh.gametest;

import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.transfer.IItemHandler;
import cofh.thermalexpansion.block.device.BlockDevice1710;
import cofh.thermalexpansion.block.device.TileActivator;
import cofh.thermalexpansion.block.device.TileBreaker;
import cofh.thermalexpansion.init.TE1710Devices;
import cofh.thermalexpansion.util.FakePlayer1710;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * Thermal Expansion 1.7.10's Autonomous Activator and Terrain Smasher (with TE 1.12's apparatus area): placing blocks,
 * using tools, mining, energy use, protection events, the output buffer, unbreakable blocks, area augments and fluid
 * pickup.
 */
public class ThermalExpansion1710DeviceGameTests implements FabricGameTest {

    /** Absolute positions where the test protection mod denies the fake player (interaction or breaking). */
    static volatile BlockPos denyUse;
    static volatile BlockPos denyBreak;

    static {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> player instanceof FakePlayer1710 && hit.getBlockPos().equals(denyUse) ? InteractionResult.FAIL : InteractionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, tile) -> !(player instanceof FakePlayer1710 && pos.equals(denyBreak)));
    }

    static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static final BlockPos DEVICE = new BlockPos(2, 2, 2);
    static final BlockPos FRONT = DEVICE.east();
    static final BlockPos BACK = DEVICE.west();

    static TileActivator activator(GameTestHelper helper) {

        helper.setBlock(DEVICE.below(), Blocks.STONE);
        helper.setBlock(FRONT.below(), Blocks.STONE);
        helper.setBlock(DEVICE, TE1710Devices.DEVICES.get(BlockDevice1710.Type.ACTIVATOR).get().defaultBlockState().setValue(FACING_ALL, Direction.EAST));
        TileActivator tile = (TileActivator) helper.getBlockEntity(DEVICE);
        tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
        return tile;
    }

    static TileBreaker breaker(GameTestHelper helper) {

        helper.setBlock(DEVICE.below(), Blocks.STONE);
        helper.setBlock(DEVICE, TE1710Devices.DEVICES.get(BlockDevice1710.Type.BREAKER).get().defaultBlockState().setValue(FACING_ALL, Direction.EAST));
        return (TileBreaker) helper.getBlockEntity(DEVICE);
    }

    static int countIn(IItemHandler handler, net.minecraft.world.item.Item item) {

        int n = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (handler.getStackInSlot(i).is(item)) {
                n += handler.getStackInSlot(i).getCount();
            }
        }
        return n;
    }

    // region ACTIVATOR
    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorPlacesBlocksFromItsSlots(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.COBBLESTONE, 4));
        assertTrue(tile.doDeploy(), "The Activator did nothing");
        helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
        assertTrue(tile.getSlotStorage(0).getItemStack().getCount() == 3, "Placing used " + (4 - tile.getSlotStorage(0).getItemStack().getCount()) + " cobblestone");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorUsesToolsOnTheBlockInFront(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        helper.setBlock(FRONT, Blocks.DIRT);
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.IRON_HOE));
        assertTrue(tile.doDeploy(), "The Activator did nothing");
        helper.assertBlockPresent(Blocks.FARMLAND, FRONT);
        assertTrue(tile.getSlotStorage(0).getItemStack().getDamageValue() == 1, "The hoe was not used up as a player's would be");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorAimsDownAtTheBlockBelowTheFront(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        helper.setBlock(FRONT.below(), Blocks.GRASS_BLOCK);
        tile.angle = 0;
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.IRON_SHOVEL));
        assertTrue(tile.doDeploy(), "The Activator did nothing");
        helper.assertBlockPresent(Blocks.DIRT_PATH, FRONT.below());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorUsesItemsOnCreatures(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, FRONT);
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.SHEARS));
        assertTrue(tile.doDeploy(), "The Activator did nothing");
        assertTrue(sheep.isSheared(), "The sheep was not sheared");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void activatorLeftClickMinesAtTheToolsSpeed(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        helper.setBlock(FRONT, Blocks.STONE);
        tile.leftClick = true;
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.IRON_PICKAXE));
        int energy = tile.getEnergyStorage().getEnergyStored();
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, FRONT);
            assertTrue(tile.getSlotStorage(0).getItemStack().getDamageValue() == 1, "Mining did not wear the pickaxe");
            assertTrue(tile.getEnergyStorage().getEnergyStored() < energy, "Mining used no energy");
            AABB box = new AABB(helper.absolutePos(FRONT)).inflate(1);
            assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.COBBLESTONE)).isEmpty(), "The stone dropped nothing");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorNeedsEnergy(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        tile.getEnergyStorage().setEnergyStored(TileActivator.ACTIVATION_ENERGY - 1);
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.COBBLESTONE));
        helper.runAfterDelay(40, () -> {
            helper.assertBlockPresent(Blocks.AIR, FRONT);
            assertTrue(!tile.isActive, "The Activator is active without energy");
            tile.getEnergyStorage().setEnergyStored(1000);
            helper.runAfterDelay(40, () -> {
                helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
                assertTrue(tile.getEnergyStorage().getEnergyStored() == 1000 - TileActivator.ACTIVATION_ENERGY, "Placing left " + tile.getEnergyStorage().getEnergyStored() + " RF");
                helper.succeed();
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorRespectsProtection(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        tile.getSlotStorage(0).setItemStack(new ItemStack(Items.COBBLESTONE));
        denyUse = helper.absolutePos(FRONT);
        try {
            tile.doDeploy();
        } finally {
            denyUse = null;
        }
        helper.assertBlockPresent(Blocks.AIR, FRONT);
        assertTrue(tile.getSlotStorage(0).getItemStack().getCount() == 1, "A denied use took the item");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void activatorChargesFromAnEnergyItem(GameTestHelper helper) {

        TileActivator tile = activator(helper);
        tile.getEnergyStorage().setEnergyStored(0);
        ItemStack capacitor = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "flux_capacitor")));
        FabricTransfer.getEnergyStorage(capacitor).receiveEnergy(100000, false);
        tile.getItemInv().getSlot(TileActivator.SLOTS).setItemStack(capacitor);
        helper.runAfterDelay(10, () -> {
            assertTrue(tile.getEnergyStorage().getEnergyStored() > 0, "The charge slot gave no energy");
            helper.succeed();
        });
    }
    // endregion

    // region TERRAIN SMASHER
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void breakerBreaksIntoTheInventoryBehind(GameTestHelper helper) {

        TileBreaker tile = breaker(helper);
        helper.setBlock(BACK, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        helper.setBlock(FRONT, Blocks.STONE);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, FRONT);
            ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(BACK);
            assertTrue(chest.countItem(Items.COBBLESTONE) == 1, "The chest holds " + chest.countItem(Items.COBBLESTONE) + " cobblestone");
            assertTrue(tile.isEmpty(), "The buffer kept " + tile.getBuffer());
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void breakerStopsWhenItsDropsHaveNowhereToGo(GameTestHelper helper) {

        TileBreaker tile = breaker(helper);
        helper.setBlock(FRONT, Blocks.STONE);
        tile.breakBlock();
        assertTrue(tile.getBuffer().size() == 1 && tile.getBuffer().get(0).is(Items.COBBLESTONE), "The buffer holds " + tile.getBuffer());
        helper.setBlock(FRONT, Blocks.STONE);
        helper.runAfterDelay(40, () -> {
            helper.assertBlockPresent(Blocks.STONE, FRONT);
            helper.setBlock(BACK, Blocks.CHEST);
            helper.runAfterDelay(40, () -> {
                helper.assertBlockPresent(Blocks.AIR, FRONT);
                assertTrue(((ChestBlockEntity) helper.getBlockEntity(BACK)).countItem(Items.COBBLESTONE) == 2, "The held drops did not come out first");
                helper.succeed();
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void breakerLeavesUnbreakableBlocks(GameTestHelper helper) {

        TileBreaker tile = breaker(helper);
        helper.setBlock(FRONT, Blocks.BEDROCK);
        tile.breakBlock();
        helper.assertBlockPresent(Blocks.BEDROCK, FRONT);
        assertTrue(tile.isEmpty(), "Bedrock dropped " + tile.getBuffer());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void breakerRespectsProtection(GameTestHelper helper) {

        TileBreaker tile = breaker(helper);
        helper.setBlock(FRONT, Blocks.STONE);
        denyBreak = helper.absolutePos(FRONT);
        try {
            tile.breakBlock();
        } finally {
            denyBreak = null;
        }
        helper.assertBlockPresent(Blocks.STONE, FRONT);
        assertTrue(tile.isEmpty(), "A denied break dropped " + tile.getBuffer());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void breakerAreaGrowsWithRadialAndAxialEnhancements(GameTestHelper helper) {

        TileBreaker tile = breaker(helper);
        int first = tile.invSize() - tile.augSize();
        tile.getItemInv().getSlot(first).setItemStack(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_radius_augment"))));
        tile.onInventoryChanged(first);
        tile.getItemInv().getSlot(first + 1).setItemStack(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_depth_augment"))));
        tile.onInventoryChanged(first + 1);
        assertTrue(tile.radius == 1 && tile.depth == 1, "Radius " + tile.radius + ", depth " + tile.depth);
        for (int x = 3; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 3; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.DIRT);
                }
            }
        }
        tile.breakBlock();
        for (int x = 3; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 3; z++) {
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, y, z));
                }
            }
        }
        int dirt = tile.getBuffer().stream().filter(s -> s.is(Items.DIRT)).mapToInt(ItemStack::getCount).sum();
        assertTrue(dirt == 18, "The 3x3x2 area gave " + dirt + " dirt");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void breakerPumpsFluidSourcesIntoATank(GameTestHelper helper) {

        TileBreaker tile = breaker(helper);
        helper.setBlock(BACK, Registry.BLOCK.get(new ResourceLocation("thermal", "fluid_cell")));
        ((cofh.core.util.control.IReconfigurableTile) helper.getBlockEntity(BACK)).reconfigControl().setSideConfig(Direction.EAST, cofh.lib.api.control.IReconfigurable.SideConfig.SIDE_INPUT);
        IFluidHandler tank = FabricTransfer.getFluidHandler(helper.getLevel(), helper.absolutePos(BACK), Direction.EAST);
        assertTrue(tank != null, "The Fluid Cell has no fluid handler on its east side");
        helper.setBlock(FRONT, Blocks.WATER);
        tile.breakBlock();
        helper.assertBlockPresent(Blocks.AIR, FRONT);
        assertTrue(tank.getFluidInTank(0).getAmount() == 1000, "The tank holds " + tank.getFluidInTank(0).getAmount() + " mB");
        // Without room for the whole bucket the fluid stays.
        helper.setBlock(BACK, Blocks.AIR);
        helper.setBlock(FRONT, Blocks.WATER);
        tile.breakBlock();
        helper.assertBlockPresent(Blocks.WATER, FRONT);
        helper.succeed();
    }
    // endregion

}
