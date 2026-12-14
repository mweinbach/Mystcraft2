package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.CommonEvents;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Curse of Foolishness and Insight for block experience (Forge: BlockEvent.BreakEvent#setExpToDrop), while a player
 * is breaking the block ({@code ServerPlayerGameModeMixin}).
 */
@Mixin (Block.class)
public abstract class BlockMixin {

    @ModifyVariable (method = "popExperience", at = @At ("HEAD"), argsOnly = true)
    private int ensorcellation$blockExperience(int amount) {

        return CommonEvents.handleBlockBreakEvent(CommonEvents.BLOCK_BREAKER.get(), amount);
    }

}
