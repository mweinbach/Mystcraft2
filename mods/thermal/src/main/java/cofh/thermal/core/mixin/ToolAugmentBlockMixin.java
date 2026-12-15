package cofh.thermal.core.mixin;

import cofh.ensorcellation.event.CommonEvents;
import cofh.ensorcellation.event.HarvestEvents;
import cofh.thermal.innovation.item.ToolAugments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/**
 * The Fluxbore's Smelting and Insight augments ({@link ToolAugments}) and Ensorcellation's Smashing, Smelting and
 * Prospecting ({@link HarvestEvents}) on harvested blocks (CoFH Core 1.12:
 * {@code BlockEvent.HarvestDropsEvent} and {@code BlockEvent.BreakEvent#setExpToDrop}). The breaking player for the
 * experience is the one {@code cofh.ensorcellation.mixin.ServerPlayerGameModeMixin} records.
 */
@Mixin (Block.class)
public abstract class ToolAugmentBlockMixin {

    @ModifyExpressionValue (method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private static List<ItemStack> thermal$smeltingAugment(List<ItemStack> drops, BlockState state, Level level, BlockPos pos, BlockEntity blockEntity, Entity entity, ItemStack tool) {

        // Port: also Ensorcellation's Smashing, Smelting and Prospecting, in one pass so Smelting and the Smelting Augment
        // smelt once (HarvestEvents).
        return level instanceof ServerLevel serverLevel ? HarvestEvents.handleHarvestDrops(drops, state, serverLevel, pos, entity, tool) : drops;
    }

    @ModifyVariable (method = "popExperience", at = @At ("HEAD"), argsOnly = true)
    private int thermal$insightAugment(int amount, ServerLevel level, BlockPos pos) {

        return ToolAugments.observe(pos.immutable(), ToolAugments.blockExperience(CommonEvents.BLOCK_BREAKER.get(), amount, level.random));
    }

}
