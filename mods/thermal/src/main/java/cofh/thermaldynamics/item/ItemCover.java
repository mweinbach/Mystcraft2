package cofh.thermaldynamics.item;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/** 1.12's {@code ItemCover}: a cover of the block named in its tag, placed on a duct side. */
public class ItemCover extends ItemAttachment {

    public ItemCover(Properties properties) {

        super(properties);
    }

    @Nullable
    @Override
    public Attachment getAttachment(Direction side, ItemStack stack, TileGrid tile) {

        BlockState state = CoverHelper.getCoverState(stack);
        return state == null ? null : new Cover(tile, (byte) (side.ordinal() ^ 1), state);
    }

    @Override
    public Component getName(ItemStack stack) {

        ItemStack block = CoverHelper.getCoverItemStack(stack);
        Component name = block.isEmpty() ? Component.translatable("info.thermaldynamics.info.invalid") : block.getHoverName();
        return Component.translatable("item.thermaldynamics.cover", name);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        if (CoverHelper.getCoverItemStack(stack).isEmpty()) {
            tooltip.add(Component.translatable("info.thermaldynamics.info.invalidCover").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        }
    }

}
