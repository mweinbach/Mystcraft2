package cofh.thermalexpansion.item;

import cofh.core.item.ItemCoFH;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * CoFH Core 1.12's {@code ItemMulti} as used by Thermal Expansion's tiered tools: the 1.12 metadata variants (Basic ..
 * Resonant, Creative) become the {@code Level}/{@code Creative} tags of {@link Levels}, named with the 1.12 keys
 * ({@code item.thermalexpansion.<name>.standard<level>.name}, {@code .creative.name}), and up to two dye colours
 * ({@code Color0}, {@code Color1}, CoFH Core's {@code ColorHelper}).
 */
public abstract class ItemLegacyMulti extends ItemCoFH implements cofh.lib.api.upgrade.IUpgradeableItem {

    public static final String TAG_COLOR_0 = "Color0";
    public static final String TAG_COLOR_1 = "Color1";

    protected final String name;

    public ItemLegacyMulti(Properties builder, String name) {

        super(builder);
        this.name = name;
    }

    public ItemStack create(int level, boolean creative) {

        ItemStack stack = new ItemStack(this);
        Levels.setLevel(stack, level);
        Levels.setCreative(stack, creative);
        return stack;
    }

    /** The 1.12 variant name: standard0 .. standard4, creative. */
    public String variant(ItemStack stack) {

        return Levels.isCreative(stack) ? "creative" : "standard" + Levels.getLevel(stack);
    }

    @Override
    public String getDescriptionId(ItemStack stack) {

        return "item.thermalexpansion." + name + "." + variant(stack) + ".name";
    }

    @Override
    public Component getName(ItemStack stack) {

        return Component.translatable(getDescriptionId(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return Levels.rarity(stack);
    }

    // region LEVELS
    /** Kits upgrade blocks; 1.12 upgraded these items with shaped recipes around the lower level only. */
    @Override
    public boolean allowsGridUpgrade(ItemStack stack, ItemStack kit) {

        return false;
    }

    /** The level lives at the top of the item tag only (these items place no block). */
    @Override
    public void setItemLevel(ItemStack stack, int level, boolean creative) {

        Levels.setLevel(stack, level);
        Levels.setCreative(stack, creative);
    }
    // endregion

    // region COLORS
    /** How many dye colours the item takes (1.12 {@code IColorableItem#getMaxColorIndex} + 1). */
    public int getMaxColors() {

        return 1;
    }

    public static boolean hasColor(ItemStack stack, int index) {

        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(index == 0 ? TAG_COLOR_0 : TAG_COLOR_1);
    }

    public static int getColor(ItemStack stack, int index) {

        CompoundTag tag = stack.getTag();
        return tag == null ? 0xFFFFFF : tag.getInt(index == 0 ? TAG_COLOR_0 : TAG_COLOR_1);
    }

    /** CoFH Core 1.12 {@code ColorHelper.setColor0/1}. */
    public static void setColor(ItemStack stack, int color, int index) {

        stack.getOrCreateTag().putInt(index == 0 ? TAG_COLOR_0 : TAG_COLOR_1, color);
    }

    public static void removeColors(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_COLOR_0);
            tag.remove(TAG_COLOR_1);
        }
    }
    // endregion

}
