package cofh.gametest.client;

import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler.FluidAction;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.block.storage.ItemBlockCache;
import cofh.thermalexpansion.block.storage.ItemBlockStrongbox;
import cofh.thermalexpansion.block.storage.ItemBlockTank;
import cofh.thermalexpansion.block.storage.TileCache;
import cofh.thermalexpansion.block.storage.TileStrongbox;
import cofh.thermalexpansion.block.storage.TileTank;
import cofh.thermalexpansion.init.TEStorage;
import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemCapacitor;
import cofh.thermalexpansion.item.ItemLegacyMulti;
import cofh.thermalexpansion.item.ItemReservoir;
import cofh.thermalexpansion.item.ItemSatchel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_HORIZONTAL;

/**
 * Thermal Expansion 1.12 storage: Portable Tanks (empty, part-filled with water, lava and a modded fluid, locked,
 * auto-output, creative), Caches with items, Strongboxes (one open), the tank, cache, strongbox, satchel and satchel
 * filter screens, the tools in the hotbar, and (with EMI) the information pages.
 */
public class LegacyAutotestStorage implements LegacyAutotest.Section {

    static Fluid fluid(String id) {

        Fluid fluid = Registry.FLUID.get(new ResourceLocation(id));
        return fluid == Fluids.EMPTY ? Fluids.WATER : fluid;
    }

    static TileTank tank(ServerLevel level, int x, int z, int tier, boolean creative, Fluid fluid, double fill) {

        BlockPos pos = new BlockPos(x, Y, z);
        level.setBlock(pos, TEStorage.TANK.get().defaultBlockState(), 3);
        TileTank tank = (TileTank) level.getBlockEntity(pos);
        tank.setTier(tier, false);
        if (fluid != Fluids.EMPTY && fill > 0) {
            tank.getTank().fill(new FluidStack(fluid, (int) (tank.getTank().getCapacity() * fill)), FluidAction.EXECUTE);
        }
        if (creative) {
            tank.setTier(4, true);
        }
        return tank;
    }

    static TileCache cache(ServerLevel level, int x, int z, int tier, boolean creative, ItemStack item, double fill) {

        BlockPos pos = new BlockPos(x, Y, z);
        level.setBlock(pos, TEStorage.CACHE.get().defaultBlockState().setValue(FACING_HORIZONTAL, Direction.SOUTH), 3);
        TileCache cache = (TileCache) level.getBlockEntity(pos);
        cache.setTier(tier, creative);
        if (!item.isEmpty()) {
            if (creative) {
                cache.insertItem(item, false);
            } else {
                cache.getHandler().setItem(item, Math.max(1, (int) (cache.getCapacity() * fill)));
            }
        }
        return cache;
    }

    static TileStrongbox strongbox(ServerLevel level, int x, int z, int tier, boolean creative) {

        BlockPos pos = new BlockPos(x, Y, z);
        level.setBlock(pos, TEStorage.STRONGBOX.get().defaultBlockState().setValue(FACING_HORIZONTAL, Direction.SOUTH), 3);
        TileStrongbox box = (TileStrongbox) level.getBlockEntity(pos);
        box.setTier(tier, creative);
        return box;
    }

