package cofh.gametest;

import cofh.lib.api.control.IRedstoneControllable.ControlMode;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.thermal.lib.item.ITieredAugmentableItem;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermalexpansion.block.apparatus.TileCollector;
import cofh.thermalexpansion.init.TEApparatus;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * Thermal Expansion 1.12's Acquisition Apparatus ({@code TileCollector}) and the parts the port finished: energy per
 * operation, levels, Area augments and the equipment mode.
 */
public class ThermalExpansionApparatusGameTests implements FabricGameTest {

    private static final BlockPos COLLECTOR = new BlockPos(2, 1, 2);
    private static final BlockPos BACK = new BlockPos(2, 0, 2);

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** A collector facing up on a stone floor (its 3 x 3, 2 deep area is the two layers above the floor). */
    private static TileCollector collector(GameTestHelper helper, boolean chest, boolean energy) {

        for (int x = 0; x < 5; ++x) {
            for (int z = 0; z < 5; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        if (chest) {
            helper.setBlock(BACK, Blocks.CHEST);
        }
        BlockState state = TEApparatus.COLLECTOR.get().defaultBlockState().setValue(FACING_ALL, Direction.UP);
        helper.setBlock(COLLECTOR, state);
        TileCollector tile = (TileCollector) helper.getBlockEntity(COLLECTOR);
        if (energy) {
            tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
        }
        return tile;
    }

    private static ItemEntity drop(GameTestHelper helper, double x, double y, double z, ItemStack stack) {

        ItemEntity entity = new ItemEntity(helper.getLevel(), helper.absolutePos(BlockPos.ZERO).getX() + x, helper.absolutePos(BlockPos.ZERO).getY() + y, helper.absolutePos(BlockPos.ZERO).getZ() + z, stack);
        entity.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static int count(GameTestHelper helper, BlockPos pos) {

        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(pos);
        int total = 0;
        for (int i = 0; i < chest.getContainerSize(); ++i) {
            total += chest.getItem(i).getCount();
        }
        return total;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void collectorIsRegisteredWithRecipeLootAndLevels(GameTestHelper helper) {

        ResourceLocation id = new ResourceLocation("thermalexpansion", "apparatus_collector");
        assertTrue(Registry.BLOCK.containsKey(id) && Registry.ITEM.containsKey(id), "No " + id);
        assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(), "No recipe for " + id);
        assertTrue(helper.getLevel().getServer().getLootTables().getIds().contains(new ResourceLocation("thermalexpansion", "blocks/apparatus_collector")), "No loot table");
        assertTrue(Registry.BLOCK.get(id).getDescriptionId().equals("tile.thermalexpansion.apparatus.collector.name"), "1.12 name key");
        assertTrue(Registry.BLOCK.get(id).defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "Not mineable with a pickaxe");
        assertTrue(Registry.ITEM.get(id) instanceof ITieredAugmentableItem tiered && tiered.getTierProfile() == ThermalTiers.MACHINE, "Not levelled like a machine");
        NonNullList<ItemStack> items = NonNullList.create();
        Registry.ITEM.get(id).fillItemCategory(Registry.ITEM.get(id).getItemCategory(), items);
        assertTrue(items.size() == ThermalTiers.LEVEL_MAX + 1, "Creative tab lists " + items.size() + " levels");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void collectorPushesItemsInFrontToTheBack(GameTestHelper helper) {

        TileCollector tile = collector(helper, true, true);
        assertTrue(tile.reconfigControl().getSideConfig(Direction.DOWN) == SideConfig.SIDE_OUTPUT, "The back is not an Output");
        assertTrue(tile.reconfigControl().getSideConfig(Direction.UP) == SideConfig.SIDE_NONE, "The face is configured");
        assertTrue(tile.getArea().getXsize() == 3 && tile.getArea().getZsize() == 3 && tile.getArea().getYsize() == 2, "Area is not 3 x 3, 2 deep: " + tile.getArea());
        int energy = tile.getEnergyStorage().getEnergyStored();
        drop(helper, 2.5, 2.1, 2.5, new ItemStack(Items.COBBLESTONE, 5));
        drop(helper, 1.5, 3.2, 3.5, new ItemStack(Items.DIRT, 3));
        ItemEntity outside = drop(helper, 2.5, 2.1, 4.5, new ItemStack(Items.DIAMOND));
        helper.succeedWhen(() -> {
            assertTrue(count(helper, BACK) == 8, "Chest holds " + count(helper, BACK) + " of 8");
            assertTrue(outside.isAlive(), "Collected an item outside the area");
            int used = energy - tile.getEnergyStorage().getEnergyStored();
            assertTrue(used > 0 && used % tile.getEnergyPerOperation() == 0, "Used " + used + " RF");
            assertTrue(tile.isStuffingEmpty(), "Buffer not empty");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void collectorBuffersAndWaitsForTheInventory(GameTestHelper helper) {

        TileCollector tile = collector(helper, false, true);
        ItemEntity first = drop(helper, 2.5, 2.1, 2.5, new ItemStack(Items.COBBLESTONE, 4));
        helper.runAfterDelay(40, () -> {
            assertTrue(!first.isAlive() && tile.getStuffedItems().size() == 1, "First item not buffered");
            ItemEntity second = drop(helper, 2.5, 2.1, 2.5, new ItemStack(Items.DIRT, 2));
            helper.runAfterDelay(40, () -> {
                assertTrue(second.isAlive(), "Collected while the buffer was full (1.12 StuffedInv)");
                helper.setBlock(BACK, Blocks.CHEST);
                helper.succeedWhen(() -> {
                    assertTrue(count(helper, BACK) == 6, "Chest holds " + count(helper, BACK) + " of 6");
                    assertTrue(!second.isAlive(), "Second item not collected after the buffer emptied");
                });
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void collectorNeedsRedstoneAndEnergy(GameTestHelper helper) {

        TileCollector tile = collector(helper, true, false);
        ItemEntity item = drop(helper, 2.5, 2.1, 2.5, new ItemStack(Items.COBBLESTONE));
        helper.runAfterDelay(40, () -> {
            assertTrue(item.isAlive() && !tile.isActive, "Collected without energy");
            tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
            tile.redstoneControl().setControl(0, ControlMode.HIGH);
            helper.runAfterDelay(40, () -> {
                assertTrue(item.isAlive() && !tile.isActive, "Collected while redstone control disabled it");
                tile.redstoneControl().setControl(0, ControlMode.DISABLED);
                helper.succeedWhen(() -> assertTrue(!item.isAlive() && count(helper, BACK) == 1, "Not collected once enabled"));
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void collectorLevelsAndAreaAugments(GameTestHelper helper) {

        TileCollector tile = collector(helper, false, false);
        assertTrue(tile.getCycle() == 16, "Base cycle " + tile.getCycle());
        assertTrue(tile.getActiveAugmentSlots() == 0, "Basic level has augment slots");
        int baseCapacity = tile.getEnergyStorage().getMaxEnergyStored();
        tile.setTier(4, false);
        assertTrue(tile.getCycle() == 5, "Resonant cycle " + tile.getCycle());
        assertTrue(tile.getEnergyStorage().getMaxEnergyStored() == baseCapacity * 3, "Storage does not scale with the level");
        assertTrue(tile.getActiveAugmentSlots() == 4, "Resonant level has " + tile.getActiveAugmentSlots() + " augment slots");
        ItemStack augment = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_radius_augment")));
        assertTrue(tile.getSlot(1).isItemValid(augment), "Area augment refused");
        tile.getSlot(1).setItemStack(augment);
        tile.onInventoryChanged(1);
        assertTrue(tile.getRadius() == 2 && tile.getArea().getXsize() == 5, "Radius augment did not widen the area: " + tile.getArea());
        assertTrue(!tile.getSlot(2).isItemValid(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "machine_speed_augment")))), "Machine augment accepted");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void collectorFacingAndSides(GameTestHelper helper) {

        TileCollector tile = collector(helper, false, false);
        assertTrue(!tile.reconfigControl().setSideConfig(Direction.UP, SideConfig.SIDE_OUTPUT), "The face accepted a side type");
        tile.reconfigControl().setSideConfig(Direction.NORTH, SideConfig.SIDE_INPUT);
        assertTrue(tile.reconfigControl().getSideConfig(Direction.NORTH) == SideConfig.SIDE_NONE, "1.12 apparatus sides are None or Output");
        tile.reconfigControl().nextSideConfig(Direction.NORTH);
        assertTrue(tile.reconfigControl().getSideConfig(Direction.NORTH) == SideConfig.SIDE_OUTPUT, "Toggle to Output");
        helper.setBlock(COLLECTOR, helper.getBlockState(COLLECTOR).setValue(FACING_ALL, Direction.SOUTH));
        TileCollector turned = (TileCollector) helper.getBlockEntity(COLLECTOR);
        assertTrue(turned.getFacing() == Direction.SOUTH, "Facing not updated");
        assertTrue(turned.reconfigControl().getSideConfig(Direction.SOUTH) == SideConfig.SIDE_NONE, "New face not cleared");
        assertTrue(turned.reconfigControl().getSideConfig(Direction.NORTH) == SideConfig.SIDE_OUTPUT, "New back not an Output (1.12 setFacing)");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void collectorEquipmentMode(GameTestHelper helper) {

        TileCollector tile = collector(helper, true, true);
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(3, 2, 2));
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 2));
        zombie.setNoAi(true);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        zombie.setDropChance(EquipmentSlot.HEAD, 0.0F);
        zombie.setDropChance(EquipmentSlot.FEET, 2.0F);
        helper.runAfterDelay(40, () -> {
            assertTrue(!stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "Took equipment with the mode off");
            tile.setCollectEquipment(true);
            helper.succeedWhen(() -> {
                assertTrue(stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "Armour stand kept its helmet");
                assertTrue(zombie.getItemBySlot(EquipmentSlot.FEET).isEmpty(), "Zombie kept boots it would always drop");
                assertTrue(!zombie.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "Took a helmet the zombie would not drop");
                assertTrue(count(helper, BACK) == 2, "Chest holds " + count(helper, BACK) + " of 2");
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void collectorFacingSouthStripsArmourStand(GameTestHelper helper) {

        BlockPos pos = new BlockPos(2, 2, 1);
        BlockPos chest = new BlockPos(2, 2, 0);
        for (int x = 0; x < 5; ++x) {
            for (int z = 0; z < 5; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        helper.setBlock(chest, Blocks.CHEST);
        helper.setBlock(pos, TEApparatus.COLLECTOR.get().defaultBlockState().setValue(FACING_ALL, Direction.SOUTH));
        TileCollector tile = (TileCollector) helper.getBlockEntity(pos);
        tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
        tile.setCollectEquipment(true);
        ArmorStand stand = EntityType.ARMOR_STAND.create(helper.getLevel());
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));
        stand.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 180, 0);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        helper.getLevel().addFreshEntity(stand);
        helper.succeedWhen(() -> {
            assertTrue(stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "Armour stand in front of a south-facing collector kept its armour; area " + tile.getArea() + ", stand at " + stand.position() + ", active " + tile.isActive);
            assertTrue(count(helper, chest) == 2, "Chest holds " + count(helper, chest) + " of 2");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void collectorSparesOwnerAndUnownedPlayers(GameTestHelper helper) {

        TileCollector tile = collector(helper, false, false);
        GameProfile owner = new GameProfile(UUID.randomUUID(), "apparatus_owner");
        Player ownerPlayer = player(helper, owner, false);
        Player stranger = player(helper, new GameProfile(UUID.randomUUID(), "stranger"), false);
        Player creative = player(helper, new GameProfile(UUID.randomUUID(), "builder"), true);
        assertTrue(!tile.canStripPlayer(stranger), "An apparatus without an owner stripped a player");
        tile.securityControl().setOwner(owner);
        assertTrue(!tile.canStripPlayer(ownerPlayer), "Stripped the owner");
        assertTrue(tile.canStripPlayer(stranger), "Did not strip a stranger");
        assertTrue(!tile.canStripPlayer(creative), "Stripped a creative player");
        helper.succeed();
    }

    private static Player player(GameTestHelper helper, GameProfile profile, boolean creative) {

        return new Player(helper.getLevel(), helper.absolutePos(COLLECTOR.above()), 0.0F, profile, null) {

            @Override
            public boolean isSpectator() {

                return false;
            }

            @Override
            public boolean isCreative() {

                return creative;
            }
        };
    }

}
