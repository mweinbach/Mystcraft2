/*
 * Thermal Series Fabric port - development-only scenes for Oh My Gourd, Uneffectual and No Night Vision Flashing.
 * Not part of the production JAR (gametest source set, registered only in the thermal_gametest mod).
 */
package cofh.gametest.client;

import cofh.lib.config.ConfigBuilder;
import cofh.nonvflash.NoNVFlash;
import cofh.uneffectual.Uneffectual;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static cofh.gametest.client.AddonShowcaseClient.DY;

/**
 * Scenes for the three small Team CoFH mods in the Thermal jar, appended to {@link AddonShowcaseClient}'s script
 * (or run alone with {@code -PshowcaseScenes=smallmods}):
 * <ul>
 * <li>Oh My Gourd: every carving of carved pumpkin and jack o'lantern in the world, by day and at night, and a real
 * client right click with shears (Minecraft's own {@code startUseItem}) carving one step forwards and, sneaking, back.</li>
 * <li>Uneffectual: the survival inventory's effect list and the HUD with nothing hidden and with Night Vision and
 * Speed hidden through {@code config/uneffectual-client.toml}.</li>
 * <li>No Night Vision Flashing: a sealed dark room lit only by Night Vision, photographed at several points of the last
 * 10 seconds where vanilla flashes, during the fade, and without the effect.</li>
 * </ul>
 */
@Environment (EnvType.CLIENT)
final class SmallModsShowcase {

    private static final int BASE = 64 + DY;

    private SmallModsShowcase() {

    }

    static void script(AddonShowcaseClient s) {

        omgourd(s);
        uneffectual(s);
        noNVFlash(s);
    }

