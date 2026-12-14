package cofh.gametest.client;

import cofh.lib.fluid.FluidAttributes;
import com.mojang.blaze3d.platform.NativeImage;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.runtime.EmiReloadLog;
import dev.emi.emi.runtime.EmiReloadManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.thermal.core.ThermalCore.BLOCKS;

/**
 * Development-only client check, run by {@code runAutotestClient} ({@code -Dthermal.autotest=true}). It creates a
 * superflat creative world, places Thermal's machines, dynamos and devices and a pool of every CoFH fluid, then takes
 * screenshots: the machine row, the camera inside each fluid (fog colour and distance, overlay), a boat on crude oil,
 * a machine screen with EMI beside it (exclusion areas), and, when EMI is installed, every Thermal EMI category.
 * Writes {@code autotest/report.txt} and the screenshots under the run directory, then closes the game.
 */
public class ThermalAutotestClient implements ClientModInitializer {

    private static final int TIMEOUT_TICKS = 20 * 600;
    private static final BlockPos ORIGIN = new BlockPos(0, 200, 0);

    private final Path outDir = Path.of("autotest");
    private final List<String> report = new ArrayList<>();
    private final List<Runnable> steps = new ArrayList<>();
    private final List<Fluid> fluids = new ArrayList<>();
    private final List<Block> machines = new ArrayList<>();

    private boolean started;
    private boolean creating;
    private boolean sceneBuilt;
    private boolean failed;
    private boolean done;
    private int ticks;
    private int wait;
    private int step;

    @Override
    public void onInitializeClient() {

        if (Boolean.getBoolean("thermal.autotest")) {
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        }
    }

    /**
     * Presses "Create New World" in creative mode, through the screen's private methods (development runs only).
     */
    private void createWorld(CreateWorldScreen screen) {

        try {
            Method setGameMode = null;
            for (Method method : CreateWorldScreen.class.getDeclaredMethods()) {
                if (method.getName().equals("setGameMode") && method.getParameterCount() == 1) {
                    setGameMode = method;
                }
            }
            if (setGameMode == null) {
                throw new NoSuchMethodException("CreateWorldScreen.setGameMode");
            }
            setGameMode.setAccessible(true);
            @SuppressWarnings ({"unchecked", "rawtypes"})
            Object creative = Enum.valueOf((Class) setGameMode.getParameterTypes()[0], "CREATIVE");
            setGameMode.invoke(screen, creative);
            Field nameEdit = CreateWorldScreen.class.getDeclaredField("nameEdit");
            nameEdit.setAccessible(true);
            ((EditBox) nameEdit.get(screen)).setValue("thermal-autotest");
            Method onCreate = CreateWorldScreen.class.getDeclaredMethod("onCreate");
            onCreate.setAccessible(true);
            onCreate.invoke(screen);
        } catch (ReflectiveOperationException e) {
            fail("could not create the world: " + e);
            finish(Minecraft.getInstance());
        }
    }

    private void tick(Minecraft minecraft) {

        if (done) {
            return;
        }
        minecraft.getToasts().clear();
        if (minecraft.screen instanceof PauseScreen) {
            // The window may start unfocused; a paused integrated server would stall the steps.
            minecraft.setScreen(null);
        }
        if (minecraft.player == null) {
            if (!started && minecraft.getOverlay() == null && minecraft.screen instanceof TitleScreen) {
                started = true;
                prepareOptions(minecraft);
                // The real create-world flow, so datapack worldgen (Thermal's placed features) is loaded.
                CreateWorldScreen.openFresh(minecraft, null);
            } else if (started && !creating && minecraft.screen instanceof CreateWorldScreen screen) {
                creating = true;
                createWorld(screen);
            }
            return;
        }
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        if (++ticks > TIMEOUT_TICKS) {
            fail("autotest did not finish within 10 minutes (step " + step + " of " + steps.size() + ")");
            finish(minecraft);
            return;
        }
        if (!sceneBuilt) {
            if (minecraft.screen != null) {
                return;
            }
            sceneBuilt = true;
            collect();
            server.execute(() -> buildScene(server.overworld()));
            planSteps(minecraft, server);
            wait = 60;
            return;
        }
        if (wait > 0) {
            --wait;
            return;
        }
        if (step >= steps.size()) {
            finish(minecraft);
            return;
        }
        steps.get(step++).run();
    }

