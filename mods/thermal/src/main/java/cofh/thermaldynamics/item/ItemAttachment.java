package cofh.thermaldynamics.item;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Base of the attachment items (servos, filters, retrievers, relays, covers): using one on a duct, or on a block
 * next to a duct, attaches it to that side. 1.12's metadata tiers are separate items.
 */
public abstract class ItemAttachment extends Item {

    public static final String[] TIER_NAMES = { "basic", "hardened", "reinforced", "signalum", "resonant" };

    public ItemAttachment(Properties properties) {

        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {

        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        Attachment attachment = getAttachment(stack, context.getPlayer(), level, context.getClickedPos().immutable(), context.getClickedFace());
        if (attachment == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return attachment.canAddToTile(attachment.baseTile) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (attachment.addToTile()) {
            Player player = context.getPlayer();
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Nullable
    public static Attachment getAttachment(ItemStack stack, @Nullable Player player, Level level, net.minecraft.core.BlockPos pos, Direction side) {

        Attachment attachment = null;
        ItemAttachment item = (ItemAttachment) stack.getItem();
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile instanceof TileGrid grid) {
            int subHit = player == null ? -1 : grid.getSubHit(player);
            int s;
            if (subHit < 0 || subHit == 13) {
                s = side.ordinal();
            } else if (subHit < 6) {
                s = subHit;
            } else if (subHit < 12) {
                s = subHit - 6;
            } else {
                s = (subHit - 14) % 6;
            }
            attachment = item.getAttachment(Direction.from3DDataValue(s ^ 1), stack, grid);
        } else {
            tile = level.getBlockEntity(pos.relative(side));
            if (tile instanceof TileGrid grid) {
                attachment = item.getAttachment(side, stack, grid);
            }
        }
        return attachment;
    }

    /**
     * The attachment this item places on {@code tile}. {@code side} is the face of the duct facing the clicked
     * block, as in 1.12 (the attachment goes on side {@code side ^ 1}).
     */
    @Nullable
    public abstract Attachment getAttachment(Direction side, ItemStack stack, TileGrid tile);

    /**
     * The details of the shift tooltip (tier stats), also shown on the EMI information pages. Empty by default.
     */
    public void addDetails(List<Component> tooltip) {

    }

    // region TOOLTIP HELPERS
    static Component info(String key) {

        return Component.translatable(key).withStyle(ChatFormatting.GREEN);
    }

    static Component plain(String key) {

        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }

    static Component header(String key) {

        return Component.translatable(key).withStyle(ChatFormatting.YELLOW);
    }

    static Component detail(String key, Object value) {

        MutableComponent line = Component.literal("  ").append(Component.translatable(key)).append(": ").withStyle(ChatFormatting.GRAY);
        return line.append(Component.literal(String.valueOf(value)).withStyle(ChatFormatting.WHITE));
    }

    static Component indented(String key) {

        return Component.literal("  ").append(Component.translatable(key)).withStyle(ChatFormatting.GRAY);
    }

    static Component holdShift() {

        return Component.translatable("info.cofh.hold_shift_for_details").withStyle(ChatFormatting.GRAY);
    }
    // endregion
}
