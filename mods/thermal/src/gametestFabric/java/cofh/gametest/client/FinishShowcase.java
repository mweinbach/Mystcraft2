/*
 * Thermal Series Fabric port - development-only scenes for content the port finished (notes3/finish.md).
 * Not part of the production JAR (gametest source set, registered only in the thermal_gametest mod).
 */
package cofh.gametest.client;

import cofh.archersparadox.item.QuiverItem;
import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.inventory.SimpleItemInv;
import cofh.lib.util.helpers.MenuHelper;
import cofh.redstonearsenal.item.IMultiModeFluxItem;
import cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity;
import cofh.thermal.innovation.entity.GrappleHook;
import cofh.thermal.innovation.item.RFGrappleItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static cofh.gametest.client.AddonShowcaseClient.DY;

/**
 * Scenes for the content the port finished from unfinished upstream code, appended to {@link AddonShowcaseClient}'s
 * script (or run alone with {@code -PshowcaseScenes=finish}): the new items in item frames, the Fluxhook's hook and cable
 * on a wall, the Quiver's menu, the Wireless Charger working and its menu, the Flux Hoe's 3x3 tilling, a horse with
 * Soul Speed horse armor on soul sand, and the new tooltips.
 */
@Environment (EnvType.CLIENT)
final class FinishShowcase {

    private static final int BASE = 64 + DY;

    private FinishShowcase() {

    }

    static void script(AddonShowcaseClient s) {

        itemFrames(s);
        grapple(s);
        quiver(s);
        wirelessCharger(s);
        fluxHoe(s);
        soulSpeedHorse(s);
        tooltips(s);
    }

    // region HELPERS
    private static ItemStack stack(String id) {

        return new ItemStack(Registry.ITEM.get(new ResourceLocation(id)));
    }

    private static ItemStack charged(String id) {

        ItemStack stack = stack(id);
        if (stack.getItem() instanceof IEnergyContainerItem energy) {
            energy.setEnergyStored(stack, energy.getMaxEnergyStored(stack));
        }
        return stack;
    }

    private static ItemStack quiverWith(ItemStack... arrows) {

        ItemStack quiver = stack("archers_paradox:quiver");
        QuiverItem item = (QuiverItem) quiver.getItem();
        SimpleItemInv inv = item.getContainerInventory(quiver);
        for (int i = 0; i < arrows.length; ++i) {
            inv.set(i, arrows[i]);
        }
        inv.write(item.getOrCreateInvTag(quiver));
        item.onContainerInventoryChanged(quiver);
        return quiver;
    }

    private static ItemStack capturedEgg() {

        ItemStack egg = new ItemStack(Items.COW_SPAWN_EGG);
        CompoundTag data = new CompoundTag();
        data.putString("id", "minecraft:cow");
        data.putString("CustomName", Component.Serializer.toJson(Component.literal("Bessie")));
        egg.getOrCreateTag().put("EntityTag", data);
        return egg;
    }

    private static void wall(ServerLevel level, int z, int width, int height, Block block) {

        for (int x = -width; x <= width; ++x) {
            for (int y = 0; y < height; ++y) {
                level.setBlockAndUpdate(new BlockPos(x, BASE + y, z), block.defaultBlockState());
            }
        }
    }

    private static void frame(ServerLevel level, int x, int y, int z, ItemStack stack) {

        ItemFrame frame = new ItemFrame(level, new BlockPos(x, y, z), Direction.SOUTH);
        frame.setItem(stack, false);
        level.addFreshEntity(frame);
    }

    private static void closeScreen(AddonShowcaseClient s) {

        s.client(mc -> {
            if (mc.player != null) {
                mc.player.closeContainer();
            }
            mc.setScreen(null);
            s.ownScreen = false;
            s.keepScreens = false;
        }, 10);
    }
    // endregion

