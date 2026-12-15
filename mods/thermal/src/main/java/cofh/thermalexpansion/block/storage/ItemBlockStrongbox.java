package cofh.thermalexpansion.block.storage;

import cofh.core.init.CoreEnchantments;
import cofh.core.item.BlockItemCoFH;
import cofh.lib.api.item.IContainerItem;
import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.lib.api.upgrade.UpgradeType;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;

import static net.minecraft.nbt.Tag.TAG_COMPOUND;

/**
 * Thermal Expansion 1.12's {@code ItemBlockStrongbox}: one item for every level ("Strongbox (Resonant)") that keeps the
 * box's contents and security when broken; drawn by the strongbox renderer.
 */
public class ItemBlockStrongbox extends BlockItemCoFH implements IUpgradeableItem, IContainerItem {

    public ItemBlockStrongbox(Block block, Properties properties) {

        super(block, properties);
        setEnchantability(10);
    }

    public ItemStack create(int level, boolean creative) {

        ItemStack stack = new ItemStack(this);
        setItemLevel(stack, level, creative);
        return stack;
    }

    public int getSizeInventory(ItemStack stack) {

        return TileStrongbox.capacity(Levels.getLevel(stack), EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), stack), Levels.isCreative(stack));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {

        return !Levels.isCreative(stack);
    }

    @Override
    public boolean allowsCreative(ItemStack stack) {

        return TileStrongbox.enableCreative;
    }

    @Override
    public boolean allowsGridUpgrade(ItemStack stack, ItemStack kit) {

        boolean creativeKit = kit.getItem() instanceof IUpgradeItem upgrade && upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE;
        if (creativeKit && !TileStrongbox.enableCreative) {
            return false;
        }
        return TileStrongbox.enableUpgradeKitCrafting && (creativeKit || !TileStrongbox.enableClassicRecipes);
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (allowedIn(group)) {
            for (int level = 0; level <= Levels.MAX; level++) {
                items.add(create(level, false));
            }
            items.add(create(Levels.MAX, true));
        }
    }

    @Override
    public Component getName(ItemStack stack) {

        return Levels.name(Component.translatable("tile.thermalexpansion.storage.strongbox.name"), Levels.getLevel(stack), Levels.isCreative(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return Levels.rarity(stack);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemBlockStrongbox#addInformation (CoFH Core's addInventoryInformation: the number of stacks inside).
        tooltip.add(Component.translatable("info.thermalexpansion.storage.strongbox").withStyle(ChatFormatting.GREEN));
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        int stacks = 0;
        if (tag != null) {
            ListTag list = tag.getList(TileStrongbox.TAG_ITEMS, TAG_COMPOUND);
            stacks = list.size();
        }
        if (stacks > 0) {
            tooltip.add(Component.translatable("info.cofh.contents").append(": " + stacks + " / " + getSizeInventory(stack)).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("info.cofh.capacity").append(": " + getSizeInventory(stack)).withStyle(ChatFormatting.GRAY));
        }
    }

}
