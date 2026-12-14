package cofh.redstonearsenal.mixin.client;

import cofh.redstonearsenal.event.RSAClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Port: where Forge fired {@code InputEvent.InteractionKeyMappingTriggered} for the attack key (after the miss-time
 * and busy-hands checks), Redstone Arsenal's left-click handling runs and may cancel the attack.
 */
@Mixin (Minecraft.class)
public abstract class MinecraftMixin {

    @Inject (method = "startAttack", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/phys/HitResult;getType()Lnet/minecraft/world/phys/HitResult$Type;", ordinal = 0), cancellable = true)
    private void redstone_arsenal$attackKey(CallbackInfoReturnable<Boolean> cir) {

        Minecraft mc = (Minecraft) (Object) this;
        RSAClientEvents.ClickResult result = RSAClientEvents.handleClickInputEvent();
        if (result.canceled()) {
            if (result.swingHand() && mc.player != null) {
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
            cir.setReturnValue(false);
        }
    }

}
