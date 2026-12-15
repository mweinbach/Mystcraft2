package cofh.thermalexpansion.block.light;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Thermal Expansion 1.7.10's {@code ItemBlockLight}: the light's style is the {@code Style} tag (with {@code Color},
 * {@code Dim} and {@code Mode} when set); placed lights attach to the clicked face (wide and display lights also turn
 * with the player).
 */
public class ItemBlockLight extends BlockItem {

    public ItemBlockLight(Block block, Properties properties) {

        super(block, properties);
    }

    public static ItemStack setDefaultTag(ItemStack stack, int style) {

        stack.getOrCreateTag().putByte("Style", (byte) style);
        return stack;
    }

    public static int getStyle(ItemStack stack) {

        return stack.getTag() == null ? 0 : Math.floorMod(stack.getTag().getByte("Style"), LightShapes.STYLES);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {

        InteractionResult result = super.place(context);
        if (result.consumesAction() && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof TileLight tile) {
            int side = context.getClickedFace().getOpposite().get3DDataValue();
            boolean quarter = context.getPlayer() != null && (Mth.floor(context.getPlayer().getYRot() * 4.0F / 360.0F + 0.5F) & 1) != 0;
            tile.style = (byte) getStyle(context.getItemInHand());
            tile.alignment = (byte) LightShapes.alignmentFor(tile.style, side, quarter);
            if (!context.getLevel().isClientSide) {
                tile.updateLighting();
            }
        }
        return result;
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (allowedIn(group)) {
            for (int style = 0; style < LightShapes.STYLES; style++) {
                items.add(setDefaultTag(new ItemStack(this), style));
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        tooltip.add(Component.translatable("info.thermalexpansion.light.style." + LightShapes.STYLE_NAMES[getStyle(stack)]).withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.translatable("info.thermalexpansion.light.0").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("info.thermalexpansion.light.1").withStyle(ChatFormatting.GRAY));
        if (stack.getTag() != null && stack.getTag().contains("Color")) {
            tooltip.add(Component.literal(String.format("#%06X", stack.getTag().getInt("Color") & 0xFFFFFF)).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

}
