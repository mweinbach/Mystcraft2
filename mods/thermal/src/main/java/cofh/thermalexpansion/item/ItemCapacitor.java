package cofh.thermalexpansion.item;

import cofh.core.compat.trinkets.TrinketsProxy;
import cofh.core.init.CoreEnchantments;
import cofh.core.item.IMultiModeItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.api.ContainerType;
import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IEnergyStorage;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.Levels;
import com.google.common.collect.Iterables;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static cofh.lib.util.constants.NBTTags.TAG_ACTIVE;
import static cofh.lib.util.constants.NBTTags.TAG_ENERGY;

/**
 * Thermal Expansion 1.12's Flux Capacitor ({@code ItemCapacitor}, {@code thermalexpansion:capacitor}, distinct from
 * modern Thermal's single-tier {@code thermal:flux_capacitor}): stores 1,000,000 RF x level scale (1, 4, 9, 16, 25)
 * plus half again per Holding level, receives 2,000 and sends 1,000 RF/t x the same scale, and while active (use while
 * sneaking) charges the player's equipment (hands, armor and worn trinkets), inventory, or both (mode key). The
 * Creative capacitor sends 250,000 RF/t without draining and cannot be charged. Its energy is a Team Reborn Energy
 * item storage. 1.12 levels were item metadata; here they are the {@code Level}/{@code Creative} tags, and higher
 * levels are crafted from the lower one as in 1.12 (keeping charge, colour and enchantments).
 */
public class ItemCapacitor extends ItemLegacyMulti implements IEnergyContainerItem, IMultiModeItem {

    public static int CAPACITY_BASE = 1000000;
    public static int RECV_BASE = 2000;
    public static int SEND_BASE = 1000;
    public static final int[] SCALE = {1, 4, 9, 16, 25};

    public static final int EQUIPMENT = 0;
    public static final int INVENTORY = 1;

    public ItemCapacitor(Properties builder) {

        super(builder, "capacitor");
        setEnchantability(10);
    }

    public static int capacity(int level, int holding) {

        int base = CAPACITY_BASE * SCALE[MathHelper.clamp(level, 0, 4)];
        return base + base * holding / 2;
    }

    public static int receive(int level, boolean creative) {

        return creative ? 0 : RECV_BASE * SCALE[MathHelper.clamp(level, 0, 4)];
    }

    public static int send(int level, boolean creative) {

        return creative ? SEND_BASE * SCALE[4] * 10 : SEND_BASE * SCALE[MathHelper.clamp(level, 0, 4)];
    }

