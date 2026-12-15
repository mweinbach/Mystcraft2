package cofh.thermal.lib.item;

import cofh.core.item.ItemCoFH;
import cofh.thermal.lib.util.ThermalTiers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Port: a deprecated Integral Component ({@code thermal:upgrade_augment_1..3}). Thermal Expansion 1.12's levels and
 * Thermal Foundation's kits replace them; the item is kept so existing worlds load it, has no recipe and no augment
 * data, and turns into its kit in a player's inventory: Hardened into the Hardened Upgrade Kit, Reinforced into the
 * Reinforced Conversion Kit, Resonant into the Resonant Conversion Kit.
 */
public class LegacyUpgradeAugmentItem extends ItemCoFH {

    public final int index;

    public LegacyUpgradeAugmentItem(Properties builder, int index) {

        super(builder);
        this.index = index;
    }

    public ItemStack kit(int count) {

        return ThermalTiers.legacyUpgradeKit(index, count);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {

        if (!level.isClientSide && entity instanceof Player player) {
            replaceInInventory(player.getInventory(), stack);
        }
    }

    /** Replaces this exact stack in the inventory with the kit. */
    public void replaceInInventory(Inventory inventory, ItemStack stack) {

        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            if (inventory.getItem(i) == stack) {
                inventory.setItem(i, kit(stack.getCount()));
                return;
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        tooltip.add(Component.translatable("info.thermalexpansion.upgrade_augment.deprecated", kit(1).getHoverName()).withStyle(ChatFormatting.RED));
    }

}
