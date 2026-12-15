package cofh.thermal.lib.item;

import cofh.core.item.BlockItemCoFH;
import cofh.core.item.IAugmentableItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntSupplier;

/**
 * Item form of an augmentable Thermal block. Port: a block kind with levels ({@link #setTierProfile}) gets Thermal
 * Expansion 1.12's {@code ItemBlockMachine}/{@code ItemBlockDynamo} behaviour: one item for every level, named
 * "Redstone Furnace (Resonant)" with the level's rarity, holding its level ({@code Level}/{@code Creative}) when
 * broken, its level's augment slots, and kit upgrades in a crafting grid where the kind allows it.
 */
public class BlockItemAugmentable extends BlockItemCoFH implements ITieredAugmentableItem {

    protected IntSupplier numSlots = () -> 0;
    protected BiPredicate<ItemStack, List<ItemStack>> augValidator = (e, f) -> true;
    @Nullable
    protected ThermalTiers.Profile tierProfile;

    public BlockItemAugmentable(Block blockIn, Properties builder) {

        super(blockIn, builder);
    }

    public BlockItemAugmentable setNumSlots(IntSupplier numSlots) {

        this.numSlots = numSlots;
        return this;
    }

    public BlockItemAugmentable setAugValidator(BiPredicate<ItemStack, List<ItemStack>> augValidator) {

        this.augValidator = augValidator;
        return this;
    }

    public BlockItemAugmentable setTierProfile(@Nullable ThermalTiers.Profile tierProfile) {

        this.tierProfile = tierProfile;
        return this;
    }

    @Override
    @Nullable
    public ThermalTiers.Profile getTierProfile() {

        return tierProfile;
    }

    /** A new item of the given level (1.12 {@code ItemBlockMachine#setDefaultTag}). */
    public ItemStack create(int level, boolean creative) {

        ItemStack stack = new ItemStack(this);
        setItemLevel(stack, level, creative);
        return stack;
    }

    // region TIERS
    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (tierProfile == null || !tierProfile.classic) {
            super.fillItemCategory(group, items);
            return;
        }
        NonNullList<ItemStack> base = NonNullList.create();
        super.fillItemCategory(group, base);
        if (base.isEmpty()) {
            return;
        }
        for (int level = 0; level <= ThermalTiers.LEVEL_MAX; ++level) {
            items.add(create(level, false));
        }
        if (tierProfile.creative) {
            items.add(create(ThermalTiers.LEVEL_MAX, true));
        }
    }

    @Override
    public Component getName(ItemStack stack) {

        return tierName(stack, super.getName(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return tierRarity(stack, super.getRarity(stack));
    }

    /**
     * Deprecated Integral Components in an item's augments become its level (Hardened, Reinforced, Resonant), for
     * items with levels; returns whether anything changed.
     */
    public static <T extends IAugmentableItem & IUpgradeableItem> boolean convertLegacyUpgrades(T item, ItemStack stack) {

        List<ItemStack> augments = item.getAugments(stack);
        int target = item.getItemLevel(stack);
        List<ItemStack> kept = new ArrayList<>();
        boolean found = false;
        for (ItemStack augment : augments) {
            int legacy = ThermalTiers.legacyUpgradeLevel(augment);
            if (legacy >= 0) {
                found = true;
                target = Math.max(target, legacy);
            } else if (!augment.isEmpty()) {
                kept.add(augment);
            }
        }
        if (!found) {
            return false;
        }
        if (target > item.getItemLevel(stack) && !item.isItemCreative(stack)) {
            item.setItemLevel(stack, target, false);
        }
        item.setAugments(stack, kept);
        return true;
    }
    // endregion

    // region IAugmentableItem
    @Override
    public int getAugmentSlots(ItemStack augmentable) {

        int slots = numSlots.getAsInt();
        if (tierProfile == null) {
            return slots;
        }
        return tierProfile.augmentSlots(Levels.isCreative(augmentable) ? ThermalTiers.LEVEL_MAX : Levels.getLevel(augmentable), slots);
    }

    @Override
    public boolean validAugment(ItemStack augmentable, ItemStack augment, List<ItemStack> augments) {

        return augValidator.test(augment, augments);
    }

    @Override
    public void updateAugmentState(ItemStack augmentable, List<ItemStack> augments) {

    }
    // endregion
}
