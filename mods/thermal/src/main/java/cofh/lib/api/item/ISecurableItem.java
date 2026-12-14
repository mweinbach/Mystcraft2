package cofh.lib.api.item;

import cofh.lib.util.helpers.SecurityHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public interface ISecurableItem extends ICoFHItem {

    default boolean canPlayerAccess(ItemStack stack, Player player) {

        return SecurityHelper.getAccess(stack).matches(SecurityHelper.getOwner(stack), player);
    }

    /**
     * Secured items never despawn and cannot be destroyed as item entities (Forge: createEntity); applied by
     * {@code cofh.core.mixin.ItemEntityMixin}.
     */
    static void secureEntity(ItemEntity entity) {

        ItemStack stack = entity.getItem();
        if (stack.getItem() instanceof ISecurableItem && SecurityHelper.hasSecurity(stack)) {
            entity.setInvulnerable(true);
            entity.setUnlimitedLifetime();
        }
    }

}
