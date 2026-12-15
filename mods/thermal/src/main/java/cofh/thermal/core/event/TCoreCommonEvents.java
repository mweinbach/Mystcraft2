package cofh.thermal.core.event;

import cofh.core.compat.trinkets.TrinketsProxy;
import cofh.core.util.filter.IFilterOptions;
import cofh.thermal.core.inventory.container.storage.SatchelContainer;
import cofh.thermal.core.item.DivingArmorItem;
import cofh.thermal.core.item.SatchelItem;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import static cofh.core.util.references.EnsorcIDs.ID_AIR_AFFINITY;
import static cofh.lib.util.Utils.getEnchantment;
import static cofh.lib.util.Utils.getMaxEquippedEnchantmentLevel;
import static cofh.lib.util.constants.ModIds.ID_ENSORCELLATION;
import static cofh.lib.util.constants.ModIds.ID_THERMAL;

public class TCoreCommonEvents {

    public static void register() {

    }

    /**
     * Called from {@code cofh.thermal.core.mixin.PlayerMixin} with the vanilla break speed (Forge: BreakSpeed).
     */
    public static float handleBreakSpeedEvent(Player player, float originalSpeed) {

        // Vanilla divides by 5 for each of two penalties: eyes in water without Aqua Affinity, and being off the
        // ground in water. Diving chest armour cancels the first and diving leggings the second, so wearing both
        // cancels both (upstream took the larger of the two corrections, leaving one penalty in place).
        float newSpeed = originalSpeed;
        if (!player.isInWater() && !player.isEyeInFluid(FluidTags.WATER)) {
            return newSpeed;
        }
        if (player.isEyeInFluid(FluidTags.WATER) && !EnchantmentHelper.hasAquaAffinity(player)
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DivingArmorItem) {
            newSpeed *= 5.0F;
        }
        if (!player.isOnGround() && player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof DivingArmorItem
                && getMaxEquippedEnchantmentLevel(player, getEnchantment(ID_ENSORCELLATION, ID_AIR_AFFINITY)) <= 0) {
            newSpeed *= 5.0F;
        }
        return newSpeed;
    }

    private static final java.util.List<java.util.function.BiPredicate<Player, ItemEntity>> PICKUP_HANDLERS = new java.util.ArrayList<>();

    /** Adds a pickup handler run before the satchels'; it returns true when it took the whole item. */
    public static void addPickupHandler(java.util.function.BiPredicate<Player, ItemEntity> handler) {

        PICKUP_HANDLERS.add(handler);
    }

    /**
     * Called from {@code cofh.thermal.core.mixin.ItemEntityMixin} before a player picks up an item. Returns true to
     * stop the pickup (Forge: EntityItemPickupEvent cancelled).
     */
    public static boolean handleEntityItemPickup(Player player, ItemEntity item) {

        if (player.containerMenu instanceof SatchelContainer || player.containerMenu instanceof IFilterOptions) {
            return false;
        }
        // Port: other item-collecting containers (Thermal Expansion 1.12's Satchels) add their handlers here.
        for (java.util.function.BiPredicate<Player, ItemEntity> handler : PICKUP_HANDLERS) {
            if (handler.test(player, item)) {
                return true;
            }
        }
        Inventory inventory = player.getInventory();
        final boolean[] cancel = {false};
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof SatchelItem) {
                cancel[0] |= SatchelItem.onItemPickup(player, item, stack);
            }
        }
        // CURIOS (Port: Trinkets slots)
        Container worn = TrinketsProxy.getAllWorn(player);
        for (int i = 0; i < worn.getContainerSize(); ++i) {
            ItemStack stack = worn.getItem(i);
            if (stack.getItem() instanceof SatchelItem) {
                ItemStack satchelCopy = stack.copy();
                cancel[0] |= SatchelItem.onItemPickup(player, item, satchelCopy);
                worn.setItem(i, satchelCopy);
            }
        }
        return cancel[0];
    }

}
