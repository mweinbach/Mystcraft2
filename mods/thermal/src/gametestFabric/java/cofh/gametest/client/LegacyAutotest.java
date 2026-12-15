package cofh.gametest.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development-only in-game check of the Thermal Expansion / Foundation 1.12 legacy content, enabled with
 * {@code -Dthermalexpansion.autotest=true} (the {@code runLegacyAutotestClient} task). It creates a superflat creative
 * world, lets every {@link Section} build its row (each part of the port adds one section to {@link #SECTIONS}) and
 * screenshots each step into {@code autotest/} in the run directory, with a report. Never part of the production jar.
 */
public final class LegacyAutotest implements ClientModInitializer {

    static final Logger LOG = LoggerFactory.getLogger("thermalexpansion-autotest");
    public static final int Y = 200;
    static final int SETTLE_TICKS = 30;

    /** A part's scene: its blocks in the rows z = zStart .. zStart + 9, and the screenshots of them. */
    public interface Section {

        void build(ServerLevel level, int z);

        void steps(LegacyAutotest test, int z);

    }

    /** Every part adds its section here (one line each). */
    static final List<Section> SECTIONS = List.of(
            new LegacyAutotestCells(),
            new LegacyAutotestStorage(),
            new LegacyAutotestTesseract(),
            new LegacyAutotestMachineTiers(),
            new LegacyAutotestDynamoTiers(),
            new LegacyAutotestElementals(),
            new LegacyAutotest1710Plates(),
            new LegacyAutotest1710Lights(),
            new LegacyAutotest1710Devices(),
            new LegacyAutotestEquipment(),
            new LegacyAutotestDevices(),
            new LegacyAutotestApparatus()
    );

    public record Step(String name, Consumer<ServerLevel> server, Consumer<Minecraft> client, double x, double y, double z, float yaw, float pitch, int delay, boolean gui) {

    }

    private final Path outDir = Path.of("autotest");
    public final List<String> report = java.util.Collections.synchronizedList(new ArrayList<>());
    private final List<Step> steps = new ArrayList<>();
    private boolean started;
    private boolean built;
    private int step = -1;
    private int waited;
    private int stable;
    private int ticks;
    private int createTicks;
    private boolean done;

    @Override
    public void onInitializeClient() {

        if (Boolean.getBoolean("thermalexpansion.autotest")) {
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
            for (int i = 0; i < SECTIONS.size(); i++) {
                SECTIONS.get(i).steps(this, i * 10);
            }
        }
    }

    // region STEP BUILDERS
    public void step(Step step) {

        steps.add(step);
    }

    /** A world shot from (cx, cy, cz) looking at (tx, ty, tz), with the HUD hidden. */
    public void cam(String name, Consumer<ServerLevel> server, double cx, double cy, double cz, double tx, double ty, double tz, int delay) {

        double dx = tx - cx, dy = ty - cy, dz = tz - cz;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        steps.add(new Step(name, server, mc -> {
        }, cx, cy - 1.62, cz, yaw, pitch, delay, false));
    }

    /** A screen shot: {@code name} must start with {@code gui_} so the step waits for a screen to open. */
    public void gui(String name, Consumer<ServerLevel> server, Consumer<Minecraft> client, double x, double y, double z, int delay) {

        steps.add(new Step(name, server, client, x, y, z, 180, 30, delay, true));
    }

    public static ServerPlayer serverPlayer(ServerLevel level) {

        return level.getServer().getPlayerList().getPlayers().get(0);
    }
    // endregion

    static void buildScene(ServerLevel level) {

        level.setDayTime(6000);
        level.getServer().getPlayerList().getPlayers().forEach(p -> p.setGameMode(GameType.CREATIVE));
        int depth = Math.max(10, SECTIONS.size() * 10);
        for (int x = -6; x <= 40; x++) {
            for (int z = -6; z <= depth + 6; z++) {
                level.setBlock(new BlockPos(x, Y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = Y; y < Y + 6; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        for (int i = 0; i < SECTIONS.size(); i++) {
            SECTIONS.get(i).build(level, i * 10);
        }
    }

    private void tick(Minecraft mc) {

        if (done) {
            return;
        }
        mc.getToasts().clear();
        if (mc.player == null) {
            if (started && mc.screen instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen create && ++createTicks == 20) {
                try {
                    java.lang.reflect.Field button = net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.class.getDeclaredField("createButton");
                    button.setAccessible(true);
                    ((net.minecraft.client.gui.components.Button) button.get(create)).onPress();
                } catch (ReflectiveOperationException e) {
                    error("pressing Create World", e);
                    finish(mc);
                }
            }
            if (!started && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
                started = true;
                mc.options.cloudStatus().set(CloudStatus.OFF);
                mc.options.pauseOnLostFocus = false;
                mc.options.particles().set(ParticleStatus.MINIMAL);
                mc.options.renderDistance().set(6);
                net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, null);
            }
            return;
        }
        if (mc.getSingleplayerServer() == null) {
            return;
        }
        if (++ticks > 20 * 900) {
            report.add("FAIL: did not finish within 15 minutes");
            finish(mc);
            return;
        }
        ServerLevel level = mc.getSingleplayerServer().overworld();
        if (!built) {
            if (mc.screen != null) {
                return;
            }
            built = true;
            mc.getSingleplayerServer().execute(() -> {
                try {
                    buildScene(level);
                    report.add("scene built");
                } catch (Throwable t) {
                    error("building the scene", t);
                }
            });
            return;
        }
        if (step < 0) {
            if (ticks < 60) {
                return;
            }
            next(mc, level);
            return;
        }
        if (step >= steps.size()) {
            finish(mc);
            return;
        }
        Step current = steps.get(step);
        waited++;
        boolean wantsScreen = current.name().startsWith("gui_");
        if (waited < current.delay() || !settled(mc) || (wantsScreen && mc.screen == null && waited < 100)) {
            if (waited > 20 * 60) {
                report.add(current.name() + ": chunks did not settle, capturing anyway");
            } else {
                return;
            }
        }
        capture(mc, current);
        next(mc, level);
    }

    private void next(Minecraft mc, ServerLevel level) {

        step++;
        waited = 0;
        stable = 0;
        if (step >= steps.size()) {
            return;
        }
        Step s = steps.get(step);
        mc.options.hideGui = !s.gui();
        try {
            s.client().accept(mc);
        } catch (Throwable t) {
            error(s.name() + " (client)", t);
        }
        mc.getSingleplayerServer().execute(() -> {
            try {
                ServerPlayer player = serverPlayer(level);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                if (!Double.isNaN(s.x())) {
                    player.teleportTo(level, s.x(), s.y(), s.z(), s.yaw(), s.pitch());
                }
                s.server().accept(level);
            } catch (Throwable t) {
                error(s.name() + " (server)", t);
            }
        });
    }

    private boolean settled(Minecraft mc) {

        ChunkRenderDispatcher dispatcher = mc.levelRenderer.getChunkRenderDispatcher();
        boolean idle = dispatcher != null && dispatcher.getToBatchCount() == 0 && dispatcher.getToUpload() == 0 && dispatcher.isQueueEmpty();
        stable = idle ? stable + 1 : 0;
        return stable >= SETTLE_TICKS / 3;
    }

    private void capture(Minecraft mc, Step s) {

        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(outDir);
            image.writeToFile(outDir.resolve(String.format("%02d_%s.png", step, s.name())));
            report.add(s.name() + ": captured" + (mc.screen != null ? " (screen " + mc.screen.getClass().getSimpleName() + ")" : ""));
        } catch (IOException e) {
            error(s.name() + " screenshot", e);
        }
    }

    public void error(String what, Throwable t) {

        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        report.add("ERROR " + what + ": " + sw.toString().lines().limit(12).reduce((a, b) -> a + "\n    " + b).orElse(""));
        LOG.error("autotest error in {}", what, t);
    }

    private void finish(Minecraft mc) {

        done = true;
        try {
            Files.createDirectories(outDir);
            Files.write(outDir.resolve("report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.error("could not write the autotest report", e);
        }
        report.forEach(line -> LOG.info("[autotest] {}", line));
        mc.stop();
    }

}
