package cofh.gametest;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.gui.TDContainers;
import cofh.thermaldynamics.gui.container.ContainerDuctConnection;
import cofh.thermaldynamics.gui.container.ContainerRelay;
import cofh.thermaldynamics.gui.slot.SlotFilter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Server checks for the classic Thermal Dynamics attachment menus: the menu types are registered, and a servo's menu
 * has the player inventory, one ghost slot per filter stack and the synced filter values.
 */
public class ThermalDynamicsGuiGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static TileGrid placeItemDuct(GameTestHelper helper, BlockPos pos) {

        helper.setBlock(pos, Registry.BLOCK.get(new ResourceLocation(ThermalDynamics.MOD_ID, "item_duct_basic")));
        BlockEntity tile = helper.getBlockEntity(pos);
        if (!(tile instanceof TileGrid grid)) {
            throw new GameTestAssertException("No item duct at " + pos);
        }
        return grid;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void attachmentMenuTypesAreRegistered(GameTestHelper helper) {

        assertTrue(TDContainers.DUCT_CONNECTION != null && Registry.MENU.get(TDContainers.ID_DUCT_CONNECTION) == TDContainers.DUCT_CONNECTION, "The duct connection menu type is not registered");
        assertTrue(TDContainers.RELAY != null && Registry.MENU.get(TDContainers.ID_RELAY) == TDContainers.RELAY, "The relay menu type is not registered");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void servoMenuHasFilterSlotsAndSyncedValues(GameTestHelper helper) {

        TileGrid tile = placeItemDuct(helper, new BlockPos(1, 2, 1));
        ServoItem servo = new ServoItem(tile, (byte) 0, 0);
        assertTrue(tile.addAttachment(servo), "The servo could not be attached");

        Player player = helper.makeMockPlayer();
        ContainerDuctConnection menu = new ContainerDuctConnection(1, player.getInventory(), servo);

        int filterSize = FilterLogic.maxFilterItems[0];
        assertTrue(menu.filterSlots.size() == filterSize, "Servo menu has " + menu.filterSlots.size() + " filter slots, expected " + filterSize);
        assertTrue(menu.slots.size() == 36 + filterSize, "Servo menu has " + menu.slots.size() + " slots, expected " + (36 + filterSize));
        assertTrue(menu.getDataSlotCount() == servo.getGuiDataCount(), "Servo menu syncs " + menu.getDataSlotCount() + " values, expected " + servo.getGuiDataCount());
        assertTrue(menu.filterSlots.get(0) instanceof SlotFilter, "Servo filter slots are not ghost slots");
        assertTrue(menu.gridWidth == FilterLogic.maxFilterItemWidth[0] && menu.gridHeight == 1, "Basic servo filter grid is " + menu.gridWidth + "x" + menu.gridHeight);

        // Ghost slots copy one item into the filter without consuming the stack.
        ItemStack held = new ItemStack(Items.COBBLESTONE, 5);
        player.getInventory().setItem(0, held);
        menu.quickMoveStack(player, 27); // hotbar slot 0
        assertTrue(held.getCount() == 5, "Shift-clicking into the filter consumed items");
        ItemStack filtered = servo.getFilter().getFilterStacks()[0];
        assertTrue(filtered.is(Items.COBBLESTONE) && filtered.getCount() == 1, "Shift-clicking did not set the filter stack: " + filtered);
        menu.quickMoveStack(player, 27);
        assertTrue(servo.getFilter().getFilterStacks()[1].isEmpty(), "The same item was added to the filter twice");
        menu.quickMoveStack(player, 36);
        assertTrue(servo.getFilter().getFilterStacks()[0].isEmpty(), "Shift-clicking a filter slot did not clear it");
        assertTrue(menu.stillValid(player) == servo.isUseable(player), "Servo menu validity does not follow the attachment");

        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void relayMenuHasNoSlots(GameTestHelper helper) {

        TileGrid tile = placeItemDuct(helper, new BlockPos(1, 2, 1));
        Relay relay = new Relay(tile, (byte) 1, 0);
        assertTrue(tile.addAttachment(relay), "The relay could not be attached");

        Player player = helper.makeMockPlayer();
        ContainerRelay menu = new ContainerRelay(1, player.getInventory(), relay);
        assertTrue(menu.slots.isEmpty(), "Relay menu has " + menu.slots.size() + " slots");
        assertTrue(menu.getRelayPower() == relay.getPowerLevel(), "Relay menu does not report the relay power");
        helper.succeed();
    }

}
