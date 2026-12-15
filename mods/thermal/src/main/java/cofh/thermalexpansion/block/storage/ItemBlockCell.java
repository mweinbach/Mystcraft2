package cofh.thermalexpansion.block.storage;

import cofh.lib.energy.EnergyStorageCoFH;
import cofh.thermal.core.item.EnergyCellBlockItem;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;

import static cofh.lib.util.constants.NBTTags.*;

/**
 * Thermal Expansion 1.12's {@code ItemBlockCell}: one item for every level, named "Energy Cell (Resonant)", holding
 * the cell's energy (it can be charged and drained like any energy container item) and settings when broken. Built
 * on modern Thermal's energy cell item without augment slots.
 */
public class ItemBlockCell extends EnergyCellBlockItem implements cofh.lib.api.upgrade.IUpgradeableItem {

    public ItemBlockCell(Block block, Properties properties) {

        super(block, properties);
        setNumSlots(() -> 0);
        setEnchantability(10);
    }

    // The cell scales itself by level (TileCell.capacity), not through a modern tier profile.
    @Override
    public boolean hasLevels() {

        return true;
    }

    @Override
    public boolean allowsCreative(ItemStack stack) {

        return TileCell.enableCreative;
    }

    @Override
    public void setItemLevel(ItemStack stack, int level, boolean creative) {

        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag blockTag = stack.getOrCreateTagElement(TAG_BLOCK_ENTITY);
        for (CompoundTag t : new CompoundTag[]{tag, blockTag}) {
            t.putByte(TAG_LEVEL, (byte) level);
            if (creative) {
                t.putBoolean(TAG_CREATIVE, true);
            } else {
                t.remove(TAG_CREATIVE);
            }
        }
    }

    /** A new cell of the given level (1.12 {@code setDefaultTag}); creative cells are full. */
    public ItemStack create(int level, boolean creative) {

        ItemStack stack = new ItemStack(this);
        Levels.setLevel(stack, level);
        Levels.setCreative(stack, creative);
        CompoundTag blockTag = stack.getOrCreateTagElement(TAG_BLOCK_ENTITY);
        blockTag.putByte(TileCell.TAG_TIER, (byte) level);
        if (creative) {
            blockTag.putBoolean(TileCell.TAG_TIER_CREATIVE, true);
        }
        int capacity = TileCell.capacity(level);
        new EnergyStorageCoFH(capacity, TileCell.transfer(level), TileCell.transfer(level), creative ? capacity : 0).writeWithParams(blockTag);
        return stack;
    }

    @Override
    public boolean allowsGridUpgrade(ItemStack stack, ItemStack kit) {

        boolean creativeKit = kit.getItem() instanceof cofh.lib.api.upgrade.IUpgradeItem upgrade && upgrade.getUpgradeType(kit) == cofh.lib.api.upgrade.UpgradeType.CREATIVE;
        if (creativeKit && !TileCell.enableCreative) {
            return false;
        }
        return TileCell.enableUpgradeKitCrafting && (creativeKit || !TileCell.enableClassicRecipes);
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

        return Levels.name(Component.translatable("tile.thermalexpansion.storage.cell.name"), Levels.getLevel(stack), Levels.isCreative(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return Levels.rarity(stack);
    }

    @Override
    public CompoundTag getOrCreateEnergyTag(ItemStack container) {

        CompoundTag blockTag = container.getOrCreateTagElement(TAG_BLOCK_ENTITY);
        int level = Levels.getLevel(container);
        if (!blockTag.contains(TAG_ENERGY_MAX) || blockTag.getInt(TAG_ENERGY_MAX) != TileCell.capacity(level)) {
            int energy = Math.min(blockTag.getInt(TAG_ENERGY), TileCell.capacity(level));
            new EnergyStorageCoFH(TileCell.capacity(level), TileCell.transfer(level), TileCell.transfer(level), energy).writeWithParams(blockTag);
        }
        return blockTag;
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemBlockCell#addInformation.
        tooltip.add(Component.translatable("info.thermalexpansion.storage.cell").withStyle(ChatFormatting.GREEN));
        if (Levels.isCreative(stack)) {
            tooltip.add(Component.translatable("info.cofh.charge").append(": 1.21G RF").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("info.cofh.charge").append(": " + cofh.lib.util.helpers.StringHelper.getScaledNumber(getEnergyStored(stack)) + " / "
                    + cofh.lib.util.helpers.StringHelper.getScaledNumber(getMaxEnergyStored(stack)) + " RF").withStyle(ChatFormatting.GRAY));
        }
        CompoundTag blockTag = stack.getTagElement(TAG_BLOCK_ENTITY);
        int send = blockTag != null && blockTag.contains(TAG_AMOUNT_OUT) ? blockTag.getInt(TAG_AMOUNT_OUT) : TileCell.transfer(Levels.getLevel(stack));
        int recv = blockTag != null && blockTag.contains(TAG_AMOUNT_IN) ? blockTag.getInt(TAG_AMOUNT_IN) : TileCell.transfer(Levels.getLevel(stack));
        tooltip.add(Component.translatable("info.cofh.send").append("/").append(Component.translatable("info.cofh.receive"))
                .append(": " + cofh.lib.util.helpers.StringHelper.format(send) + "/" + cofh.lib.util.helpers.StringHelper.format(recv) + " RF/t").withStyle(ChatFormatting.GRAY));
    }

}