    // region OH MY GOURD
    private static void omgourd(AddonShowcaseClient s) {

        s.server("omgourd carvings", (level, player) -> {
            AddonShowcaseClient.reset(level);
            List<String> rows = new ArrayList<>();
            // Four rows of twelve, top to bottom: carved 1-12, carved 13-24, jack o'lanterns 1-12, 13-24; left to right.
            for (int row = 0; row < 4; ++row) {
                String type = row < 2 ? "carved_pumpkin_" : "jack_o_lantern_";
                int first = (row % 2) * 12 + 1;
                for (int col = 0; col < 12; ++col) {
                    Block block = Registry.BLOCK.get(new ResourceLocation("omgourd", type + (first + col)));
                    level.setBlockAndUpdate(new BlockPos(col - 6, BASE + 3 - row, -7), block.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
                }
                rows.add(type + first + ".." + (first + 11));
            }
            // The vanilla faces at either end of the carved and lantern rows.
            level.setBlockAndUpdate(new BlockPos(-8, BASE + 3, -7), Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(new BlockPos(-8, BASE + 1, -7), Blocks.JACK_O_LANTERN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
            s.report.add("omgourd gallery rows (top to bottom, left to right): " + String.join(", ", rows) + "; vanilla carved pumpkin / jack o'lantern at the far left of rows 1 and 3");
            AddonShowcaseClient.flyPlayer(level, player, -0.5D, BASE + 0.4D, 0.5D, 180.0F, 0.0F);
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, true, 180.0F, 0.0F), 15);
        s.shot("omg_carvings_day");
        s.server("omgourd carvings at night", (level, player) -> level.setDayTime(18000), 40);
        s.shot("omg_carvings_night");

        // A real right click: Minecraft.startUseItem with shears in both hands, aimed at a vanilla carved pumpkin.
        BlockPos pumpkin = new BlockPos(0, BASE + 1, -2);
        s.server("omgourd carving click", (level, player) -> {
            AddonShowcaseClient.reset(level);
            level.setBlockAndUpdate(pumpkin, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            AddonShowcaseClient.equip(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHEARS));
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHEARS));
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 0.0F), 15);
        s.client(mc -> s.report.add("omgourd click target: " + mc.hitResult.getType() + " " + (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit ? hit.getBlockPos() + " " + hit.getDirection() : "")), 1);
        logBlock(s, pumpkin, "before clicking");
        s.client(SmallModsShowcase::rightClick, 10);
        logBlock(s, pumpkin, "after one right click");
        s.shot("omg_carve_click_forward");
        s.client(SmallModsShowcase::rightClick, 10);
        logBlock(s, pumpkin, "after a second right click");
        s.client(mc -> mc.options.keyShift.setDown(true), 10);
        s.client(SmallModsShowcase::rightClick, 10);
        logBlock(s, pumpkin, "after a sneaking right click");
        s.client(SmallModsShowcase::rightClick, 10);
        logBlock(s, pumpkin, "after a second sneaking right click");
        s.client(SmallModsShowcase::rightClick, 10);
        logBlock(s, pumpkin, "after a third sneaking right click");
        s.shot("omg_carve_click_backward");
        s.client(mc -> mc.options.keyShift.setDown(false), 10);

        // The creative tab, with its title.
        s.server("omgourd creative tab", (level, player) -> {
            AddonShowcaseClient.standPlayer(level, player, GameType.CREATIVE);
            player.getInventory().clearContent();
        }, 10);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 0.0F), 5);
        s.tab("omgourd", 0.0F, "omg_creative_tab");
        s.client(mc -> {
            mc.setScreen(null);
            s.ownScreen = false;
        }, 5);
    }

    /**
     * What a right click does: {@code Minecraft.startUseItem} (private) tries the main hand, then the off hand, and stops
     * at the first one whose use consumed the action.
     */
    private static void rightClick(Minecraft mc) {

        try {
            Method startUseItem = Minecraft.class.getDeclaredMethod("startUseItem");
            startUseItem.setAccessible(true);
            startUseItem.invoke(mc);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void logBlock(AddonShowcaseClient s, BlockPos pos, String when) {

        s.client(mc -> {
            ServerLevel level = mc.getSingleplayerServer().overworld();
            BlockState state = mc.getSingleplayerServer().submit(() -> level.getBlockState(pos)).join();
            s.report.add("omgourd block " + when + ": " + Registry.BLOCK.getKey(state.getBlock()) + " facing " + state.getValue(CarvedPumpkinBlock.FACING)
                    + " (client sees " + Registry.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()) + ")");
        }, 1);
    }
    // endregion

    // region UNEFFECTUAL
    private static void uneffectual(AddonShowcaseClient s) {

        Path file = FabricLoader.getInstance().getConfigDir().resolve("uneffectual-client.toml");
        s.client(mc -> s.report.add("uneffectual config " + file.getFileName() + " written at startup: " + Files.exists(file) + ", contents: " + read(file).replace('\n', ' ')
                + "; hidden effects: " + Uneffectual.getHiddenEffects()), 1);
        s.server("uneffectual effects", (level, player) -> {
            AddonShowcaseClient.reset(level);
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.removeAllEffects();
            for (var effect : List.of(MobEffects.NIGHT_VISION, MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION, MobEffects.JUMP)) {
                player.addEffect(new MobEffectInstance(effect, 20 * 60 * 5, 0));
            }
        }, 20);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, false, 180.0F, 0.0F), 10);
        s.shot("uneff_hud_nothing_hidden");
        openInventory(s);
        s.shot("uneff_inventory_nothing_hidden");
        logInventory(s, "nothing hidden");
        s.client(mc -> {
            mc.setScreen(null);
            s.ownScreen = false;
        }, 5);

        // The config file is the one the mod loaded at startup; the scene rewrites it and reads it back with the
        // mod's own config section, as a restart would.
        s.client(mc -> {
            write(file, "#The list of effect icons to hide. For example, 'minecraft:night_vision' or 'cofh_core:chilled'\n\"Hidden Effects\" = [\"minecraft:night_vision\", \"speed\"]\n");
            reloadUneffectual(file);
            s.report.add("uneffectual hidden effects after editing " + file.getFileName() + ": " + Uneffectual.getHiddenEffects());
        }, 5);
        s.shot("uneff_hud_nv_speed_hidden");
        openInventory(s);
        s.shot("uneff_inventory_nv_speed_hidden");
        logInventory(s, "night vision and speed hidden");
        s.client(mc -> {
            mc.setScreen(null);
            s.ownScreen = false;
            write(file, "#The list of effect icons to hide. For example, 'minecraft:night_vision' or 'cofh_core:chilled'\n\"Hidden Effects\" = []\n");
            reloadUneffectual(file);
            mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().get(0).removeAllEffects());
        }, 5);
    }

    private static void openInventory(AddonShowcaseClient s) {

        s.client(mc -> {
            s.ownScreen = true;
            mc.setScreen(new InventoryScreen(mc.player));
        }, 15);
    }

    private static void logInventory(AddonShowcaseClient s, String label) {

        s.client(mc -> {
            List<MobEffectInstance> sorted = com.google.common.collect.Ordering.natural().sortedCopy(mc.player.getActiveEffects());
            List<String> shown = new ArrayList<>();
            for (MobEffectInstance instance : Uneffectual.filterInventoryEffects(sorted)) {
                shown.add(Registry.MOB_EFFECT.getKey(instance.getEffect()).getPath());
            }
            s.report.add("uneffectual inventory (" + label + "): " + shown.size() + " of " + sorted.size() + " effects listed: " + shown + ", screen " + mc.screen.getClass().getSimpleName());
        }, 1);
    }

    private static void reloadUneffectual(Path file) {

        ConfigBuilder builder = new ConfigBuilder();
        new cofh.uneffectual.Config().apply(builder);
        builder.build().load(file);
        Uneffectual.setHiddenEffects(cofh.uneffectual.Config.getEffects());
    }
    // endregion

    // region NO NIGHT VISION FLASHING
    private static void noNVFlash(AddonShowcaseClient s) {

        Path file = FabricLoader.getInstance().getConfigDir().resolve("no_nv_flash-client.toml");
        s.client(mc -> s.report.add("no_nv_flash config " + file.getFileName() + " written at startup: " + Files.exists(file) + ", contents: " + read(file).replace('\n', ' ')), 1);
        s.server("dark room", (level, player) -> {
            AddonShowcaseClient.reset(level);
            level.setDayTime(18000);
            // A sealed 7x5x7 room: no sky light, no block light.
            for (int x = -4; x <= 4; ++x) {
                for (int z = -4; z <= 4; ++z) {
                    for (int y = -1; y <= 5; ++y) {
                        boolean wall = x == -4 || x == 4 || z == -4 || z == 4 || y == -1 || y == 5;
                        if (wall) {
                            Block block = z == -4 ? (((x + y) & 1) == 0 ? Blocks.WHITE_CONCRETE : Blocks.ORANGE_CONCRETE) : Blocks.STONE;
                            level.setBlockAndUpdate(new BlockPos(x, BASE + y, z), block.defaultBlockState());
                        }
                    }
                }
            }
            AddonShowcaseClient.standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.removeAllEffects();
        }, 30);
        s.client(mc -> s.view(mc, CameraType.FIRST_PERSON, true, 180.0F, 10.0F), 20);
        s.shot("nonv_dark_room_no_effect");
        logScale(s, "no effect");
        s.server("night vision, 9 seconds left", (level, player) -> player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 180, 0, false, false, true)), 12);
        // Vanilla flashes with a 10 tick period below 200 ticks; shots 3 ticks apart land on different phases.
        for (int i = 0; i < 4; ++i) {
            logScale(s, "night vision, shot " + (i + 1));
            s.shot("nonv_night_vision_last_10s_" + (i + 1));
            s.client(mc -> { }, 2);
        }
        // Halfway through the default 20 tick fade: the server tops the effect up to 11 ticks whenever it drops below 10.
        s.server("night vision, fading", (level, player) -> {
            player.removeAllEffects();
            s.everyTick = p -> {
                MobEffectInstance effect = p.getEffect(MobEffects.NIGHT_VISION);
                if (effect == null || effect.getDuration() < 10) {
                    p.removeEffect(MobEffects.NIGHT_VISION);
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 11, 0, false, false, true));
                }
            };
        }, 12);
        logScale(s, "night vision, fading");
        s.shot("nonv_night_vision_fading");
        s.client(mc -> s.everyTick = null, 30);
        logScale(s, "night vision expired");
        s.shot("nonv_night_vision_expired");
    }

    private static void logScale(AddonShowcaseClient s, String label) {

        s.client(mc -> {
            MobEffectInstance effect = mc.player.getEffect(MobEffects.NIGHT_VISION);
            float partial = mc.getFrameTime();
            if (effect == null) {
                s.report.add(String.format(Locale.ROOT, "no_nv_flash (%s): no Night Vision on the client", label));
                return;
            }
            int duration = effect.getDuration();
            float scale = GameRenderer.getNightVisionScale(mc.player, partial);
            float vanilla = duration > 200 ? 1.0F : 0.7F + Mth.sin((duration - partial) * (float) Math.PI * 0.2F) * 0.3F;
            s.report.add(String.format(Locale.ROOT, "no_nv_flash (%s): %d ticks left, GameRenderer.getNightVisionScale = %.3f (vanilla would be %.3f, NoNVFlash.getNightVisionScale %.3f)",
                    label, duration, scale, vanilla, NoNVFlash.getNightVisionScale(mc.player)));
        }, 0);
    }
    // endregion

    private static String read(Path file) {

        try {
            return Files.exists(file) ? Files.readString(file) : "";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(Path file, String contents) {

        try {
            Files.writeString(file, contents);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