    // region SCENE
    private void collect() {

        for (ResourceLocation id : Registry.BLOCK.keySet()) {
            String path = id.getPath();
            if (id.getNamespace().equals(ID_THERMAL) && (path.startsWith("machine_") || path.startsWith("dynamo_") || path.startsWith("device_"))
                    && !path.equals("machine_frame") && !path.startsWith("machine_frame")) {
                machines.add(Registry.BLOCK.get(id));
            }
        }
        for (Fluid fluid : Registry.FLUID) {
            if (FluidAttributes.isCoFH(fluid) && fluid instanceof FlowingFluid flowing && flowing.getSource() == fluid
                    && !fluid.defaultFluidState().createLegacyBlock().isAir()) {
                fluids.add(fluid);
            }
        }
    }

    private void buildScene(ServerLevel level) {

        level.setDayTime(6000);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        level.setWeatherParameters(6000, 0, false, false);
        // Machines in two rows of a wall at z = 6, facing the camera at the origin (they face north by default).
        for (int i = 0; i < machines.size(); ++i) {
            BlockPos pos = ORIGIN.offset(i % 12 - 6, i / 12, 6);
            level.setBlock(pos, machines.get(i).defaultBlockState(), 3);
        }
        // A glass-walled pool of each CoFH fluid, 4 deep, along x at z = -20.
        for (int i = 0; i < fluids.size(); ++i) {
            BlockPos corner = poolCorner(i);
            for (int x = -1; x <= 3; ++x) {
                for (int z = -1; z <= 3; ++z) {
                    for (int y = -1; y <= 4; ++y) {
                        BlockPos pos = corner.offset(x, y, z);
                        boolean wall = x == -1 || x == 3 || z == -1 || z == 3 || y == -1;
                        if (wall) {
                            level.setBlock(pos, Blocks.GLASS.defaultBlockState(), 2);
                        } else {
                            level.setBlock(pos, y == 4 ? Blocks.AIR.defaultBlockState() : fluids.get(i).defaultFluidState().createLegacyBlock(), 2);
                        }
                    }
                }
            }
        }
    }

    private static BlockPos poolCorner(int index) {

        return ORIGIN.offset(index * 6 - 40, -4, -20);
    }

