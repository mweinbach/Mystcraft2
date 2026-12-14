package cofh.thermaldynamics.item;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.filter.FilterFluid;
import cofh.thermaldynamics.duct.attachments.filter.FilterItem;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** One tier of 1.12's {@code ItemFilter} (metadata {@link #type}). */
public class ItemFilter extends ItemAttachmentTiered {

    public ItemFilter(Properties properties, int type) {

        super(properties, type);
    }

    @Nullable
    @Override
    public Attachment getAttachment(Direction side, ItemStack stack, TileGrid tile) {

        if (tile.getDuct(DuctToken.FLUID) != null) {
            return new FilterFluid(tile, (byte) (side.ordinal() ^ 1), type);
        }
        if (tile.getDuct(DuctToken.ITEMS) != null) {
            return new FilterItem(tile, (byte) (side.ordinal() ^ 1), type);
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        super.appendHoverText(stack, level, tooltip, flag);
        if (!Screen.hasShiftDown()) {
            tooltip.add(info("item.thermaldynamics.filter.info"));
            tooltip.add(holdShift());
            return;
        }
        addDetails(tooltip);
    }

    @Override
    public void addDetails(List<Component> tooltip) {

        tooltip.add(header("info.thermaldynamics.info.items"));
        addFiltering(tooltip, type, Duct.Type.ITEM);
        tooltip.add(header("info.thermaldynamics.info.fluid"));
        addFiltering(tooltip, type, Duct.Type.FLUID);
    }

}
