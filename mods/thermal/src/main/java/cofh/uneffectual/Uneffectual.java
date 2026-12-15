package cofh.uneffectual;

import cofh.core.config.ConfigManager;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Uneffectual. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader.
 * <p>
 * Upstream replaced the Forge {@code IClientMobEffectExtensions} of every configured effect with one whose
 * {@code isVisibleInInventory} is false, so Forge's {@code EffectRenderingInventoryScreen} skipped those effects
 * (backgrounds, icons, labels and tooltip). Fabric has no such extension: {@code EffectRenderingInventoryScreenMixin}
 * filters the screen's sorted effect list through {@link #isVisibleInInventory(MobEffectInstance)} instead. Like
 * upstream, the HUD (top-right) effect icons are not affected: upstream's extension kept Forge's default
 * {@code isVisibleInGui} (true).
 */
public class Uneffectual {

    public static final String ID_UNEFFECTUAL = "uneffectual";

    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_UNEFFECTUAL);

    private static Set<ResourceLocation> hiddenEffects = Collections.emptySet();

    public Uneffectual() {

        CONFIG_MANAGER.addClientConfig(new Config());
    }

    // region INITIALIZATION
    public void clientSetup() {

        setHiddenEffects(Config.getEffects());
    }
    // endregion

    /**
     * Upstream looked every configured id up with {@code ResourceLocation.tryParse} once at client setup and ignored
     * ids that did not parse or name no effect. The port keeps the parsed ids and compares registry names when the
     * screen renders, so effects registered by mods initialised after Thermal are found too.
     */
    public static void setHiddenEffects(List<String> effectLocs) {

        hiddenEffects = effectLocs.stream()
                .map(ResourceLocation::tryParse)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    public static Set<ResourceLocation> getHiddenEffects() {

        return hiddenEffects;
    }

    public static boolean isHidden(MobEffect effect) {

        if (effect == null || hiddenEffects.isEmpty()) {
            return false;
        }
        return hiddenEffects.contains(Registry.MOB_EFFECT.getKey(effect));
    }

    /**
     * Forge's {@code ForgeHooksClient.shouldRenderEffect}, with upstream's extension installed.
     */
    public static boolean isVisibleInInventory(MobEffectInstance instance) {

        return !isHidden(instance.getEffect());
    }

    /**
     * The effects the inventory screen draws: {@code effects} without the hidden ones, order kept.
     */
    public static List<MobEffectInstance> filterInventoryEffects(List<MobEffectInstance> effects) {

        if (hiddenEffects.isEmpty()) {
            return effects;
        }
        List<MobEffectInstance> visible = new ArrayList<>(effects.size());
        for (MobEffectInstance instance : effects) {
            if (isVisibleInInventory(instance)) {
                visible.add(instance);
            }
        }
        return visible;
    }

}
