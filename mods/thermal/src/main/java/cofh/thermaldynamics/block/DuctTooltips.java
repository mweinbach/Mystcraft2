package cofh.thermaldynamics.block;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergyOmni;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The shift-detail tooltip of 1.12's {@code ItemBlockDuct#addInformation}.
 */
final class DuctTooltips {

    private DuctTooltips() {

    }

    static void addInformation(Duct duct, ItemStack stack, List<Component> tooltip) {

        switch (duct.ductType) {
            case ENERGY -> {
                tooltip.add(plain("info.thermaldynamics.duct.energy"));
                if (duct != TDDucts.energySuperCond) {
                    tooltip.add(transfer(GridEnergy.XFER[duct.type], ChatFormatting.YELLOW));
                } else {
                    tooltip.add(Component.translatable("info.thermaldynamics.transfer").append(": ").withStyle(ChatFormatting.GRAY)
                            .append(Component.translatable("info.cofh.infinite").withStyle(ChatFormatting.AQUA))
                            .append(Component.literal(" RF/t.").withStyle(ChatFormatting.GRAY)));
                    tooltip.add(ItemBlockDuct.info("block.thermaldynamics.energy_duct_super.info"));
                }
                tooltip.add(notice("info.thermaldynamics.transferConnection"));
            }
            case FLUID -> {
                if (duct.type == 2) {
                    tooltip.add(plain("info.thermaldynamics.duct.fluidEnergy"));
                    tooltip.add(transfer(GridEnergy.XFER[1], ChatFormatting.YELLOW));
                } else {
                    tooltip.add(plain("info.thermaldynamics.duct.fluid"));
                }
                String info = switch (duct.type) {
                    case 0 -> "block.thermaldynamics.fluid_duct_basic.info";
                    case 3 -> "block.thermaldynamics.fluid_duct_super.info";
                    default -> "block.thermaldynamics.fluid_duct_hardened.info";
                };
                tooltip.add(ItemBlockDuct.info(info));
                if (duct.type != 3) {
                    tooltip.add(notice("info.thermaldynamics.transferFluid"));
                }
            }
            case ITEM -> {
                if (duct == TDDucts.itemEnder || duct == TDDucts.itemEnderOpaque) {
                    tooltip.add(plain("info.thermaldynamics.duct.item"));
                    tooltip.add(ItemBlockDuct.info("block.thermaldynamics.item_duct_ender.info"));
                } else if (duct == TDDucts.itemOmni || duct == TDDucts.itemOmniOpaque) {
                    tooltip.add(plain("info.thermaldynamics.duct.omni"));
                    tooltip.add(transfer(DuctUnitEnergyOmni.TRANSFER, ChatFormatting.YELLOW));
                } else if (duct.type >= 2) {
                    tooltip.add(plain("info.thermaldynamics.duct.itemEnergy"));
                    tooltip.add(transfer(GridEnergy.XFER[1], ChatFormatting.YELLOW));
                } else {
                    tooltip.add(plain("info.thermaldynamics.duct.item"));
                }
                if (duct.type == 1 || duct.type == 3) {
                    tooltip.add(ItemBlockDuct.info("block.thermaldynamics.item_duct_fast.info"));
                }
                byte pathWeight = DuctItem.getPathWeightType(stack);
                if (pathWeight == DuctItem.PATHWEIGHT_DENSE) {
                    tooltip.add(ItemBlockDuct.info("info.thermaldynamics.duct.dense"));
                } else if (pathWeight == DuctItem.PATHWEIGHT_VACUUM) {
                    tooltip.add(ItemBlockDuct.info("info.thermaldynamics.duct.vacuum"));
                }
            }
            case STRUCTURAL -> {
                if (duct == TDDucts.structure) {
                    tooltip.add(plain("info.thermaldynamics.duct.structure"));
                    tooltip.add(ItemBlockDuct.info("info.thermaldynamics.duct.cover"));
                } else if (duct == TDDucts.lightDuct) {
                    tooltip.add(plain("info.thermaldynamics.duct.structure"));
                    tooltip.add(plain("info.thermaldynamics.duct.light"));
                }
            }
            case TRANSPORT -> {
                tooltip.add(plain("info.thermaldynamics.duct.transport"));
                if (duct == TDDucts.transportLongRange) {
                    tooltip.add(ItemBlockDuct.info("info.thermaldynamics.duct.transportLongRange"));
                } else if (duct == TDDucts.transportLinking) {
                    tooltip.add(ItemBlockDuct.info("info.thermaldynamics.duct.transportCrossover"));
                }
            }
            case CRAFTING -> tooltip.add(plain("info.thermaldynamics.duct.crafting"));
            default -> {
            }
        }
    }

    static Component plain(String key) {

        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }

    static Component notice(String key) {

        return Component.translatable(key).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC);
    }

    static Component transfer(Object amount, ChatFormatting color) {

        return Component.translatable("info.thermaldynamics.transfer").append(": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(amount)).withStyle(color))
                .append(Component.literal(" RF/t.").withStyle(ChatFormatting.GRAY));
    }

}
