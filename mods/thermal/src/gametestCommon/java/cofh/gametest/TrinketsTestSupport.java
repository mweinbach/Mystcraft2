package cofh.gametest;

import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketItem;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * The Trinkets API calls of {@link ThermalTrinketsGameTests}. Only linked when Trinkets is loaded, so the test class
 * itself loads (and passes trivially) without it.
 */
final class TrinketsTestSupport {

    private TrinketsTestSupport() {

    }

    /**
     * Equips a stack the way a player does from the Trinkets screen or by using a trinket item: the first empty slot
     * whose validators (the {@code trinkets:tag} slot tags) accept it.
     */
    static boolean equip(Player player, ItemStack stack) {

        return TrinketItem.equipItem(player, stack);
    }

    /**
     * The {@code group/slot} id of the slot holding the first stack of an item, or null.
     */
    static String slotOf(LivingEntity entity, Item item) {

        return TrinketsApi.getTrinketComponent(entity).flatMap(component -> component.getEquipped(item).stream().findFirst())
                .map(pair -> pair.getA().inventory().getSlotType().getGroup() + "/" + pair.getA().inventory().getSlotType().getName())
                .orElse(null);
    }

    /**
     * Number of slots of the given {@code group/slot} type the entity has.
     */
    static int slotCount(LivingEntity entity, String group, String slot) {

        return TrinketsApi.getTrinketComponent(entity).map(component -> {
            Map<String, TrinketInventory> inventories = component.getInventory().get(group);
            TrinketInventory inventory = inventories == null ? null : inventories.get(slot);
            return inventory == null ? 0 : inventory.getContainerSize();
        }).orElse(0);
    }

    /**
     * Whether the item ticks while worn (has a Trinket other than Trinkets' do-nothing default).
     */
    static boolean hasTicker(Item item) {

        return TrinketsApi.getTrinket(item) != TrinketsApi.getDefaultTrinket();
    }

}
