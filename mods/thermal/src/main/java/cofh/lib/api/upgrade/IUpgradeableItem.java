package cofh.lib.api.upgrade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * The item form of an {@link IUpgradeable} block: Upgrade and Conversion Kits may raise it in a crafting grid when its
 * block kind allows "UpgradeKitCrafting" (Thermal Expansion 1.12's {@code addShapelessUpgradeKitRecipe}).
 */
public interface IUpgradeableItem {

    String TAG_LEVEL = "Level";
    String TAG_CREATIVE = "Creative";
    String TAG_BLOCK_ENTITY = "BlockEntityTag";

    /** Whether kits may upgrade this kind of item in a crafting grid at all (1.12 UpgradeKitCrafting/ClassicCrafting). */
    boolean allowsGridUpgrade(ItemStack stack, ItemStack kit);

    /** Whether this item has levels at all (an item class may be shared by kinds with and without levels). */
    default boolean hasLevels() {

        return true;
    }

    /** Whether the Creative Conversion Kit applies to this kind (1.12's per-block "Creative" option). */
    default boolean allowsCreative(ItemStack stack) {

        return true;
    }

    default int getItemLevel(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getByte(TAG_LEVEL);
    }

    /** A variant beside level and creative that recipe viewers tell apart (e.g. 1.12's Void Satchel); 0 for none. */
    default int getItemVariant(ItemStack stack) {

        return 0;
    }

    default boolean isItemCreative(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_CREATIVE);
    }

    /** A copy of {@code stack} raised by {@code kit}, or empty when the kit does not apply. */
    default ItemStack upgradeItem(ItemStack stack, ItemStack kit) {

        if (!hasLevels() || !allowsGridUpgrade(stack, kit) || !(kit.getItem() instanceof IUpgradeItem upgrade)) {
            return ItemStack.EMPTY;
        }
        int level = getItemLevel(stack);
        boolean creative = isItemCreative(stack);
        int kitLevel = upgrade.getUpgradeLevel(kit);
        boolean ok = switch (upgrade.getUpgradeType(kit)) {
            case INCREMENTAL -> !creative && kitLevel == level + 1;
            case FULL -> !creative && kitLevel > level;
            case CREATIVE -> !creative && allowsCreative(stack);
        };
        if (!ok) {
            return ItemStack.EMPTY;
        }
        ItemStack result = stack.copy();
        result.setCount(1);
        boolean toCreative = upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE;
        int newLevel = toCreative ? IUpgradeable.LEVEL_MAX : kitLevel;
        setItemLevel(result, newLevel, toCreative);
        return result;
    }

    /** Writes the level at the top of the item tag and into its block entity tag. */
    default void setItemLevel(ItemStack stack, int level, boolean creative) {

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

}
