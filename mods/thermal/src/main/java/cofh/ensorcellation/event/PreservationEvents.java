package cofh.ensorcellation.event;

import cofh.core.util.helpers.XpHelper;
import cofh.ensorcellation.config.OverrideEnchantmentConfig;
import cofh.ensorcellation.enchantment.override.MendingEnchantmentAlt;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

import static cofh.lib.util.Utils.getItemEnchantmentLevel;
import static net.minecraft.world.item.enchantment.Enchantments.MENDING;

/**
 * Port: upstream's Forge event subscriber. The anvil handlers are called from
 * {@code cofh.ensorcellation.mixin.AnvilMenuMixin} where Forge fired AnvilUpdateEvent and AnvilRepairEvent, the
 * experience handler from {@code ExperienceOrbMixin}.
 */
public class PreservationEvents {

    private PreservationEvents() {

    }

    /**
     * Forge: AnvilRepairEvent.
     *
     * @return the chance of the anvil being damaged, or a negative value to keep vanilla's.
     */
    public static float handleAnvilRepairEvent(ItemStack left, ItemStack output) {

        if (!OverrideEnchantmentConfig.enableMendingOverride) {
            return -1.0F;
        }
        if (getItemEnchantmentLevel(MENDING, left) <= 0) {
            return -1.0F;
        }
        if (output.getDamageValue() < left.getDamageValue()) {
            return MendingEnchantmentAlt.anvilDamage;
        }
        return -1.0F;
    }

    /**
     * Forge: AnvilUpdateEvent.
     *
     * @return the result, or null to leave the anvil to vanilla.
     */
    @Nullable
    public static AnvilResult handleAnvilUpdateEvent(ItemStack left, ItemStack right, int baseCost) {

        if (!OverrideEnchantmentConfig.enableMendingOverride) {
            return null;
        }
        if (getItemEnchantmentLevel(MENDING, left) <= 0) {
            return null;
        }
        ItemStack output = left.copy();

        if (output.isDamageableItem() && output.getItem().isValidRepairItem(left, right)) {
            int damageLeft = Math.min(output.getDamageValue(), output.getMaxDamage() / 4);
            if (damageLeft <= 0) {
                return null;
            }
            int matCost;
            for (matCost = 0; damageLeft > 0 && matCost < right.getCount(); ++matCost) {
                int durability = output.getDamageValue() - damageLeft;
                output.setDamageValue(durability);
                damageLeft = Math.min(output.getDamageValue(), output.getMaxDamage() / 4);
            }
            // event.setCost(0);
            return new AnvilResult(output, baseCost, matCost);
        } else if (output.isDamageableItem()) {
            int damageLeft = left.getMaxDamage() - left.getDamageValue();
            int damageRight = right.getMaxDamage() - right.getDamageValue();
            int damageRepair = damageLeft + damageRight + output.getMaxDamage() * 12 / 100;
            int damageOutput = output.getMaxDamage() - damageRepair;

            if (damageOutput < 0) {
                damageOutput = 0;
            }
            if (damageOutput < output.getDamageValue()) {
                output.setDamageValue(damageOutput);
            }
            // event.setCost(0);
            return new AnvilResult(output, baseCost, 0);
        }
        return null;
    }

    /**
     * Forge: PlayerXpEvent.PickupXp (NORMAL). With Preservation replacing Mending, experience no longer repairs items.
     *
     * @return true if the pickup was handled here.
     */
    public static boolean handlePickupXpEvent(Player player, ExperienceOrb orb) {

        if (!OverrideEnchantmentConfig.enableMendingOverride) {
            return false;
        }
        player.takeXpDelay = 2;
        player.take(orb, 1);

        // Port: a merged orb carries `count` pickups of `value` each; use one here, as vanilla does (upstream discarded
        // the orb and lost the rest, the same fix as CoFH Core's Improved Mending).
        int pickupValue = orb.value;
        XpHelper.attemptStoreXP(player, orb);
        if (orb.value > 0) {
            player.giveExperiencePoints(orb.value);
        }
        orb.value = pickupValue;
        if (--orb.count <= 0) {
            orb.discard();
        }
        return true;
    }

    /**
     * The output of a Forge AnvilUpdateEvent: result stack, level cost and material count.
     */
    public record AnvilResult(ItemStack output, int cost, int materialCost) {

    }

}
