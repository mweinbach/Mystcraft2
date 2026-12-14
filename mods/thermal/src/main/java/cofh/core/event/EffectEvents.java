package cofh.core.event;

import cofh.core.network.packet.client.EffectAddedPacket;
import cofh.core.network.packet.client.EffectRemovedPacket;
import cofh.lib.effect.CustomParticleMobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionUtils;

import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static cofh.core.init.CoreMobEffects.*;

/**
 * CoFH Core's mob effect hooks. Forge fired these as events; on Fabric the mixins in {@code cofh.core.mixin} call
 * them from the same places in vanilla code.
 */
public class EffectEvents {

    private EffectEvents() {

    }

    public static void register() {

    }

    /**
     * Chorus fruit, endermen, shulkers and ender pearls: false stops the teleport.
     */
    public static boolean canTeleport(Entity entity) {

        return !(entity instanceof LivingEntity living) || !living.hasEffect(ENDERFERENCE.get());
    }

    /**
     * @return false to stop the lightning strike from affecting the entity.
     */
    public static boolean onStruckByLightning(Entity entity) {

        if (entity instanceof LivingEntity living) {
            if (living.hasEffect(LIGHTNING_RESISTANCE.get())) {
                return false;
            }
            living.addEffect(new MobEffectInstance(SHOCKED.get(), 100, 0));
        }
        return true;
    }

    /**
     * Effects with custom particles draw their own; vanilla particles only show the other effects' color.
     *
     * @return the color to use, or empty to keep vanilla's; 0 hides the particles.
     */
    public static OptionalInt potionColor(Collection<MobEffectInstance> effects) {

        if (effects.isEmpty()) {
            return OptionalInt.empty();
        }
        Predicate<MobEffectInstance> hasCustomParticle = effect -> effect.getEffect() instanceof CustomParticleMobEffect;
        if (effects.stream().anyMatch(hasCustomParticle)) {
            List<MobEffectInstance> nonCustom = effects.stream().filter(hasCustomParticle.negate()).collect(Collectors.toList());
            if (nonCustom.isEmpty()) {
                return OptionalInt.of(0);
            } else {
                return OptionalInt.of(PotionUtils.getColor(nonCustom));
            }
        }
        return OptionalInt.empty();
    }

    public static void onEffectAdded(LivingEntity entity, MobEffectInstance effect) {

        if (!entity.level.isClientSide && effect.getEffect() instanceof CustomParticleMobEffect) {
            EffectAddedPacket.sendToClient(entity, effect);
        }
    }

    public static void onEffectRemoved(LivingEntity entity, MobEffectInstance effect) {

        if (!entity.level.isClientSide && effect != null && effect.getEffect() instanceof CustomParticleMobEffect) {
            EffectRemovedPacket.sendToClient(entity, effect);
        }
    }

    public static double modifyVisibility(LivingEntity entity, double visibility) {

        if (entity.hasEffect(TRUE_INVISIBILITY.get())) {
            float armor = Math.max(entity.getArmorCoverPercentage(), 0.1F) * 0.7F;
            return visibility * (0.07F / armor);
        }
        return visibility;
    }

    public static int modifyXpGain(Player player, int amount) {

        if (amount <= 0) {
            return amount;
        }
        MobEffectInstance clarityEffect = player.getEffect(CLARITY.get());
        if (clarityEffect == null) {
            return amount;
        }
        return getXPValue(amount, clarityEffect.getAmplifier());
    }

    // region HELPERS
    private static int getXPValue(int baseExp, int amplifier) {

        return baseExp * (100 + CLARITY_MOD * (1 + amplifier)) / 100;
    }
    // endregion

    private static final int CLARITY_MOD = 20;

}
