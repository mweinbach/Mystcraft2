package cofh.thermalexpansion.block.device;

import cofh.core.item.BlockItemCoFH;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

import static net.minecraft.ChatFormatting.GRAY;

/**
 * Thermal Expansion 1.12's {@code ItemBlockDevice}: the device's 1.12 description under "hold Shift for details"; the
 * block keeps its side configuration, redstone control and owner on the item (modern's block entity item data).
 */
public class ItemBlockDevice extends BlockItemCoFH {

    public ItemBlockDevice(BlockDevice block, Properties builder) {

        super(block, builder);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermalexpansion.device." + ((BlockDevice) getBlock()).getType()).withStyle(GRAY));
    }

}
