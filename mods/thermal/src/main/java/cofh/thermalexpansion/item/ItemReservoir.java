package cofh.thermalexpansion.item;

import cofh.core.compat.trinkets.TrinketsProxy;
import cofh.core.init.CoreEnchantments;
import cofh.core.item.IMultiModeItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.api.ContainerType;
import cofh.lib.api.item.IFluidContainerItem;
import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IFluidHandlerItem;
import cofh.lib.transfer.IFluidHandler.FluidAction;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.Levels;
import com.google.common.collect.Iterables;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.lib.util.Constants.BUCKET_VOLUME;
import static cofh.lib.util.constants.NBTTags.TAG_ACTIVE;
import static cofh.lib.util.constants.NBTTags.TAG_FLUID;

/**
 * Thermal Expansion 1.12's Reservoir ({@code ItemReservoir}, {@code thermalexpansion:reservoir}; modern Thermal's
 * {@code thermal:fluid_reservoir} is one augmentable tier): a fluid container item of 10,000 mB x level scale (1, 4, 9,
 * 16, 25) plus half again per Holding level that picks up or places a bucket's worth of fluid in the world (On Use:
 * Fill / Empty, mode key) and, while active (use while sneaking), refills fluid containers in the player's hands, armor
 * and worn trinkets by up to 1,000 mB a tick. The Creative Reservoir is an endless source of the last fluid put in it.
 * Its tank is a Fabric Transfer API item storage.
 */
public class ItemReservoir extends ItemLegacyMulti implements IFluidContainerItem, IMultiModeItem {

    public static int CAPACITY_BASE = 10000;
    public static final int[] SCALE = {1, 4, 9, 16, 25};

    public static final int BUCKET_FILL = 0;
    public static final int BUCKET_EMPTY = 1;

    public ItemReservoir(Properties builder) {

        super(builder, "reservoir");
        setEnchantability(10);
    }

    public static int capacity(int level, int holding) {

        int base = CAPACITY_BASE * SCALE[MathHelper.clamp(level, 0, 4)];
        return base + base * holding / 2;
    }

