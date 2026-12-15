package cofh.thermalexpansion.item;

import cofh.core.init.CoreEnchantments;
import cofh.core.item.IMultiModeItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.api.control.ISecurable.AccessMode;
import cofh.lib.api.item.IContainerItem;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.StorageHelper;
import cofh.thermalexpansion.gui.container.storage.ContainerSatchel;
import cofh.thermalexpansion.gui.container.storage.ContainerSatchelFilter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.List;

import static net.minecraft.nbt.Tag.TAG_COMPOUND;

/**
 * Thermal Expansion 1.12's Satchel ({@code ItemSatchel}, {@code thermalexpansion:satchel}; modern Thermal's
 * {@code thermal:satchel} is one augmentable tier): a securable bag of 9 / 18 / 27 / 36 / 45 slots by level (CoFH Core
 * storage index 1 + level), 9 more per Holding level, that collects picked-up items its filter (3 - 15 ghost slots by
 * level, white/blacklist, tags, damage, NBT) accepts while auto-collect is on (mode key). Use opens it, use while
 * sneaking opens the filter, and use on an inventory while sneaking empties it there. The Void Satchel destroys what
 * it collects or is given; the Creative Satchel hands out endless copies of one item. 1.12 variants were metadata;
 * here they are the {@code Level}/{@code Creative} tags and {@code Void}.
 */
public class ItemSatchel extends ItemLegacyMulti implements IMultiModeItem, IContainerItem {

    public static final String TAG_VOID = "Void";
    public static final String TAG_INVENTORY = "Inventory";
    public static final String TAG_ACCESSIBLE = "Accessible";
    public static final String TAG_RANDOM = "Random";

    /** CoFH Core 1.12 {@code CoreProps.STORAGE_SIZE} and {@code FILTER_SIZE}. */
    public static final int[] STORAGE_SIZE = {1, 9, 18, 27, 36, 45, 54, 63, 72, 81, 90, 99, 108, 117, 126};
    public static final int[] FILTER_SIZE = {3, 6, 9, 12, 15};

    public static boolean enableSecurity = true;

    public ItemSatchel(Properties builder) {

        super(builder, "satchel");
        setEnchantability(10);
    }

    public ItemStack createVoid() {

        ItemStack stack = create(4, false);
        stack.getOrCreateTag().putBoolean(TAG_VOID, true);
        return stack;
    }

    @Override
    public String variant(ItemStack stack) {

        return isVoid(stack) ? "void" : super.variant(stack);
    }

    @Override
    public int getMaxColors() {

        return 2;
    }

    @Override
    public int getItemVariant(ItemStack stack) {

        return isVoid(stack) ? 1 : 0;
    }

    public static boolean isVoid(ItemStack stack) {

        return stack.getTag() != null && stack.getTag().getBoolean(TAG_VOID);
    }

    public static boolean isCreative(ItemStack stack) {

        return Levels.isCreative(stack);
    }

