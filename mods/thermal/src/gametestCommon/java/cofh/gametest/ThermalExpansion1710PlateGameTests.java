package cofh.gametest;

import cofh.core.block.entity.SignalAirTile;
import cofh.core.init.CoreBlocks;
import cofh.thermalexpansion.block.plate.BlockPlate;
import cofh.thermalexpansion.block.plate.TilePlateBase;
import cofh.thermalexpansion.block.plate.TilePlateCharge;
import cofh.thermalexpansion.block.plate.TilePlateExcursion;
import cofh.thermalexpansion.block.plate.TilePlateImpulse;
import cofh.thermalexpansion.block.plate.TilePlateSignal;
import cofh.thermalexpansion.block.plate.TilePlateTeleporter;
import cofh.thermalexpansion.block.plate.TilePlateTranslocate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Thermal Expansion 1.7.10 Plates: Redstone, Impulse, Translocation, Charge, Excursion and Teleport behaviour.
 */
public class ThermalExpansion1710PlateGameTests implements FabricGameTest {

    static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @SuppressWarnings ("unchecked")
    static <T extends TilePlateBase> T plate(GameTestHelper helper, BlockPos pos, BlockPlate.Type type, Direction alignment) {

        helper.setBlock(pos, TE1710Plates.PLATES.get(type).get().defaultBlockState().setValue(BlockPlate.FACING, alignment));
        return (T) helper.getBlockEntity(pos);
    }

