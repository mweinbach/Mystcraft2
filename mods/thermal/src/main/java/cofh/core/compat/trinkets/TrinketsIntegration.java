package cofh.core.compat.trinkets;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Trinkets side of {@link TrinketsProxy}; loaded only when Trinkets is. Port of upstream's
 * {@code cofh.core.compat.curios.CuriosIntegration}: Curios got its slot types (back, belt, charm) through IMC; Trinkets
 * slots are data ({@code data/trinkets/slots}, {@code data/trinkets/entities/thermal.json}), so this class only
 * registers the worn items' tickers and reads the slots.
 */
public final class TrinketsIntegration extends TrinketsProxy {

    /**
     * Curios calls {@code ItemStack#inventoryTick(level, entity, -1, false)} on every worn stack each tick; Trinkets only
     * ticks registered {@link Trinket}s, so the worn Thermal items get one that does the same.
     */
    private static final Trinket INVENTORY_TICK = new Trinket() {

        @Override
        public void tick(ItemStack stack, SlotReference slot, LivingEntity entity) {

            stack.inventoryTick(entity.level, entity, -1, false);
        }
    };

    static TrinketsProxy create() {

        for (String id : WORN_ITEMS) {
            ResourceLocation key = new ResourceLocation(id);
            if (Registry.ITEM.containsKey(key)) {
                TrinketsApi.registerTrinket(Registry.ITEM.get(key), INVENTORY_TICK);
            }
        }
        return new TrinketsIntegration();
    }

    private TrinketsIntegration() {

    }

    @Override
    protected Container getAllWornItems(LivingEntity living) {

        List<TrinketInventory> inventories = new ArrayList<>();
        TrinketsApi.getTrinketComponent(living).ifPresent(component -> {
            for (Map<String, TrinketInventory> group : component.getInventory().values()) {
                inventories.addAll(group.values());
            }
        });
        return new WornContainer(inventories);
    }

    /**
     * All of an entity's Trinkets inventories as one container, in group/slot order (Forge: Curios'
     * {@code getEquippedCurios} combined handler).
     */
    private static final class WornContainer implements Container {

        private final List<TrinketInventory> inventories;
        private final int size;

        private WornContainer(List<TrinketInventory> inventories) {

            this.inventories = inventories;
            int total = 0;
            for (TrinketInventory inventory : inventories) {
                total += inventory.getContainerSize();
            }
            this.size = total;
        }

        @Override
        public int getContainerSize() {

            return size;
        }

        @Override
        public boolean isEmpty() {

            for (TrinketInventory inventory : inventories) {
                if (!inventory.isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {

            for (TrinketInventory inventory : inventories) {
                if (slot < inventory.getContainerSize()) {
                    return slot < 0 ? ItemStack.EMPTY : inventory.getItem(slot);
                }
                slot -= inventory.getContainerSize();
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {

            for (TrinketInventory inventory : inventories) {
                if (slot < inventory.getContainerSize()) {
                    return slot < 0 ? ItemStack.EMPTY : inventory.removeItem(slot, amount);
                }
                slot -= inventory.getContainerSize();
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {

            for (TrinketInventory inventory : inventories) {
                if (slot < inventory.getContainerSize()) {
                    return slot < 0 ? ItemStack.EMPTY : inventory.removeItemNoUpdate(slot);
                }
                slot -= inventory.getContainerSize();
            }
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {

            for (TrinketInventory inventory : inventories) {
                if (slot < inventory.getContainerSize()) {
                    if (slot >= 0) {
                        inventory.setItem(slot, stack);
                    }
                    return;
                }
                slot -= inventory.getContainerSize();
            }
        }

        @Override
        public void setChanged() {

            for (TrinketInventory inventory : inventories) {
                inventory.setChanged();
            }
        }

        @Override
        public boolean stillValid(Player player) {

            return true;
        }

        @Override
        public void clearContent() {

            for (TrinketInventory inventory : inventories) {
                inventory.clearContent();
            }
        }

    }

}
