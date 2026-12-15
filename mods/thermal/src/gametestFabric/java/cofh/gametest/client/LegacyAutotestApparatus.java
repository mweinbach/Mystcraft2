package cofh.gametest.client;

import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.thermalexpansion.block.apparatus.TileCollector;
import cofh.thermalexpansion.init.TEApparatus;
import cofh.thermalexpansion.block.apparatus.ItemBlockApparatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static cofh.gametest.client.LegacyAutotest.serverPlayer;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * The Thermal Expansion 1.12 Acquisition Apparatus: facing south (powered and unpowered), up and down, with an Output
 * side config, one stripping an armour stand into a chest, its screen in both modes, its hotbar levels and (with EMI) its
 * recipe and information pages.
 */
public class LegacyAutotestApparatus implements LegacyAutotest.Section {

    static final int Y = LegacyAutotest.Y;

    static TileCollector collector(ServerLevel level, int x, int y, int z, Direction facing, boolean energy) {

        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, TEApparatus.COLLECTOR.get().defaultBlockState().setValue(FACING_ALL, facing), 3);
        TileCollector tile = (TileCollector) level.getBlockEntity(pos);
        if (energy) {
            tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
        }
        return tile;
    }

    @Override
    public void build(ServerLevel level, int z) {

        collector(level, 0, Y, z + 3, Direction.SOUTH, true);
        collector(level, 2, Y, z + 3, Direction.SOUTH, false);
        collector(level, 4, Y, z + 3, Direction.UP, true);
        collector(level, 6, Y + 1, z + 3, Direction.DOWN, true);
        // Outputs (orange) on the east and top as well as the back.
        TileCollector sides = collector(level, 8, Y, z + 3, Direction.SOUTH, true);
        sides.reconfigControl().setSideConfig(Direction.EAST, SideConfig.SIDE_OUTPUT);
        sides.reconfigControl().setSideConfig(Direction.UP, SideConfig.SIDE_OUTPUT);
        // Equipment mode: the armour stand in front loses its armour into the chest behind.
        level.setBlock(new BlockPos(12, Y, z + 2), Blocks.CHEST.defaultBlockState(), 3);
        TileCollector stripper = collector(level, 12, Y, z + 3, Direction.SOUTH, true);
        stripper.setCollectEquipment(true);
    }

    /** The armour stands of the equipment-mode shot, added once the player is there (entities in the area tick). */
    static void stands(ServerLevel level, int z) {

        ArmorStand stand = EntityType.ARMOR_STAND.create(level);
        stand.moveTo(12.5, Y, z + 4.5, 180, 0);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        level.addFreshEntity(stand);
        // An armour stand outside the area keeps its armour.
        ArmorStand kept = EntityType.ARMOR_STAND.create(level);
        kept.moveTo(14.5, Y, z + 6.5, 180, 0);
        kept.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        level.addFreshEntity(kept);
    }

    static void open(ServerLevel level, BlockPos pos) {

        cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(level), (TileCollector) level.getBlockEntity(pos), pos);
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("apparatus_overview", l -> {
        }, 5, Y + 3.0, z + 9.5, 5, Y, z + 3.5, 40);
        test.cam("apparatus_close", l -> {
        }, 2, Y + 1.6, z + 6.0, 2, Y + 0.5, z + 3.5, 10);
        test.cam("apparatus_vertical_and_sides", l -> {
        }, 7.5, Y + 2.8, z + 6.5, 6.5, Y + 0.5, z + 3.5, 10);
        test.cam("apparatus_equipment_mode", l -> stands(l, z), 14.5, Y + 2.0, z + 8.5, 12.5, Y + 0.6, z + 3.5, 80);

        BlockPos stripper = new BlockPos(12, Y, z + 3);
        test.gui("gui_apparatus_collector_equipment", l -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) l.getBlockEntity(stripper.north());
            int items = 0;
            for (int i = 0; i < chest.getContainerSize(); ++i) {
                items += chest.getItem(i).getCount();
            }
            test.report.add((items == 2 ? "PASS" : "FAIL") + ": equipment mode moved " + items + " of 2 armour pieces into the chest");
            open(l, stripper);
        }, mc -> {
        }, 12.5, Y + 0.5, z + 5.5, 20);
        BlockPos plain = new BlockPos(0, Y, z + 3);
        test.gui("gui_apparatus_collector", l -> open(l, plain), mc -> {
        }, 0.5, Y + 0.5, z + 5.5, 20);
        test.step(new LegacyAutotest.Step("hotbar_apparatus", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            ItemBlockApparatus item = (ItemBlockApparatus) TEApparatus.COLLECTOR_ITEM.get();
            for (int level = 0; level <= 4; ++level) {
                inv.setItem(level, item.create(level, false));
            }
            inv.selected = 2;
        }, mc -> {
        }, 5, Y + 2, z + 9.5, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test) {

            for (String page : new String[]{"apparatus_collector", "apparatus_collector/mechanics", "apparatus_collector/port", "apparatus_collector/finished", "apparatus_collector/levels"}) {
                test.gui("gui_emi_" + page.replace('/', '_') + "_info", l -> {
                }, mc -> {
                    var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/" + page));
                    if (recipe != null) {
                        dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                    } else {
                        test.report.add("FAIL: no EMI page /info/" + page);
                    }
                }, 6, Y + 2, 21, 15);
            }
            test.gui("gui_emi_apparatus_collector_recipe", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TEApparatus.COLLECTOR.get())), 6, Y + 2, 21, 15);
            test.step(new LegacyAutotest.Step("emi_apparatus_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, 21, 180, 30, 5, false));
        }

    }

}
