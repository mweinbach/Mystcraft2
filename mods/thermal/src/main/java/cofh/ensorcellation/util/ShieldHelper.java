package cofh.ensorcellation.util;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.UseAnim;

/**
 * Port: Forge's {@code item.canPerformAction(stack, ToolActions.SHIELD_BLOCK)}. Fabric has no tool actions; vanilla
 * decides whether an item blocks ({@code LivingEntity#isBlocking}) from its {@link UseAnim#BLOCK} use animation, which
 * shields of other Fabric mods use too.
 */
public final class ShieldHelper {

    private ShieldHelper() {

    }

    public static boolean canShieldBlock(ItemStack stack) {

        return !stack.isEmpty() && (stack.getItem() instanceof ShieldItem || stack.getUseAnimation() == UseAnim.BLOCK);
    }

}