    private void planSteps(Minecraft minecraft, MinecraftServer server) {

        // 1. The machine row, from the origin looking south.
        steps.add(() -> {
            teleport(server, ORIGIN.getX() + 0.5, ORIGIN.getY(), ORIGIN.getZ() + 0.5, 0.0F, 15.0F);
            wait = 20;
        });
        steps.add(() -> awaitChunks(minecraft, () -> capture(minecraft, "machines")));

        // 2. Inside every fluid: eyes one block under the surface, looking along the pool.
        steps.add(() -> {
            int at = step;
            for (int i = 0; i < fluids.size(); ++i) {
                final int index = i;
                steps.add(at++, () -> {
                    BlockPos corner = poolCorner(index);
                    // Spectators keep the fluid's fog and overlay but not its effects (Resonant Ender teleports).
                    gameMode(server, GameType.SPECTATOR);
                    teleport(server, corner.getX() + 1.5, corner.getY() + 1.0, corner.getZ() + 0.3, 0.0F, 0.0F);
                    wait = 30;
                });
                steps.add(at++, () -> {
                    Fluid fluid = fluids.get(index);
                    BlockPos eyes = minecraft.gameRenderer.getMainCamera().getBlockPosition();
                    boolean inFluid = minecraft.level.getFluidState(eyes).getType().isSame(fluid);
                    report.add("fluid " + Registry.FLUID.getKey(fluid) + ": camera " + (inFluid ? "inside the fluid" : "NOT inside the fluid"));
                    if (!inFluid) {
                        failed = true;
                    }
                    capture(minecraft, "fluid_" + Registry.FLUID.getKey(fluid).getPath());
                });
            }
        });

        // 3. A boat on crude oil.
        steps.add(() -> {
            gameMode(server, GameType.CREATIVE);
            int crude = indexOf(new ResourceLocation(ID_THERMAL, "crude_oil"));
            if (crude < 0) {
                report.add("boat: no crude oil fluid");
                return;
            }
            BlockPos corner = poolCorner(crude);
            server.execute(() -> {
                ServerLevel level = server.overworld();
                Boat boat = new Boat(level, corner.getX() + 1.5, corner.getY() + 3.6, corner.getZ() + 1.5);
                level.addFreshEntity(boat);
            });
            teleport(server, corner.getX() + 1.5, corner.getY() + 5.0, corner.getZ() - 3.5, 0.0F, 35.0F);
            wait = 80;
        });
        steps.add(() -> {
            int crude = indexOf(new ResourceLocation(ID_THERMAL, "crude_oil"));
            if (crude >= 0) {
                BlockPos corner = poolCorner(crude);
                ServerLevel level = server.overworld();
                List<Boat> boats = level.getEntities(EntityType.BOAT, new AABB(corner).inflate(4), b -> true);
                String where = boats.isEmpty() ? "missing" : String.format("y=%.2f (surface y=%d)", boats.get(0).getY(), corner.getY() + 4);
                boolean floats = !boats.isEmpty() && boats.get(0).getY() >= corner.getY() + 3.4;
                report.add("boat on crude oil: " + (floats ? "floats" : "SINKS") + " at " + where);
                if (!floats) {
                    failed = true;
                }
                capture(minecraft, "boat_crude_oil");
            }
        });

        // 4. A machine screen next to EMI's panels.
        steps.add(() -> {
            minecraft.options.hideGui = false;
            teleport(server, ORIGIN.getX() + 0.5, ORIGIN.getY(), ORIGIN.getZ() + 0.5, 0.0F, 15.0F);
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                BlockPos pulverizer = machinePos(BLOCKS.get("machine_pulverizer"));
                if (pulverizer != null) {
                    // Right-click the machine, as a player would.
                    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pulverizer), Direction.NORTH, pulverizer, false);
                    server.overworld().getBlockState(pulverizer).use(server.overworld(), player, InteractionHand.MAIN_HAND, hit);
                }
            });
            wait = 30;
        });
        steps.add(() -> {
            report.add("machine screen: " + (minecraft.screen == null ? "NOT open" : minecraft.screen.getClass().getSimpleName()));
            if (minecraft.screen == null) {
                failed = true;
            }
            capture(minecraft, "screen_pulverizer");
            if (minecraft.player != null) {
                minecraft.player.closeContainer();
            }
            wait = 10;
        });

        // 5. Every Thermal EMI category.
        if (FabricLoader.getInstance().isModLoaded("emi")) {
            steps.add(() -> EmiSteps.plan(this, minecraft));
        } else {
            report.add("emi: not installed, categories skipped");
        }
    }

    private int indexOf(ResourceLocation fluid) {

        for (int i = 0; i < fluids.size(); ++i) {
            if (Registry.FLUID.getKey(fluids.get(i)).equals(fluid)) {
                return i;
            }
        }
        return -1;
    }

    private BlockPos machinePos(Block block) {

        int i = machines.indexOf(block);
        return i < 0 ? null : ORIGIN.offset(i % 12 - 6, i / 12, 6);
    }

    private void gameMode(MinecraftServer server, GameType type) {

        server.execute(() -> server.getPlayerList().getPlayers().get(0).setGameMode(type));
    }

    private void teleport(MinecraftServer server, double x, double y, double z, float yaw, float pitch) {

        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.connection.teleport(x, y, z, yaw, pitch);
        });
    }

    private void awaitChunks(Minecraft minecraft, Runnable then) {

        ChunkRenderDispatcher dispatcher = minecraft.levelRenderer.getChunkRenderDispatcher();
        boolean idle = dispatcher != null && dispatcher.getToBatchCount() == 0 && dispatcher.getToUpload() == 0 && dispatcher.isQueueEmpty();
        if (idle) {
            then.run();
        } else {
            --step; // retry this step next tick
        }
    }
    // endregion

    // region EMI
    /**
     * EMI types are touched only here, so the autotest runs without EMI too.
     */
    private static final class EmiSteps {

        /**
         * Namespaces of the mods this jar provides.
         */
        private static final Pattern THERMAL_ID = Pattern.compile("\\b(thermal|thermaldynamics|cofh_core|thermal_foundation|thermal_expansion|thermal_innovation|"
                + "thermal_cultivation|thermal_locomotion|thermal_integration|tools_complement|archers_paradox|ensorcellation|redstone_arsenal):");

        /**
         * Duplicate recipe ids among Thermal's EMI recipes, and the EMI reload warnings (dev mode) that concern Thermal:
         * its recipes and categories, and untranslated tags that Thermal's data defines. All warnings are written to
         * {@code autotest/emi_warnings.txt}; Thermal's must be zero.
         */
        static void audit(ThermalAutotestClient test) {

            Map<ResourceLocation, Integer> ids = new TreeMap<>();
            for (EmiRecipe recipe : EmiApi.getRecipeManager().getRecipes()) {
                ResourceLocation id = recipe.getId();
                if (id != null && THERMAL_ID.matcher(id + " ").lookingAt()) {
                    ids.merge(id, 1, Integer::sum);
                }
            }
            List<String> duplicates = ids.entrySet().stream().filter(e -> e.getValue() > 1).map(e -> e.getValue() + "x " + e.getKey()).toList();
            test.report.add("emi recipe ids (Thermal): " + ids.size() + " unique, " + duplicates.size() + " duplicated");
            duplicates.stream().limit(30).forEach(d -> test.report.add("  duplicate id " + d));

            Set<String> tags = thermalTags();
            List<String> warnings = List.copyOf(EmiReloadLog.warnings);
            List<String> thermal = warnings.stream().filter(w -> concernsThermal(w, tags)).toList();
            test.report.add("emi warnings: " + warnings.size() + " in total, " + thermal.size() + " from Thermal");
            thermal.stream().limit(60).forEach(w -> test.report.add("  warning " + w));
            try {
                Files.createDirectories(test.outDir);
                Files.write(test.outDir.resolve("emi_warnings.txt"), warnings, StandardCharsets.UTF_8);
            } catch (IOException e) {
                test.fail("could not write emi_warnings.txt: " + e);
            }
            if (!duplicates.isEmpty() || !thermal.isEmpty()) {
                test.failed = true;
            }
        }

        private static boolean concernsThermal(String warning, Set<String> tags) {

            int tag = warning.indexOf('#');
            if (warning.startsWith("Untranslated tag") && tag >= 0) {
                return tags.contains(warning.substring(tag).trim());
            }
            return THERMAL_ID.matcher(warning).find();
        }

        /**
         * Every tag Thermal's data defines or adds to, as {@code #namespace:path}.
         */
        private static Set<String> thermalTags() {

            Set<String> tags = new HashSet<>();
            for (Path root : FabricLoader.getInstance().getModContainer(ID_THERMAL).orElseThrow().getRootPaths()) {
                Path data = root.resolve("data");
                if (!Files.isDirectory(data)) {
                    continue;
                }
                try (Stream<Path> files = Files.walk(data)) {
                    files.filter(f -> f.toString().endsWith(".json")).forEach(f -> {
                        Path relative = data.relativize(f);
                        if (relative.getNameCount() > 3 && relative.getName(1).toString().equals("tags")) {
                            String path = relative.subpath(3, relative.getNameCount()).toString().replace('\\', '/');
                            tags.add("#" + relative.getName(0) + ":" + path.substring(0, path.length() - 5));
                        }
                    });
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
            return tags;
        }

        static void plan(ThermalAutotestClient test, Minecraft minecraft) {

            if (!EmiReloadManager.isLoaded()) {
                --test.step;
                return;
            }
            List<EmiRecipeCategory> categories = EmiApi.getRecipeManager().getCategories().stream()
                    .filter(c -> c.getId().getNamespace().equals(ID_THERMAL))
                    .toList();
            test.report.add("emi: " + categories.size() + " Thermal categories");
            audit(test);
            int at = test.step;
            for (EmiRecipeCategory category : categories) {
                List<EmiRecipe> recipes = EmiApi.getRecipeManager().getRecipes(category);
                int workstations = EmiApi.getRecipeManager().getWorkstations(category).size();
                test.report.add(String.format("emi %s: %d recipes, %d workstations%s", category.getId(), recipes.size(), workstations,
                        recipes.isEmpty() ? " (EMPTY)" : ""));
                if (recipes.isEmpty() || workstations == 0) {
                    test.failed = true;
                }
                if (recipes.isEmpty()) {
                    continue;
                }
                test.steps.add(at++, () -> {
                    EmiApi.displayRecipeCategory(category);
                    test.wait = 15;
                });
                test.steps.add(at++, () -> {
                    test.capture(minecraft, "emi_" + category.getId().getPath());
                    minecraft.setScreen(null);
                    test.wait = 5;
                });
            }
        }

    }
    // endregion

    // region HELPERS
    private void capture(Minecraft minecraft, String name) {

        NativeImage image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget());
        try {
            Files.createDirectories(outDir);
            image.writeToFile(outDir.resolve(name + ".png"));
            report.add("screenshot " + name + ".png");
        } catch (IOException e) {
            fail(name + ": could not write the screenshot: " + e);
        } finally {
            image.close();
        }
    }

    private void fail(String message) {

        failed = true;
        report.add("FAIL " + message);
    }

    private void finish(Minecraft minecraft) {

        done = true;
        report.add(0, failed ? "result: FAIL" : "result: ok");
        try {
            Files.createDirectories(outDir);
            Files.write(outDir.resolve("report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
        minecraft.stop();
    }

    private static void prepareOptions(Minecraft minecraft) {

        minecraft.options.hideGui = true;
        minecraft.options.renderDebug = false;
        minecraft.options.tutorialStep = TutorialSteps.NONE;
        minecraft.options.narrator().set(NarratorStatus.OFF);
        minecraft.options.renderDistance().set(6);
        minecraft.options.simulationDistance().set(6);
        minecraft.options.cloudStatus().set(CloudStatus.OFF);
        minecraft.options.particles().set(ParticleStatus.MINIMAL);
        minecraft.options.bobView().set(false);
        minecraft.options.fov().set(70);
        minecraft.options.guiScale().set(2);
        minecraft.options.pauseOnLostFocus = false;
        minecraft.options.save();
    }
    // endregion
}
