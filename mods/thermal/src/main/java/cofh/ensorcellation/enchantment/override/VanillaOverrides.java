package cofh.ensorcellation.enchantment.override;

import cofh.lib.api.item.IEnchantmentHooks;
import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.world.item.enchantment.Enchantment;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Port: on Forge, Ensorcellation registered its override classes under the vanilla ids ({@code minecraft:protection},
 * ...), replacing the vanilla enchantments, and {@code Enchantments.*} pointed at the replacements. Fabric cannot
 * safely replace an existing registry entry (vanilla and other mods keep the {@code Enchantments} constants and
 * registry sync expects stable entries), so the vanilla enchantments stay registered and delegate to an unregistered
 * override instance: the mixins in {@code cofh.ensorcellation.mixin} forward costs, max level, item checks,
 * compatibility, treasure status, protection, Thorns and names to it, and the enchanting table reaches it through
 * {@link IEnchantmentHooks#register}.
 */
public final class VanillaOverrides {

    private static final Map<Enchantment, EnchantmentCoFH> OVERRIDES = new IdentityHashMap<>();

    private VanillaOverrides() {

    }

    public static synchronized void register(Enchantment vanilla, EnchantmentCoFH override) {

        OVERRIDES.put(vanilla, override);
        IEnchantmentHooks.register(vanilla, override);
    }

    /**
     * The override standing in for this vanilla enchantment, or null.
     */
    @Nullable
    public static Enchantment get(Enchantment enchantment) {

        return OVERRIDES.isEmpty() ? null : OVERRIDES.get(enchantment);
    }

    /**
     * The override for a vanilla enchantment, or the enchantment itself; used where upstream compared against the
     * override classes (e.g. {@code instanceof ProtectionEnchantmentImp}).
     */
    public static Enchantment resolve(Enchantment enchantment) {

        Enchantment override = get(enchantment);
        return override == null ? enchantment : override;
    }

    /**
     * The vanilla enchantment an override stands in for, or the enchantment itself.
     */
    public static Enchantment vanilla(Enchantment enchantment) {

        for (Map.Entry<Enchantment, EnchantmentCoFH> entry : OVERRIDES.entrySet()) {
            if (entry.getValue() == enchantment) {
                return entry.getKey();
            }
        }
        return enchantment;
    }

}
