package cofh.gametest.client;

import cofh.lib.api.control.IRedstoneControllable.ControlMode;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.RegistryObject;
import cofh.thermalexpansion.block.device.TileDeviceBase;
import cofh.thermalexpansion.block.device.TileFluidBuffer;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.block.device.TileItemBuffer;
import cofh.thermalexpansion.block.device.TileLexicon;
import cofh.thermalexpansion.block.device.TileMobCatcher;
import cofh.thermalexpansion.entity.projectile.EntityFlorb;
import cofh.thermalexpansion.entity.projectile.EntityMorb;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.item.ItemFlorb;
import cofh.thermalexpansion.item.ItemMorb;
import cofh.thermalfoundation.gui.container.ContainerLexiconStudy;
import cofh.thermalfoundation.gui.container.ContainerLexiconTransmute;
import cofh.thermalfoundation.init.TFLexicon;
import cofh.thermalfoundation.item.tome.ItemTomeLexicon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static cofh.gametest.client.LegacyAutotest.serverPlayer;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_HORIZONTAL;

/**
 * The Thermal Expansion 1.12 devices (active and stopped, and with varied side configurations), every device screen,
 * the Item Allocator's filter, the Forge Lexicon's screens, Florbs, Morbs and the tome in the hotbar, a thrown Florb
 * and Morb in flight and a Florb's placed water, and (with EMI) the Factorizer, Coolant and information pages.
 */
public class LegacyAutotestDevices implements LegacyAutotest.Section {

    static final int Y = LegacyAutotest.Y;

    static TileDeviceBase device(ServerLevel level, int x, int z, Block block) {

        BlockPos pos = new BlockPos(x, Y, z);
        level.setBlock(pos, block.defaultBlockState().setValue(FACING_HORIZONTAL, Direction.SOUTH), 3);
        return (TileDeviceBase) level.getBlockEntity(pos);
    }

