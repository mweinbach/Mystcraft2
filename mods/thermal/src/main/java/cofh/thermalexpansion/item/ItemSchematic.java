package cofh.thermalexpansion.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thermal Expansion 1.7.10's Schematic ({@code ItemDiagram} type SCHEMATIC with {@code SchematicHelper}): a blank
 * blueprint that a Machinist's Workbench writes a crafting recipe to ({@code Slot0}-{@code Slot8} item tags,
 * {@code Name0}-{@code Name8} and {@code Output}), named "Schematic: 1x Furnace". Using it while sneaking erases it.
 * 1.7.10's ore dictionary names ({@code Ore0}...) are not written: the workbench matches ingredients through the
 * recipe itself, which covers tags.
 */
public class ItemSchematic extends Item {

    public ItemSchematic(Properties properties) {

        super(properties);
    }

    public static boolean isWritten(ItemStack stack) {

        return stack.getTag() != null && stack.getTag().contains("Output");
    }

    /** 1.7.10 {@code getNBTForSchematic}: the grid and the output. */
    public static ItemStack write(ItemStack schematic, CraftingContainer grid, ItemStack output) {

        CompoundTag nbt = new CompoundTag();
        for (int i = 0; i < 9 && i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (!stack.isEmpty()) {
                nbt.put("Slot" + i, stack.copy().split(1).save(new CompoundTag()));
                nbt.putString("Name" + i, stack.getHoverName().getString());
            }
        }
        nbt.putString("Output", output.getCount() + "x " + output.getHoverName().getString());
        ItemStack ret = schematic.copy();
        ret.setTag(nbt);
        return ret;
    }

    /** 1.7.10 {@code getSchematicSlot}. */
    public static ItemStack getSlot(ItemStack schematic, int slot) {

        CompoundTag tag = schematic.getTag();
        if (tag == null || !tag.contains("Slot" + slot)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(tag.getCompound("Slot" + slot));
    }

    @Override
    public Component getName(ItemStack stack) {

        Component base = Component.translatable("item.thermalexpansion.diagram.schematic.name");
        return isWritten(stack) ? Component.empty().append(base).append(": " + stack.getTag().getString("Output")) : base;
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return isWritten(stack) ? Rarity.UNCOMMON : Rarity.COMMON;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        if (!isWritten(stack)) {
            tooltip.add(Component.translatable("info.cofh.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("info.thermalexpansion.diagram.0").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < 9; i++) {
            if (stack.getTag().contains("Name" + i)) {
                counts.merge(stack.getTag().getString("Name" + i), 1, Integer::sum);
            }
        }
        counts.forEach((name, count) -> tooltip.add(Component.literal(count + "x " + name).withStyle(ChatFormatting.GRAY)));
    }

    /** 1.7.10 {@code onItemRightClick}: sneak-use erases the schematic. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.getTag() != null) {
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 0.3F);
            stack.setTag(null);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

}
