package cofh.thermaldynamics.item;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverFluid;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverItem;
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

/** One tier of 1.12's {@code ItemRetriever} (metadata {@link #type}). */
public class ItemRetriever extends ItemAttachmentTiered {

    public ItemRetriever(Properties properties, int type) {

        super(properties, type);
    }

    @Nullable
    @Override
    public Attachment getAttachment(Direction side, ItemStack stack, TileGrid tile) {

        if (tile.getDuct(DuctToken.FLUID) != null) {
            return new RetrieverFluid(tile, (byte) (side.ordinal() ^ 1), type);
        }
        if (tile.getDuct(DuctToken.ITEMS) != null) {
            return new RetrieverItem(tile, (byte) (side.ordinal() ^ 1), type);
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        super.appendHoverText(stack, level, tooltip, flag);
        if (!Screen.hasShiftDown()) {
            tooltip.add(info("item.thermaldynamics.retriever.info"));
            tooltip.add(holdShift());
            return;
        }
        addDetails(tooltip);
    }

    @Override
    public void addDetails(List<Component> tooltip) {

        addServoDetails(tooltip, type);
    }

}