    @Override
    public void build(ServerLevel level, int z) {

        List<RegistryObject<Block>> devices = TEDevices.devices();
        for (int i = 0; i < devices.size(); i++) {
            TileDeviceBase active = device(level, i * 2, z + 3, devices.get(i).get());
            TileDeviceBase stopped = device(level, 26 + i * 2, z + 3, devices.get(i).get());
            stopped.redstoneControl().setControl(0, ControlMode.HIGH);
            if (active instanceof TileHeatSink sink) {
                sink.getCoolantTank().fill(new FluidStack(Fluids.WATER, 4000), cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE);
            }
            if (active instanceof TileFluidBuffer buffer) {
                buffer.getBufferTank(0).fill(new FluidStack(Fluids.WATER, 6000), cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE);
                buffer.getBufferTank(1).fill(new FluidStack(Fluids.LAVA, 3000), cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE);
                buffer.setLocked(0, true);
            }
            if (active instanceof TileItemBuffer buffer) {
                buffer.getBufferSlot(0).setItemStack(new ItemStack(Items.IRON_INGOT, 32));
                buffer.getBufferSlot(4).setItemStack(new ItemStack(Items.REDSTONE, 12));
            }
            if (active instanceof TileLexicon lexicon) {
                lexicon.getArray().getSlot(0).setItemStack(new ItemStack(Items.IRON_ORE));
                lexicon.getArray().getSlot(4).setItemStack(new ItemStack(Items.COPPER_ORE));
                lexicon.updatePreferredStacks();
                lexicon.getItemInv().getSlot(0).setItemStack(new ItemStack(Items.DEEPSLATE_IRON_ORE, 8));
            }
            if (active instanceof TileMobCatcher catcher) {
                catcher.getItemInv().getSlot(0).setItemStack(new ItemStack(TEDevices.MORB.get(), 6));
                catcher.getItemInv().getSlot(1).setItemStack(ItemMorb.setTag(new ItemStack(TEDevices.MORB.get()), "minecraft:sheep", true));
            }
        }
        // Side configurations seen from the south-east: input (blue) top, output (orange) east, open south, omni west.
        BlockPos mixedPos = new BlockPos(14, Y, z + 4);
        level.setBlock(mixedPos, TEDevices.ITEM_BUFFER.get().defaultBlockState(), 3);
        TileDeviceBase mixed = (TileDeviceBase) level.getBlockEntity(mixedPos);
        mixed.reconfigControl().setSideConfig(Direction.UP, SideConfig.SIDE_INPUT);
        mixed.reconfigControl().setSideConfig(Direction.EAST, SideConfig.SIDE_OUTPUT);
        mixed.reconfigControl().setSideConfig(Direction.SOUTH, SideConfig.SIDE_ACCESSIBLE);
        mixed.reconfigControl().setSideConfig(Direction.WEST, SideConfig.SIDE_BOTH);
        // A Florb's water, placed by an impact on the floor inside a glass ring.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    level.setBlock(new BlockPos(18 + dx, Y, z + 4 + dz), Blocks.GLASS.defaultBlockState(), 3);
                }
            }
        }
        BlockPos floor = new BlockPos(18, Y - 1, z + 4);
        EntityFlorb florb = new EntityFlorb(level, 18.5, Y + 3, z + 4.5, ItemFlorb.setTag(new ItemStack(TEDevices.FLORB.get()), Fluids.WATER));
        level.addFreshEntity(florb);
        florb.impact(new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
    }

    /** A Florb and a Morb hanging in the air in front of the camera (no gravity, no motion). */
    static void throwables(ServerLevel level, int z) {

        EntityFlorb florb = new EntityFlorb(level, 19.6, Y + 1.4, z + 6.5, ItemFlorb.setTag(new ItemStack(TEDevices.FLORB_MAGMATIC.get()), Fluids.LAVA));
        florb.setNoGravity(true);
        florb.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(florb);
        CompoundTag pig = new CompoundTag();
        pig.putString("id", "minecraft:pig");
        EntityMorb morb = new EntityMorb(level, 20.4, Y + 1.4, z + 6.5, (byte) 0, pig);
        morb.setNoGravity(true);
        morb.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(morb);
    }

    static void open(ServerLevel level, BlockPos pos) {

        cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(level), (TileDeviceBase) level.getBlockEntity(pos), pos);
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("devices_overview", l -> {
        }, 5, Y + 3.5, z + 12, 5, Y, z + 4.5, 60);
        test.cam("devices_close_active", l -> {
        }, 3, Y + 1.2, z + 6.5, 3, Y + 0.5, z + 3, 10);
        test.cam("devices_close_active_right", l -> {
        }, 8, Y + 1.2, z + 6.5, 8, Y + 0.5, z + 3, 10);
        test.cam("devices_close_stopped", l -> {
        }, 31, Y + 1.5, z + 7.5, 31, Y + 0.5, z + 3, 10);
        test.cam("devices_side_config", l -> {
        }, 16.5, Y + 2.2, z + 6.5, 14.5, Y + 0.5, z + 4.5, 10);
        test.cam("florb_water_and_throwables", l -> throwables(l, z), 19.5, Y + 2.2, z + 9.0, 19, Y + 0.6, z + 4.5, 20);

        String[] types = {"heat_sink", "item_buffer", "fluid_buffer", "lexicon", "factorizer", "mob_catcher"};
        for (int i = 0; i < types.length; i++) {
            BlockPos pos = new BlockPos(i * 2, Y, z + 3);
            test.gui("gui_device_" + types[i], l -> open(l, pos), mc -> {
            }, i * 2 + 0.5, Y + 0.5, z + 5.5, 20);
        }
        BlockPos buffer = new BlockPos(2, Y, z + 3);
        test.gui("gui_device_item_buffer_filter", l -> ((TileItemBuffer) l.getBlockEntity(buffer)).openFilterGui(serverPlayer(l)), mc -> {
        }, 2.5, Y + 0.5, z + 5.5, 20);
        test.gui("gui_tome_lexicon_study", l -> cofh.lib.util.helpers.MenuHelper.openScreen(serverPlayer(l), new SimpleMenuProvider((id, inv, p) -> new ContainerLexiconStudy(id, inv), Component.translatable("gui.thermalfoundation.lexicon.study"))), mc -> {
        }, 2.5, Y + 0.5, z + 8.5, 20);
        test.gui("gui_tome_lexicon_transmute", l -> {
            var player = serverPlayer(l);
            player.getInventory().setItem(0, new ItemStack(Items.DEEPSLATE_IRON_ORE, 12));
            cofh.lib.util.helpers.MenuHelper.openScreen(player, new SimpleMenuProvider((id, inv, p) -> {
                ContainerLexiconTransmute menu = new ContainerLexiconTransmute(id, inv);
                menu.lexiconInv.setItem(0, new ItemStack(Items.DEEPSLATE_IRON_ORE, 12));
                return menu;
            }, Component.translatable("gui.thermalfoundation.lexicon.transmute")));
        }, mc -> {
        }, 2.5, Y + 0.5, z + 8.5, 20);
        test.step(new LegacyAutotest.Step("hotbar_devices_florbs_morbs", l -> {
            serverPlayer(l).closeContainer();
            var inv = serverPlayer(l).getInventory();
            inv.setItem(0, new ItemStack(TEDevices.FACTORIZER.get()));
            inv.setItem(1, new ItemStack(TEDevices.FRAME_DEVICE.get()));
            inv.setItem(2, new ItemStack(TEDevices.FLORB.get()));
            inv.setItem(3, ItemFlorb.setTag(new ItemStack(TEDevices.FLORB.get()), Fluids.WATER));
            inv.setItem(4, ItemFlorb.setTag(new ItemStack(TEDevices.FLORB_MAGMATIC.get()), Fluids.LAVA));
            inv.setItem(5, new ItemStack(TEDevices.MORB.get()));
            inv.setItem(6, ItemMorb.setTag(new ItemStack(TEDevices.MORB.get()), "minecraft:creeper", true));
            inv.setItem(7, new ItemStack(TEDevices.MORB_REUSABLE.get()));
            ItemStack tome = new ItemStack(TFLexicon.TOME_LEXICON.get());
            ((ItemTomeLexicon) tome.getItem()).setMode(tome, 1);
            inv.setItem(8, tome);
            inv.selected = 3;
        }, mc -> {
        }, 5, Y + 2, z + 12, 180, 30, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test) {

            test.gui("gui_emi_factorizer", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipeCategory(cofh.thermalexpansion.compat.emi.TEDevicesEmiPlugin.split), 6, Y + 2, 21, 15);
            test.gui("gui_emi_factorizer_combine", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipeCategory(cofh.thermalexpansion.compat.emi.TEDevicesEmiPlugin.combine), 6, Y + 2, 21, 15);
            test.gui("gui_emi_coolant", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayUses(dev.emi.emi.api.stack.EmiStack.of(TEDevices.HEAT_SINK.get())), 6, Y + 2, 21, 15);
            test.gui("gui_emi_device_info", l -> {
            }, mc -> {
                var recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermalexpansion", "/info/device_item_buffer"));
                if (recipe != null) {
                    dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                } else {
                    test.report.add("FAIL: no EMI Item Allocator information page");
                }
            }, 6, Y + 2, 21, 15);
            test.gui("gui_emi_florb_fills", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayUses(dev.emi.emi.api.stack.EmiStack.of(TEDevices.FLORB.get())), 6, Y + 2, 21, 15);
            test.gui("gui_emi_device_recipe", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TEDevices.MOB_CATCHER.get())), 6, Y + 2, 21, 15);
            test.step(new LegacyAutotest.Step("emi_devices_done", l -> {
            }, mc -> mc.setScreen(null), 6, Y + 2, 21, 180, 30, 5, false));
        }

    }

}
