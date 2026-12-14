package cofh.core.event;

import cofh.lib.api.event.LivingDropsCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import cofh.core.CoFHCore;
import java.lang.reflect.Proxy;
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
 * such captures can take an item. With Porting Lib installed CoFH therefore does not capture: {@link #register()} adds a
 * listener (by reflection, Porting Lib is not a dependency) to Porting Lib's {@code LivingEntityEvents.DROPS_WITH_LEVEL},
 * which fires CoFH's event over Porting Lib's capture list before Porting Lib spawns it.
 */
public final class LivingDropsEvents {

    private static final String PL_EVENTS = "io.github.fabricators_of_create.porting_lib.event.common.LivingEntityEvents";
    private static final ThreadLocal<Deque<Capture>> CAPTURES = ThreadLocal.withInitial(ArrayDeque::new);
    /** Whether Porting Lib's drop event carries CoFH's ({@link #register()}). */
    private static boolean bridgedToPortingLib;

    private LivingDropsEvents() {

    }

    public static void register() {

        if (FabricLoader.getInstance().isModLoaded("porting_lib_base")) {
            bridgedToPortingLib = bridgeToPortingLib();
        }
    }

    /**
     * {@code LivingEntityEvents.DROPS_WITH_LEVEL.register((entity, source, drops, looting, recentlyHit) -> cancel)}.
     */
    private static boolean bridgeToPortingLib() {

        try {
            Class<?> events = Class.forName(PL_EVENTS);
            Class<?> listenerType = Class.forName(PL_EVENTS + "$DropsWithLevel");
            Object event = events.getField("DROPS_WITH_LEVEL").get(null);
            Object listener = Proxy.newProxyInstance(listenerType.getClassLoader(), new Class<?>[]{listenerType}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "onLivingEntityDrops":
                        return fire((LivingEntity) args[0], (DamageSource) args[1], cast(args[2]), (Integer) args[3], (Boolean) args[4]);
                    case "equals":
                        return proxy == args[0];
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "toString":
                        return "CoFH LivingDropsCallback bridge";
                    default:
                        throw new UnsupportedOperationException(method.getName());
                }
            });
            portingLibEvent(event).register(listener);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            CoFHCore.LOG.warn("Could not bridge CoFH's living drops event to Porting Lib's; capturing drops separately", e);
            return false;
        }
    }

    @SuppressWarnings ("unchecked")
    private static Event<Object> portingLibEvent(Object event) {

        return (Event<Object>) event;
    }

    @SuppressWarnings ("unchecked")
    private static Collection<ItemEntity> cast(Object drops) {

        return (Collection<ItemEntity>) drops;
    }

    private static boolean fire(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, int looting, boolean recentlyHit) {

        return LivingDropsCallback.EVENT.invoker().onLivingDrops(entity, source, drops, looting, recentlyHit);
    }

    /**
     * Start of {@code dropAllDeathLoot}.
     */
    public static void startCapture(LivingEntity entity) {

        if (!bridgedToPortingLib) {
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
        if (capture == null || capture.entity != entity) {
            return; // Porting Lib's event fires CoFH's.
        }
        captures.pop();
        int looting = source.getEntity() instanceof LivingEntity attacker ? EnchantmentHelper.getMobLooting(attacker) : 0;
        if (!fire(entity, source, capture.drops, looting, recentlyHit)) {
            capture.drops.forEach(entity.level::addFreshEntity);
        }
    }

    private record Capture(Entity entity, List<ItemEntity> drops) {

    }

}
