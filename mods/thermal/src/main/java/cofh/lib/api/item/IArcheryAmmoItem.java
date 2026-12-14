package cofh.lib.api.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Implement this interface on a Quiver item which should be compatible with CoFH's improved archery handling.
 * <p>
 * Port: upstream exposed this as a Forge item capability; on Fabric the item implements it and receives the stack.
 *
 * @author King Lemming
 */
public interface IArcheryAmmoItem {

    /**
     * Handle creation of a custom arrow entity.
     *
     * @param ammo    The ammo stack.
     * @param world   World where the arrow will spawn.
     * @param shooter Player holding the bow.
     * @return Custom arrow entity, not yet added to the world.
     */
    AbstractArrow createArrowEntity(ItemStack ammo, Level world, Player shooter);

    boolean isEmpty(ItemStack ammo, Player shooter);

    boolean isInfinite(ItemStack ammo, ItemStack bow, Player shooter);

    /**
     * Callback for when an arrow is loosed, used to consume ammo.
     */
    void onArrowLoosed(ItemStack ammo, Player shooter);

}
