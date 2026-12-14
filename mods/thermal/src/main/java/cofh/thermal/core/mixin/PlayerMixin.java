package cofh.thermal.core.mixin;

import cofh.thermal.core.event.TCoreCommonEvents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Diving armor lifts the underwater and swimming mining penalties (Forge: PlayerEvent.BreakSpeed).
 */
@Mixin (Player.class)
public abstract class PlayerMixin {

    @ModifyReturnValue (method = "getDestroySpeed", at = @At ("RETURN"))
    private float thermal$divingArmorBreakSpeed(float speed) {

        return TCoreCommonEvents.handleBreakSpeedEvent((Player) (Object) this, speed);
    }

}
