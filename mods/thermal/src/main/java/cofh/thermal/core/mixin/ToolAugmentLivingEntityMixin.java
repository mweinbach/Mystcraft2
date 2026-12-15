package cofh.thermal.core.mixin;

import cofh.thermal.innovation.item.ToolAugments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Fluxbore's Insight augment on kills ({@link ToolAugments}; CoFH Core 1.12 {@code handleLivingDeathEvent}
 * spawned the extra orb for a player's kill with an Insight tool).
 */
@Mixin (LivingEntity.class)
public abstract class ToolAugmentLivingEntityMixin {

    @Shadow
    protected Player lastHurtByPlayer;

    @ModifyExpressionValue (method = "dropExperience", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward()I"))
    private int thermal$insightAugment(int experience) {

        Player player = lastHurtByPlayer;
        LivingEntity self = (LivingEntity) (Object) this;
        return ToolAugments.observe(self, player == null ? experience : experience + ToolAugments.insightBonus(player.getMainHandItem(), self.getRandom()));
    }

}
