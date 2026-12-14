package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Clarity's experience bonus (Forge's PlayerXpEvent.XpChange).
 */
@Mixin (Player.class)
public abstract class PlayerMixin {

    @ModifyVariable (method = "giveExperiencePoints", at = @At ("HEAD"), argsOnly = true)
    private int cofh$clarity(int amount) {

        return EffectEvents.modifyXpGain((Player) (Object) this, amount);
    }

}
