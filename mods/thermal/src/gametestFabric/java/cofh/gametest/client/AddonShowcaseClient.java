/*
 * Thermal Series Fabric port - development-only client that photographs the CoFH add-ons' client side.
 * Not part of the production JAR (gametest source set, registered only in the thermal_gametest mod).
 */
package cofh.gametest.client;

import cofh.core.config.CoreClientConfig;
import cofh.core.item.IMultiModeItem;
import cofh.lib.api.item.IEnergyContainerItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.impl.client.item.group.CreativeGuiExtensions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Opens a flat creative world and walks through a fixed script of scenes for the CoFH add-ons (Archer's Paradox
 * arrows, Redstone Arsenal gear on the player, the flux shielding HUD row, Ensorcellation's Phalanx field of view,
 * Tools Complement armor, creative tabs and tooltips). Each scene writes one PNG to {@code -Dthermal.showcase.dir};
 * measured values (FOV modifiers, tab contents, untranslated tooltips) go to {@code report.txt} beside them.
 * Runs only when {@code -Dthermal.showcase=true} (the {@code runAddonShowcaseClient} task).
 */
@Environment (EnvType.CLIENT)
public final class AddonShowcaseClient implements ClientModInitializer {

    /** The scenes are built high above the terrain of a normal world, at y = 64 + DY. */
    static final int DY = 136;
    private static final BlockPos ORIGIN = new BlockPos(0, 64 + DY, 0);
    private static final int RADIUS = 16;

    private final List<Step> steps = new ArrayList<>();
    final List<String> report = new ArrayList<>();
    private final List<TooltipSpot> tooltips = new ArrayList<>();
    private Path outDir;

    private boolean started;
    private int createTicks;
    private boolean ready;
    private int stepIndex;
    private int wait;

    // Per-tick state the script sets.
    boolean holdUse;
    private float yaw = 180.0F;
    private float pitch;
    boolean ownScreen;
    /** Leave whatever screen the server opened (an item or block GUI) open for the next shots. */
    boolean keepScreen;
    /** Set by a scene that opens a menu on purpose (FinishShowcase): container screens are left open while it is true. */
    boolean keepScreens;
    Consumer<ServerPlayer> everyTick;
    /** Where the last scene put the player (set on the server thread), so shots wait for the client to get there. */
    static volatile Vec3 target;
    private java.util.function.Predicate<Minecraft> awaiting;
    private int awaitTicks;

