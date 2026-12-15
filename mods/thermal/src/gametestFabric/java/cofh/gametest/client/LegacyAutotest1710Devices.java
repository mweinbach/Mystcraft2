package cofh.gametest.client;

import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.block.device.BlockDevice1710;
import cofh.thermalexpansion.block.device.TileActivator;
import cofh.thermalexpansion.block.device.TileBreaker;
import cofh.thermalexpansion.block.device.TileDevice1710Base;
import cofh.thermalexpansion.block.workbench.BlockWorkbench;
import cofh.thermalexpansion.block.workbench.TileWorkbench;
import cofh.thermalexpansion.init.TE1710Devices;
import cofh.thermalexpansion.init.TE1710Workbenches;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * Thermal Expansion 1.7.10 Machinist's Workbenches (every tier, with the screen of each) and the Autonomous Activator
 * and Terrain Smasher (every facing, side configurations, both at work, their screens and, with EMI, their pages).
 */
public class LegacyAutotest1710Devices implements LegacyAutotest.Section {

    static TileDevice1710Base device(ServerLevel level, BlockPos pos, BlockDevice1710.Type type, Direction facing) {

        level.setBlock(pos, TE1710Devices.DEVICES.get(type).get().defaultBlockState().setValue(FACING_ALL, facing), 3);
        return (TileDevice1710Base) level.getBlockEntity(pos);
    }