    // region ITEMS
    private static void itemFrames(AddonShowcaseClient s) {

        s.server("finished items in frames", (level, player) -> {
            AddonShowcaseClient.reset(level);
            wall(level, -4, 5, 4, Blocks.SPRUCE_PLANKS);
            ItemStack empoweredHoe = charged("redstone_arsenal:flux_hoe");
            ((IMultiModeFluxItem) empoweredHoe.getItem()).setMode(empoweredHoe, 1);
            // Top row: Fluxhook (empty, charged), Grapple Hook, Quiver (empty, with arrows).
            frame(level, -2, BASE + 2, -3, stack("thermal:flux_grapple"));
            frame(level, -1, BASE + 2, -3, charged("thermal:flux_grapple"));
            frame(level, 0, BASE + 2, -3, stack("thermal:grapple_hook"));
            frame(level, 1, BASE + 2, -3, stack("archers_paradox:quiver"));
            frame(level, 2, BASE + 2, -3, quiverWith(new ItemStack(Items.ARROW, 16)));
            // Bottom row: Flux Hoe (empty, charged, empowered), Wireless Charger, a Mob Capture egg.
            frame(level, -2, BASE + 1, -3, stack("redstone_arsenal:flux_hoe"));
            frame(level, -1, BASE + 1, -3, charged("redstone_arsenal:flux_hoe"));
            frame(level, 0, BASE + 1, -3, empoweredHoe);
            frame(level, 1, BASE + 1, -3, stack("thermal:wireless_charger"));
            frame(level, 2, BASE + 1, -3, capturedEgg());
            s.report.add("finish item frames (top, left to right): flux_grapple, flux_grapple charged, grapple_hook, quiver, quiver with arrows; "
                    + "(bottom) flux_hoe, flux_hoe charged, flux_hoe empowered, wireless_charger, mob capture cow egg");
            AddonShowcaseClient.flyPlayer(level, player, 0.5D, BASE + 0.0D, 0.5D, 180.0F, 0.0F);
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, true, 180.0F, 0.0F), 20);
        s.shot("finish_item_frames");
    }
    // endregion

