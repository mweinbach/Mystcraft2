package cofh.core.event;

import cofh.lib.api.event.ShieldBlockCallback;
import cofh.lib.api.item.IShieldItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Upstream CoFH Core's {@code ShieldEvents}: a CoFH shield ({@link IShieldItem}) decides how much of a blocked hit it
 * takes. Fires from CoFH's {@link ShieldBlockCallback} (Forge: ShieldBlockEvent, HIGH priority).
 */
public class ShieldEvents {

    private ShieldEvents() {

    }

    public static void register() {

        ShieldBlockCallback.EVENT.register(ShieldBlockCallback.HIGH, ShieldEvents::handleShieldBlock);
    }

    public static void handleShieldBlock(ShieldBlockCallback.ShieldBlock event) {

        LivingEntity entity = event.getEntity();
        ItemStack shield = entity.getUseItem();
        if (shield.getItem() instanceof IShieldItem item) {
            event.setBlockedDamage(item.onBlock(shield, entity, event.getDamageSource(), event.getBlockedDamage()));
        }
    }

}
