/*
 * Thermal Series Fabric port - development-only scenes for the Team CoFH legacy additions.
 * Not part of the production JAR (gametest source set, registered only in the thermal_gametest mod).
 */
package cofh.gametest.client;

import cofh.core.item.IAugmentableItem;
import cofh.core.item.IMultiModeItem;
import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermal.core.block.ChargedSoilBlock;
import cofh.thermal.cultivation.item.SeedBagItem;
import cofh.thermal.innovation.item.RFPumpItem;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static cofh.gametest.client.AddonShowcaseClient.DY;

/**
 * Scenes for the Team CoFH legacy additions (Rich Phyto-Soil, Harvest Scythe, Seed Bag, the Fluxbore/Fluxsaw 1.12 modes,
 * Excavation Beam, Smelting/Insight augments, Flux Pump), appended to {@link AddonShowcaseClient}'s script or run alone
 * with {@code -PshowcaseScenes=legacy}.
 */
@Environment (EnvType.CLIENT)
final class LegacyShowcase {

    private static final int BASE = 64 + DY;

    private LegacyShowcase() {

    }

    static void script(AddonShowcaseClient s) {

        richPhytosoil(s);
        harvestScythe(s);
        seedBag(s);
        toolModes(s);
        excavationBeam(s);
        toolAugments(s);
        fluxPump(s);
        s.client(mc -> {
            s.holdUse = false;
            if (mc.player.containerMenu != mc.player.inventoryMenu) {
                mc.player.closeContainer();
            }
            mc.setScreen(null);
            s.ownScreen = false;
        }, 5);
    }

    // region HELPERS
    static ItemStack thermal(String path) {

        return AddonShowcaseClient.item("thermal", path);
    }

    static Block block(String path) {

        return Registry.BLOCK.get(new ResourceLocation("thermal", path));
    }

    static ItemStack charged(ItemStack stack) {

        if (stack.getItem() instanceof IEnergyContainerItem energy) {
            energy.setEnergyStored(stack, energy.getMaxEnergyStored(stack));
        }
        return stack;
    }

    static ItemStack withAugments(ItemStack stack, String... augments) {

        List<ItemStack> list = new ArrayList<>();
        for (String augment : augments) {
            list.add(thermal(augment));
        }
        ((IAugmentableItem) stack.getItem()).setAugments(stack, list);
        return charged(stack);
    }

    static void survival(ServerLevel level, ServerPlayer player) {

        AddonShowcaseClient.reset(level);
        AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
        player.getInventory().clearContent();
        AddonShowcaseClient.equip(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    }

    static BlockState mature(Block crop) {

        return ((CropBlock) crop).getStateForAge(((CropBlock) crop).getMaxAge());
    }
    // endregion

    // region RICH PHYTO-SOIL
    private static void richPhytosoil(AddonShowcaseClient s) {

        s.server("rich phytosoil", (level, player) -> {
            AddonShowcaseClient.reset(level);
            // Front row (z -3), left to right: Phyto-Soil, charged Phyto-Soil, Rich Phyto-Soil, charged Rich Phyto-Soil.
            String[] untilled = {"phytosoil", "phytosoil", "rich_phytosoil", "rich_phytosoil"};
            for (int i = 0; i < 4; ++i) {
                BlockState state = block(untilled[i]).defaultBlockState().setValue(ChargedSoilBlock.CHARGED, i % 2 == 1 ? 4 : 0);
                level.setBlockAndUpdate(new BlockPos(i * 2 - 3, BASE - 1, -3), state);
            }
            // Back row (z -5): the tilled ones with growing wheat.
            String[] tilled = {"phytosoil_tilled", "phytosoil_tilled", "rich_phytosoil_tilled", "rich_phytosoil_tilled"};
            for (int i = 0; i < 4; ++i) {
                BlockPos pos = new BlockPos(i * 2 - 3, BASE - 1, -5);
                level.setBlockAndUpdate(pos, block(tilled[i]).defaultBlockState().setValue(ChargedSoilBlock.CHARGED, i % 2 == 1 ? 4 : 0));
                level.setBlockAndUpdate(pos.above(), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 4));
            }
            s.report.add("rich phytosoil rows (left to right): phytosoil, phytosoil charged 4, rich phytosoil, rich phytosoil charged 4; front untilled, back tilled with wheat");
            AddonShowcaseClient.flyPlayer(level, player, 0.5D, BASE + 1.5D, 0.5D, 180.0F, 35.0F);
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, true, 180.0F, 35.0F), 30);
        s.shot("legacy_rich_phytosoil");
    }
    // endregion

