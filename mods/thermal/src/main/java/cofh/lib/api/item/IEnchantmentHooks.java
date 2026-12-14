package cofh.lib.api.item;

import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enchanting-table check for CoFH enchantments, read by {@code cofh.core.mixin.EnchantmentHelperMixin}.
 * <p>
 * Port: Forge let a mod replace a vanilla enchantment in the registry; Ensorcellation's overrides instead register
 * their hooks for the vanilla enchantment with {@link #register(Enchantment, IEnchantmentHooks)}, so the enchanting
 * table asks the override ({@link #of(Enchantment)}) without adding methods to the vanilla classes.
 */
public interface IEnchantmentHooks {

    Map<Enchantment, IEnchantmentHooks> EXTERNAL = new ConcurrentHashMap<>();

    default boolean canApplyAtEnchantingTable(ItemStack stack) {

        return IItemHooks.itemCanApplyAtEnchantingTable(stack, (Enchantment) this);
    }

    /**
     * Whether the enchanting table may offer this enchantment for books.
     */
    default boolean isAllowedOnBooks() {

        return true;
    }

    // region STATIC HELPERS

    /**
     * Hooks for an enchantment that does not implement this interface itself (a vanilla enchantment with an override).
     */
    static void register(Enchantment enchantment, IEnchantmentHooks hooks) {

        EXTERNAL.put(enchantment, hooks);
    }

    /**
     * The hooks for an enchantment: itself if it implements this interface, else registered hooks, else null.
     */
    static IEnchantmentHooks of(Enchantment enchantment) {

        if (enchantment instanceof IEnchantmentHooks hooks) {
            return hooks;
        }
        return EXTERNAL.isEmpty() ? null : EXTERNAL.get(enchantment);
    }

    /**
     * Forge's {@code enchantment.category.canEnchant(item)}, honouring CoFH's custom categories (Fabric has no
     * {@code EnchantmentCategory.create}).
     */
    static boolean categoryCanEnchant(Enchantment enchantment, Item item) {

        return enchantment instanceof EnchantmentCoFH coFH ? coFH.categoryCanEnchant(item) : enchantment.category.canEnchant(item);
    }
    // endregion
}
