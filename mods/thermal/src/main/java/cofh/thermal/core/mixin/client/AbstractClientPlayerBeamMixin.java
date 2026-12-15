package cofh.thermal.core.mixin.client;

import cofh.thermal.innovation.item.ExcavationBeamItem;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Excavation Beam's zoom while use is held (1.12 {@code IFOVUpdateItem}, applied from Forge's FOVUpdateEvent as
 * {@code fov - getFOVMod}).
 */
@Mixin (AbstractClientPlayer.class)
public abstract class AbstractClientPlayerBeamMixin {

    @ModifyReturnValue (method = "getFieldOfViewModifier", at = @At ("RETURN"))
    private float thermal$excavationBeamZoom(float fov) {

        return fov - ExcavationBeamItem.getZoom((LivingEntity) (Object) this);
    }

}
