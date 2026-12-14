package cofh.core.event;

import cofh.lib.api.event.LivingDropsCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

/**
 * Port: Forge's drop capture around {@code LivingEntity#dropAllDeathLoot} and its {@code LivingDropsEvent}
 * ({@link LivingDropsCallback}); driven by {@code cofh.core.mixin.LivingDropsMixin} and
 * {@code cofh.core.mixin.EntityDropCaptureMixin}.
 * <p>
 * Porting Lib captures the same drops the same way (a {@code @WrapWithCondition} on the same call), and only one of two
 * such captures can take an item. With Porting Lib installed CoFH therefore does not capture: it fires its event over
 * Porting Lib's capture list (Porting Lib's {@code captureDrops()} on {@code Entity}) just before Porting Lib fires its
 * own event and spawns the list.
 */
public final class LivingDropsEvents {

    private static final boolean PORTING_LIB = FabricLoader.getInstance().isModLoaded("porting_lib_base");
    private static final ThreadLocal<Deque<Capture>> CAPTURES = ThreadLocal.withInitial(ArrayDeque::new);
    private static Method portingLibCapture;
    private static boolean portingLibLookedUp;

    private LivingDropsEvents() {

    }

    /**
     * Start of {@code dropAllDeathLoot}.
     */
    public static void startCapture(LivingEntity entity) {

        if (!PORTING_LIB) {
            CAPTURES.get().push(new Capture(entity, new ArrayList<>()));
        }
    }

    /**
     * {@code Entity#spawnAtLocation} is about to add {@code drop} to the level.
     *
     * @return whether the drop was captured (and must not be added now).
     */
    public static boolean capture(Entity entity, ItemEntity drop) {

        Capture capture = CAPTURES.get().peek();
        if (capture != null && capture.entity == entity) {
            capture.drops.add(drop);
            return true;
        }
        return false;
    }

    /**
     * End of {@code dropAllDeathLoot}: fires {@link LivingDropsCallback} and spawns the drops.
     */
    public static void finishCapture(LivingEntity entity, DamageSource source, boolean recentlyHit) {

        Deque<Capture> captures = CAPTURES.get();
        Capture capture = captures.peek();
        Collection<ItemEntity> drops;
        boolean own = capture != null && capture.entity == entity;
        if (own) {
            captures.pop();
            drops = capture.drops;
        } else {
            drops = portingLibDrops(entity);
            if (drops == null) { // Porting Lib without its capture: listeners may still add drops.
                drops = new ArrayList<>();
                own = true;
            }
        }
        int looting = source.getEntity() instanceof LivingEntity attacker ? EnchantmentHelper.getMobLooting(attacker) : 0;
        boolean canceled = LivingDropsCallback.EVENT.invoker().onLivingDrops(entity, source, drops, looting, recentlyHit);
        if (own) {
            if (!canceled) {
                drops.forEach(entity.level::addFreshEntity);
            }
        } else if (canceled) {
            drops.clear(); // Porting Lib spawns what is left in its list.
        }
    }

    @Nullable
    @SuppressWarnings ("unchecked")
    private static Collection<ItemEntity> portingLibDrops(Entity entity) {

        if (!PORTING_LIB) {
            return null;
        }
        if (!portingLibLookedUp) {
            portingLibLookedUp = true;
            try {
                portingLibCapture = Entity.class.getMethod("captureDrops");
            } catch (ReflectiveOperationException | RuntimeException e) {
                portingLibCapture = null;
            }
        }
        if (portingLibCapture == null) {
            return null;
        }
        try {
            Object drops = portingLibCapture.invoke(entity);
            return drops instanceof Collection<?> collection ? (Collection<ItemEntity>) collection : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private record Capture(Entity entity, List<ItemEntity> drops) {

    }

}
