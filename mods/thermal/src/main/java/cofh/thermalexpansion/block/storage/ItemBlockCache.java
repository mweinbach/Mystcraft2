package cofh.thermalexpansion.block.storage;

import cofh.core.init.CoreEnchantments;
import cofh.core.item.BlockItemCoFH;
import cofh.lib.api.item.IContainerItem;
import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.lib.api.upgrade.UpgradeType;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Thermal Expansion 1.12's {@code ItemBlockCache}: one item for every level ("Cache (Resonant)") that keeps the stored
 * item, its count and the lock when broken.
 */
public class ItemBlockCache extends BlockItemCoFH implements IUpgradeableItem, IContainerItem {

    public ItemBlockCache(Block block, Properties properties) {

        super(block, properties);
        setEnchantability(10);
    }

    public ItemStack create(int level, boolean creative) {

        ItemStack stack = new ItemStack(this);
        setItemLevel(stack, level, creative);
        return stack;
    }

    public ItemStack create(int level, boolean creative, ItemStack stored, int count) {

        ItemStack stack = create(level, creative);
        if (!stored.isEmpty()) {
            CompoundTag tag = stack.getOrCreateTagElement("BlockEntityTag");
            tag.put(TileCache.TAG_ITEM, cofh.core.util.helpers.ItemHelper.cloneStack(stored, 1).save(new CompoundTag()));
            tag.putInt(TileCache.TAG_COUNT, creative ? getCapacity(stack) : Math.min(count, getCapacity(stack)));
        }
        return stack;
    }

    public int getCapacity(ItemStack stack) {

        return TileCache.capacity(Levels.getLevel(stack), EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), stack));
    }

    public ItemStack getStored(ItemStack stack) {

        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        return tag == null || !tag.contains(TileCache.TAG_ITEM) ? ItemStack.EMPTY : ItemStack.of(tag.getCompound(TileCache.TAG_ITEM));
    }

    public int getStoredCount(ItemStack stack) {

        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        return tag == null ? 0 : tag.getInt(TileCache.TAG_COUNT);
    }

    @Override
    public boolean allowsCreative(ItemStack stack) {

        return TileCache.enableCreative;
    }

    @Override
    public boolean allowsGridUpgrade(ItemStack stack, ItemStack kit) {

        boolean creativeKit = kit.getItem() instanceof IUpgradeItem upgrade && upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE;
        if (creativeKit && !TileCache.enableCreative) {
            return false;
        }
        return TileCache.enableUpgradeKitCrafting && (creativeKit || !TileCache.enableClassicRecipes);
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

        return Levels.name(Component.translatable("tile.thermalexpansion.storage.cache.name"), Levels.getLevel(stack), Levels.isCreative(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return Levels.rarity(stack);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemBlockCache#addInformation.
        tooltip.add(Component.translatable("info.thermalexpansion.storage.cache").withStyle(ChatFormatting.GREEN));
        boolean creative = Levels.isCreative(stack);
        tooltip.add(Component.translatable("info.cofh.capacity").append(": ").append(creative ? Component.translatable("info.cofh.infinite") : Component.literal(StringHelper.format(getCapacity(stack)))).withStyle(ChatFormatting.GRAY));
        ItemStack stored = getStored(stack);
        if (!stored.isEmpty()) {
            tooltip.add(Component.translatable("info.cofh.contents").append(":").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("    ").append(creative ? Component.empty() : Component.literal(StringHelper.format(getStoredCount(stack)) + " ")).append(stored.getHoverName()).withStyle(ChatFormatting.GOLD));
            CompoundTag tag = stack.getTagElement("BlockEntityTag");
            tooltip.add(Component.translatable(tag != null && tag.getBoolean(TileCache.TAG_LOCK) ? "info.cofh.locked" : "info.cofh.unlocked").withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.translatable("info.cofh.empty").withStyle(ChatFormatting.GRAY));
        }
    }

}