    @Override
    public void build(ServerLevel level, int z) {

        // Workbenches, one of each tier, with a recipe in the grid.
        BlockWorkbench.Type[] tiers = BlockWorkbench.Type.values();
        for (int t = 0; t < tiers.length; t++) {
            BlockPos pos = new BlockPos(t * 2, Y, z + 1);
            level.setBlock(pos, TE1710Workbenches.WORKBENCHES.get(tiers[t]).get().defaultBlockState(), 3);
            TileWorkbench bench = (TileWorkbench) level.getBlockEntity(pos);
            bench.setGrid(0, new ItemStack(Items.OAK_PLANKS));
            bench.setGrid(1, new ItemStack(Items.OAK_PLANKS));
            bench.setGrid(3, new ItemStack(Items.OAK_PLANKS));
            bench.setGrid(4, new ItemStack(Items.OAK_PLANKS));
            bench.getStorageSlots().get(0).setItemStack(new ItemStack(Items.OAK_PLANKS, 16));
            bench.getStorageSlots().get(1).setItemStack(new ItemStack(Items.COBBLESTONE, 32));
            bench.getSchematicSlots().get(0).setItemStack(new ItemStack(TE1710Workbenches.SCHEMATIC.get()));
        }
        // Both devices in all six facings; the Activators with input, output and both sides showing.
        Direction[] facings = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN};
        for (int f = 0; f < facings.length; f++) {
            TileDevice1710Base activator = device(level, new BlockPos(f * 2, Y, z + 3), BlockDevice1710.Type.ACTIVATOR, facings[f]);
            for (Direction side : Direction.values()) {
                if (side != facings[f]) {
                    activator.setSideConfig(side, SideConfig.values()[1 + Math.floorMod(side.ordinal() + f, 3)]);
                }
            }
            device(level, new BlockPos(f * 2, Y, z + 5), BlockDevice1710.Type.BREAKER, facings[f]);
        }
        // At work: an Activator hoeing a row of dirt, a Terrain Smasher breaking stone into a chest, and one with
        // Radial and Axial Enhancements breaking a 3x3x2 wall.
        level.setBlock(new BlockPos(15, Y, z + 1), Blocks.DIRT.defaultBlockState(), 3);
        TileActivator activator = (TileActivator) device(level, new BlockPos(14, Y, z + 1), BlockDevice1710.Type.ACTIVATOR, Direction.EAST);
        activator.getEnergyStorage().setEnergyStored(activator.getEnergyStorage().getMaxEnergyStored());
        activator.getSlotStorage(0).setItemStack(new ItemStack(Items.IRON_HOE));
        activator.getSlotStorage(1).setItemStack(new ItemStack(Items.WHEAT_SEEDS, 8));
        TileActivator placer = (TileActivator) device(level, new BlockPos(14, Y, z + 3), BlockDevice1710.Type.ACTIVATOR, Direction.EAST);
        placer.getEnergyStorage().setEnergyStored(placer.getEnergyStorage().getMaxEnergyStored());
        placer.getSlotStorage(0).setItemStack(new ItemStack(Items.OAK_LOG, 64));
        level.setBlock(new BlockPos(13, Y, z + 5), Blocks.CHEST.defaultBlockState(), 3);
        device(level, new BlockPos(14, Y, z + 5), BlockDevice1710.Type.BREAKER, Direction.EAST);
        level.setBlock(new BlockPos(15, Y, z + 5), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(17, Y + 1, z + 8), Blocks.CHEST.defaultBlockState(), 3);
        TileBreaker area = (TileBreaker) device(level, new BlockPos(18, Y + 1, z + 8), BlockDevice1710.Type.BREAKER, Direction.EAST);
        int first = area.invSize() - area.augSize();
        area.getItemInv().getSlot(first).setItemStack(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_radius_augment"))));
        area.getItemInv().getSlot(first + 1).setItemStack(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_depth_augment"))));
        area.onInventoryChanged(first);
        // Idle until the "after" shot powers it.
        area.redstoneControl().setControl(0, cofh.lib.api.control.IRedstoneControllable.ControlMode.HIGH);
        for (int x = 19; x <= 20; x++) {
            for (int y = 0; y <= 2; y++) {
                for (int dz = 7; dz <= 9; dz++) {
                    level.setBlock(new BlockPos(x, Y + y, z + dz), Blocks.SANDSTONE.defaultBlockState(), 3);
                }
            }
        }
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("d1710_workbenches", l -> {
        }, 4, Y + 4.5, z - 0.6, 4, Y, z + 2.2, 20);
        BlockWorkbench.Type[] tiers = BlockWorkbench.Type.values();
        for (int t = 0; t < tiers.length; t++) {
            BlockPos pos = new BlockPos(t * 2, Y, z + 1);
            test.gui("gui_w1710_" + tiers[t].id(), l -> MenuHelper.openScreen(serverPlayer(l), (TileWorkbench) l.getBlockEntity(pos), pos), mc -> {
            }, t * 2 + 0.5, Y + 1, z - 0.5, 20);
        }
        test.step(new LegacyAutotest.Step("d1710_close", l -> serverPlayer(l).closeContainer(), mc -> {
        }, 6, Y + 6, z + 1, 180, 30, 5, false));
        test.cam("d1710_devices_facings", l -> {
        }, 5, Y + 3, z + 0.5, 5, Y, z + 4.5, 20);
        test.cam("d1710_devices_facings_back", l -> {
        }, 5, Y + 3, z + 8.5, 5, Y, z + 4, 20);
        test.cam("d1710_devices_at_work", l -> {
        }, 15.5, Y + 3, z - 1, 15, Y, z + 3, 60);
        test.cam("d1710_breaker_area_before", l -> {
        }, 22.5, Y + 3.5, z + 4, 19, Y + 1, z + 8, 5);
        test.cam("d1710_breaker_area_after", l -> l.setBlock(new BlockPos(18, Y + 2, z + 8), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3), 22.5, Y + 3.5, z + 4, 19, Y + 1, z + 8, 40);
        BlockPos activator = new BlockPos(14, Y, z + 1);
        test.gui("gui_d1710_activator", l -> MenuHelper.openScreen(serverPlayer(l), (TileActivator) l.getBlockEntity(activator), activator), mc -> {
        }, 14.5, Y + 1, z - 0.5, 20);
        BlockPos breaker = new BlockPos(18, Y + 1, z + 8);
        test.gui("gui_d1710_breaker", l -> MenuHelper.openScreen(serverPlayer(l), (TileBreaker) l.getBlockEntity(breaker), breaker), mc -> {
        }, 18.5, Y + 2, z + 6.5, 20);
        test.step(new LegacyAutotest.Step("d1710_hotbar", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            inv.setItem(0, new ItemStack(TE1710Devices.DEVICE_ITEMS.get(BlockDevice1710.Type.ACTIVATOR).get()));
            inv.setItem(1, new ItemStack(TE1710Devices.DEVICE_ITEMS.get(BlockDevice1710.Type.BREAKER).get()));
            inv.setItem(2, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_depth_augment"))));
            inv.setItem(3, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_radius_augment"))));
            for (int t = 0; t < tiers.length; t++) {
                inv.setItem(4 + t, new ItemStack(TE1710Workbenches.WORKBENCH_ITEMS.get(tiers[t]).get()));
            }
            inv.selected = 0;
        }, mc -> {
        }, 6, Y + 2, z + 1, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            for (String page : new String[]{"device_activator", "device_breaker", "workbench"}) {
                test.gui("gui_emi_d1710_" + page, l -> {
                }, mc -> {
                    var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/" + page));
                    if (recipe != null) {
                        dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                    } else {
                        test.report.add("FAIL: no EMI page " + page);
                    }
                }, 6, Y + 2, z + 1, 15);
            }
            test.gui("gui_emi_d1710_breaker_recipe", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(new ItemStack(TE1710Devices.DEVICE_ITEMS.get(BlockDevice1710.Type.BREAKER).get()))), 6, Y + 2, z + 1, 15);
            test.gui("gui_emi_d1710_depth_augment", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "area_depth_augment"))))), 6, Y + 2, z + 1, 15);
            test.step(new LegacyAutotest.Step("emi_d1710_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, z + 1, 180, 30, 5, false));
        }
    }

}