    static ItemEntity drop(GameTestHelper helper, BlockPos pos, ItemStack stack) {

        BlockPos abs = helper.absolutePos(pos);
        ItemEntity item = new ItemEntity(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.02, abs.getZ() + 0.5, stack);
        item.setDeltaMovement(0, 0, 0);
        item.setPickUpDelay(1000);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void placementDirectionFollowsTheClick(GameTestHelper helper) {

        TilePlateBase floor = plate(helper, new BlockPos(1, 2, 1), BlockPlate.Type.SIGNAL, Direction.DOWN);
        floor.setDirectionFromHit(0, -0.5, -0.4);
        assertTrue(floor.getFacing() == 2, "Clicking near the north edge points north: " + floor.getFacing());
        floor.setDirectionFromHit(0.4, -0.5, 0);
        assertTrue(floor.getFacing() == 5, "Clicking near the east edge points east: " + floor.getFacing());
        floor.setDirectionFromHit(0.01, -0.5, 0.02);
        assertTrue(floor.getFacing() == 1, "Clicking the middle points up: " + floor.getFacing());
        TilePlateBase charge = plate(helper, new BlockPos(3, 2, 1), BlockPlate.Type.CHARGE, Direction.DOWN);
        charge.setDirectionFromHit(0, -0.5, -0.4);
        assertTrue(charge.getFacing() == 7, "A powered plate has the round top: " + charge.getFacing());
        // A wall plate (on a north wall) pointing "up" in its own frame points south, into the room.
        assertTrue(TilePlateBase.fixVector(2, 0, 1, 0)[2] == 1, "A north wall plate's up is not south");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void redstonePlateSignalsWhileTouched(GameTestHelper helper) {

        TilePlateSignal plate = plate(helper, new BlockPos(2, 2, 3), BlockPlate.Type.SIGNAL, Direction.DOWN);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.STONE);
        plate.distance = 1;
        plate.intensity = 9;
        plate.duration = 4;
        // Default direction 2 (north): the signal appears distance + 1 = 2 blocks north.
        BlockPos signal = new BlockPos(2, 2, 1);
        ItemEntity item = drop(helper, new BlockPos(2, 2, 3), new ItemStack(Items.STONE));
        helper.runAfterDelay(3, () -> {
            assertTrue(helper.getBlockState(signal).is(CoreBlocks.SIGNAL_AIR.get()), "No signal air 2 blocks north");
            assertTrue(helper.getBlockEntity(signal) instanceof SignalAirTile tile && tile.getPower() == 9, "The signal is not strength 9");
            assertTrue(helper.getLevel().getBestNeighborSignal(helper.absolutePos(signal.east())) == 9, "The signal does not power its neighbours");
            item.discard();
            helper.runAfterDelay(8, () -> {
                assertTrue(!helper.getBlockState(signal).is(CoreBlocks.SIGNAL_AIR.get()), "The signal stayed after contact ended");
                helper.succeed();
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void impulsePlateLaunchesUpward(GameTestHelper helper) {

        TilePlateImpulse plate = plate(helper, new BlockPos(2, 2, 2), BlockPlate.Type.IMPULSE, Direction.DOWN);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        assertTrue(plate.setFacing(1), "The plate did not turn up");
        plate.intensity = 20;
        ItemEntity item = drop(helper, new BlockPos(2, 2, 2), new ItemStack(Items.STONE));
        double startY = item.getY();
        helper.runAfterDelay(4, () -> {
            assertTrue(item.getY() > startY + 1, "The item was not launched: " + (item.getY() - startY));
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void impulsePlateAcceptsPipedItems(GameTestHelper helper) {

        plate(helper, new BlockPos(2, 2, 2), BlockPlate.Type.IMPULSE, Direction.DOWN);
        Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), Direction.NORTH);
        Storage<ItemVariant> bottom = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), Direction.DOWN);
        assertTrue(side != null && bottom == null, "The impulse plate should take items on its edges only");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(side.insert(ItemVariant.of(Items.APPLE), 3, tx) == 3, "The plate refused items");
            tx.commit();
        }
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(2, 2, 2))).inflate(1));
        assertTrue(items.size() == 1 && items.get(0).getItem().getCount() == 3, "The piped items were not dropped onto the plate");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void translocationPlateMovesThings(GameTestHelper helper) {

        TilePlateTranslocate plate = plate(helper, new BlockPos(2, 2, 2), BlockPlate.Type.TRANSLOCATE, Direction.DOWN);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        plate.setFacing(5);
        plate.distance = 3;
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        helper.runAfterDelay(5, () -> {
            BlockPos at = pig.blockPosition();
            assertTrue(at.getX() == helper.absolutePos(new BlockPos(5, 2, 2)).getX(), "The pig was not moved 3 blocks east: " + helper.relativePos(at));
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void chargePlateChargesItemsOnIt(GameTestHelper helper) {

        TilePlateCharge plate = plate(helper, new BlockPos(2, 2, 2), BlockPlate.Type.CHARGE, Direction.DOWN);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        plate.getEnergyStorage().setEnergyStored(50000);
        net.minecraft.world.item.Item capacitor = net.minecraft.core.Registry.ITEM.get(new net.minecraft.resources.ResourceLocation("thermal", "flux_capacitor"));
        assertTrue(capacitor != Items.AIR, "No flux capacitor");
        ItemEntity item = drop(helper, new BlockPos(2, 2, 2), new ItemStack(capacitor));
        java.util.function.ToIntFunction<ItemStack> energy = stack -> (int) team.reborn.energy.api.EnergyStorage.ITEM.find(stack, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(stack)).getAmount();
        helper.runAfterDelay(5, () -> {
            int charged = energy.applyAsInt(item.getItem());
            assertTrue(charged > 0 && charged <= 5 * 1000 + 1000, "The capacitor holds " + charged + " RF");
            assertTrue(plate.getEnergyStorage().getEnergyStored() == 50000 - charged, "Energy was created or lost: plate " + plate.getEnergyStorage().getEnergyStored());
            plate.chargeItems = false;
            int before = energy.applyAsInt(item.getItem());
            helper.runAfterDelay(3, () -> {
                assertTrue(energy.applyAsInt(item.getItem()) == before, "Items were charged with 'players only'");
                helper.succeed();
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void excursionPlateProjectsABeam(GameTestHelper helper) {

        TilePlateExcursion plate = plate(helper, new BlockPos(2, 1, 2), BlockPlate.Type.EXCURSION, Direction.DOWN);
        plate.distance = 3;
        plate.getEnergyStorage().setEnergyStored(100000);
        helper.setBlock(new BlockPos(2, 4, 2), Blocks.STONE);
        helper.runAfterDelay(2, () -> {
            assertTrue(helper.getBlockState(new BlockPos(2, 2, 2)).is(TE1710Plates.AIR_FORCE.get()) && helper.getBlockState(new BlockPos(2, 3, 2)).is(TE1710Plates.AIR_FORCE.get()), "No beam above the plate");
            assertTrue(plate.realDist == 2, "The beam should stop under the stone: " + plate.realDist);
            helper.setBlock(new BlockPos(2, 4, 2), Blocks.AIR);
            helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(2, 1, 2)), false);
            assertTrue(helper.getBlockState(new BlockPos(2, 2, 2)).isAir() && !helper.getBlockState(new BlockPos(2, 2, 2)).is(TE1710Plates.AIR_FORCE.get()), "The beam stayed after the plate was broken");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void excursionBeamCarriesEntities(GameTestHelper helper) {

        TilePlateExcursion plate = plate(helper, new BlockPos(2, 1, 2), BlockPlate.Type.EXCURSION, Direction.DOWN);
        plate.distance = 5;
        plate.getEnergyStorage().setEnergyStored(100000);
        helper.runAfterDelay(2, () -> {
            ItemEntity item = drop(helper, new BlockPos(2, 2, 2), new ItemStack(Items.STONE));
            double y0 = item.getY();
            helper.runAfterDelay(10, () -> {
                assertTrue(item.getY() > y0 + 0.5, "The beam did not carry the item up: " + (item.getY() - y0));
                helper.succeed();
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void teleportPlatesLinkByFrequency(GameTestHelper helper) {

        TilePlateTeleporter from = plate(helper, new BlockPos(1, 2, 1), BlockPlate.Type.TELEPORT, Direction.DOWN);
        TilePlateTeleporter to = plate(helper, new BlockPos(5, 2, 5), BlockPlate.Type.TELEPORT, Direction.DOWN);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 1, 5), Blocks.STONE);
        assertTrue(to.assignFrequency("Arrival " + helper.absolutePos(BlockPos.ZERO).toShortString()), "Could not name the arrival plate");
        assertTrue(!from.setDestination(from.getFrequency()) || from.getFrequency() == -1, "A plate picked itself");
        assertTrue(from.setDestination(to.getFrequency()) && from.getDestination() == to.getFrequency(), "Could not pick the arrival plate");
        from.getEnergyStorage().setEnergyStored(1000);
        ItemEntity item = drop(helper, new BlockPos(1, 2, 1), new ItemStack(Items.DIAMOND));
        helper.runAfterDelay(3, () -> {
            assertTrue(item.blockPosition().equals(helper.absolutePos(new BlockPos(5, 2, 5))), "The item was not teleported: " + helper.relativePos(item.blockPosition()));
            assertTrue(from.getEnergyStorage().getEnergyStored() == 1000 - TilePlateTeleporter.TELEPORT_COST / 1000, "An item jump should cost 100 RF");
            // Breaking the arrival plate frees its frequency and the link no longer works.
            int freq = to.getFrequency();
            helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(5, 2, 5)), false);
            assertTrue(cofh.thermalexpansion.block.plate.TeleportRegistry.get(helper.getLevel().getServer()).get(cofh.thermalexpansion.block.plate.TeleportRegistry.PUBLIC, freq) == null, "The frequency outlived its plate");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 260)
    public void livingThingsWaitOnTheTeleportPlate(GameTestHelper helper) {

        TilePlateTeleporter from = plate(helper, new BlockPos(1, 2, 1), BlockPlate.Type.TELEPORT, Direction.DOWN);
        TilePlateTeleporter to = plate(helper, new BlockPos(6, 2, 6), BlockPlate.Type.TELEPORT, Direction.DOWN);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(6, 1, 6), Blocks.STONE);
        to.assignFrequency("Pig pen " + helper.absolutePos(BlockPos.ZERO).toShortString());
        from.setDestination(to.getFrequency());
        from.getEnergyStorage().setEnergyStored(TilePlateTeleporter.CAPACITY);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        pig.setNoAi(true);
        helper.runAfterDelay(60, () -> {
            assertTrue(pig.blockPosition().equals(helper.absolutePos(new BlockPos(1, 2, 1))), "The pig left before 130 ticks: " + pig.position());
            helper.runAfterDelay(TilePlateTeleporter.TELEPORT_DELAY, () -> {
                assertTrue(pig.blockPosition().equals(helper.absolutePos(new BlockPos(6, 2, 6))), "The pig was not teleported: " + pig.position());
                assertTrue(from.getEnergyStorage().getEnergyStored() == TilePlateTeleporter.CAPACITY - TilePlateTeleporter.TELEPORT_COST, "A jump should cost 100,000 RF");
                helper.succeed();
            });
        });
    }

}
