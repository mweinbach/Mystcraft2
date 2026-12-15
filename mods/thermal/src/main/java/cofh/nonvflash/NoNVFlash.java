package cofh.nonvflash;

import cofh.core.config.ConfigManager;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

import static net.minecraft.world.effect.MobEffects.NIGHT_VISION;

/**
 * No Night Vision Flashing. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader;
 * the client config loads through {@link #CONFIG_MANAGER} from {@code config/no_nv_flash-client.toml}.
 */
public class NoNVFlash {

    public static final String ID_NO_NV_FLASH = "no_nv_flash";

    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_NO_NV_FLASH);

    // Port: defaults until the config loads (upstream's suppliers were null before Forge registered the config).
    public static Supplier<Boolean> fadeOut = () -> true;
    public static Supplier<Integer> fadeTicks = () -> 20;
    public static Supplier<Double> maxBrightness = () -> 1.0;
    public static Supplier<Double> fadeRate = () -> maxBrightness.get() / fadeTicks.get();

    public NoNVFlash() {

        CONFIG_MANAGER.addClientConfig(new Config());
    }

    /**
     * The body of upstream's {@code GameRendererMixin}, which replaced {@code GameRenderer.getNightVisionScale}.
     */
    public static float getNightVisionScale(LivingEntity living) {

        MobEffectInstance effect = living.getEffect(NIGHT_VISION);
        return getNightVisionScale(effect != null, effect == null ? 0 : effect.getDuration());
    }

    /**
     * Vanilla returns 1 above 200 ticks and flashes ({@code 0.7 + 0.3 sin}) below. Upstream: always the configured
     * maximum brightness, or with fade out enabled a linear fade to 0 over the last {@code fadeTicks} ticks.
     */
    public static float getNightVisionScale(boolean hasEffect, int duration) {

        double i = maxBrightness.get();
        if (fadeOut.get()) {
            if (hasEffect) {
                i = duration > fadeTicks.get() ? maxBrightness.get() : duration * fadeRate.get();
            }
        }
        return (float) i;
    }

}
