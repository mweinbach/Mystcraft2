package cofh.gametest.client;

import cofh.thermalexpansion.block.plate.BlockPlate;
import cofh.thermalexpansion.block.plate.TilePlateBase;
import cofh.thermalexpansion.block.plate.TilePlateExcursion;
import cofh.thermalexpansion.block.plate.TilePlateSignal;
import cofh.thermalexpansion.block.plate.TilePlateTeleporter;
import cofh.thermalexpansion.block.sponge.BlockSponge;
import cofh.thermalexpansion.block.sponge.ItemBlockSponge;
import cofh.thermalexpansion.init.TE1710Plates;
import cofh.thermalexpansion.init.TE1710Sponges;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.helpers.MenuHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;

/**
 * Thermal Expansion 1.7.10 Sponges (dry, soaked, and one soaking up a pool) and Plates (every type on the floor and
 * on a wall, a Redstone Plate lighting a lamp, an Excursion Plate's beam carrying a sheep, linked Teleport Plates),
 * the plate screens, and (with EMI) the plate and sponge information pages.
 */
public class LegacyAutotest1710Plates implements LegacyAutotest.Section {

    static BlockPos at(int x, int y, int z) {

        return new BlockPos(x, Y + y, z);
    }

    @SuppressWarnings ("unchecked")
    static <T extends TilePlateBase> T plate(ServerLevel level, BlockPos pos, BlockPlate.Type type, Direction alignment, int direction) {

        level.setBlock(pos, TE1710Plates.PLATES.get(type).get().defaultBlockState().setValue(BlockPlate.FACING, alignment), 3);
        T tile = (T) level.getBlockEntity(pos);
        if (direction >= 0) {
            tile.setFacing(direction);
        }
        return tile;
    }

    static void sponge(ServerLevel level, BlockPos pos, Block block, boolean soaked) {

        level.setBlock(pos, block.defaultBlockState().setValue(BlockSponge.SOAKED, soaked), 3);
    }

