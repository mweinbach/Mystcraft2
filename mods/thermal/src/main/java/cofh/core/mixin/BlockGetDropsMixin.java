package cofh.core.mixin;

import cofh.lib.item.ShearsItemCoFH;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Port: Forge's loot tables ask whether the tool can shear ({@code forge:can_tool_perform_action} with
 * {@code shears_dig}, as 1.12 Forge's IShearable blocks asked for any {@code ItemShears}); vanilla's ask for
 * {@code minecraft:shears}. CoFH shears ({@link ShearsItemCoFH}) loot blocks as vanilla shears with their own
 * enchantments, so leaves, grass, vines and cobwebs drop themselves.
 */
@Mixin (Block.class)
public abstract class BlockGetDropsMixin {

    @ModifyVariable (method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;", at = @At ("HEAD"), argsOnly = true)
    private static ItemStack cofh$shearsLoot(ItemStack tool) {

        return tool.getItem() instanceof ShearsItemCoFH ? ShearsItemCoFH.asVanillaShears(tool) : tool;
    }

}
