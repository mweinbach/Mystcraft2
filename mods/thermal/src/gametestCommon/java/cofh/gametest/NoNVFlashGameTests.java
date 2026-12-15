package cofh.gametest;

import cofh.lib.config.ConfigBuilder;
import cofh.nonvflash.Config;
import cofh.nonvflash.NoNVFlash;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Checks for No Night Vision Flashing. {@code GameRenderer.getNightVisionScale} is wrapped by a client mixin
 * ({@code cofh.nonvflash.mixin.GameRendererMixin}, photographed by the add-on showcase client) that returns
 * {@link NoNVFlash#getNightVisionScale}; these tests cover that function and the client config
 * ({@code config/no_nv_flash-client.toml}) it reads.
 */
public class NoNVFlashGameTests implements FabricGameTest {

    private static final float EPSILON = 1.0E-5F;

    @GameTest (template = EMPTY_STRUCTURE)
    public void noNVFlashDefaultsNeverFlash(GameTestHelper helper) {

        try {
            load(null);
            // Defaults: fade out over 20 ticks to full brightness 1.0.
            for (int duration = 21; duration <= 400; ++duration) {
                assertNear(NoNVFlash.getNightVisionScale(true, duration), 1.0F, "duration " + duration);
            }
            assertNear(NoNVFlash.getNightVisionScale(true, 20), 1.0F, "duration 20");
            assertNear(NoNVFlash.getNightVisionScale(true, 10), 0.5F, "duration 10");
            assertNear(NoNVFlash.getNightVisionScale(true, 1), 0.05F, "duration 1");
            assertNear(NoNVFlash.getNightVisionScale(true, 0), 0.0F, "duration 0");
            // Never brighter as the effect runs out, unlike vanilla's 0.7 + 0.3 sin flashing below 200 ticks.
            boolean vanillaFlashes = false;
            for (int duration = 1; duration <= 200; ++duration) {
                assertTrue(NoNVFlash.getNightVisionScale(true, duration) >= NoNVFlash.getNightVisionScale(true, duration - 1), "brightness rises from " + (duration - 1) + " to " + duration);
                vanillaFlashes |= vanilla(duration) > vanilla(duration - 1) + 0.1F;
            }
            assertTrue(vanillaFlashes, "The vanilla reference does not flash");
        } finally {
            load(null);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void noNVFlashConfigLoads(GameTestHelper helper) {

        Path dir;
        try {
            dir = Files.createTempDirectory("no_nv_flash");
        } catch (IOException e) {
            throw new GameTestAssertException("No temp dir: " + e);
        }
        try {
            Path fresh = dir.resolve("fresh-client.toml");
            load(fresh);
            String written = Files.readString(fresh);
            for (String expected : new String[]{"\"Fade Out\" = true", "\"Fade Out Ticks\" = 20", "\"Max Brightness\" = 1.0", "Range: 10 ~ 200", "Range: 0.0 ~ 1.0"}) {
                assertTrue(written.contains(expected), "Default config lacks " + expected + ": " + written);
            }

            Path file = dir.resolve("no_nv_flash-client.toml");
            Files.writeString(file, "\"Fade Out\" = true\n\"Fade Out Ticks\" = 40\n\"Max Brightness\" = 0.5\n");
            load(file);
            assertTrue(NoNVFlash.fadeTicks.get() == 40 && NoNVFlash.maxBrightness.get() == 0.5, "Loaded " + NoNVFlash.fadeTicks.get() + " / " + NoNVFlash.maxBrightness.get());
            assertNear(NoNVFlash.getNightVisionScale(true, 100), 0.5F, "max brightness 0.5");
            assertNear(NoNVFlash.getNightVisionScale(true, 20), 0.25F, "halfway through a 40 tick fade");

            Files.writeString(file, "\"Fade Out\" = false\n\"Fade Out Ticks\" = 20\n\"Max Brightness\" = 0.8\n");
            load(file);
            assertNear(NoNVFlash.getNightVisionScale(true, 5), 0.8F, "no fade out");
            assertNear(NoNVFlash.getNightVisionScale(true, 0), 0.8F, "no fade out, expiring");

            // Out-of-range values fall back to the defaults (and are rewritten), as Forge's spec corrected them.
            Files.writeString(file, "\"Fade Out\" = true\n\"Fade Out Ticks\" = 5\n\"Max Brightness\" = 3.0\n");
            load(file);
            assertTrue(NoNVFlash.fadeTicks.get() == 20 && NoNVFlash.maxBrightness.get() == 1.0, "Corrected to " + NoNVFlash.fadeTicks.get() + " / " + NoNVFlash.maxBrightness.get());
            assertTrue(Files.readString(file).contains("\"Fade Out Ticks\" = 20"), "The corrected value was not written back");
        } catch (IOException e) {
            throw new GameTestAssertException("Config file I/O failed: " + e);
        } finally {
            load(null);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void noNVFlashReadsTheLivingEntitysEffect(GameTestHelper helper) {

        try {
            load(null);
            Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 2, 2));
            pig.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 15));
            assertNear(NoNVFlash.getNightVisionScale(pig), 0.75F, "15 ticks left");
            pig.removeAllEffects();
            pig.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 150));
            assertNear(NoNVFlash.getNightVisionScale(pig), 1.0F, "150 ticks left");
            pig.removeAllEffects();
            // Upstream returned the maximum brightness when the entity had no Night Vision (vanilla would crash).
            assertNear(NoNVFlash.getNightVisionScale(pig), 1.0F, "no effect");
        } finally {
            load(null);
        }
        helper.succeed();
    }

    /**
     * Applies the config to a fresh spec; with {@code file == null} the values are the defaults.
     */
    private static void load(Path file) {

        ConfigBuilder builder = new ConfigBuilder();
        new Config().apply(builder);
        var spec = builder.build();
        if (file != null) {
            spec.load(file);
        }
    }

    private static float vanilla(int duration) {

        return duration > 200 ? 1.0F : 0.7F + Mth.sin(duration * (float) Math.PI * 0.2F) * 0.3F;
    }

    private static void assertNear(float actual, float expected, String what) {

        assertTrue(Math.abs(actual - expected) < EPSILON, String.format(Locale.ROOT, "%s: scale %.4f, expected %.4f", what, actual, expected));
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
