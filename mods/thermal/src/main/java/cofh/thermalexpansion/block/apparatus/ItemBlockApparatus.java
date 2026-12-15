package cofh.thermalexpansion.block.apparatus;

import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

import static net.minecraft.ChatFormatting.GRAY;

/**
 * Thermal Expansion 1.12's {@code ItemBlockApparatus}: the apparatus' 1.12 description; the item keeps its level (1.12
 * {@code setDefaultTag(stack, level)}), augments, side configuration, redstone control and owner.
 */
public class ItemBlockApparatus extends BlockItemAugmentable {

    public ItemBlockApparatus(BlockApparatus block, Properties builder) {

        super(block, builder);
        setNumSlots(() -> TileApparatusBase.NUM_AUGMENTS);
        setAugValidator(TileApparatusBase.AUG_VALIDATOR);
        setTierProfile(ThermalTiers.MACHINE);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermalexpansion.apparatus." + ((BlockApparatus) getBlock()).getType()).withStyle(GRAY));
        super.tooltipDelegate(stack, worldIn, tooltip, flagIn);
    }

}
