package cofh.ensorcellation.event;

import cofh.ensorcellation.enchantment.SoulboundEnchantment;
import cofh.lib.enchantment.EnchantmentCoFH;
import cofh.lib.util.Utils;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static cofh.ensorcellation.init.EnsorcEnchantments.SOULBOUND;
import static cofh.lib.util.Utils.*;
import static net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY;

/**
 * Port: upstream's Forge event subscriber.
 * <ul>
 *     <li>LivingDropsEvent: Forge collected the dying player's dropped inventory and Soulbound put its items back.
 *     Here {@code cofh.ensorcellation.mixin.PlayerMixin} wraps {@code Inventory#dropAll} in
 *     {@code Player#dropEquipment}: Soulbound items are taken out before the inventory is dropped and put back
 *     afterwards ({@link #handlePlayerDrops}).</li>
 *     <li>PlayerEvent.Clone: Fabric's {@code ServerPlayerEvents.COPY_FROM}.</li>
 * </ul>
 */
public class SoulboundEvents {

    private SoulboundEvents() {

    }

    public static void register() {

        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> handlePlayerCloneEvent(newPlayer, oldPlayer, !alive));
    }

    /**
     * Forge: LivingDropsEvent (HIGH) for players. Runs the inventory drop, keeping Soulbound items in the dying
     * player's inventory (where upstream moved them back from the drops).
     */
    public static void handlePlayerDrops(Player player, Inventory inventory, Runnable dropAll) {

        if (Utils.isFakePlayer(player) || player.level.getGameRules().getBoolean(RULE_KEEPINVENTORY)) {
            dropAll.run();
            return;
        }
        List<ItemStack> kept = new ArrayList<>();
        for (List<ItemStack> list : List.of(inventory.items, inventory.armor, inventory.offhand)) {
            for (int i = 0; i < list.size(); ++i) {
                ItemStack stack = list.get(i);
                if (!stack.isEmpty() && getItemEnchantmentLevel(SOULBOUND.get(), stack) > 0) {
                    kept.add(stack);
                    list.set(i, ItemStack.EMPTY);
                }
            }
        }
        dropAll.run();
        for (ItemStack stack : kept) {
            if (!addToPlayerInventory(player, stack)) {
                player.drop(stack, true, false);
            }
        }
    }

    /**
     * Forge: PlayerEvent.Clone (HIGH).
     */
    public static void handlePlayerCloneEvent(Player player, Player oldPlayer, boolean wasDeath) {

        if (!wasDeath) {
            return;
        }
        if (Utils.isFakePlayer(player) || player.level.getGameRules().getBoolean(RULE_KEEPINVENTORY)) {
            return;
        }
        EnchantmentCoFH soulbound = SOULBOUND.get();

        for (int i = 0; i < oldPlayer.inventory.armor.size(); ++i) {
            ItemStack stack = oldPlayer.inventory.armor.get(i);
            int encSoulbound = getItemEnchantmentLevel(soulbound, stack);
            if (encSoulbound > 0) {
                if (SoulboundEnchantment.permanent) {
                    if (encSoulbound > 1) {
                        removeEnchantment(stack, soulbound);
                        addEnchantment(stack, soulbound, 1);
                    }
                } else if (player.level.random.nextInt(1 + encSoulbound) == 0) {
                    removeEnchantment(stack, soulbound);
                    if (encSoulbound > 1) {
                        addEnchantment(stack, soulbound, encSoulbound - 1);
                    }
                }
                if (addToPlayerInventory(player, stack)) {
                    oldPlayer.inventory.armor.set(i, ItemStack.EMPTY);
                }
            }
        }
        for (int i = 0; i < oldPlayer.inventory.items.size(); ++i) {
            ItemStack stack = oldPlayer.inventory.items.get(i);
            int encSoulbound = getItemEnchantmentLevel(soulbound, stack);
            if (encSoulbound > 0) {
                if (SoulboundEnchantment.permanent) {
                    if (encSoulbound > 1) {
                        removeEnchantment(stack, soulbound);
                        addEnchantment(stack, soulbound, 1);
                    }
                } else if (player.level.random.nextInt(1 + encSoulbound) == 0) {
                    removeEnchantment(stack, soulbound);
                    if (encSoulbound > 1) {
                        addEnchantment(stack, soulbound, encSoulbound - 1);
                    }
                }
                if (addToPlayerInventory(player, stack)) {
                    oldPlayer.inventory.items.set(i, ItemStack.EMPTY);
                }
            }
        }
    }

}
