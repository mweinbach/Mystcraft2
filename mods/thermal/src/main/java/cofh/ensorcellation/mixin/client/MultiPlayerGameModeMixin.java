package cofh.ensorcellation.mixin.client;

import cofh.ensorcellation.event.CommonEvents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Reach: the block pick range (Forge: the REACH_DISTANCE attribute).
 */
@Mixin (MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @ModifyReturnValue (method = "getPickRange", at = @At ("RETURN"))
    private float ensorcellation$reach(float range) {

        return minecraft.player == null ? range : range + CommonEvents.getReachBonus(minecraft.player);
    }

}