    @Override
    public void build(ServerLevel level, int z) {

        // Sponges: dry and soaked of each kind, then a 5x5 pool with a Plain Sponge in the middle.
        sponge(level, at(0, 0, z + 1), TE1710Sponges.SPONGE_BASIC.get(), false);
        sponge(level, at(1, 0, z + 1), TE1710Sponges.SPONGE_BASIC.get(), true);
        sponge(level, at(2, 0, z + 1), TE1710Sponges.SPONGE_MAGMATIC.get(), false);
        sponge(level, at(3, 0, z + 1), TE1710Sponges.SPONGE_MAGMATIC.get(), true);
        sponge(level, at(4, 0, z + 1), TE1710Sponges.SPONGE_CREATIVE.get(), false);
        for (int x = -1; x <= 5; x++) {
            for (int dz = 3; dz <= 9; dz++) {
                boolean edge = x == -1 || x == 5 || dz == 3 || dz == 9;
                level.setBlock(at(x, 0, z + dz), edge ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
            }
        }
        BlockPos pool = at(2, 1, z + 6);
        ItemStack dry = new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get());
        level.setBlock(pool, TE1710Sponges.SPONGE_BASIC.get().defaultBlockState(), 3);
        TE1710Sponges.SPONGE_BASIC.get().setPlacedBy(level, pool, level.getBlockState(pool), null, dry);

        // Plates on the floor, pointing north (the powered ones are round), and on a wall facing south.
        int x = 8;
        for (BlockPlate.Type type : BlockPlate.Type.values()) {
            plate(level, at(x, 0, z + 2), type, Direction.DOWN, 2);
            x += 2;
        }
        for (int wx = 7; wx <= 21; wx++) {
            level.setBlock(at(wx, 0, z + 5), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(at(wx, 1, z + 5), Blocks.STONE_BRICKS.defaultBlockState(), 2);
        }
        int[] dirs = {2, 3, 4, 5, 1, 0};
        for (int i = 0; i < dirs.length; i++) {
            plate(level, at(8 + i * 2, 1, z + 6), BlockPlate.Type.IMPULSE, Direction.NORTH, dirs[i]);
        }
        plate(level, at(20, 1, z + 6), BlockPlate.Type.TELEPORT, Direction.NORTH, -1);
        plate(level, at(20, 0, z + 6), BlockPlate.Type.SIGNAL, Direction.NORTH, 1);

        // A Redstone Plate with an armour stand on it lights a lamp next to its signal (1 block north).
        TilePlateSignal signal = plate(level, at(24, 0, z + 3), BlockPlate.Type.SIGNAL, Direction.DOWN, 2);
        signal.distance = 0;
        level.setBlock(at(25, 0, z + 2), Blocks.REDSTONE_LAMP.defaultBlockState(), 3);
        ArmorStand stand = EntityType.ARMOR_STAND.create(level);
        stand.moveTo(24.5, Y + 0.05, z + 3.5, 0, 0);
        level.addFreshEntity(stand);

        // An Excursion Plate's beam carrying a sheep up to a ceiling.
        TilePlateExcursion excursion = plate(level, at(28, 0, z + 3), BlockPlate.Type.EXCURSION, Direction.DOWN, -1);
        excursion.distance = 4;
        excursion.getEnergyStorage().setEnergyStored(TilePlateExcursion.CAPACITY);
        level.setBlock(at(28, 6, z + 3), Blocks.GLASS.defaultBlockState(), 2);
        Sheep sheep = EntityType.SHEEP.create(level);
        sheep.moveTo(28.5, Y + 1.2, z + 3.5, 0, 0);
        sheep.setNoAi(true);
        level.addFreshEntity(sheep);

        // Two linked Teleport Plates.
        TilePlateTeleporter a = plate(level, at(32, 0, z + 3), BlockPlate.Type.TELEPORT, Direction.DOWN, -1);
        TilePlateTeleporter b = plate(level, at(34, 0, z + 3), BlockPlate.Type.TELEPORT, Direction.DOWN, -1);
        b.assignFrequency("Autotest Arrival");
        a.assignFrequency("Autotest Departure");
        a.setDestination(b.getFrequency());
        a.getEnergyStorage().setEnergyStored(TilePlateTeleporter.CAPACITY);
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("p1710_sponges", l -> {
        }, 2, Y + 4.5, z + 12, 2, Y, z + 4, 40);
        test.cam("p1710_plates_floor", l -> {
        }, 14, Y + 2.5, z + 4.5, 14, Y, z + 1.5, 20);
        test.cam("p1710_plates_wall", l -> {
        }, 14, Y + 2, z + 10, 14, Y + 1, z + 6, 20);
        test.cam("p1710_plates_close", l -> {
        }, 11, Y + 1.6, z + 4.2, 11, Y, z + 2, 20);
        test.cam("p1710_plates_in_use", l -> {
        }, 29, Y + 3.5, z + 10, 29, Y + 1.5, z + 3, 60);
        for (BlockPlate.Type type : BlockPlate.Type.values()) {
            if (type == BlockPlate.Type.FRAME) {
                continue;
            }
            BlockPos pos = type == BlockPlate.Type.TELEPORT ? at(32, 0, z + 3) : at(8 + type.ordinal() * 2, 0, z + 2);
            test.gui("gui_p1710_plate_" + type.id(), l -> MenuHelper.openScreen(serverPlayer(l), (TilePlateBase) l.getBlockEntity(pos), pos), mc -> {
            }, pos.getX() + 0.5, Y + 1, pos.getZ() + 3.5, 20);
        }
        test.step(new LegacyAutotest.Step("p1710_hotbar", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            int i = 0;
            for (BlockPlate.Type type : BlockPlate.Type.values()) {
                inv.setItem(i++, new ItemStack(TE1710Plates.PLATE_ITEMS.get(type).get()));
            }
            inv.setItem(7, new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()));
            inv.setItem(8, ItemBlockSponge.withFluid(new ItemStack(TE1710Sponges.SPONGE_MAGMATIC_ITEM.get()), new FluidStack(Fluids.LAVA, 9000)));
            inv.selected = 1;
        }, mc -> {
        }, 14, Y + 2, z + 8, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test);
        }
    }

    static final class EmiSteps {

        static void add(LegacyAutotest test) {

            for (String page : new String[]{"sponge", "plate_teleport"}) {
                test.gui("gui_emi_p1710_" + page, l -> {
                }, mc -> {
                    var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new net.minecraft.resources.ResourceLocation("thermalexpansion", "/info/" + page));
                    if (recipe != null) {
                        dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                    } else {
                        test.report.add("FAIL: no EMI page " + page);
                    }
                }, 6, Y + 2, 11, 15);
            }
            test.gui("gui_emi_p1710_plate_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TE1710Plates.PLATE_ITEMS.get(BlockPlate.Type.TELEPORT).get())), 6, Y + 2, 11, 15);
            test.gui("gui_emi_p1710_signal_bottler", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TE1710Plates.PLATE_ITEMS.get(BlockPlate.Type.SIGNAL).get())), 6, Y + 2, 11, 15);
            test.step(new LegacyAutotest.Step("emi_p1710_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, 11, 180, 30, 5, false));
        }

    }

}
