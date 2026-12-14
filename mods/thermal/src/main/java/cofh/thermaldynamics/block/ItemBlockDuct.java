package cofh.thermaldynamics.block;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The item of one duct. Tooltips follow 1.12's {@code ItemBlockDuct}; dense and vacuum item ducts keep 1.12's
 * {@code DenseType} tag and are named "Dense ..." / "Vacuum ...".
 */
public class ItemBlockDuct extends BlockItem {

    public final Duct duct;

    public ItemBlockDuct(BlockDuct block, Properties properties) {

        super(block, properties.rarity(block.duct.rarity));
        this.duct = block.duct;
    }

    @Override
    public Component getName(ItemStack stack) {

        Component name = super.getName(stack);
        if (duct instanceof DuctItem) {
            byte weight = DuctItem.getPathWeightType(stack);
            if (weight == DuctItem.PATHWEIGHT_DENSE) {
                return Component.translatable("item.thermaldynamics.duct.dense", name);
            } else if (weight == DuctItem.PATHWEIGHT_VACUUM) {
                return Component.translatable("item.thermaldynamics.duct.vacuum", name);
            }
        }
        return name;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        super.appendHoverText(stack, level, tooltip, flag);
        if (!Screen.hasShiftDown()) {
            if (duct == TDDucts.structure) {
                tooltip.add(info("info.thermaldynamics.duct.cover"));
            }
            tooltip.add(Component.translatable("info.cofh.hold_shift_for_details").withStyle(ChatFormatting.GRAY));
            return;
        }
        DuctTooltips.addInformation(duct, stack, tooltip);
    }

    /** The shift tooltip's duct details, also shown on the EMI information pages. */
    public static void addDetails(Duct duct, ItemStack stack, List<Component> tooltip) {

        DuctTooltips.addInformation(duct, stack, tooltip);
    }

    static Component info(String key) {

        return Component.translatable(key).withStyle(ChatFormatting.GREEN);
    }

}