    /** A capacitor of the level, empty or full (1.12 {@code EnergyHelper.setDefaultEnergyTag}). */
    public ItemStack create(int level, boolean creative, boolean full) {

        ItemStack stack = create(level, creative);
        stack.getOrCreateTag().putInt(TAG_ENERGY, full || creative ? getMaxEnergyStored(stack) : 0);
        return stack;
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (allowedIn(group)) {
            for (int level = 0; level <= Levels.MAX; level++) {
                items.add(create(level, false, false));
                items.add(create(level, false, true));
            }
            items.add(create(Levels.MAX, true, true));
        }
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemCapacitor#addInformation.
        tooltip.add(Component.translatable("info.thermalexpansion.capacitor.a.0").withStyle(ChatFormatting.GREEN));
        if (isActive(stack)) {
            tooltip.add(Component.translatable("info.thermalexpansion.capacitor.d." + getMode(stack)).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("info.thermalexpansion.capacitor.c.1").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("info.thermalexpansion.capacitor.c.0").withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC));
        }
        tooltip.add(Component.translatable("info.thermalexpansion.capacitor.b.0", keyName()));
        boolean creative = Levels.isCreative(stack);
        if (creative) {
            tooltip.add(Component.translatable("info.cofh.charge").append(": 1.21G RF").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("info.cofh.send").append(": " + StringHelper.format(getExtract(stack)) + " RF/t").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("info.cofh.charge").append(": " + StringHelper.getScaledNumber(getEnergyStored(stack)) + " / " + StringHelper.getScaledNumber(getMaxEnergyStored(stack)) + " RF").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("info.cofh.send").append("/").append(Component.translatable("info.cofh.receive"))
                    .append(": " + StringHelper.format(getExtract(stack)) + "/" + StringHelper.format(getReceive(stack)) + " RF/t").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The mode key's current binding (1.12 {@code KeyBindingItemMultiMode}). */
    static Component keyName() {

        return Component.keybind("key.cofh.mode_change_increment");
    }

    // region ACTIVE
    public boolean isActive(ItemStack stack) {

        return stack.getTag() != null && stack.getTag().getBoolean(TAG_ACTIVE);
    }

    /** 1.12 {@code setActiveState}: an empty capacitor cannot be activated. */
    public boolean setActiveState(ItemStack stack, boolean state) {

        if (getEnergyStored(stack) > 0) {
            stack.getOrCreateTag().putBoolean(TAG_ACTIVE, state);
            return true;
        }
        stack.getOrCreateTag().putBoolean(TAG_ACTIVE, false);
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (Utils.isFakePlayer(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player.isSecondaryUseActive()) {
            if (setActiveState(stack, !isActive(stack))) {
                world.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.2F, isActive(stack) ? 0.8F : 0.5F);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    /** 1.12 {@code onUpdate}/{@code onWornTick}: charge the chosen items, at most the send rate each. */
    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean isSelected) {

        if (world.isClientSide || Utils.isFakePlayer(entity) || !isActive(stack) || !(entity instanceof Player player)) {
            return;
        }
        charge(stack, player);
    }

    public void charge(ItemStack stack, Player player) {

        List<ItemStack> worn = new ArrayList<>();
        Container trinkets = TrinketsProxy.getAllWorn(player);
        for (int i = 0; i < trinkets.getContainerSize(); i++) {
            worn.add(trinkets.getItem(i));
        }
        Iterable<ItemStack> equipment = switch (getMode(stack)) {
            case EQUIPMENT -> Iterables.concat(player.getAllSlots(), worn);
            case INVENTORY -> player.getInventory().items;
            default -> Iterables.concat(Arrays.asList(player.getInventory().items, player.getInventory().armor, player.getInventory().offhand, worn));
        };
        for (ItemStack equip : equipment) {
            if (equip.isEmpty() || equip == stack) {
                continue;
            }
            IEnergyStorage handler = FabricTransfer.getEnergyStorage(equip, null);
            if (handler != null) {
                extractEnergy(stack, handler.receiveEnergy(Math.min(getEnergyStored(stack), getExtract(stack)), false), false);
            }
        }
    }
    // endregion

    // region IEnergyContainerItem
    @Override
    public boolean exposesEnergyStorage() {

        return true;
    }

    @Override
    public boolean isCreative(ItemStack stack, ContainerType type) {

        return Levels.isCreative(stack);
    }

    @Override
    public int getEnergyStored(ItemStack container) {

        return Levels.isCreative(container) ? getMaxEnergyStored(container) : IEnergyContainerItem.super.getEnergyStored(container);
    }

    @Override
    public int getExtract(ItemStack container) {

        return send(Levels.getLevel(container), Levels.isCreative(container));
    }

    @Override
    public int getReceive(ItemStack container) {

        return receive(Levels.getLevel(container), Levels.isCreative(container));
    }

    @Override
    public int getMaxEnergyStored(ItemStack container) {

        return capacity(Levels.getLevel(container), EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), container));
    }
    // endregion

    // region DURABILITY BAR (1.12 ItemMultiRF)
    @Override
    public boolean isBarVisible(ItemStack stack) {

        return !Levels.isCreative(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {

        return Math.round(13.0F * getEnergyStored(stack) / Math.max(1, getMaxEnergyStored(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {

        return 0xB00000;
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return 3;
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4F, (isActive(stack) ? 0.7F : 0.5F) + 0.1F * getMode(stack));
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.thermalexpansion.capacitor.d." + getMode(stack)));
    }
    // endregion

}