    @Override
    public void onInitializeClient() {

        if (!Boolean.getBoolean("thermal.showcase")) {
            return;
        }
        outDir = Path.of(System.getProperty("thermal.showcase.dir", "showcase-shots")).toAbsolutePath();
        script();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof CreativeModeInventoryScreen) {
                ScreenEvents.afterRender(screen).register((s, matrices, mx, my, delta) -> {
                    for (TooltipSpot spot : tooltips) {
                        s.renderTooltip(matrices, s.getTooltipFromItem(spot.stack), spot.stack.getTooltipImage(), spot.x, spot.y);
                    }
                });
            }
        });
    }

    // region SCRIPT
    private void script() {

        // Warm-up: move to the platform and let the chunks there load and render before the first shot.
        server("warm-up", (level, player) -> {
            reset(level);
            flyPlayer(level, player, 0.5D, DY + 64.5D, 0.0D, 180.0F, 0.0F);
        }, 40);
        // -PshowcaseScenes=smallmods photographs only Oh My Gourd, Uneffectual and No Night Vision Flashing.
        if ("smallmods".equals(System.getProperty("thermal.showcase.scenes"))) {
            SmallModsShowcase.script(this);
            client(Minecraft::stop, 1);
            return;
        }
        // -PshowcaseScenes=legacy photographs only the Team CoFH legacy additions (LegacyShowcase).
        if ("legacy".equals(System.getProperty("thermal.showcase.scenes"))) {
            LegacyShowcase.script(this);
            client(Minecraft::stop, 1);
            return;
        }
        // -PshowcaseScenes=finish photographs only the content the port finished (FinishShowcase).
        if ("finish".equals(System.getProperty("thermal.showcase.scenes"))) {
            FinishShowcase.script(this);
            client(Minecraft::stop, 1);
            return;
        }

        // Archer's Paradox arrows (and Redstone Arsenal's flux arrow and trident), in flight.
        server("arrows in flight", this::arrowsInFlight, 12);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 180.0F, 0.0F), 10);
        shot("ap_arrows_in_flight");
        server("arrows in flight (above)", (level, player) -> tp(level, player, 0.5D, (DY + 70.5D), -2.0D, 180.0F, 45.0F), 5);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 180.0F, 45.0F), 10);
        shot("ap_arrows_in_flight_above");

        // Arrows stuck in an obsidian wall.
        server("arrows stuck", this::arrowsStuck, 60);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 146.0F, 8.0F), 10);
        shot("ap_arrows_stuck_wall");
        server("arrows stuck (close)", (level, player) -> tp(level, player, 2.0D, (DY + 64.5D), -6.5D, 150.0F, 10.0F), 5);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 150.0F, 10.0F), 10);
        shot("ap_arrows_stuck_wall_close");

        // Redstone Arsenal gear on the player, third person.
        server("flux armor", (level, player) -> {
            everyTick = null;
            reset(level);
            standPlayer(level, player, GameType.CREATIVE);
            equip(player, flux("flux_helmet"), flux("flux_chestplate"), flux("flux_leggings"), flux("flux_boots"));
            player.setItemSlot(EquipmentSlot.MAINHAND, flux("flux_sword"));
            player.setItemSlot(EquipmentSlot.OFFHAND, flux("flux_pickaxe"));
        }, 10);
        client(mc -> view(mc, CameraType.THIRD_PERSON_FRONT, true, 180.0F, 10.0F), 15);
        shot("rsa_flux_armor_front");
        client(mc -> view(mc, CameraType.THIRD_PERSON_BACK, true, 160.0F, 10.0F), 15);
        shot("rsa_flux_armor_back");
        server("empowered flux armor", (level, player) -> {
            equip(player, empowered(flux("flux_helmet")), empowered(flux("flux_chestplate")), empowered(flux("flux_leggings")), empowered(flux("flux_boots")));
            player.setItemSlot(EquipmentSlot.MAINHAND, empowered(flux("flux_sword")));
            player.setItemSlot(EquipmentSlot.OFFHAND, empowered(flux("flux_axe")));
        }, 10);
        client(mc -> view(mc, CameraType.THIRD_PERSON_FRONT, true, 200.0F, 10.0F), 15);
        shot("rsa_flux_armor_empowered_front");

        server("flux elytra", (level, player) -> {
            equip(player, ItemStack.EMPTY, flux("flux_elytra"), flux("flux_leggings"), flux("flux_boots"));
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }, 10);
        client(mc -> view(mc, CameraType.THIRD_PERSON_BACK, true, 150.0F, 15.0F), 15);
        shot("rsa_flux_elytra_back");
        client(mc -> view(mc, CameraType.THIRD_PERSON_FRONT, true, 200.0F, 10.0F), 15);
        shot("rsa_flux_elytra_front");
        server("empowered flux elytra", (level, player) -> player.setItemSlot(EquipmentSlot.CHEST, empowered(flux("flux_elytra"))), 10);
        client(mc -> view(mc, CameraType.THIRD_PERSON_BACK, true, 150.0F, 15.0F), 15);
        shot("rsa_flux_elytra_empowered_back");
        // Fall-flying: drop from 24 blocks up with the elytra and keep the server's glide flag set.
        server("flux elytra glide", (level, player) -> {
            player.setItemSlot(EquipmentSlot.CHEST, flux("flux_elytra"));
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.teleportTo(level, 0.5D, DY + 88.0D, 8.5D, 180.0F, 10.0F);
            target = null;
            everyTick = p -> {
                if (!p.isOnGround() && !p.isFallFlying()) {
                    p.startFallFlying();
                }
            };
        }, 12);
        client(mc -> view(mc, CameraType.THIRD_PERSON_BACK, true, 180.0F, 10.0F), 12);
        log(() -> "flux elytra glide: client fall flying = " + Minecraft.getInstance().player.isFallFlying());
        shot("rsa_flux_elytra_fall_flying_back");
        client(mc -> view(mc, CameraType.THIRD_PERSON_FRONT, true, 180.0F, 10.0F), 4);
        shot("rsa_flux_elytra_fall_flying_front");
        server("stand again", (level, player) -> {
            everyTick = null;
            standPlayer(level, player, GameType.CREATIVE);
        }, 10);

        // Held items: idle, then in use (blocking / pulling / throwing).
        heldItem("flux_shield", false, 0, "rsa_flux_shield_idle_front");
        heldItem("flux_shield", true, 20, "rsa_flux_shield_blocking_front");
        heldItem("flux_bow", true, 25, "rsa_flux_bow_pulling_front");
        heldItem("flux_crossbow", true, 12, "rsa_flux_crossbow_pulling_front");
        client(mc -> holdUse = true, 30);
        client(mc -> holdUse = false, 15);
        shot("rsa_flux_crossbow_loaded_front");
        heldItem("flux_trident", false, 0, "rsa_flux_trident_idle_front");
        heldItem("flux_trident", true, 20, "rsa_flux_trident_throwing_front");
        client(mc -> view(mc, CameraType.THIRD_PERSON_BACK, true, 135.0F, 10.0F), 10);
        shot("rsa_flux_trident_throwing_back");
        client(mc -> holdUse = false, 5);

        // First person with the HUD: the trident's hand model and its GUI icon in the hotbar.
        server("first person trident", (level, player) -> {
            equip(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.MAINHAND, flux("flux_trident"));
            player.setItemSlot(EquipmentSlot.OFFHAND, flux("flux_shield"));
            player.getInventory().setItem(1, flux("flux_bow"));
            player.getInventory().setItem(2, flux("flux_crossbow"));
            player.getInventory().setItem(3, flux("flux_sword"));
            player.getInventory().setItem(4, flux("flux_fishing_rod"));
            player.getInventory().setItem(5, flux("flux_wrench"));
            player.getInventory().setItem(6, flux("flux_quiver"));
            player.getInventory().setItem(7, item("archers_paradox", "challenge_arrow"));
            player.getInventory().setItem(8, flux("flux_hammer"));
        }, 10);
        client(mc -> view(mc, CameraType.FIRST_PERSON, false, 180.0F, 20.0F), 15);
        shot("rsa_flux_trident_first_person");
        client(mc -> holdUse = true, 20);
        shot("rsa_flux_trident_first_person_throwing");
        client(mc -> holdUse = false, 5);
        server("first person bow", (level, player) -> {
            player.setItemSlot(EquipmentSlot.MAINHAND, flux("flux_bow"));
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }, 10);
        client(mc -> holdUse = true, 18);
        shot("rsa_flux_bow_first_person_pulling");
        client(mc -> holdUse = false, 10);
        server("first person crossbow", (level, player) -> player.setItemSlot(EquipmentSlot.MAINHAND, flux("flux_crossbow")), 10);
        client(mc -> holdUse = true, 12);
        shot("rsa_flux_crossbow_first_person_charging");
        client(mc -> holdUse = true, 25);
        client(mc -> holdUse = false, 10);
        shot("rsa_flux_crossbow_first_person_loaded");

        // Thrown trident, in flight and stuck in the floor.
        server("thrown trident", this::thrownTrident, 40);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 180.0F, 25.0F), 10);
        shot("rsa_flux_trident_thrown");

        // Flux shielding HUD row: survival, charged armor.
        server("flux shielding hud", (level, player) -> {
            everyTick = null;
            reset(level);
            standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            equip(player, flux("flux_helmet"), flux("flux_chestplate"), flux("flux_leggings"), flux("flux_boots"));
            player.setItemSlot(EquipmentSlot.MAINHAND, flux("flux_sword"));
        }, 30);
        client(mc -> view(mc, CameraType.FIRST_PERSON, false, 180.0F, 10.0F), 20);
        shot("rsa_flux_shielding_hud");
        log(() -> "flux shielding HUD charges: " + cofh.redstonearsenal.util.FluxShieldingHelper.currentCharges + "/" + cofh.redstonearsenal.util.FluxShieldingHelper.maximumCharges);
        server("flux shielding hud, air", (level, player) -> everyTick = p -> p.setAirSupply(120), 30);
        shot("rsa_flux_shielding_hud_with_air");
        server("flux shielding hud, one charge left", (level, player) -> {
            everyTick = null;
            player.setAirSupply(player.getMaxAirSupply());
            equip(player, flux("flux_helmet"), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS));
        }, 30);
        shot("rsa_flux_shielding_hud_one_piece");

        // Ensorcellation Phalanx: blocking with a Phalanx shield must not widen the field of view.
        server("phalanx", (level, player) -> {
            reset(level);
            checkerWall(level);
            standPlayer(level, player, GameType.SURVIVAL);
            player.getInventory().clearContent();
            equip(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
        }, 30);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 180.0F, 0.0F), 30);
        fov("idle");
        shot("ensorc_fov_idle");
        server("plain shield", (level, player) -> player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHIELD)), 5);
        client(mc -> holdUse = true, 40);
        fov("blocking, plain shield");
        shot("ensorc_fov_blocking_plain_shield");
        client(mc -> holdUse = false, 30);
        server("phalanx shield", (level, player) -> {
            ItemStack shield = new ItemStack(Items.SHIELD);
            shield.enchant(enchantment("ensorcellation", "phalanx"), 3);
            player.setItemSlot(EquipmentSlot.MAINHAND, shield);
        }, 5);
        client(mc -> holdUse = true, 40);
        fov("blocking, Phalanx III shield");
        shot("ensorc_fov_blocking_phalanx_shield");
        client(mc -> holdUse = false, 30);
        server("phalanx flux shield", (level, player) -> {
            ItemStack shield = flux("flux_shield");
            shield.enchant(enchantment("ensorcellation", "phalanx"), 2);
            player.setItemSlot(EquipmentSlot.MAINHAND, shield);
        }, 5);
        client(mc -> holdUse = true, 40);
        fov("blocking, Phalanx II flux shield");
        shot("ensorc_fov_blocking_phalanx_flux_shield");
        client(mc -> view(mc, CameraType.THIRD_PERSON_FRONT, true, 180.0F, 10.0F), 10);
        shot("ensorc_phalanx_flux_shield_blocking_front");
        client(mc -> holdUse = false, 30);
        fov("released");

        // Tools Complement armor sets (and Redstone Arsenal's) on armor stands.
        server("armor stands", this::armorStands, 30);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 0.0F, 12.0F), 15);
        shot("tcom_rsa_armor_stands");
        server("armor stands (close)", (level, player) -> tp(level, player, -3.0D, (DY + 64.0D), 4.5D, 0.0F, 10.0F), 5);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 0.0F, 10.0F), 10);
        shot("tcom_armor_stands_close_left");
        server("armor stands (close right)", (level, player) -> tp(level, player, 3.5D, (DY + 64.0D), 4.5D, 0.0F, 10.0F), 5);
        client(mc -> view(mc, CameraType.FIRST_PERSON, true, 0.0F, 10.0F), 10);
        shot("tcom_rsa_armor_stands_close_right");

        // Creative tabs.
        server("creative", (level, player) -> {
            reset(level);
            standPlayer(level, player, GameType.CREATIVE);
            player.getInventory().clearContent();
            equip(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
        }, 20);
        client(mc -> view(mc, CameraType.FIRST_PERSON, false, 180.0F, 0.0F), 5);
        client(this::auditTabs, 2);
        client(this::auditTooltips, 2);
        tab("tools_complement", 0.0F, "creative_tools_complement_1");
        tab("tools_complement", 0.34F, "creative_tools_complement_2");
        tab("tools_complement", 0.67F, "creative_tools_complement_3");
        tab("tools_complement", 1.0F, "creative_tools_complement_4");
        tab("archers_paradox", 0.0F, "creative_archers_paradox");
        tab("redstone_arsenal", 0.0F, "creative_redstone_arsenal");
        tab("redstone_arsenal", 1.0F, "creative_redstone_arsenal_end");
        bookTab("combat", "creative_combat_ensorc_books");
        bookTab("tools", "creative_tools_ensorc_books");

        // Tooltips, drawn over the creative screen at fixed spots.
        tooltip("redstone_arsenal", "tooltip_rsa_sword_chestplate", false,
                () -> flux("flux_sword"), () -> flux("flux_chestplate"));
        tooltip("redstone_arsenal", "tooltip_rsa_sword_chestplate_details", true,
                () -> flux("flux_sword"), () -> flux("flux_chestplate"));
        tooltip("redstone_arsenal", "tooltip_rsa_trident_elytra_details", true,
                () -> flux("flux_trident"), () -> flux("flux_elytra"));
        tooltip("archers_paradox", "tooltip_ap_arrows", true,
                () -> item("archers_paradox", "explosive_arrow"), () -> item("archers_paradox", "challenge_arrow"));
        tooltip("tools_complement", "tooltip_tcom_tools", true,
                () -> item("tools_complement", "copper_excavator"), () -> item("tools_complement", "diamond_sickle"));
        tooltip("combat", "tooltip_ensorc_books", true,
                () -> book("ensorcellation", "phalanx", 3), () -> book("ensorcellation", "soulbound", 1));
        tooltip("combat", "tooltip_ensorc_books_2", true,
                () -> book("ensorcellation", "leech", 4), () -> book("ensorcellation", "quick_draw", 3));
        client(mc -> {
            tooltips.clear();
            CoreClientConfig.alwaysShowDetails = () -> false;
            mc.setScreen(null);
            ownScreen = false;
        }, 5);
        SmallModsShowcase.script(this);
        LegacyShowcase.script(this);
        FinishShowcase.script(this);
        client(Minecraft::stop, 1);
    }

    private void heldItem(String id, boolean use, int useTicks, String name) {

        server("held " + id, (level, player) -> {
            player.setItemSlot(EquipmentSlot.MAINHAND, flux(id));
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }, 10);
        client(mc -> {
            holdUse = false;
            view(mc, CameraType.THIRD_PERSON_FRONT, true, 215.0F, 8.0F);
        }, 10);
        if (use) {
            client(mc -> holdUse = true, useTicks);
        }
        shot(name);
        if (use && !id.equals("flux_crossbow") && !id.equals("flux_trident")) {
            client(mc -> holdUse = false, 10);
        }
    }

    void tab(String tabName, float scroll, String name) {

        client(mc -> {
            tooltips.clear();
            openTab(mc, tabName, scroll);
        }, 15);
        shot(name);
    }

    /**
     * Opens a vanilla tab scrolled to its first Ensorcellation book.
     */
    private void bookTab(String tabName, String name) {

        client(mc -> {
            tooltips.clear();
            openTab(mc, tabName, 0.0F);
            NonNullList<ItemStack> items = NonNullList.create();
            ((CreativeModeInventoryScreen) mc.screen).getMenu(); CreativeModeTab.TABS[((CreativeModeInventoryScreen) mc.screen).getSelectedTab()].fillItemList(items);
            int first = -1;
            for (int i = 0; i < items.size() && first < 0; ++i) {
                if (isEnsorcBook(items.get(i))) {
                    first = i;
                }
            }
            int rows = (items.size() + 8) / 9 - 5;
            float scroll = first < 0 || rows <= 0 ? 0.0F : Math.min(1.0F, (float) (first / 9) / rows);
            openTab(mc, tabName, scroll);
        }, 15);
        shot(name);
    }

    private static boolean isEnsorcBook(ItemStack stack) {

        if (!(stack.getItem() instanceof EnchantedBookItem)) {
            return false;
        }
        for (Enchantment enchantment : net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack).keySet()) {
            if ("ensorcellation".equals(Registry.ENCHANTMENT.getKey(enchantment).getNamespace())) {
                return true;
            }
        }
        return false;
    }

    @SafeVarargs
    final void tooltip(String tabName, String name, boolean details, Supplier<ItemStack>... stacks) {

        client(mc -> {
            CoreClientConfig.alwaysShowDetails = () -> details;
            openTab(mc, tabName, 0.0F);
            tooltips.clear();
            // Stacked down the left edge so long tooltips do not overlap.
            int y = 16;
            for (Supplier<ItemStack> supplier : stacks) {
                ItemStack stack = supplier.get();
                tooltips.add(new TooltipSpot(stack, 0, y));
                y += stack.getTooltipLines(mc.player, TooltipFlag.Default.NORMAL).size() * 10 + 14;
                logTooltip(mc, stack);
            }
        }, 10);
        shot(name);
    }

    private void fov(String label) {

        client(mc -> log(String.format(Locale.ROOT, "FOV modifier (%s): %.3f, movement speed %.3f", label,
                mc.player.getFieldOfViewModifier(), mc.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED))), 1);
    }

    void log(Supplier<String> line) {

        client(mc -> log(line.get()), 1);
    }
    // endregion

    // region SCENES
    private void arrowsInFlight(ServerLevel level, ServerPlayer player) {

        reset(level);
        level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, level.getServer());
        List<EntityType<?>> types = projectileTypes();
        int perRow = 4;
        for (int i = 0; i < types.size(); ++i) {
            int row = i / perRow;
            int col = i % perRow;
            double x = -3.0D + col * 2.0D;
            double y = (DY + 68.5D) - row * 1.2D;
            Entity entity = types.get(i).create(level);
            if (entity == null) {
                report.add("could not create " + Registry.ENTITY_TYPE.getKey(types.get(i)));
                continue;
            }
            entity.moveTo(x, y, -5.5D, -90.0F, 0.0F);
            entity.setNoGravity(true);
            entity.setDeltaMovement(0.002D, 0.0D, 0.0D);
            if (entity instanceof AbstractArrow arrow) {
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            }
            entity.setCustomName(Component.literal(label(types.get(i))));
            entity.setCustomNameVisible(true);
            level.addFreshEntity(entity);
        }
        flyPlayer(level, player, 0.5D, (DY + 64.5D), 0.0D, 180.0F, 0.0F);
        // Air drag would slow the arrows to a standstill, and an arrow without motion turns to face +Z; keep them
        // drifting along +X so each one stays side-on.
        everyTick = p -> keepDrifting(p.getLevel());
    }

    private static void keepDrifting(ServerLevel level) {

        for (Entity entity : level.getEntities((Entity) null, new AABB(ORIGIN).inflate(RADIUS), e -> e instanceof net.minecraft.world.entity.projectile.Projectile && e.isNoGravity())) {
            entity.setDeltaMovement(0.01D, 0.0D, 0.0D);
            entity.hurtMarked = true;
        }
    }

    private void arrowsStuck(ServerLevel level, ServerPlayer player) {

        everyTick = null;
        reset(level);
        for (int x = -6; x <= 6; ++x) {
            for (int y = 64 + DY; y <= 70 + DY; ++y) {
                level.setBlockAndUpdate(new BlockPos(x, y, -10), Blocks.OBSIDIAN.defaultBlockState());
            }
        }
        List<EntityType<?>> types = projectileTypes();
        int perRow = 6;
        for (int i = 0; i < types.size(); ++i) {
            int row = i / perRow;
            int col = i % perRow;
            double x = -4.5D + col * 1.8D;
            double y = (DY + 69.0D) - row * 1.6D;
            Entity entity = types.get(i).create(level);
            if (entity == null) {
                continue;
            }
            entity.moveTo(x, y, -7.5D, 180.0F, 0.0F);
            entity.setDeltaMovement(0.15D, 0.0D, -1.5D);
            if (entity instanceof AbstractArrow arrow) {
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            }
            entity.setCustomName(Component.literal(label(types.get(i))));
            entity.setCustomNameVisible(true);
            level.addFreshEntity(entity);
        }
        flyPlayer(level, player, 5.0D, (DY + 65.0D), -2.5D, 146.0F, 8.0F);
    }

    private void thrownTrident(ServerLevel level, ServerPlayer player) {

        reset(level);
        cofh.redstonearsenal.entity.ThrownFluxTrident flying = new cofh.redstonearsenal.entity.ThrownFluxTrident(level, player, flux("flux_trident"));
        flying.moveTo(-1.0D, (DY + 66.5D), -4.0D, 0.0F, 0.0F);
        flying.setNoGravity(true);
        flying.setDeltaMovement(0.002D, 0.0D, 0.0D);
        flying.pickup = AbstractArrow.Pickup.DISALLOWED;
        level.addFreshEntity(flying);
        cofh.redstonearsenal.entity.ThrownFluxTrident stuck = new cofh.redstonearsenal.entity.ThrownFluxTrident(level, player, empowered(flux("flux_trident")));
        stuck.moveTo(1.5D, (DY + 66.0D), -4.0D, 0.0F, 0.0F);
        stuck.setDeltaMovement(0.0D, -1.2D, 0.2D);
        stuck.pickup = AbstractArrow.Pickup.DISALLOWED;
        level.addFreshEntity(stuck);
        flyPlayer(level, player, 0.5D, (DY + 66.0D), 0.0D, 180.0F, 25.0F);
        everyTick = p -> keepDrifting(p.getLevel());
    }

    private void armorStands(ServerLevel level, ServerPlayer player) {

        reset(level);
        String[] metals = {"copper", "tin", "lead", "silver", "nickel", "bronze", "electrum", "invar", "constantan"};
        List<ItemStack[]> sets = new ArrayList<>();
        for (String metal : metals) {
            sets.add(new ItemStack[]{item("tools_complement", metal + "_helmet"), item("tools_complement", metal + "_chestplate"), item("tools_complement", metal + "_leggings"), item("tools_complement", metal + "_boots")});
        }
        sets.add(new ItemStack[]{flux("flux_helmet"), flux("flux_chestplate"), flux("flux_leggings"), flux("flux_boots")});
        sets.add(new ItemStack[]{ItemStack.EMPTY, flux("flux_elytra"), ItemStack.EMPTY, ItemStack.EMPTY});
        double spacing = 1.25D;
        double start = -spacing * (sets.size() - 1) / 2.0D;
        for (int i = 0; i < sets.size(); ++i) {
            ArmorStand stand = new ArmorStand(level, start + i * spacing + 0.5D, (DY + 64.0D), 10.5D);
            stand.setYRot(180.0F);
            stand.setYBodyRot(180.0F);
            stand.setYHeadRot(180.0F);
            net.minecraft.nbt.CompoundTag arms = new net.minecraft.nbt.CompoundTag();
            stand.addAdditionalSaveData(arms);
            arms.putBoolean("ShowArms", true);
            stand.readAdditionalSaveData(arms);
            ItemStack[] set = sets.get(i);
            stand.setItemSlot(EquipmentSlot.HEAD, set[0]);
            stand.setItemSlot(EquipmentSlot.CHEST, set[1]);
            stand.setItemSlot(EquipmentSlot.LEGS, set[2]);
            stand.setItemSlot(EquipmentSlot.FEET, set[3]);
            level.addFreshEntity(stand);
        }
        flyPlayer(level, player, 0.5D, (DY + 64.5D), 2.0D, 0.0F, 12.0F);
        report.add("armor stands, right to left in the shots: " + String.join(", ", metals) + ", flux armor, flux elytra");
    }

    private static void checkerWall(ServerLevel level) {

        for (int x = -12; x <= 12; ++x) {
            for (int y = 64 + DY; y <= 76 + DY; ++y) {
                Block block = ((x + y) & 1) == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE;
                if (x == 0 || y == 65 + DY) {
                    block = Blocks.RED_CONCRETE;
                }
                level.setBlockAndUpdate(new BlockPos(x, y, -8), block.defaultBlockState());
            }
        }
    }
    // endregion

    // region AUDITS
    private void auditTabs(Minecraft mc) {

        for (CreativeModeTab tab : CreativeModeTab.TABS) {
            if (tab == null || tab == CreativeModeTab.TAB_SEARCH || tab == CreativeModeTab.TAB_HOTBAR || tab == CreativeModeTab.TAB_INVENTORY) {
                continue;
            }
            NonNullList<ItemStack> items = NonNullList.create();
            tab.fillItemList(items);
            int books = 0;
            int addon = 0;
            for (ItemStack stack : items) {
                ResourceLocation key = Registry.ITEM.getKey(stack.getItem());
                if (isAddonNamespace(key.getNamespace())) {
                    ++addon;
                }
                if (stack.getItem() instanceof EnchantedBookItem) {
                    for (var entry : net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack).keySet()) {
                        if ("ensorcellation".equals(Registry.ENCHANTMENT.getKey(entry).getNamespace())) {
                            ++books;
                        }
                    }
                }
            }
            if (addon > 0 || books > 0) {
                report.add(String.format(Locale.ROOT, "tab %s (%s): %d add-on items, %d Ensorcellation books", tab.getRecipeFolderName(), tab.getDisplayName().getString(), addon, books));
            }
        }
        int ensorc = 0;
        for (Enchantment enchantment : Registry.ENCHANTMENT) {
            if ("ensorcellation".equals(Registry.ENCHANTMENT.getKey(enchantment).getNamespace())) {
                ++ensorc;
                String key = enchantment.getDescriptionId();
                if (!I18n.exists(key)) {
                    report.add("untranslated enchantment name: " + key);
                }
                if (!I18n.exists(key + ".desc")) {
                    report.add("missing enchantment description: " + key + ".desc");
                }
            }
        }
        report.add("Ensorcellation enchantments registered: " + ensorc);
    }

    private void auditTooltips(Minecraft mc) {

        int checked = 0;
        int noTab = 0;
        for (Item item : Registry.ITEM) {
            ResourceLocation key = Registry.ITEM.getKey(item);
            if (!isAddonNamespace(key.getNamespace())) {
                continue;
            }
            ++checked;
            if (item.getItemCategory() == null) {
                ++noTab;
                report.add("item without creative tab: " + key);
            }
            ItemStack stack = new ItemStack(item);
            for (boolean details : new boolean[]{false, true}) {
                CoreClientConfig.alwaysShowDetails = () -> details;
                for (Component line : stack.getTooltipLines(mc.player, TooltipFlag.Default.NORMAL)) {
                    String raw = untranslated(line);
                    if (raw != null) {
                        report.add("untranslated tooltip key on " + key + ": " + raw);
                    }
                }
            }
        }
        CoreClientConfig.alwaysShowDetails = () -> false;
        report.add("add-on items checked for tooltips: " + checked + " (" + noTab + " without a creative tab)");
    }

    private static String untranslated(Component component) {

        if (component.getContents() instanceof TranslatableContents translatable && !I18n.exists(translatable.getKey())) {
            return translatable.getKey();
        }
        for (Component sibling : component.getSiblings()) {
            String raw = untranslated(sibling);
            if (raw != null) {
                return raw;
            }
        }
        return null;
    }

    private void logTooltip(Minecraft mc, ItemStack stack) {

        StringBuilder line = new StringBuilder("tooltip ").append(Registry.ITEM.getKey(stack.getItem())).append(':');
        for (Component component : stack.getTooltipLines(mc.player, TooltipFlag.Default.NORMAL)) {
            line.append(" | ").append(component.getString());
        }
        report.add(line.toString());
    }

    private static boolean isAddonNamespace(String namespace) {

        return namespace.equals("archers_paradox") || namespace.equals("redstone_arsenal") || namespace.equals("tools_complement") || namespace.equals("ensorcellation");
    }
    // endregion

    // region HELPERS
    private static String label(EntityType<?> type) {

        ResourceLocation key = Registry.ENTITY_TYPE.getKey(type);
        String path = key.getPath().replace("_arrow", "");
        return key.getNamespace().equals("redstone_arsenal") ? "rsa:" + path : path;
    }

    private static List<EntityType<?>> projectileTypes() {

        List<EntityType<?>> types = new ArrayList<>();
        for (EntityType<?> type : Registry.ENTITY_TYPE) {
            if (Registry.ENTITY_TYPE.getKey(type).getNamespace().equals("archers_paradox")) {
                types.add(type);
            }
        }
        types.add(Registry.ENTITY_TYPE.get(new ResourceLocation("redstone_arsenal", "flux_arrow")));
        return types;
    }

    static void reset(ServerLevel level) {

        BlockPos min = ORIGIN.offset(-RADIUS, -1, -RADIUS);
        for (int x = min.getX(); x <= ORIGIN.getX() + RADIUS; ++x) {
            for (int z = min.getZ(); z <= ORIGIN.getZ() + RADIUS; ++z) {
                level.setBlockAndUpdate(new BlockPos(x, ORIGIN.getY() - 1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                for (int y = 0; y <= 16; ++y) {
                    BlockPos pos = new BlockPos(x, ORIGIN.getY() + y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        AABB box = new AABB(ORIGIN).inflate(RADIUS + 8);
        for (Entity entity : level.getEntities((Entity) null, box, e -> !(e instanceof Player))) {
            entity.discard();
        }
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
    }

    static void flyPlayer(ServerLevel level, ServerPlayer player, double x, double y, double z, float yaw, float pitch) {

        target = new Vec3(x, y, z);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, x, y, z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
    }

    static void tp(ServerLevel level, ServerPlayer player, double x, double y, double z, float yaw, float pitch) {

        player.teleportTo(level, x, y, z, yaw, pitch);
        target = new Vec3(x, y, z);
    }

    static void standPlayer(ServerLevel level, ServerPlayer player, GameType type) {

        player.setGameMode(type);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(level, 0.5D, (DY + 64.0D), 0.5D, 180.0F, 0.0F);
        target = new Vec3(0.5D, DY + 64.0D, 0.5D);
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
    }

    static void equip(ServerPlayer player, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {

        player.setItemSlot(EquipmentSlot.HEAD, head);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, feet);
    }

    static ItemStack item(String namespace, String path) {

        Item item = Registry.ITEM.get(new ResourceLocation(namespace, path));
        if (item == Items.AIR) {
            throw new IllegalStateException("No item " + namespace + ":" + path);
        }
        return new ItemStack(item);
    }

    /**
     * A fully charged Redstone Arsenal item.
     */
    private static ItemStack flux(String path) {

        ItemStack stack = item("redstone_arsenal", path);
        if (stack.getItem() instanceof IEnergyContainerItem energy) {
            energy.setEnergyStored(stack, energy.getMaxEnergyStored(stack));
        }
        return stack;
    }

    private static ItemStack empowered(ItemStack stack) {

        if (stack.getItem() instanceof IMultiModeItem modes) {
            modes.setMode(stack, 1);
        }
        return stack;
    }

    private static Enchantment enchantment(String namespace, String path) {

        Enchantment enchantment = Registry.ENCHANTMENT.get(new ResourceLocation(namespace, path));
        if (enchantment == null) {
            throw new IllegalStateException("No enchantment " + namespace + ":" + path);
        }
        return enchantment;
    }

    private static ItemStack book(String namespace, String path, int level) {

        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment(namespace, path), level));
    }

    void view(Minecraft mc, CameraType camera, boolean hideGui, float yaw, float pitch) {

        // Third-person shots zoom in (the camera stays 4 blocks away) so the player model fills the frame.
        mc.options.fov().set(camera.isFirstPerson() ? 70 : 45);
        mc.options.setCameraType(camera);
        mc.options.hideGui = hideGui;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    private void openTab(Minecraft mc, String tabName, float scroll) {

        CreativeModeTab target = null;
        for (CreativeModeTab tab : CreativeModeTab.TABS) {
            if (tab != null && tab.getRecipeFolderName().equals(tabName)) {
                target = tab;
            }
        }
        if (target == null) {
            for (CreativeModeTab tab : CreativeModeTab.TABS) {
                if (tab != null && tab.getRecipeFolderName().endsWith("." + tabName)) {
                    target = tab;
                }
            }
        }
        if (target == null) {
            throw new IllegalStateException("No creative tab " + tabName);
        }
        CreativeModeInventoryScreen screen = mc.screen instanceof CreativeModeInventoryScreen open ? open : new CreativeModeInventoryScreen(mc.player);
        if (mc.screen != screen) {
            ownScreen = true;
            mc.setScreen(screen);
        }
        try {
            Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
            select.setAccessible(true);
            CreativeGuiExtensions pages = (CreativeGuiExtensions) screen;
            while (pages.fabric_currentPage() > 0) {
                pages.fabric_previousPage();
            }
            for (int i = 0; i < 20 && screen.getSelectedTab() != target.getId(); ++i) {
                select.invoke(screen, target);
                if (screen.getSelectedTab() != target.getId()) {
                    pages.fabric_nextPage();
                }
            }
            if (screen.getSelectedTab() != target.getId()) {
                throw new IllegalStateException("Could not select creative tab " + tabName);
            }
            Field scrollOffs = CreativeModeInventoryScreen.class.getDeclaredField("scrollOffs");
            scrollOffs.setAccessible(true);
            scrollOffs.setFloat(screen, scroll);
            screen.getMenu().scrollTo(scroll);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    // endregion

    // region RUNNER
    interface ServerAction {

        void run(ServerLevel level, ServerPlayer player);

    }

    private record Step(Consumer<Minecraft> action, int delay) {

    }

    private record TooltipSpot(ItemStack stack, int x, int y) {

    }

    void client(Consumer<Minecraft> action, int delay) {

        steps.add(new Step(action, delay));
    }

    void server(String label, ServerAction action, int delay) {

        serverOnly(label, action, delay);
        awaitScene();
    }

    /**
     * Waits until the client player is at the scene's position and every chunk mesh around it is built, so a shot
     * never catches the terrain the player came from.
     */
    private void awaitScene() {

        steps.add(new Step(mc -> {
            awaiting = m -> {
                Vec3 at = target;
                return at == null || m.player.position().distanceTo(at) < 2.0D && m.level.hasChunkAt(new BlockPos(at)) && m.levelRenderer.hasRenderedAllChunks();
            };
            awaitTicks = 400;
        }, 5));
    }

    private void serverOnly(String label, ServerAction action, int delay) {

        steps.add(new Step(mc -> {
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                try {
                    action.run(server.overworld(), player);
                } catch (RuntimeException e) {
                    report.add("scene '" + label + "' failed: " + e);
                    throw e;
                }
            });
        }, delay));
    }

    void shot(String name) {

        steps.add(new Step(mc -> {
            Path file = outDir.resolve(name + ".png");
            try {
                Files.createDirectories(outDir);
                try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(file);
                }
                report.add("shot " + file.getFileName());
            } catch (IOException e) {
                throw new IllegalStateException("Could not write " + file, e);
            }
        }, 2));
    }

    private void log(String line) {

        report.add(line);
    }

    private void tick(Minecraft mc) {

        mc.getToasts().clear();
        mc.gui.getChat().clearMessages(false);
        mc.options.pauseOnLostFocus = false;
        if (mc.player == null) {
            // A normal world from the Create World screen: the mods' datapack worldgen (Thermal's ores) is only in the
            // registries when the world is created the way a player creates it; RegistryAccess.builtinCopy() lacks it.
            if (started && mc.screen instanceof CreateWorldScreen create && ++createTicks == 20) {
                try {
                    Field button = CreateWorldScreen.class.getDeclaredField("createButton");
                    button.setAccessible(true);
                    ((Button) button.get(create)).onPress();
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
            if (!started && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
                started = true;
                prepare(mc);
                CreateWorldScreen.openFresh(mc, null);
            }
            return;
        }
        if (mc.screen != null && !keepScreen && !(keepScreens && mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen) && !(ownScreen && (mc.screen instanceof CreativeModeInventoryScreen || mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen))) {
            if (!(mc.screen instanceof ReceivingLevelScreen) || ready) {
                mc.setScreen(null);
            }
        }
        if (mc.getSingleplayerServer() == null || mc.level == null) {
            return;
        }
        ready = true;
        LocalPlayer player = mc.player;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        player.yHeadRotO = yaw;
        player.yBodyRot = yaw;
        player.yBodyRotO = yaw;
        mc.options.keyUse.setDown(holdUse);
        if (mc.screen != null) {
            parkCursor(mc);
        }
        if (everyTick != null) {
            Consumer<ServerPlayer> action = everyTick;
            mc.getSingleplayerServer().execute(() -> action.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0)));
        }
        if (wait > 0) {
            --wait;
            return;
        }
        if (awaiting != null) {
            if (!awaiting.test(mc) && --awaitTicks > 0) {
                return;
            }
            if (awaitTicks <= 0) {
                report.add("step " + stepIndex + ": scene not ready after 400 ticks (player at " + mc.player.position() + ", target " + target + ")");
            }
            awaiting = null;
            wait = 10;
            return;
        }
        if (stepIndex >= steps.size()) {
            return;
        }
        Step step = steps.get(stepIndex++);
        try {
            step.action.accept(mc);
        } catch (RuntimeException e) {
            report.add("step " + (stepIndex - 1) + " failed: " + e);
            writeReport();
            throw e;
        }
        wait = step.delay;
        if (stepIndex >= steps.size()) {
            writeReport();
        }
    }

    /**
     * Keeps the screen's mouse position in the top-left corner, so a real cursor resting over the window does not
     * hover a slot and draw a stray tooltip into the shot.
     */
    private static void parkCursor(Minecraft mc) {

        try {
            for (String name : new String[]{"xpos", "ypos"}) {
                Field field = net.minecraft.client.MouseHandler.class.getDeclaredField(name);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, 0.0D);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void writeReport() {

        try {
            Files.createDirectories(outDir);
            Files.write(outDir.resolve("report.txt"), report);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void prepare(Minecraft mc) {

        mc.options.hideGui = true;
        mc.options.renderDebug = false;
        mc.options.pauseOnLostFocus = false;
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.options.gamma().set(1.0D);
        mc.options.narrator().set(NarratorStatus.OFF);
        mc.options.fov().set(70);
        mc.options.save();
    }
    // endregion
}
