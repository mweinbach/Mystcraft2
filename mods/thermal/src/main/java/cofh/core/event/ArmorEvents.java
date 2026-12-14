package cofh.core.event;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.Set;
import static cofh.core.init.CoreMobEffects.CHILLED;
import static cofh.core.init.CoreMobEffects.SHOCKED;
import static net.minecraft.world.effect.MobEffects.POISON;
import static net.minecraft.world.effect.MobEffects.WITHER;

public class ArmorEvents {

    private ArmorEvents() {

    }

    public static void register() {

    }

    /**
     * Hazard and sting resistance. Called from {@code LivingEntityMixin} where Forge fired LivingAttackEvent.
     *
     * @return false to cancel the attack.
     */
    public static boolean onLivingAttack(LivingEntity entity, DamageSource source, float amount) {

        double hazRes = getHazardResistance(entity);
        if (hazRes > 0.0D) {
            if (source.isFire() || HAZARD_DAMAGE_TYPES.contains(source.getMsgId())) {
                if (entity.getRandom().nextDouble() < hazRes) {
                    entity.clearFire();
                    attemptDamagePlayerArmor(entity, amount);
                    return false;
                }
            }
        }
        double stingRes = getStingResistance(entity);
        if (stingRes > 0.0D) {
            if (STING_DAMAGE_TYPES.contains(source.getMsgId())) {
                if (entity.getRandom().nextDouble() < stingRes) {
                    attemptDamagePlayerArmor(entity, amount);
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Fall resistance. Called from {@code LivingEntityMixin}.
     *
     * @return the reduced fall distance.
     */
    public static float modifyFallDistance(LivingEntity entity, float distance) {

        double fallRes = getFallResistance(entity);
        if (fallRes != 0.0D) {
            return Math.max(0, distance - (float) fallRes);
        }
        return distance;
    }

    /**
     * Hazard resistance against effects. Called from {@code LivingEntityMixin}.
     *
     * @return false if the effect must not be applied.
     */
    public static boolean isEffectApplicable(LivingEntity entity, MobEffectInstance effect) {

        double hazRes = getHazardResistance(entity);
        if (hazRes > 0.0D) {
            if (HAZARD_EFFECTS.contains(effect.getEffect())) {
                if (entity.getRandom().nextDouble() < hazRes) {
                    attemptDamagePlayerArmor(entity, (1 + effect.getAmplifier()) * effect.getDuration() / 40F);
                    return false;
                }
            }
        }
        return true;
    }

    // TODO: Is this necessary? Applicable should cover it.
    //    @SubscribeEvent(priority = EventPriority.HIGH)
    //    public static void handlePotionAddedEvent(PotionEvent.PotionAddedEvent event) {
    //
    //        if (event.isCanceled()) {
    //            return;
    //        }
    //        LivingEntity entity = event.getEntityLiving();
    //        EffectInstance effect = event.getPotionEffect();
    //
    //        double hazRes = entity.getAttribute(CoreAttributes.HAZARD_RESISTANCE).getValue();
    //        if (hazRes > 0.0D) {
    //            if (HAZARD_EFFECTS.contains(effect.getPotion())) {
    //                if (entity.getRNG().nextDouble() < hazRes) {
    //                }
    //            }
    //        }
    //    }

    // region HELPERS
    private static void attemptDamagePlayerArmor(Entity entity, float amount) {

        if (entity instanceof Player player) {
            if (100 * entity.level.random.nextFloat() < amount) {
                player.getInventory().hurtArmor(DamageSource.GENERIC, Math.min(20.0F, amount), Inventory.ALL_ARMOR_SLOTS);
            }
        }
    }

    private static double getFallResistance(Entity entity) {

        double ret = 0.0D;
        for (ItemStack armor : entity.getArmorSlots()) {
            ret += FALL_RESISTANCE_MAP.getOrDefault(armor.getItem(), 0.0D);
        }
        return ret;
    }

    private static double getHazardResistance(Entity entity) {

        double ret = 0.0D;
        for (ItemStack armor : entity.getArmorSlots()) {
            ret += HAZARD_RESISTANCE_MAP.getOrDefault(armor.getItem(), 0.0D);
        }
        return ret;
    }

    private static double getStingResistance(Entity entity) {

        double ret = 0.0D;
        for (ItemStack armor : entity.getArmorSlots()) {
            ret += STING_RESISTANCE_MAP.getOrDefault(armor.getItem(), 0.0D);
        }
        return ret;
    }
    // endregion

    public static void registerFallResistArmor(Item armor, double resistance) {

        FALL_RESISTANCE_MAP.put(armor, resistance);
    }

    public static void registerHazardResistArmor(Item armor, double resistance) {

        HAZARD_RESISTANCE_MAP.put(armor, resistance);
    }

    public static void registerStingResistArmor(Item armor, double resistance) {

        STING_RESISTANCE_MAP.put(armor, resistance);
    }

    private static final Object2ObjectOpenHashMap<Item, Double> FALL_RESISTANCE_MAP = new Object2ObjectOpenHashMap<>();

    private static final Object2ObjectOpenHashMap<Item, Double> HAZARD_RESISTANCE_MAP = new Object2ObjectOpenHashMap<>();
    private static final Set<String> HAZARD_DAMAGE_TYPES = new ObjectOpenHashSet<>();
    private static final Set<MobEffect> HAZARD_EFFECTS = new ObjectOpenHashSet<>();

    private static final Object2ObjectOpenHashMap<Item, Double> STING_RESISTANCE_MAP = new Object2ObjectOpenHashMap<>();
    private static final Set<String> STING_DAMAGE_TYPES = new ObjectOpenHashSet<>();

    public static void setup() {

        STING_DAMAGE_TYPES.add("sting");
        STING_DAMAGE_TYPES.add("cactus");
        STING_DAMAGE_TYPES.add("sweetBerryBush");
        STING_DAMAGE_TYPES.add("sadiroot");

        HAZARD_DAMAGE_TYPES.add("lightningBolt");
        HAZARD_DAMAGE_TYPES.add("freeze");

        HAZARD_EFFECTS.add(POISON);
        HAZARD_EFFECTS.add(WITHER);

        HAZARD_EFFECTS.add(CHILLED.get());
        HAZARD_EFFECTS.add(SHOCKED.get());
    }

}
