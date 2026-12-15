package cofh.thermalexpansion.block.ender;

import cofh.core.item.BlockItemCoFH;
import cofh.lib.api.control.ISecurable.AccessMode;
import cofh.lib.util.helpers.SecurityHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

import static cofh.lib.util.constants.NBTTags.TAG_BLOCK_ENTITY;
import static cofh.lib.util.constants.NBTTags.TAG_RS_CONTROL;
import static cofh.lib.util.constants.NBTTags.TAG_RS_MODE;

/**
 * Thermal Expansion 4 (1.7.10)'s {@code ItemBlockEnder}: rare, stacks to one, and a broken Tesseract keeps its
 * frequency, modes, redstone control and security (1.7.10 item tag keys {@code Frequency}, {@code ModeItems},
 * {@code ModeFluid}, {@code ModeEnergy}).
 */
public class ItemBlockTesseract extends BlockItemCoFH {

    public static final String[] MODES = {"info.thermalexpansion.modeSend", "info.thermalexpansion.modeRecv", "info.thermalexpansion.modeSendRecv", "info.thermalexpansion.modeBlocked"};

    public ItemBlockTesseract(Block block, Properties properties) {

        super(block, properties);
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return Rarity.RARE;
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.ender.tesseract.name";
    }

    public static int getFrequency(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TileTesseract.TAG_FREQUENCY) ? tag.getInt(TileTesseract.TAG_FREQUENCY) : -1;
    }

    private static byte mode(@Nullable CompoundTag tag, String key) {

        return tag != null && tag.contains(key) ? (byte) Math.floorMod(tag.getByte(key), 4) : TileTesseract.MODE_RECV;
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.7.10 ItemBlockEnder#addInformation.
        if (SecurityHelper.hasSecurity(stack)) {
            AccessMode access = SecurityHelper.getAccess(stack);
            tooltip.add(Component.translatable("info.cofh.owner").append(": " + SecurityHelper.getOwnerName(stack)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("info.cofh.access").append(": ").append(Component.translatable("info.cofh.access_" + access.name().toLowerCase(Locale.ROOT))).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("info.thermalexpansion.ender.tesseract.0").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("info.thermalexpansion.ender.tesseract.1").withStyle(ChatFormatting.GREEN));

        CompoundTag tag = stack.getTag();
        int frequency = getFrequency(stack);
        tooltip.add(Component.translatable("info.cofh.frequency").append(": ").append(frequency < 0 ? Component.translatable("info.cofh.none") : Component.literal(String.valueOf(frequency))).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("info.cofh.items").append(": ").append(Component.translatable(MODES[mode(tag, TileTesseract.TAG_ITEM_MODE_ITEMS)])).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("info.cofh.fluid").append(": ").append(Component.translatable(MODES[mode(tag, TileTesseract.TAG_ITEM_MODE_FLUID)])).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("info.cofh.energy").append(": ").append(Component.translatable(MODES[mode(tag, TileTesseract.TAG_ITEM_MODE_ENERGY)])).withStyle(ChatFormatting.GRAY));

        CompoundTag blockTag = stack.getTagElement(TAG_BLOCK_ENTITY);
        CompoundTag rs = blockTag == null ? null : blockTag.getCompound(TAG_RS_CONTROL);
        if (rs != null && rs.contains(TAG_RS_MODE)) {
            String[] names = {"info.cofh.ignored", "info.cofh.low", "info.cofh.high"};
            int mode = Math.min(Math.max(rs.getByte(TAG_RS_MODE), 0), names.length - 1);
            tooltip.add(Component.translatable("info.cofh.redstone_control").append(": ").append(Component.translatable(names[mode])).withStyle(ChatFormatting.GRAY));
        }
    }

}
