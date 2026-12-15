package cofh.thermalfoundation.fluid;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Helpers shared by the elemental fluids: CoFH Core 1.12's {@code DamageHelper} damage sources and Forge 1.12 block
 * queries that 1.19 spells differently.
 */
public final class Elementals {

    /** 1.12 {@code DamageHelper.PYROTHEUM}: bypasses armour, fire damage ("death.attack.pyrotheum"). */
    public static final DamageSource PYROTHEUM = new Damage("pyrotheum", true);
    /** 1.12 {@code DamageHelper.CRYOTHEUM}: bypasses armour. */
    public static final DamageSource CRYOTHEUM = new Damage("cryotheum", false);

    private Elementals() {

    }

    static final class Damage extends DamageSource {

        Damage(String id, boolean fire) {

            super(id);
            bypassArmor();
            if (fire) {
                setIsFire();
            }
        }

    }

    /** Forge 1.12 {@code Block#isFlammable}: the fire block's burn chance for it is above zero. */
    public static boolean isFlammable(BlockState state) {

        if (state.isAir()) {
            return false;
        }
        FlammableBlockRegistry.Entry entry = FlammableBlockRegistry.getDefaultInstance().get(state.getBlock());
        return entry != null && entry.getBurnChance() > 0;
    }

    /** 1.12 {@code EntityLivingBase#isEntityUndead}. */
    public static boolean isUndead(LivingEntity entity) {

        return entity.getMobType() == MobType.UNDEAD;
    }

    /** 1.12's "if (motion < -0.25 || motion > 0.25) motion *= 0.25" on each axis (Pyrotheum, Cryotheum). */
    public static void damp(Entity entity) {

        Vec3 m = entity.getDeltaMovement();
        entity.setDeltaMovement(damp(m.x), damp(m.y), damp(m.z));
    }

    private static double damp(double v) {

        return v < -0.25 || v > 0.25 ? v * 0.25 : v;
    }

    /** 1.12 hurt an entity without changing {@code velocityChanged} (1.19 {@code hurtMarked}). */
    public static void hurtQuietly(Entity entity, DamageSource source, float amount) {

        boolean marked = entity.hurtMarked;
        entity.hurt(source, amount);
        entity.hurtMarked = marked;
    }

}
