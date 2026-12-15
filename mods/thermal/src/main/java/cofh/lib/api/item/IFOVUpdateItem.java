package cofh.lib.api.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * CoFH Core 1.12's {@code IFOVUpdateItem}: an item that changes the field of view while it is in use (1.12's reinforced
 * bows zoom in as they are drawn). Port: 1.12 answered Forge's FOVUpdateEvent; {@code
 * cofh.core.mixin.client.AbstractClientPlayerFovMixin} subtracts {@link #getFOVMod} from the final FOV modifier, where
 * that event fired.
 */
public interface IFOVUpdateItem {

    /**
     * @return how much to subtract from the field of view modifier while {@code player} uses {@code stack}.
     */
    float getFOVMod(ItemStack stack, Player player);

}