    @Override
    public void build(ServerLevel level, int z) {

        Fluid[] fluids = {Fluids.WATER, Fluids.LAVA, fluid("thermal:redstone"), fluid("thermal:glowstone"), fluid("thermal:ender")};
        for (int tier = 0; tier <= 4; tier++) {
            tank(level, tier * 2, z + 2, tier, false, fluids[tier], 0.25 + 0.15 * tier);
        }
        tank(level, 10, z + 2, 4, true, Fluids.WATER, 1);
        TileTank locked = tank(level, 12, z + 2, 2, false, Fluids.LAVA, 0.1);
        locked.setLocked(true);
        locked.setTransferOut(true);
        tank(level, 14, z + 2, 0, false, Fluids.EMPTY, 0);

        ItemStack[] items = {new ItemStack(Items.COBBLESTONE), new ItemStack(Items.DIAMOND), new ItemStack(Items.OAK_LOG), new ItemStack(Items.REDSTONE), new ItemStack(Items.ENDER_PEARL)};
        for (int tier = 0; tier <= 4; tier++) {
            cache(level, tier * 2, z + 5, tier, false, items[tier], 0.2 * (tier + 1));
        }
        cache(level, 10, z + 5, 4, true, new ItemStack(Items.GOLDEN_APPLE), 1);
        cache(level, 12, z + 5, 1, false, new ItemStack(Items.IRON_SWORD), 0.0).setLocked(true);
        cache(level, 14, z + 5, 0, false, ItemStack.EMPTY, 0);

        for (int tier = 0; tier <= 4; tier++) {
            TileStrongbox box = strongbox(level, tier * 2, z + 8, tier, false);
            box.getContainer().setItem(0, new ItemStack(Items.GOLD_INGOT, 32));
        }
        strongbox(level, 10, z + 8, 4, true);
        TileStrongbox open = strongbox(level, 12, z + 8, 2, false);
        level.blockEvent(open.getBlockPos(), open.getBlockState().getBlock(), 1, 1);
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("storage_overview", l -> {
        }, 7, Y + 5, z + 13, 7, Y, z + 5, 60);
        test.cam("storage_tanks", l -> {
        }, 5, Y + 2, z + 5.5, 5, Y + 0.5, z + 2, 15);
        test.cam("storage_tanks_creative_locked_empty", l -> {
        }, 12, Y + 2, z + 5.5, 12, Y + 0.5, z + 2, 10);
        test.cam("storage_caches", l -> {
        }, 5, Y + 1.8, z + 8.5, 5, Y + 0.5, z + 5, 15);
        test.cam("storage_caches_creative_locked_empty", l -> {
        }, 12, Y + 1.8, z + 8.5, 12, Y + 0.5, z + 5, 10);
        test.cam("storage_strongboxes", l -> {
            TileStrongbox open = (TileStrongbox) l.getBlockEntity(new BlockPos(12, Y, z + 8));
            l.blockEvent(open.getBlockPos(), open.getBlockState().getBlock(), 1, 1);
        }, 6.5, Y + 3.2, z + 14.5, 6.5, Y + 0.3, z + 8.5, 20);
        test.gui("gui_tank", l -> {
            BlockPos pos = new BlockPos(6, Y, z + 2);
            MenuHelper.openScreen(serverPlayer(l), (TileTank) l.getBlockEntity(pos), pos);
        }, mc -> {
        }, 6.5, Y + 0.5, z + 5.5, 20);
        test.gui("gui_cache", l -> {
            BlockPos pos = new BlockPos(4, Y, z + 5);
            serverPlayer(l).closeContainer();
            MenuHelper.openScreen(serverPlayer(l), (TileCache) l.getBlockEntity(pos), pos);
        }, mc -> {
        }, 4.5, Y + 0.5, z + 7.5, 20);
        test.gui("gui_strongbox_reinforced", l -> {
            BlockPos pos = new BlockPos(4, Y, z + 8);
            serverPlayer(l).closeContainer();
            MenuHelper.openScreen(serverPlayer(l), (TileStrongbox) l.getBlockEntity(pos), pos);
        }, mc -> {
        }, 4.5, Y + 0.5, z + 10.5, 20);
        test.gui("gui_strongbox_resonant", l -> {
            BlockPos pos = new BlockPos(8, Y, z + 8);
            serverPlayer(l).closeContainer();
            MenuHelper.openScreen(serverPlayer(l), (TileStrongbox) l.getBlockEntity(pos), pos);
        }, mc -> {
        }, 8.5, Y + 0.5, z + 10.5, 20);
        test.step(new LegacyAutotest.Step("hotbar_storage_items", l -> {
            ServerPlayer player = serverPlayer(l);
            player.closeContainer();
            var inv = player.getInventory();
            ItemCapacitor capacitor = (ItemCapacitor) TEStorageItems.CAPACITOR.get();
            ItemReservoir reservoir = (ItemReservoir) TEStorageItems.RESERVOIR.get();
            ItemSatchel satchel = (ItemSatchel) TEStorageItems.SATCHEL.get();
            ItemStack cap = capacitor.create(2, false, true);
            capacitor.setActiveState(cap, true);
            inv.setItem(0, capacitor.create(0, false, false));
            inv.setItem(1, cap);
            inv.setItem(2, capacitor.create(4, true, true));
            ItemStack res = reservoir.create(3, false, new FluidStack(Fluids.LAVA, 30000));
            ItemLegacyMulti.setColor(res, 0x3355FF, 0);
            inv.setItem(3, res);
            inv.setItem(4, reservoir.create(1, false, new FluidStack(Fluids.WATER, 10000)));
            ItemStack sat = satchel.create(4, false);
            ItemLegacyMulti.setColor(sat, 0xCC2222, 0);
            ItemLegacyMulti.setColor(sat, 0x22CC22, 1);
            inv.setItem(5, sat);
            inv.setItem(6, satchel.createVoid());
            inv.setItem(7, ((ItemBlockTank) TEStorage.TANK_ITEM.get()).create(3, false, new FluidStack(Fluids.WATER, 100000)));
            inv.setItem(8, ((ItemBlockStrongbox) TEStorage.STRONGBOX_ITEM.get()).create(4, false));
            inv.setItem(9, ((ItemBlockCache) TEStorage.CACHE_ITEM.get()).create(2, false));
            inv.selected = 1;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(1));
        }, mc -> {
        }, 7, Y + 2, z + 13, 180, 30, 15, true));
        test.gui("gui_satchel_resonant", l -> {
            ServerPlayer player = serverPlayer(l);
            player.getInventory().selected = 5;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(5));
            ItemStack stack = player.getMainHandItem();
            ItemSatchel.openSatchel(player, stack);
        }, mc -> {
        }, 7, Y + 2, z + 13, 20);
        test.gui("gui_satchel_filter", l -> {
            ServerPlayer player = serverPlayer(l);
            player.closeContainer();
            ItemStack stack = player.getMainHandItem();
            ItemSatchel.openFilter(player, stack);
        }, mc -> {
        }, 7, Y + 2, z + 13, 20);
        test.gui("gui_satchel_basic", l -> {
            ServerPlayer player = serverPlayer(l);
            player.closeContainer();
            player.setItemInHand(InteractionHand.MAIN_HAND, ((ItemSatchel) TEStorageItems.SATCHEL.get()).create(0, false));
            ItemSatchel.openSatchel(player, player.getMainHandItem());
        }, mc -> {
        }, 7, Y + 2, z + 13, 20);
        test.step(new LegacyAutotest.Step("storage_close", l -> serverPlayer(l).closeContainer(), mc -> mc.setScreen(null), 7, Y + 2, z + 13, 180, 30, 5, false));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test, z);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test, int z) {

            for (String page : new String[]{"tank", "tank_upgrades", "tank_levels", "cache", "cache_levels", "strongbox", "strongbox_levels", "capacitor", "capacitor_levels", "reservoir", "reservoir_levels", "satchel", "satchel_upgrades", "satchel_levels"}) {
                test.gui("gui_emi_" + page + "_info", l -> {
                }, mc -> {
                    var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/" + page));
                    if (recipe != null) {
                        dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                    } else {
                        test.report.add("FAIL: no EMI " + page + " information page");
                    }
                }, 7, Y + 2, z + 13, 15);
            }
            test.gui("gui_emi_capacitor_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(((ItemCapacitor) TEStorageItems.CAPACITOR.get()).create(3, false))), 7, Y + 2, z + 13, 15);
            test.gui("gui_emi_satchel_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(((ItemSatchel) TEStorageItems.SATCHEL.get()).createVoid())), 7, Y + 2, z + 13, 15);
            test.gui("gui_emi_tank_recipes", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(((ItemBlockTank) TEStorage.TANK_ITEM.get()).create(2, false))), 7, Y + 2, z + 13, 15);
            test.gui("gui_emi_reservoir_uses", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayUses(dev.emi.emi.api.stack.EmiStack.of(((ItemReservoir) TEStorageItems.RESERVOIR.get()).create(0, false))), 7, Y + 2, z + 13, 15);
            test.step(new LegacyAutotest.Step("storage_emi_done", l -> {
            }, mc -> mc.setScreen(null), 7, Y + 2, z + 13, 180, 30, 5, false));
        }

    }

}
