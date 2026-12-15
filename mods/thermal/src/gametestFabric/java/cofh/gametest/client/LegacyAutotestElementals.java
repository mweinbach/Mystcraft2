package cofh.gametest.client;

import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermalfoundation.fluid.AerotheumFluid;
import cofh.thermalfoundation.fluid.ElementalFluid;
import cofh.thermalfoundation.init.TFElementals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;

/**
 * Thermal Foundation 1.12's elemental fluids: per fluid (x = 7i) a two-deep pool of source blocks (Aerotheum under a
 * glass lid, so it cannot float away), a source on the floor spreading into flowing fluid, a windowed Hardened
 * Fluiduct carrying it and a Fluid Cell holding it; views from inside each pool (fog), the buckets and dusts in the
 * hotbar and (with EMI) an information page and the recipes that make and use them.
 */
public class LegacyAutotestElementals implements LegacyAutotest.Section {

    static Block ring(ElementalFluid fluid) {

        // Mana turns glass to sand, Petrotheum breaks stone bricks: each pool gets a wall it leaves alone.
        return fluid == TFElementals.MANA ? Blocks.POLISHED_ANDESITE : Blocks.GLASS;
    }

    static void set(ServerLevel level, int x, int y, int z, Block block) {

        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 3);
    }

    @Override
    public void build(ServerLevel level, int z) {

        // The scene is at y 200, above 1.12's default Aerotheum ceiling (120).
        AerotheumFluid.maxHeight = 300;
        for (int i = 0; i < TFElementals.FLUIDS.size(); i++) {
            ElementalFluid fluid = TFElementals.FLUIDS.get(i);
            int x0 = i * 7;
            Block wall = ring(fluid);
            for (int x = x0; x <= x0 + 4; x++) {
                for (int dz = 0; dz <= 3; dz++) {
                    for (int y = Y; y <= Y + 1; y++) {
                        boolean inside = x > x0 && x < x0 + 4 && dz > 0 && dz < 3;
                        set(level, x, y, z + dz, inside ? fluid.fluidBlock() : wall);
                    }
                    if (fluid instanceof AerotheumFluid) {
                        set(level, x, Y + 2, z + dz, Blocks.GLASS);
                    }
                }
            }
            // Ducts and a Fluid Cell, filled once the duct grids have formed (see fill).
            for (int x = x0 + 1; x <= x0 + 3; x++) {
                set(level, x, Y, z + 4, Registry.BLOCK.get(new ResourceLocation("thermaldynamics", "fluid_duct_hardened")));
            }
            set(level, x0 + 4, Y, z + 4, Registry.BLOCK.get(new ResourceLocation("thermal", "fluid_cell")));
            // A source on the floor, spreading (Aerotheum's is placed in fill: it rises and floats away).
            if (!(fluid instanceof AerotheumFluid)) {
                set(level, x0 + 2, Y, z + 7, fluid.fluidBlock());
            }
        }
    }

    static void fill(ServerLevel level, int z) {

        // The server config loads after the scene is built and resets the ceiling to 120.
        AerotheumFluid.maxHeight = 300;
        BlockPos aero = new BlockPos(2 * 7 + 2, Y, z + 7);
        if (level.getBlockState(aero).isAir() && level.getBlockState(aero.above()).isAir()) {
            level.setBlock(aero, TFElementals.AEROTHEUM.fluidBlock().defaultBlockState(), 3);
        }
        for (int i = 0; i < TFElementals.FLUIDS.size(); i++) {
            ElementalFluid fluid = TFElementals.FLUIDS.get(i);
            int x0 = i * 7;
            if (level.getBlockEntity(new BlockPos(x0 + 2, Y, z + 4)) instanceof TileGrid tile) {
                DuctUnitFluid unit = tile.getDuct(DuctToken.FLUID);
                if (unit != null && unit.getGrid() != null) {
                    unit.getGrid().myTank.fill(new FluidStack(fluid.still().get(), 3000), true);
                }
            }
            if (level.getBlockEntity(new BlockPos(x0 + 4, Y, z + 4)) instanceof AugmentableBlockEntity cell) {
                cell.getTank(0).fill(new FluidStack(fluid.still().get(), 16000), IFluidHandler.FluidAction.EXECUTE);
                cell.setChanged();
                level.sendBlockUpdated(cell.getBlockPos(), cell.getBlockState(), cell.getBlockState(), 3);
            }
        }
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("elementals_overview", l -> fill(l, z), 17, Y + 9, z + 16, 17, Y, z + 4, 80);
        String[] names = {"pyrotheum", "cryotheum", "aerotheum", "petrotheum", "mana"};
        for (int i = 0; i < names.length; i++) {
            int x0 = i * 7;
            test.cam("elementals_" + names[i], l -> {
            }, x0 + 2.5, Y + 3.2, z + 11.5, x0 + 2.5, Y + 0.5, z + 3.5, 15);
        }
        test.cam("elementals_aerotheum_column", l -> {
        }, 2 * 7 + 6.5, Y + 3, z + 15, 2 * 7 + 2.5, Y + 9, z + 7.5, 60);
        test.cam("elementals_ducts_and_cells", l -> fill(l, z), 17, Y + 2.2, z + 7.5, 17, Y + 0.3, z + 4.5, 20);
        for (int i : new int[]{0, 1, 3, 4}) {
            int x0 = i * 7;
            test.cam("elementals_inside_" + names[i], l -> {
            }, x0 + 2.5, Y + 1.35, z + 1.2, x0 + 2.5, Y + 1.0, z + 3.5, 15);
        }
        test.step(new LegacyAutotest.Step("hotbar_elementals", l -> {
            var inv = serverPlayer(l).getInventory();
            for (int i = 0; i < TFElementals.FLUIDS.size(); i++) {
                inv.setItem(i, new ItemStack(TFElementals.FLUIDS.get(i).bucket().get()));
            }
            inv.setItem(5, new ItemStack(TFElementals.DUST_PYROTHEUM.get()));
            inv.setItem(6, new ItemStack(TFElementals.DUST_CRYOTHEUM.get()));
            inv.setItem(7, new ItemStack(TFElementals.DUST_AEROTHEUM.get()));
            inv.setItem(8, new ItemStack(TFElementals.DUST_PETROTHEUM.get()));
            inv.selected = 0;
        }, mc -> {
        }, 17, Y + 3, z + 14, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test) {

            test.gui("gui_emi_pyrotheum_info", l -> {
            }, mc -> {
                var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalfoundation", "/info/pyrotheum"));
                if (recipe != null) {
                    dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                } else {
                    test.report.add("FAIL: no EMI Pyrotheum information page");
                }
            }, 6, Y + 2, 11, 15);
            test.gui("gui_emi_cryotheum_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TFElementals.CRYOTHEUM.still().get())), 6, Y + 2, 11, 15);
            test.gui("gui_emi_cryotheum_uses", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayUses(dev.emi.emi.api.stack.EmiStack.of(TFElementals.CRYOTHEUM.still().get())), 6, Y + 2, 11, 15);
            test.gui("gui_emi_pyrotheum_dust_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TFElementals.DUST_PYROTHEUM.get())), 6, Y + 2, 11, 15);
            test.step(new LegacyAutotest.Step("emi_elementals_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, 11, 180, 30, 5, false));
        }

    }

}
