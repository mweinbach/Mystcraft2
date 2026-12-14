package cofh.core.reach.mixin.client;

import cofh.core.reach.ReachHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's REACH_DISTANCE in the block pick range (only without Reach Entity Attributes, see
 * {@link ReachHelper}).
 */
@Mixin (MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @ModifyReturnValue (method = "getPickRange", at = @At ("RETURN"))
    private float cofh$blockReach(float range) {

        return range + (float) ReachHelper.getBlockReachBonus(minecraft.player);
    }

}