    // region FLUXHOOK
    private static void grapple(AddonShowcaseClient s) {

        s.server("fluxhook on a wall", (level, player) -> {
            AddonShowcaseClient.reset(level);
            wall(level, -10, 6, 8, Blocks.STONE_BRICKS);
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            AddonShowcaseClient.equip(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            ItemStack grapple = charged("thermal:flux_grapple");
            ((RFGrappleItem) grapple.getItem()).setMode(grapple, 1);
            player.setItemSlot(EquipmentSlot.MAINHAND, grapple);
            player.setYRot(180.0F);
            player.setXRot(-12.0F);
            player.setYHeadRot(180.0F);
        }, 10);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, -12.0F), 10);
        s.server("fluxhook fires (tether mode)", (level, player) -> {
            player.setYRot(180.0F);
            player.setXRot(-12.0F);
            player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
        }, 25);
        s.client(mc -> {
            GrappleHook hook = GrappleHook.getHook(mc.player);
            s.report.add("fluxhook: client hook " + (hook == null ? "none" : hook.getState() + " at " + hook.position()) + ", player at " + mc.player.position());
        }, 1);
        s.shot("finish_fluxhook_first_person");
        s.client(mc -> s.view(mc, CameraType.THIRD_PERSON_BACK, true, 160.0F, 5.0F), 10);
        s.shot("finish_fluxhook_third_person");
        s.server("fluxhook recalled", (level, player) -> player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND), 30);
        // Pull mode: the player is drawn to the wall.
        s.server("fluxhook pull mode", (level, player) -> {
            // A farther wall, so the pull lasts long enough to photograph.
            wall(level, -10, 6, 8, Blocks.AIR);
            wall(level, -15, 8, 10, Blocks.STONE_BRICKS);
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getCooldowns().removeCooldown(player.getMainHandItem().getItem());
            ItemStack grapple = charged("thermal:flux_grapple");
            player.setItemSlot(EquipmentSlot.MAINHAND, grapple);
            player.setYRot(180.0F);
            player.setXRot(-5.0F);
        }, 10);
        s.client(mc -> s.view(mc, CameraType.THIRD_PERSON_BACK, true, 180.0F, 5.0F), 5);
        s.server("fluxhook pulls", (level, player) -> {
            player.setYRot(180.0F);
            player.setXRot(-5.0F);
            player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
            // The player is meant to move now: do not wait for it to be back at its start.
            AddonShowcaseClient.target = null;
        }, 12);
        s.client(mc -> s.report.add("fluxhook pull: player at " + mc.player.position() + " moving " + mc.player.getDeltaMovement()), 1);
        s.shot("finish_fluxhook_pulling");
        s.client(mc -> { }, 30);
        s.client(mc -> s.report.add("fluxhook pull: player ended at " + mc.player.position() + " (wall at z = -15)"), 1);
    }
    // endregion

    // region QUIVER
    private static void quiver(AddonShowcaseClient s) {

        s.server("quiver menu", (level, player) -> {
            AddonShowcaseClient.reset(level);
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            ItemStack quiver = quiverWith(new ItemStack(Items.ARROW, 64), new ItemStack(Registry.ITEM.get(new ResourceLocation("archers_paradox", "quartz_arrow")), 16),
                    ItemStack.EMPTY, new ItemStack(Items.SPECTRAL_ARROW, 8), new ItemStack(Registry.ITEM.get(new ResourceLocation("archers_paradox", "blaze_arrow")), 4));
            ((QuiverItem) quiver.getItem()).setMode(quiver, 1);
            // The client decides the selected hotbar slot; put the quiver in it.
            int selected = player.getInventory().selected;
            player.getInventory().setItem(selected, quiver);
            player.getInventory().setItem((selected + 1) % 9, new ItemStack(Items.BOW));
        }, 10);
        s.server("quiver menu opens", (level, player) -> {
            s.keepScreens = true;
            MenuHelper.openScreen(player, (MenuProvider) player.getMainHandItem().getItem());
        }, 20);
        s.client(mc -> s.report.add("quiver menu: screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName())), 1);
        s.shot("finish_quiver_menu");
        closeScreen(s);
    }
    // endregion

    // region WIRELESS CHARGER
    private static void wirelessCharger(AddonShowcaseClient s) {

        BlockPos chargerPos = new BlockPos(0, BASE, -3);
        s.server("wireless charger", (level, player) -> {
            AddonShowcaseClient.reset(level);
            level.setBlockAndUpdate(chargerPos, Registry.BLOCK.get(new ResourceLocation("thermal", "wireless_charger")).defaultBlockState());
            level.setBlockAndUpdate(chargerPos.east(2), Registry.BLOCK.get(new ResourceLocation("thermal", "wireless_charger")).defaultBlockState());
            if (level.getBlockEntity(chargerPos) instanceof WirelessChargerBlockEntity charger) {
                charger.getEnergyStorage().setEnergyStored(charger.getEnergyStorage().getMaxEnergyStored());
            }
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            // Empty flux items the charger fills: an armor piece, the off hand and the inventory.
            AddonShowcaseClient.equip(player, stack("redstone_arsenal:flux_helmet"), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, stack("thermal:flux_drill"));
            player.getInventory().setItem(0, stack("thermal:flux_capacitor"));
            player.getInventory().setItem(1, stack("thermal:flux_grapple"));
            player.getInventory().setItem(2, stack("redstone_arsenal:flux_sword"));
            player.teleportTo(level, 1.5D, BASE + 0.0D, 0.5D, 160.0F, 25.0F);
        }, 30);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 160.0F, 25.0F), 15);
        s.client(mc -> s.report.add("wireless charger: active " + mc.level.getBlockState(chargerPos).getValue(cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE)
                + ", idle neighbour active " + mc.level.getBlockState(chargerPos.east(2)).getValue(cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE)
                + ", capacitor " + ((IEnergyContainerItem) mc.player.getInventory().getItem(0).getItem()).getEnergyStored(mc.player.getInventory().getItem(0)) + " RF"), 1);
        s.shot("finish_wireless_charger_charging");
        s.server("wireless charger menu", (level, player) -> {
            if (level.getBlockEntity(chargerPos) instanceof WirelessChargerBlockEntity charger) {
                s.keepScreens = true;
                MenuHelper.openScreen(player, charger, chargerPos);
            }
        }, 20);
        s.shot("finish_wireless_charger_menu");
        closeScreen(s);
    }
    // endregion

    // region FLUX HOE
    private static void fluxHoe(AddonShowcaseClient s) {

        s.server("flux hoe tilling", (level, player) -> {
            AddonShowcaseClient.reset(level);
            for (int x = -4; x <= 4; ++x) {
                for (int z = -6; z <= -2; ++z) {
                    level.setBlockAndUpdate(new BlockPos(x, BASE - 1, z), Blocks.GRASS_BLOCK.defaultBlockState());
                }
            }
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            ItemStack empowered = charged("redstone_arsenal:flux_hoe");
            ((IMultiModeFluxItem) empowered.getItem()).setMode(empowered, 1);
            player.setItemSlot(EquipmentSlot.MAINHAND, empowered);
            BlockPos center = new BlockPos(-2, BASE - 1, -4);
            empowered.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(center).add(0, 0.5, 0), Direction.UP, center, false)));
            ItemStack quelled = charged("redstone_arsenal:flux_hoe");
            player.setItemSlot(EquipmentSlot.MAINHAND, quelled);
            BlockPos single = new BlockPos(2, BASE - 1, -4);
            quelled.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(single).add(0, 0.5, 0), Direction.UP, single, false)));
            player.setItemSlot(EquipmentSlot.MAINHAND, empowered);
            s.report.add("flux hoe: empowered click at x=-2 (left) tills 3x3, quelled click at x=2 (right) tills 1");
            AddonShowcaseClient.flyPlayer(level, player, 0.5D, BASE + 3.0D, 1.5D, 180.0F, 50.0F);
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 50.0F), 15);
        s.shot("finish_flux_hoe_tilling");
    }
    // endregion

    // region SOUL SPEED HORSE
    private static void soulSpeedHorse(AddonShowcaseClient s) {

        s.server("soul speed horse", (level, player) -> {
            AddonShowcaseClient.reset(level);
            for (int x = -4; x <= 4; ++x) {
                for (int z = -8; z <= -1; ++z) {
                    level.setBlockAndUpdate(new BlockPos(x, BASE - 1, z), Blocks.SOUL_SOIL.defaultBlockState());
                }
            }
            Horse horse = EntityType.HORSE.create(level);
            horse.moveTo(0.5D, BASE, -4.5D, 0.0F, 0.0F);
            horse.setTamed(true);
            horse.setNoAi(true);
            level.addFreshEntity(horse);
            ItemStack armor = new ItemStack(Items.DIAMOND_HORSE_ARMOR);
            armor.enchant(Enchantments.SOUL_SPEED, 3);
            horse.getSlot(401).set(armor);
            horse.getSlot(400).set(new ItemStack(Items.SADDLE));
            AddonShowcaseClient.standPlayer(level, player, GameType.CREATIVE);
            s.report.add("soul speed horse: hasSoulSpeed=" + net.minecraft.world.item.enchantment.EnchantmentHelper.hasSoulSpeed(horse));
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, true, 180.0F, 15.0F), 20);
        s.shot("finish_soul_speed_horse");
    }
    // endregion

    // region TOOLTIPS
    @SuppressWarnings ("unchecked")
    private static void tooltips(AddonShowcaseClient s) {

        s.tooltip("archers_paradox", "finish_tooltip_quiver_grapple", true,
                () -> quiverWith(new ItemStack(Items.ARROW, 64), new ItemStack(Registry.ITEM.get(new ResourceLocation("archers_paradox", "quartz_arrow")), 16)),
                () -> charged("thermal:flux_grapple"));
        s.tooltip("archers_paradox", "finish_tooltip_hoe_charger_egg", true,
                () -> charged("redstone_arsenal:flux_hoe"),
                () -> stack("thermal:wireless_charger"),
                FinishShowcase::capturedEgg);
        s.tooltip("combat", "finish_tooltip_books", true,
                () -> book("ensorcellation:prospecting", 3),
                () -> book("ensorcellation:smashing", 1),
                () -> book("ensorcellation:smelting", 1),
                () -> book("ensorcellation:mob_capture", 2));
        s.client(mc -> {
            mc.setScreen(null);
            s.ownScreen = false;
        }, 5);
    }

    private static ItemStack book(String id, int level) {

        return net.minecraft.world.item.EnchantedBookItem.createForEnchantment(new net.minecraft.world.item.enchantment.EnchantmentInstance(Registry.ENCHANTMENT.get(new ResourceLocation(id)), level));
    }
    // endregion

}
