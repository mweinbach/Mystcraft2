package cofh.thermalexpansion.block.plate;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Thermal Expansion 1.7.10's {@code ItemBlockPlate}: the plate points where it was clicked (centre: "up", otherwise
 * the nearest edge), and the tooltip names what the plate does.
 */
public class ItemBlockPlate extends BlockItem {

    public ItemBlockPlate(Block block, Properties properties) {

        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {

        InteractionResult result = super.place(context);
        if (result.consumesAction() && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof TilePlateBase tile) {
            Vec3 hit = context.getClickLocation().subtract(Vec3.atCenterOf(context.getClickedPos()));
            tile.setDirectionFromHit(hit.x, hit.y, hit.z);
            if (!context.getLevel().isClientSide) {
                cofh.core.network.packet.client.TileStatePacket.sendToClient(tile);
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        if (getBlock() instanceof BlockPlate plate && plate.type != BlockPlate.Type.FRAME) {
            tooltip.add(Component.translatable("info.thermalexpansion.plate." + plate.type.id()).withStyle(ChatFormatting.GRAY));
        }
    }

}
