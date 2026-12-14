package cofh.thermal.core.mixin;

import cofh.thermaldynamics.duct.entity.EntityTransport;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Thermal Dynamics Viaducts: an entity riding a Viaduct is shrunk to 0.25 blocks with a 0.35 eye height, as 1.12's
 * {@code EntityTransport#updateRider} set its width, height and eye height every tick. Applied after vanilla
 * recomputes the size, so mounting, dismounting and pose changes all pass through it; dismounting recomputes the
 * vanilla size.
 */
@Mixin (Entity.class)
public abstract class ViaductRiderMixin {

    @Shadow
    private EntityDimensions dimensions;

    @Shadow
    private float eyeHeight;

    @Shadow
    public abstract Entity getVehicle();

    @Shadow
    protected abstract void reapplyPosition();

    @Inject (method = "refreshDimensions", at = @At ("TAIL"))
    private void thermaldynamics$shrinkViaductRider(CallbackInfo ci) {

        if (getVehicle() instanceof EntityTransport) {
            this.dimensions = EntityTransport.RIDER_DIMENSIONS;
            this.eyeHeight = EntityTransport.RIDER_EYE_HEIGHT;
            reapplyPosition();
        }
    }

}
