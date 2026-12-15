package cofh.thermalfoundation.item;

import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeable;
import cofh.lib.api.upgrade.UpgradeType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 1.12's {@code ItemUpgrade} (metadata variants flattened into one item per kit): used on an {@link IUpgradeable}
 * block it raises the block's level. 1.12 did this in {@code onItemUseFirst}, before the block's own activation; the
 * port does it in Fabric's {@link UseBlockCallback}, which also runs first.
 */
public class ItemUpgradeKit extends Item implements IUpgradeItem {

    public final UpgradeType type;
    public final byte level;

    public ItemUpgradeKit(Properties properties, UpgradeType type, int level) {

        super(properties);
        this.type = type;
        this.level = (byte) level;
    }

    @Override
    public UpgradeType getUpgradeType(ItemStack stack) {

        return type;
    }

    @Override
    public int getUpgradeLevel(ItemStack stack) {

        return level;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        if (!net.minecraft.client.gui.screens.Screen.hasShiftDown()) {
            tooltip.add(Component.translatable("info.cofh.hold_shift_for_details").withStyle(ChatFormatting.GRAY));
            return;
        }
        String key = switch (type) {
            case INCREMENTAL -> "incremental";
            case FULL -> "full";
            case CREATIVE -> "creative";
        };
        tooltip.add(Component.translatable("info.thermalfoundation.upgrade." + key + ".0").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("info.thermalfoundation.upgrade." + key + ".1").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
    }

    /** Registers the in-world use of every kit. */
    public static void registerUse() {

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof ItemUpgradeKit) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            BlockEntity tile = world.getBlockEntity(hit.getBlockPos());
            if (!(tile instanceof IUpgradeable upgradeable)) {
                return InteractionResult.PASS;
            }
            if (tile instanceof cofh.lib.api.control.ISecurable securable && !securable.canAccess(player)) {
                return InteractionResult.PASS;
            }
            if (!upgradeable.canUpgrade(stack)) {
                return InteractionResult.PASS;
            }
            if (!world.isClientSide) {
                if (upgradeable.installUpgrade(stack)) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    world.playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.0F);
                    player.displayClientMessage(Component.translatable("chat.thermalfoundation.upgrade.install.success"), false);
                } else {
                    player.displayClientMessage(Component.translatable("chat.thermalfoundation.upgrade.install.failure"), false);
                }
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        });
    }

}