    public static boolean hasHoldingEnchant(ItemStack stack) {

        return EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), stack) > 0;
    }

    /** 1.12 {@code getStorageIndex}: creative and void satchels have one slot. */
    public static int getStorageIndex(ItemStack stack) {

        if (isCreative(stack) || isVoid(stack)) {
            return 0;
        }
        int enchant = EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), stack);
        return Math.min(1 + Levels.getLevel(stack) + enchant, STORAGE_SIZE.length - 1);
    }

    public static int getSizeInventory(ItemStack stack) {

        return STORAGE_SIZE[getStorageIndex(stack)];
    }

    public static int getFilterSize(ItemStack stack) {

        return FILTER_SIZE[MathHelper.clamp(Levels.getLevel(stack), 0, 4)];
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (allowedIn(group)) {
            for (int level = 0; level <= Levels.MAX; level++) {
                items.add(create(level, false));
            }
            items.add(createVoid());
            items.add(create(Levels.MAX, true));
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {

        return !isCreative(stack) && !isVoid(stack);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        return enchantment.category != net.minecraft.world.item.enchantment.EnchantmentCategory.BREAKABLE && super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemSatchel#addInformation.
        if (SecurityHelper.hasSecurity(stack)) {
            tooltip.add(Component.translatable("info.cofh.access").append(": " + SecurityHelper.getAccess(stack).name()).withStyle(ChatFormatting.GRAY));
        }
        if (isVoid(stack)) {
            tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.v").withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.2").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("info.thermalexpansion.satchel.b." + getMode(stack), ItemCapacitor.keyName()));
            return;
        }
        if (isCreative(stack)) {
            tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.c").withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.1").withStyle(ChatFormatting.GRAY));
            addInventoryInformation(stack, tooltip);
            return;
        }
        tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.0").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("info.thermalexpansion.satchel.a.2").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("info.thermalexpansion.satchel.b." + getMode(stack), ItemCapacitor.keyName()));
        addInventoryInformation(stack, tooltip);
    }

    /** CoFH Core 1.12 {@code ItemHelper.addInventoryInformation}: the first stacks inside. */
    protected static void addInventoryInformation(ItemStack stack, List<Component> tooltip) {

        NonNullList<ItemStack> items = readInventory(stack);
        int shown = 0;
        int total = 0;
        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                if (shown < 7) {
                    tooltip.add(Component.literal("    " + item.getCount() + " ").append(item.getHoverName()).withStyle(ChatFormatting.GRAY));
                    ++shown;
                }
                ++total;
            }
        }
        if (total > shown) {
            tooltip.add(Component.literal("    ...").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean isSelected) {

        if (isVoid(stack) && stack.getTag() != null && stack.getTag().contains(TAG_RANDOM)) {
            stack.getTag().remove(TAG_RANDOM);
        }
    }

    public static boolean canPlayerAccess(ItemStack stack, Player player) {

        if (!enableSecurity || !SecurityHelper.hasSecurity(stack)) {
            return true;
        }
        return SecurityHelper.getAccess(stack).matches(SecurityHelper.getOwner(stack), player);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (Utils.isFakePlayer(player) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }
        if (!world.isClientSide) {
            if (enableSecurity && SecurityHelper.hasSecurity(stack) && SecurityHelper.isDefaultUUID(SecurityHelper.getOwner(stack).getId())) {
                SecurityHelper.setOwner(stack, player.getGameProfile());
                player.displayClientMessage(Component.translatable("chat.cofh.secure.item.success"), false);
                return InteractionResultHolder.success(stack);
            }
            if (canPlayerAccess(stack, player)) {
                if (player.isSecondaryUseActive() && !isCreative(stack)) {
                    openFilter((ServerPlayer) player, stack);
                } else {
                    openSatchel((ServerPlayer) player, stack);
                }
            } else {
                player.displayClientMessage(Component.translatable("chat.cofh.secure.warning", SecurityHelper.getOwnerName(stack)), false);
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    public static void openSatchel(ServerPlayer player, ItemStack stack) {

        MenuProvider provider = new SimpleMenuProvider((id, inv, p) -> new ContainerSatchel(id, inv, p), stack.getHoverName());
        cofh.lib.util.helpers.MenuHelper.openScreen(player, provider, buf -> buf.writeVarInt(player.getInventory().selected));
    }

    public static void openFilter(ServerPlayer player, ItemStack stack) {

        MenuProvider provider = new SimpleMenuProvider((id, inv, p) -> new ContainerSatchelFilter(id, inv, p), stack.getHoverName());
        cofh.lib.util.helpers.MenuHelper.openScreen(player, provider, buf -> buf.writeVarInt(player.getInventory().selected));
    }

    /** 1.12 {@code onItemUseFirst}: sneak-using an inventory empties the satchel into it (a creative satchel keeps its item). */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {

        Player player = context.getPlayer();
        Level world = context.getLevel();
        if (player == null || !player.isSecondaryUseActive() || !canPlayerAccess(stack, player)) {
            return InteractionResult.PASS;
        }
        BlockEntity tile = world.getBlockEntity(context.getClickedPos());
        IItemHandler target = tile == null ? null : FabricTransfer.getItemHandler(tile, context.getClickedFace());
        if (target == null) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide) {
            emptyInventoryIntoTarget(stack, target);
        }
        return InteractionResult.SUCCESS;
    }

    public static void emptyInventoryIntoTarget(ItemStack stack, IItemHandler target) {

        NonNullList<ItemStack> items = readInventory(stack);
        for (int i = 0; i < items.size(); i++) {
            ItemStack slot = items.get(i);
            if (slot.isEmpty()) {
                continue;
            }
            ItemStack remainder = slot.copy();
            for (int t = 0; t < target.getSlots() && !remainder.isEmpty(); t++) {
                remainder = target.insertItem(t, remainder, false);
            }
            if (!isCreative(stack)) {
                items.set(i, remainder);
            }
        }
        writeInventory(stack, items);
    }

    /** 1.12 {@code onItemPickup}: collect (or destroy) an item the filter accepts. Returns true when it was all taken. */
    public static boolean onItemPickup(Player player, ItemEntity entity, ItemStack stack) {

        if (!canPlayerAccess(stack, player) || ((ItemSatchel) stack.getItem()).getMode(stack) <= 0 || isCreative(stack)) {
            return false;
        }
        SatchelFilter filter = new SatchelFilter(stack, getFilterSize(stack));
        ItemStack eventItem = entity.getItem();
        if (!filter.matches(eventItem)) {
            return false;
        }
        if (isVoid(stack)) {
            eventItem.setCount(0);
            stack.setPopTime(5);
            player.level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, (MathHelper.RANDOM.nextFloat() - MathHelper.RANDOM.nextFloat()) * 0.7F + 1.0F);
            stack.getOrCreateTag().putInt(TAG_RANDOM, MathHelper.RANDOM.nextInt());
            entity.setItem(ItemStack.EMPTY);
            entity.discard();
            return true;
        }
        if (!StorageHelper.canStore(eventItem)) {
            return false;
        }
        int count = eventItem.getCount();
        NonNullList<ItemStack> items = readInventory(stack);
        for (int i = 0; i < items.size() && !eventItem.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (slot.isEmpty()) {
                items.set(i, eventItem.copy());
                eventItem.setCount(0);
            } else if (ItemStack.isSameItemSameTags(eventItem, slot)) {
                int fill = Math.min(slot.getMaxStackSize() - slot.getCount(), eventItem.getCount());
                if (fill > 0) {
                    slot.grow(fill);
                    eventItem.shrink(fill);
                }
            }
        }
        if (eventItem.getCount() != count) {
            writeInventory(stack, items);
            stack.setPopTime(5);
            player.level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, ((MathHelper.RANDOM.nextFloat() - MathHelper.RANDOM.nextFloat()) * 0.7F + 1.0F) * 2.0F);
            player.take(entity, count - eventItem.getCount());
            entity.setItem(eventItem.isEmpty() ? ItemStack.EMPTY : eventItem);
            if (eventItem.isEmpty()) {
                entity.discard();
            }
        }
        return eventItem.isEmpty();
    }

    /** Hooked into Thermal's item pickup (1.12 {@code EventHandler#handleEntityItemPickup}). */
    public static boolean handlePickup(Player player, ItemEntity entity) {

        if (player.containerMenu instanceof ContainerSatchel || player.containerMenu instanceof ContainerSatchelFilter) {
            return false;
        }
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof ItemSatchel && onItemPickup(player, entity, stack)) {
                return true;
            }
        }
        return false;
    }

    // region INVENTORY
    /** The stacks inside (1.12 {@code InventoryContainerItemWrapper}: an {@code Inventory} list with {@code Slot} bytes). */
    public static NonNullList<ItemStack> readInventory(ItemStack stack) {

        NonNullList<ItemStack> items = NonNullList.withSize(getSizeInventory(stack), ItemStack.EMPTY);
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return items;
        }
        ListTag list = tag.getList(TAG_INVENTORY, TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag slotTag = list.getCompound(i);
            int slot = slotTag.getInt("Slot");
            if (slot >= 0 && slot < items.size()) {
                ItemStack item = ItemStack.of(slotTag);
                if (slotTag.contains("IntCount")) {
                    item.setCount(slotTag.getInt("IntCount"));
                }
                items.set(slot, item);
            }
        }
        return items;
    }

    public static void writeInventory(ItemStack stack, NonNullList<ItemStack> items) {

        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                slotTag.putInt("Slot", i);
                items.get(i).save(slotTag);
                if (items.get(i).getCount() > 127) {
                    slotTag.putInt("IntCount", items.get(i).getCount());
                }
                list.add(slotTag);
            }
        }
        stack.getOrCreateTag().put(TAG_INVENTORY, list);
        stack.getOrCreateTag().putBoolean(TAG_ACCESSIBLE, true);
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return isCreative(stack) ? 1 : 2;
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 0.8F + 0.4F * getMode(stack));
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.thermalexpansion.satchel.c." + getMode(stack)));
    }
    // endregion

    public static AccessMode access(ItemStack stack) {

        return SecurityHelper.hasSecurity(stack) ? SecurityHelper.getAccess(stack) : AccessMode.PUBLIC;
    }

}
