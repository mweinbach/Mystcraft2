package cofh.thermal.lib.item;

import cofh.core.item.IAugmentableItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import javax.annotation.Nullable;

import static cofh.lib.util.constants.NBTTags.TAG_AUGMENT_BASE_MOD;
import static cofh.lib.util.constants.NBTTags.TAG_PROPERTIES;

/**
 * Port: an augmentable Thermal item (tool, minecart, modern storage cell) that took modern's Integral Components and now
 * has levels instead ({@link ThermalTiers#INTEGRAL}): Upgrade and Conversion Kits raise it in a crafting grid, and its
 * level scales it like the matching Integral Component did. Items without a profile behave as before.
 */
public interface ITieredAugmentableItem extends IAugmentableItem, IUpgradeableItem {

    @Nullable
    ThermalTiers.Profile getTierProfile();

    @Override
    default boolean hasLevels() {

        return getTierProfile() != null;
    }

    @Override
    default boolean allowsGridUpgrade(ItemStack stack, ItemStack kit) {

        ThermalTiers.Profile profile = getTierProfile();
        return profile != null && profile.allowsGridUpgrade(kit);
    }

    @Override
    default boolean allowsCreative(ItemStack stack) {

        ThermalTiers.Profile profile = getTierProfile();
        return profile != null && profile.creative;
    }

    /** Writes the level (at the top of the tag; block items also in their block entity tag) and rescales the item. */
    @Override
    default void setItemLevel(ItemStack stack, int level, boolean creative) {

        CompoundTag tag = stack.getOrCreateTag();
        tag.putByte(TAG_LEVEL, (byte) level);
        if (creative) {
            tag.putBoolean(TAG_CREATIVE, true);
        } else {
            tag.remove(TAG_CREATIVE);
        }
        if (this instanceof BlockItem) {
            CompoundTag blockTag = stack.getOrCreateTagElement(TAG_BLOCK_ENTITY);
            blockTag.putByte(TAG_LEVEL, (byte) level);
            if (creative) {
                blockTag.putBoolean(TAG_CREATIVE, true);
            } else {
                blockTag.remove(TAG_CREATIVE);
            }
        }
        updateAugmentState(stack, getAugments(stack));
    }

    /** Call right after {@code updateAugmentState} resets the item's Properties: the level's base-mod scale. */
    default void applyTierProperties(ItemStack stack) {

        ThermalTiers.Profile profile = getTierProfile();
        if (profile == null) {
            return;
        }
        CompoundTag properties = stack.getOrCreateTagElement(TAG_PROPERTIES);
        properties.putFloat(TAG_AUGMENT_BASE_MOD, profile.scale(isItemCreative(stack) ? ThermalTiers.LEVEL_MAX : getItemLevel(stack)));
    }

    /** "Fluxbore (Reinforced)" once raised above Basic (1.12 kinds always show their level). */
    default Component tierName(ItemStack stack, Component name) {

        ThermalTiers.Profile profile = getTierProfile();
        if (profile == null || !profile.classic && getItemLevel(stack) <= 0 && !isItemCreative(stack)) {
            return name;
        }
        return Levels.name(name, Levels.getLevel(stack), Levels.isCreative(stack));
    }

    default Rarity tierRarity(ItemStack stack, Rarity rarity) {

        ThermalTiers.Profile profile = getTierProfile();
        if (profile == null || !profile.classic && getItemLevel(stack) <= 0 && !isItemCreative(stack)) {
            return rarity;
        }
        Rarity level = Levels.rarity(stack);
        return level.ordinal() > rarity.ordinal() ? level : rarity;
    }

}