    public ItemStack create(int level, boolean creative, FluidStack fluid) {

        ItemStack stack = create(level, creative);
        if (!fluid.isEmpty()) {
            CompoundTag tag = new FluidStack(fluid, Math.min(fluid.getAmount(), getCapacity(stack))).writeToNBT(new CompoundTag());
            stack.getOrCreateTag().put(TAG_FLUID, tag);
        }
        return stack;
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (allowedIn(group)) {
            for (int level = 0; level <= Levels.MAX; level++) {
                items.add(create(level, false));
            }
            items.add(create(Levels.MAX, true));
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {

        return !Levels.isCreative(stack);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemReservoir#addInformation.
        tooltip.add(Component.translatable("info.thermalexpansion.reservoir.a.0").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("info.thermalexpansion.reservoir.a." + (getMode(stack) + 1), ItemCapacitor.keyName()));
        if (isActive(stack)) {
            tooltip.add(Component.translatable("info.thermalexpansion.reservoir.d.2").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("info.thermalexpansion.reservoir.c.1").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("info.thermalexpansion.reservoir.c.0").withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC));
        }
        tooltip.add(Component.translatable("info.thermalexpansion.reservoir.b.0", ItemCapacitor.keyName()));
        FluidStack fluid = getFluid(stack);
        boolean creative = Levels.isCreative(stack);
        if (!fluid.isEmpty()) {
            tooltip.add(Component.translatable("info.cofh.fluid").append(": ").append(StringHelper.getFluidName(fluid)).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("info.cofh.fluid").append(": ").append(Component.translatable("info.cofh.empty")).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(creative ? Component.translatable("info.cofh.infiniteSource").withStyle(ChatFormatting.GRAY)
                : Component.translatable("info.cofh.level").append(": " + StringHelper.format(fluid.getAmount()) + " / " + StringHelper.format(getCapacity(stack)) + " mB").withStyle(ChatFormatting.GRAY));
    }

    // region ACTIVE
    public boolean isActive(ItemStack stack) {

        return stack.getTag() != null && stack.getTag().getBoolean(TAG_ACTIVE);
    }

    /** 1.12 {@code setActiveState}: an empty reservoir cannot be activated. */
    public boolean setActiveState(ItemStack stack, boolean state) {

        if (!getFluid(stack).isEmpty()) {
            stack.getOrCreateTag().putBoolean(TAG_ACTIVE, state);
            return true;
        }
        stack.getOrCreateTag().putBoolean(TAG_ACTIVE, false);
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean isSelected) {

        if (world.isClientSide || Utils.isFakePlayer(entity) || !isActive(stack) || !(entity instanceof Player player)) {
            return;
        }
        refill(stack, player);
    }

    /** 1.12 {@code onUpdate}: fill the fluid containers in the hands, armor and worn trinkets (never plain buckets). */
    public void refill(ItemStack stack, Player player) {

        List<ItemStack> worn = new ArrayList<>();
        Container trinkets = TrinketsProxy.getAllWorn(player);
        for (int i = 0; i < trinkets.getContainerSize(); i++) {
            worn.add(trinkets.getItem(i));
        }
        for (ItemStack equip : Iterables.concat(player.getAllSlots(), worn)) {
            if (equip.isEmpty() || equip == stack || equip.getItem() == Items.BUCKET) {
                continue;
            }
            FluidStack fluid = getFluid(stack);
            if (fluid.isEmpty()) {
                return;
            }
            IFluidHandlerItem handler = FabricTransfer.getFluidHandler(equip);
            if (handler != null && equip.getCount() == 1) {
                int filled = handler.fill(new FluidStack(fluid, Math.min(fluid.getAmount(), BUCKET_VOLUME)), FluidAction.EXECUTE);
                if (filled > 0) {
                    drain(stack, filled, FluidAction.EXECUTE);
                    ItemStack result = handler.getContainer();
                    if (result != equip && !result.isEmpty()) {
                        equip.setTag(result.getTag());
                    }
                }
            }
        }
    }
    // endregion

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
            return InteractionResultHolder.success(stack);
        }
        if (getMode(stack) == BUCKET_FILL) {
            return doBucketFill(stack, world, player);
        }
        if (getMode(stack) == BUCKET_EMPTY) {
            return doBucketEmpty(stack, world, player, hand);
        }
        return InteractionResultHolder.fail(stack);
    }

    /** 1.12 {@code doBucketFill}: pick up a fluid source block (FluidUtil.tryPickUpFluid). */
    protected InteractionResultHolder<ItemStack> doBucketFill(ItemStack stack, Level world, Player player) {

        if (getSpace(stack) < BUCKET_VOLUME) {
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hit.getBlockPos();
        if (!world.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
            return InteractionResultHolder.fail(stack);
        }
        BlockState state = world.getBlockState(pos);
        FluidState fluidState = world.getFluidState(pos);
        if (!(state.getBlock() instanceof BucketPickup pickup) || !fluidState.isSource()) {
            return InteractionResultHolder.fail(stack);
        }
        FluidStack fluid = new FluidStack(fluidState.getType(), BUCKET_VOLUME);
        if (fill(stack, fluid, FluidAction.SIMULATE) != BUCKET_VOLUME && !Levels.isCreative(stack)) {
            return InteractionResultHolder.fail(stack);
        }
        if (world.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        ItemStack bucket = pickup.pickupBlock(world, pos, state);
        if (bucket.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        pickup.getPickupSound().ifPresent(sound -> player.playSound(sound, 1.0F, 1.0F));
        if (!player.getAbilities().instabuild) {
            fill(stack, fluid, FluidAction.EXECUTE);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.success(stack);
    }

    /** 1.12 {@code doBucketEmpty}: place a bucket's worth of the fluid (FluidUtil.tryPlaceFluid, via the fluid's bucket). */
    protected InteractionResultHolder<ItemStack> doBucketEmpty(ItemStack stack, Level world, Player player, InteractionHand hand) {

        FluidStack fluid = getFluid(stack);
        if (fluid.getAmount() < BUCKET_VOLUME && !(Levels.isCreative(stack) && !fluid.isEmpty())) {
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hit.getBlockPos();
        if (!world.mayInteract(player, pos)) {
            return InteractionResultHolder.fail(stack);
        }
        Fluid type = fluid.getFluid();
        if (!(type.getBucket() instanceof BucketItem bucket)) {
            return InteractionResultHolder.fail(stack);
        }
        BlockState state = world.getBlockState(pos);
        BlockPos target = state.getBlock() instanceof LiquidBlockContainer container && container.canPlaceLiquid(world, pos, state, type) ? pos : pos.relative(hit.getDirection());
        if (!player.mayUseItemAt(target, hit.getDirection().getOpposite(), stack)) {
            return InteractionResultHolder.fail(stack);
        }
        if (world.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!bucket.emptyContents(player, world, target, hit)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!player.getAbilities().instabuild) {
            drain(stack, BUCKET_VOLUME, FluidAction.EXECUTE);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.success(stack);
    }

    // region IFluidContainerItem
    @Override
    public boolean exposesFluidHandler() {

        return true;
    }

    @Override
    public boolean isCreative(ItemStack stack, ContainerType type) {

        return Levels.isCreative(stack);
    }

    @Override
    public int getCapacity(ItemStack container) {

        return capacity(Levels.getLevel(container), EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), container));
    }

    /** 1.12: filling a creative reservoir sets its fluid (capacity - 1,000 mB) and accepts all of it. */
    @Override
    public int fill(ItemStack container, FluidStack resource, FluidAction action) {

        if (resource.isEmpty()) {
            return 0;
        }
        if (Levels.isCreative(container)) {
            if (action.execute()) {
                CompoundTag fluidTag = resource.writeToNBT(new CompoundTag());
                fluidTag.putInt("Amount", getCapacity(container) - BUCKET_VOLUME);
                container.getOrCreateTag().put(TAG_FLUID, fluidTag);
            }
            return resource.getAmount();
        }
        return IFluidContainerItem.super.fill(container, resource, action);
    }
    // endregion

    // region DURABILITY BAR
    @Override
    public boolean isBarVisible(ItemStack stack) {

        return !Levels.isCreative(stack) && getFluidAmount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {

        return Math.round(13.0F * getFluidAmount(stack) / Math.max(1, getCapacity(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {

        return 0x3F76E4;
    }
    // endregion

    // region IMultiModeItem
    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), getMode(stack) == BUCKET_FILL ? SoundEvents.BUCKET_FILL : SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.6F, 1.0F);
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.thermalexpansion.reservoir.d." + getMode(stack)));
    }
    // endregion

}
