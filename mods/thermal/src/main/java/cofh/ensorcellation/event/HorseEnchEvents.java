package cofh.ensorcellation.event;

import cofh.ensorcellation.enchantment.override.FrostWalkerEnchantmentImp;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;

import static cofh.lib.util.Utils.getItemEnchantmentLevel;
import static net.minecraft.world.item.enchantment.Enchantments.FROST_WALKER;

/**
 * Port: upstream's Forge event subscriber, called from {@code cofh.ensorcellation.mixin.LivingEntityMixin}.
 */
public class HorseEnchEvents {

    private static final int HORSE_MODIFIER = 3;

    private HorseEnchEvents() {

    }

    /**
     * Forge: LivingAttackEvent.
     *
     * @return false to cancel the attack.
     */
    public static boolean handleLivingAttackEvent(LivingEntity entity, DamageSource source) {

        if (!(entity instanceof AbstractHorse)) {
            return true;
        }
        ItemStack armor = entity.getSlot(102).get();
        if (!armor.isEmpty()) {
            // FROST WALKER
            int encFrostWalker = getItemEnchantmentLevel(FROST_WALKER, armor);
            if (source.equals(DamageSource.HOT_FLOOR) && encFrostWalker > 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Forge: LivingTickEvent.
     */
    public static void handleLivingUpdateEvent(LivingEntity entity) {

        if (!(entity instanceof AbstractHorse)) {
            return;
        }
        // Port: server only; vanilla Frost Walker also only changes blocks on the server.
        if (entity.level.isClientSide) {
            return;
        }
        ItemStack armor = entity.getSlot(102).get();
        if (!armor.isEmpty()) {
            // FROST WALKER
            int encFrostWalker = getItemEnchantmentLevel(FROST_WALKER, armor);
            if (encFrostWalker > 0) {
                FrostWalkerEnchantment.onEntityMoved(entity, entity.level, entity.blockPosition(), encFrostWalker + 2);
                FrostWalkerEnchantmentImp.freezeNearby(entity, entity.level, entity.blockPosition(), encFrostWalker + 2);
            }
        }
    }

}
