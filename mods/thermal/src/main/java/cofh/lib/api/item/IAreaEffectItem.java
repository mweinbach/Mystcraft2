package cofh.lib.api.item;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Implement this interface on an Item which should be compatible with CoFH's AOE overlay rendering/handling.
 * <p>
 * Port: upstream exposed this as a Forge item capability; on Fabric the item implements it and receives the stack.
 *
 * @author King Lemming
 */
public interface IAreaEffectItem {

    ImmutableList<BlockPos> getAreaEffectBlocks(ItemStack stack, BlockPos pos, Player player);

}
