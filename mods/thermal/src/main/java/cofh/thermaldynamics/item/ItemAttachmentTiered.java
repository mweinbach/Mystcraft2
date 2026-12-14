package cofh.thermaldynamics.item;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.duct.attachments.servo.ServoBase;
import cofh.thermaldynamics.duct.attachments.servo.ServoFluid;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Rarity;

import java.util.List;

/**
 * Servo, filter and retriever items: five tiers (Basic, Hardened, Reinforced, Signalum, Resonant), 1.12 metadata
 * 0-4.
 */
public abstract class ItemAttachmentTiered extends ItemAttachment {

    public static final Rarity[] RARITY = { Rarity.COMMON, Rarity.COMMON, Rarity.UNCOMMON, Rarity.UNCOMMON, Rarity.RARE };

    public final int type;

    public ItemAttachmentTiered(Properties properties, int type) {

        super(properties.rarity(RARITY[type]));
        this.type = type;
    }

    /** 1.12's {@code addFiltering}: the filter options this tier can change for the transfer type. */
    public static void addFiltering(List<Component> list, int type, Duct.Type duct) {

        MutableComponent line = Component.literal("  ").append(Component.translatable("info.thermaldynamics.filter.options")).append(": ").withStyle(ChatFormatting.GRAY);
        boolean flag = false;
        for (int i = 0; i < FilterLogic.flagTypes.length; i++) {
            if (FilterLogic.canAlterFlag(duct, type, i)) {
                if (flag) {
                    line.append(Component.literal(", ").withStyle(ChatFormatting.WHITE));
                } else {
                    flag = true;
                }
                line.append(Component.translatable("info.thermaldynamics.filter." + FilterLogic.flagTypes[i]).withStyle(ChatFormatting.WHITE));
            }
        }
        list.add(line);
    }

    /** The detail tooltip shared by servos and retrievers. */
    static void addServoDetails(List<Component> tooltip, int type) {

        tooltip.add(plain(ServoBase.canAlterRS(type) ? "info.thermaldynamics.servo.redstoneInt" : "info.thermaldynamics.servo.redstoneExt"));
        tooltip.add(header("info.thermaldynamics.info.items"));
        int delay = ServoItem.tickDelays[type];
        tooltip.add(detail("info.thermaldynamics.servo.extractRate", (delay % 20 == 0 ? Integer.toString(delay / 20) : Float.toString(delay / 20F)) + "s"));
        tooltip.add(detail("info.thermaldynamics.servo.maxStackSize", ServoItem.maxSize[type]));
        addFiltering(tooltip, type, Duct.Type.ITEM);
        tooltip.add(indented(ServoItem.multiStack[type] ? "info.thermaldynamics.servo.slotMulti" : "info.thermaldynamics.servo.slotSingle"));
        if (ServoItem.speedBoost[type] != 1) {
            tooltip.add(detail("info.thermaldynamics.servo.speedBoost", ServoItem.speedBoost[type] + "x"));
        }
        tooltip.add(header("info.thermaldynamics.info.fluid"));
        tooltip.add(detail("info.thermaldynamics.servo.extractRate", (int) (ServoFluid.throttle[type] * 100) + "%"));
        addFiltering(tooltip, type, Duct.Type.FLUID);
    }

}
