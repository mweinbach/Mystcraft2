package cofh.gametest;

import cofh.lib.config.ConfigBuilder;
import cofh.lib.config.ConfigSpec;
import cofh.uneffectual.Config;
import cofh.uneffectual.Uneffectual;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Checks for Uneffectual. The inventory hook itself is a client mixin
 * ({@code cofh.uneffectual.mixin.EffectRenderingInventoryScreenMixin}, photographed by the add-on showcase client);
 * these tests cover the client config it reads ({@code config/uneffectual-client.toml}) and the filter it applies.
 */
public class UneffectualGameTests implements FabricGameTest {

    @GameTest (template = EMPTY_STRUCTURE)
    public void uneffectualConfigLoadsHiddenEffects(GameTestHelper helper) {

        Path dir;
        try {
            dir = Files.createTempDirectory("uneffectual");
        } catch (IOException e) {
            throw new GameTestAssertException("No temp dir: " + e);
        }
        try {
            // A missing file is written with upstream's key and an empty list.
            Path fresh = dir.resolve("fresh-client.toml");
            load(fresh);
            String written = Files.readString(fresh);
            assertTrue(written.contains("\"Hidden Effects\" = []"), "Default config was written as: " + written);
            assertTrue(written.contains("The list of effect icons to hide"), "Default config lost upstream's comment: " + written);
            assertTrue(Config.getEffects().isEmpty(), "Default hidden effects: " + Config.getEffects());

            Path file = dir.resolve("uneffectual-client.toml");
            Files.writeString(file, "\"Hidden Effects\" = [\"minecraft:night_vision\", \"speed\", \"Not A Valid Id!\", \"unknown:effect\"]\n");
            load(file);
            assertTrue(Config.getEffects().equals(List.of("minecraft:night_vision", "speed", "Not A Valid Id!", "unknown:effect")), "Loaded " + Config.getEffects());

            Uneffectual.setHiddenEffects(Config.getEffects());
            // Like upstream's ResourceLocation.tryParse, an id without a namespace is a vanilla id and an invalid one is skipped.
            assertTrue(Uneffectual.getHiddenEffects().equals(Set.of(new ResourceLocation("night_vision"), new ResourceLocation("speed"), new ResourceLocation("unknown", "effect"))),
                    "Hidden " + Uneffectual.getHiddenEffects());
            assertTrue(Uneffectual.isHidden(MobEffects.NIGHT_VISION), "Night Vision is not hidden");
            assertTrue(Uneffectual.isHidden(MobEffects.MOVEMENT_SPEED), "Speed is not hidden");
            assertTrue(!Uneffectual.isHidden(MobEffects.DAMAGE_BOOST), "Strength is hidden");
        } catch (IOException e) {
            throw new GameTestAssertException("Config file I/O failed: " + e);
        } finally {
            restore();
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void uneffectualFiltersOnlyHiddenEffects(GameTestHelper helper) {

        MobEffectInstance speed = new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600);
        MobEffectInstance nightVision = new MobEffectInstance(MobEffects.NIGHT_VISION, 600);
        MobEffectInstance strength = new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600);
        MobEffectInstance regeneration = new MobEffectInstance(MobEffects.REGENERATION, 600);
        List<MobEffectInstance> active = List.of(speed, nightVision, strength, regeneration);
        try {
            Uneffectual.setHiddenEffects(List.of());
            assertTrue(Uneffectual.filterInventoryEffects(active) == active, "Nothing configured, yet the list changed");
            assertTrue(active.stream().allMatch(Uneffectual::isVisibleInInventory), "An effect is hidden with an empty config");

            Uneffectual.setHiddenEffects(List.of("minecraft:night_vision", "minecraft:regeneration"));
            assertTrue(Uneffectual.filterInventoryEffects(active).equals(List.of(speed, strength)), "Filtered to " + Uneffectual.filterInventoryEffects(active));
            assertTrue(!Uneffectual.isVisibleInInventory(nightVision) && Uneffectual.isVisibleInInventory(speed), "Visibility does not follow the config");

            Uneffectual.setHiddenEffects(List.of("minecraft:night_vision", "minecraft:regeneration", "minecraft:speed", "minecraft:strength"));
            assertTrue(Uneffectual.filterInventoryEffects(active).isEmpty(), "Hiding every effect left " + Uneffectual.filterInventoryEffects(active));
        } finally {
            restore();
        }
        helper.succeed();
    }

    private static void load(Path file) {

        ConfigBuilder builder = new ConfigBuilder();
        new Config().apply(builder);
        ConfigSpec spec = builder.build();
        spec.load(file);
    }

    private static void restore() {

        ConfigBuilder builder = new ConfigBuilder();
        new Config().apply(builder);
        builder.build();
        Uneffectual.setHiddenEffects(List.of());
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