    // region HARVEST SCYTHE
    private static void harvestScythe(AddonShowcaseClient s) {

        BlockPos center = new BlockPos(0, BASE, -3);
        s.server("harvest scythe", (level, player) -> {
            survival(level, player);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, -1, 2))) {
                level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
                level.setBlockAndUpdate(pos.above(), mature(Blocks.WHEAT));
            }
            level.setBlockAndUpdate(center.offset(-2, 0, -2), Blocks.WHEAT.defaultBlockState());
            player.setItemSlot(EquipmentSlot.MAINHAND, charged(thermal("harvest_scythe")));
        }, 20);
        s.client(mc -> s.view(mc, CameraType.THIRD_PERSON_FRONT, true, 215.0F, 8.0F), 20);
        s.shot("legacy_harvest_scythe_held");
        // Looking at the middle crop: the area outline covers the grown crops around it (not the young one).
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 22.0F), 20);
        s.shot("legacy_harvest_scythe_area_outline");
        s.server("harvest scythe harvest", (level, player) -> {
            boolean broke = player.gameMode.destroyBlock(center);
            int left = 0;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
                if (!level.getBlockState(pos).isAir()) {
                    ++left;
                }
            }
            s.report.add("harvest scythe: broke " + broke + ", crops left in the 5x5 after one break: " + left + " (expected the 16 outside the 3x3 plus the young corner)");
        }, 20);
        s.shot("legacy_harvest_scythe_after");
    }
    // endregion

    // region SEED BAG
    private static void seedBag(AddonShowcaseClient s) {

        BlockPos center = new BlockPos(0, BASE - 1, -3);
        s.server("seed bag", (level, player) -> {
            survival(level, player);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
            }
            ItemStack bag = thermal("seed_bag");
            SeedBagItem item = (SeedBagItem) bag.getItem();
            var inventory = item.getContainerInventory(bag);
            inventory.insertItem(0, new ItemStack(Items.WHEAT_SEEDS, 64), false);
            inventory.insertItem(1, new ItemStack(Items.WHEAT_SEEDS, 20), false);
            inventory.write(item.getOrCreateInvTag(bag));
            item.onContainerInventoryChanged(bag);
            player.setItemSlot(EquipmentSlot.MAINHAND, bag);
            int planted = item.plant(level, player, bag, center);
            s.report.add("seed bag: planted " + planted + " wheat seeds on 3x3 farmland");
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 30.0F), 20);
        s.shot("legacy_seed_bag_planted");
        s.client(mc -> s.keepScreen = true, 1);
        s.server("seed bag gui", (level, player) -> {
            ItemStack bag = player.getMainHandItem();
            ((SeedBagItem) bag.getItem()).openGui(player, bag);
        }, 20);
        s.client(mc -> s.report.add("seed bag screen: " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName() + " '" + mc.screen.getTitle().getString() + "'")), 1);
        s.shot("legacy_seed_bag_gui");
        s.client(mc -> {
            mc.player.closeContainer();
            s.keepScreen = false;
        }, 10);
    }
    // endregion

    // region FLUXBORE / FLUXSAW MODES
    private static void toolModes(AddonShowcaseClient s) {

        // A free-standing 3x3x3 cube seen from its front-right corner, aimed at the middle of its front face, so the
        // outline's depth shows on the side face.
        float yaw = 141.3F;
        float pitch = 2.0F;
        s.server("fluxbore modes", (level, player) -> {
            survival(level, player);
            cube(level, Blocks.STONE.defaultBlockState());
            ItemStack drill = withAugments(thermal("flux_drill"), "area_radius_augment");
            ((IMultiModeItem) drill.getItem()).setMode(drill, 2);
            player.setItemSlot(EquipmentSlot.MAINHAND, drill);
            AddonShowcaseClient.tp(level, player, 2.5D, BASE, 2.5D, yaw, pitch);
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, yaw, pitch), 20);
        s.client(mc -> s.report.add("fluxbore tunnel: target " + mc.hitResult.getType() + " " + mc.hitResult.getLocation() + ", " + mode(mc)), 1);
        s.shot("legacy_fluxbore_tunnel_outline");
        s.server("fluxbore cube", (level, player) -> {
            ItemStack drill = player.getMainHandItem().copy();
            ((IMultiModeItem) drill.getItem()).setMode(drill, 3);
            player.setItemSlot(EquipmentSlot.MAINHAND, drill);
        }, 15);
        s.client(mc -> s.report.add("fluxbore cube: " + mode(mc)), 1);
        s.shot("legacy_fluxbore_cube_outline");
        s.server("fluxsaw tunnel", (level, player) -> {
            cube(level, Blocks.OAK_PLANKS.defaultBlockState());
            ItemStack saw = withAugments(thermal("flux_saw"), "area_radius_augment");
            ((IMultiModeItem) saw.getItem()).setMode(saw, 2);
            player.setItemSlot(EquipmentSlot.MAINHAND, saw);
        }, 15);
        s.client(mc -> s.report.add("fluxsaw tunnel: " + mode(mc)), 1);
        s.shot("legacy_fluxsaw_tunnel_outline");
        s.server("fluxsaw cube", (level, player) -> {
            ItemStack saw = player.getMainHandItem().copy();
            ((IMultiModeItem) saw.getItem()).setMode(saw, 3);
            player.setItemSlot(EquipmentSlot.MAINHAND, saw);
        }, 15);
        s.client(mc -> s.report.add("fluxsaw cube: " + mode(mc)), 1);
        s.shot("legacy_fluxsaw_cube_outline");
    }

    private static void cube(ServerLevel level, BlockState state) {

        for (BlockPos pos : BlockPos.betweenClosed(-1, BASE, -3, 1, BASE + 2, -1)) {
            level.setBlockAndUpdate(pos, state);
        }
    }

    private static String mode(Minecraft mc) {

        ItemStack stack = mc.player.getMainHandItem();
        return "mode " + ((IMultiModeItem) stack.getItem()).getMode(stack) + " of " + ((IMultiModeItem) stack.getItem()).getNumModes(stack);
    }
    // endregion

    // region EXCAVATION BEAM
    private static void excavationBeam(AddonShowcaseClient s) {

        s.server("excavation beam", (level, player) -> {
            survival(level, player);
            for (BlockPos pos : BlockPos.betweenClosed(-3, BASE, -14, 3, BASE + 4, -11)) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            ItemStack beam = charged(thermal("excavation_beam"));
            ((IMultiModeItem) beam.getItem()).setMode(beam, 1);
            player.setItemSlot(EquipmentSlot.MAINHAND, beam);
        }, 20);
        // Eleven blocks from the wall: the Cross outline shows the beam's 16-block reach.
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 0.0F), 20);
        s.client(mc -> s.report.add("excavation beam target at distance: " + mc.hitResult.getType() + " " + mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition())), 1);
        s.shot("legacy_excavation_beam_cross_far");
        s.client(mc -> s.report.add(String.format(Locale.ROOT, "excavation beam FOV modifier idle: %.3f", mc.player.getFieldOfViewModifier())), 1);
        s.client(mc -> s.holdUse = true, 30);
        s.client(mc -> s.report.add(String.format(Locale.ROOT, "excavation beam FOV modifier zoomed: %.3f", mc.player.getFieldOfViewModifier())), 1);
        s.shot("legacy_excavation_beam_zoom");
        s.client(mc -> s.holdUse = false, 10);
        s.client(mc -> s.view(mc, CameraType.THIRD_PERSON_FRONT, true, 215.0F, 8.0F), 20);
        s.shot("legacy_excavation_beam_held");
    }
    // endregion

    // region SMELTING / INSIGHT AUGMENTS
    private static void toolAugments(AddonShowcaseClient s) {

        BlockPos bench = new BlockPos(0, BASE, -2);
        s.server("tinker bench", (level, player) -> {
            survival(level, player);
            level.setBlockAndUpdate(bench, block("tinker_bench").defaultBlockState());
            ItemStack drill = withAugments(thermal("flux_drill"), "tool_smelting_augment", "tool_insight_augment", "tool_insight_augment");
            AugmentableBlockEntity tile = (AugmentableBlockEntity) level.getBlockEntity(bench);
            tile.getItemInv().set(0, drill);
        }, 20);
        // The menu opens once the client has the bench's block entity (its container reads it on construction).
        s.client(mc -> {
            s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 30.0F);
            s.keepScreen = true;
        }, 1);
        s.server("tinker bench gui", (level, player) -> MenuHelper.openScreen(player, (MenuProvider) level.getBlockEntity(bench), bench), 20);
        s.client(mc -> s.report.add("tinker bench screen: " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName())), 1);
        s.shot("legacy_tinker_bench_tool_augments");
        s.client(mc -> {
            mc.player.closeContainer();
            s.keepScreen = false;
        }, 10);
        s.server("augment tooltips", (level, player) -> AddonShowcaseClient.standPlayer(level, player, GameType.CREATIVE), 10);
        s.tooltip("tools", "legacy_tool_augment_tooltips", true,
                () -> thermal("tool_smelting_augment"), () -> thermal("tool_insight_augment"), () -> withAugments(thermal("flux_drill"), "tool_smelting_augment", "tool_insight_augment"));
        s.client(mc -> {
            mc.setScreen(null);
            s.ownScreen = false;
        }, 5);
    }
    // endregion

    // region FLUX PUMP
    private static void fluxPump(AddonShowcaseClient s) {

        BlockPos center = new BlockPos(0, BASE - 1, -3);
        s.server("flux pump", (level, player) -> {
            survival(level, player);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            }
            ItemStack pump = withAugments(thermal("flux_pump"), "area_radius_augment");
            ((IMultiModeItem) pump.getItem()).setMode(pump, 1);
            player.setItemSlot(EquipmentSlot.MAINHAND, pump);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.BUCKET, 16));
        }, 20);
        s.client(mc -> s.view(mc, CameraType.THIRD_PERSON_FRONT, true, 215.0F, 8.0F), 20);
        s.shot("legacy_flux_pump_held");
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 30.0F), 20);
        s.shot("legacy_flux_pump_before");
        s.server("flux pump pumping", (level, player) -> {
            ItemStack pump = player.getMainHandItem();
            int pumped = ((RFPumpItem) pump.getItem()).pump(level, player, pump, center, Direction.UP);
            int buckets = 0;
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(Items.WATER_BUCKET)) {
                    buckets += stack.getCount();
                }
            }
            s.report.add("flux pump: pumped " + pumped + " sources, water buckets in the inventory: " + buckets);
        }, 20);
        s.shot("legacy_flux_pump_after");
    }
    // endregion

}
