package cofh.thermalexpansion.block;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Levels of Thermal Expansion 1.12's tiered blocks and items (1.12 {@code ILeveledItem}/{@code ICreativeItem}): 0
 * Basic, 1 Hardened, 2 Reinforced, 3 Signalum, 4 Resonant, plus a creative flag. 1.12 kept one block per kind and the
 * level in NBT ({@code Level}, {@code Creative} at the top of the item tag); the port does the same, so Upgrade and
 * Conversion Kits change a placed block in place.
 */
public final class Levels {

    public static final String TAG_LEVEL = "Level";
    public static final String TAG_CREATIVE = "Creative";
    public static final int MAX = 4;
    public static final String[] NAMES = {"basic", "hardened", "reinforced", "signalum", "resonant"};

    private Levels() {

    }

    public static int getLevel(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(MAX, tag.getByte(TAG_LEVEL)));
    }

    public static boolean isCreative(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_CREATIVE);
    }

    public static ItemStack setLevel(ItemStack stack, int level) {

        stack.getOrCreateTag().putByte(TAG_LEVEL, (byte) level);
        return stack;
    }

    public static ItemStack setCreative(ItemStack stack, boolean creative) {

        if (creative) {
            stack.getOrCreateTag().putBoolean(TAG_CREATIVE, true);
        } else if (stack.getTag() != null) {
            stack.getTag().remove(TAG_CREATIVE);
        }
        return stack;
    }

    /** 1.12 {@code ItemBlockTEBase#getRarity}. */
    public static Rarity rarity(int level, boolean creative) {

        if (creative) {
            return Rarity.EPIC;
        }
        return switch (level) {
            case 4 -> Rarity.RARE;
            case 2, 3 -> Rarity.UNCOMMON;
            default -> Rarity.COMMON;
        };
    }

    public static Rarity rarity(ItemStack stack) {

        return rarity(getLevel(stack), isCreative(stack));
    }

    /** 1.12 {@code ItemBlockTEBase#getItemStackDisplayName}: "Energy Cell (Resonant)". */
    public static Component name(Component base, int level, boolean creative) {

        return Component.empty().append(base).append(" (").append(Component.translatable("info.thermalexpansion.level." + (creative ? "creative" : Integer.toString(level)))).append(")")
                .withStyle(rarity(level, creative).color);
    }

    public static Component levelLine(int level, boolean creative) {

        return Component.translatable("info.thermalexpansion.level." + (creative ? "creative" : Integer.toString(level))).withStyle(ChatFormatting.GRAY);
    }

}
