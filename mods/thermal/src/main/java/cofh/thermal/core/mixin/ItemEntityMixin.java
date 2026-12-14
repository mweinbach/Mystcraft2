package cofh.thermal.core.mixin;

import cofh.thermal.core.event.TCoreCommonEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets satchels collect items before they reach the player's inventory (Forge: EntityItemPickupEvent).
 */
@Mixin (ItemEntity.class)
public abstract class ItemEntityMixin {

    @Shadow
    private int pickupDelay;

    @Inject (method = "playerTouch", at = @At ("HEAD"), cancellable = true)
    private void thermal$satchelPickup(Player player, CallbackInfo ci) {

        ItemEntity self = (ItemEntity) (Object) this;
        if (self.level.isClientSide || pickupDelay > 0 || self.getItem().isEmpty()) {
            return;
        }
        if (TCoreCommonEvents.handleEntityItemPickup(player, self)) {
            ci.cancel();
        }
    }

}
