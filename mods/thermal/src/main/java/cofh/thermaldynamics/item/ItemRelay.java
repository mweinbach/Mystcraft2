package cofh.thermaldynamics.item;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 1.12's {@code ItemRelay}: the Redstone Relay attachment. */
public class ItemRelay extends ItemAttachment {

    public ItemRelay(Properties properties) {

        super(properties);
    }

    @Override
    public Attachment getAttachment(Direction side, ItemStack stack, TileGrid tile) {

        return new Relay(tile, (byte) (side.ordinal() ^ 1));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        super.appendHoverText(stack, level, tooltip, flag);
        addDetails(tooltip);
    }

    @Override
    public void addDetails(List<Component> tooltip) {

        tooltip.add(info("item.thermaldynamics.relay.info"));
        tooltip.add(Component.translatable("info.thermaldynamics.toggle").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
    }

}
