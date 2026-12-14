package cofh.thermal.core.mixin.client;

import cofh.thermaldynamics.duct.entity.EntityTransport;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Thermal Dynamics Viaducts: entities riding a Viaduct are drawn by the vehicle's renderer
 * ({@code cofh.thermaldynamics.render.RenderTransport}), lying along the duct, instead of in the normal entity pass.
 * Forge's 1.12 port cancelled {@code RenderLivingEvent.Pre}; Fabric API has no such event.
 */
@Mixin (EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject (method = "shouldRender", at = @At ("HEAD"), cancellable = true)
    private void thermaldynamics$hideViaductTravellers(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {

        if (entity.getVehicle() instanceof EntityTransport) {
            cir.setReturnValue(false);
        }
    }

}
