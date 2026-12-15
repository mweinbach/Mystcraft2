package cofh.thermal.innovation.item;

import cofh.core.item.IMultiModeItem;
import cofh.core.util.ProxyUtils;
import cofh.core.util.filter.EmptyFilter;
import cofh.core.util.filter.FilterRegistry;
import cofh.core.util.filter.IFilter;
import cofh.core.util.filter.IFilterableItem;
import cofh.core.util.helpers.FilterHelper;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.Utils;
import cofh.lib.util.raytracer.RayTracer;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.item.EnergyContainerItemAugmentable;
import cofh.thermal.lib.item.IFlexibleEnergyContainerItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

import static cofh.core.util.helpers.AugmentableHelper.*;
import static cofh.lib.util.constants.NBTTags.*;
import static cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator;

/**
 * The Flux Pump: Thermal Innovation 1.12's FluiVac ({@code thermalinnovation:pump}, {@code ItemPump}) and modern Thermal
 * Innovation's {@code RFPumpItem} ({@code thermal:flux_pump}), neither of which was ever registered or finished (1.12
 * has no pumping code or art; modern upstream has the item shell, area modes, models and textures, and a
 * {@code use} marked "TODO: CHANGE"). One item, finished by the port:
 * <ul>
 *     <li>Use it on a fluid source: it pumps that source and every source in a square around it on the hit plane
 *     (modern upstream's {@code getBucketableBlocksRadius}; single block, 3x3, 5x5... from Area augments) into fluid
 *     containers in the player's inventory (off hand first, then the inventory: Fluid Reservoirs, tanks, empty
 *     buckets, anything with a Fabric fluid storage), one bucket per source. Sources nothing can take stay put; the
 *     pump never voids fluid.</li>
 *     <li>200 RF per source (modern upstream's {@code ENERGY_PER_USE}); stops when the charge runs out.</li>
 *     <li>A fluid filter augment limits what it pumps; sneak-use opens the filter (as the Fluxomagnet).</li>
 * </ul>
 */
public class RFPumpItem extends EnergyContainerItemAugmentable implements IMultiModeItem, IFlexibleEnergyContainerItem, IFilterableItem {

    public static final int ENERGY_PER_USE = 200;

    protected static final int MAP_CAPACITY = 128;
    protected static final WeakHashMap<ItemStack, IFilter> FILTERS = new WeakHashMap<>(MAP_CAPACITY);

    public RFPumpItem(Properties builder, int maxEnergy, int maxTransfer) {

        super(builder, maxEnergy, maxTransfer);

        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("charged"), (stack, world, entity, seed) -> getEnergyStored(stack) > 0 ? 1F : 0F);
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("active"), (stack, world, entity, seed) -> getEnergyStored(stack) > 0 && hasActiveTag(stack) ? 1F : 0F);

        numSlots = () -> ThermalCoreConfig.toolAugments;
        augValidator = createAllowValidator(TAG_AUGMENT_TYPE_UPGRADE, TAG_AUGMENT_TYPE_RF, TAG_AUGMENT_TYPE_AREA_EFFECT, TAG_AUGMENT_TYPE_FILTER);
        tierProfile = cofh.thermal.lib.util.ThermalTiers.INTEGRAL; // Port: took Integral Components; now has levels.
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermal.flux_pump.use").withStyle(ChatFormatting.GRAY));
        if (FilterHelper.hasFilter(stack)) {
            tooltip.add(Component.translatable("info.thermal.flux_pump.use.sneak").withStyle(ChatFormatting.DARK_GRAY));
        }
        int radius = getMode(stack) * 2 + 1;
        if (radius <= 1) {
            tooltip.add(Component.translatable("info.cofh.single_block").withStyle(ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("info.cofh.area").append(": " + radius + "x" + radius).withStyle(ChatFormatting.ITALIC));
        }
        if (getNumModes(stack) > 1) {
            addModeChangeTooltip(this, stack, worldIn, tooltip, flagIn);
        }
        super.tooltipDelegate(stack, worldIn, tooltip, flagIn);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (Utils.isFakePlayer(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer serverPlayer && FilterHelper.hasFilter(stack)) {
                openFilterGui(serverPlayer, stack);
                return InteractionResultHolder.success(stack);
            }
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = RayTracer.retrace(player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).isSource()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            int pumped = pump(level, player, stack, hit.getBlockPos(), hit.getDirection());
            if (pumped <= 0) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * Pumps the sources around {@code center} (hit on {@code face}) into the player's fluid containers; the number of
     * sources pumped.
     */
    public int pump(Level level, Player player, ItemStack stack, BlockPos center, Direction face) {

        IFilter filter = getFilter(stack);
        boolean free = player.abilities.instabuild;
        int pumped = 0;
        for (BlockPos pos : getPumpArea(center, face, getMode(stack))) {
            if (!free && getEnergyStored(stack) < ENERGY_PER_USE) {
                break;
            }
            BlockState state = level.getBlockState(pos);
            FluidState fluidState = state.getFluidState();
            if (!fluidState.isSource() || !(state.getBlock() instanceof BucketPickup pickup) || !level.mayInteract(player, pos)) {
                continue;
            }
            FluidVariant fluid = FluidVariant.of(fluidState.getType());
            if (!filter.valid(new FluidStack(fluidState.getType(), 1000))) {
                continue;
            }
            SingleSlotStorage<ItemVariant> slot = findContainer(player, fluid);
            if (slot == null) {
                continue;
            }
            if (pickup.pickupBlock(level, pos, state).isEmpty()) {
                continue;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                Storage<FluidVariant> target = ContainerItemContext.ofPlayerSlot(player, slot).find(FluidStorage.ITEM);
                if (target != null && target.insert(fluid, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
                    transaction.commit();
                }
            }
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            if (!free) {
                extractEnergy(stack, ENERGY_PER_USE, false);
            }
            ++pumped;
        }
        if (pumped > 0) {
            level.playSound(null, center, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
            setActive(stack, player);
        }
        return pumped;
    }

    /**
     * The first inventory slot (off hand first) whose item can take a whole bucket of {@code fluid}.
     */
    @Nullable
    protected static SingleSlotStorage<ItemVariant> findContainer(Player player, FluidVariant fluid) {

        PlayerInventoryStorage inventory = PlayerInventoryStorage.of(player);
        List<SingleSlotStorage<ItemVariant>> slots = new ArrayList<>(inventory.getSlots().size());
        slots.add(inventory.getSlot(40));
        for (int i = 0; i < 36; ++i) {
            slots.add(inventory.getSlot(i));
        }
        for (SingleSlotStorage<ItemVariant> slot : slots) {
            if (slot.isResourceBlank()) {
                continue;
            }
            Storage<FluidVariant> storage = ContainerItemContext.ofPlayerSlot(player, slot).find(FluidStorage.ITEM);
            if (storage == null) {
                continue;
            }
            try (Transaction simulation = Transaction.openOuter()) {
                if (storage.insert(fluid, FluidConstants.BUCKET, simulation) == FluidConstants.BUCKET) {
                    return slot;
                }
            }
        }
        return null;
    }

    /**
     * The hit block and the blocks in a square of {@code radius} around it on the plane of the hit face.
     */
    public static List<BlockPos> getPumpArea(BlockPos center, Direction face, int radius) {

        List<BlockPos> area = new ArrayList<>();
        area.add(center.immutable());
        for (BlockPos pos : switch (face.getAxis()) {
            case Y -> BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius));
            case Z -> BlockPos.betweenClosed(center.offset(-radius, -radius, 0), center.offset(radius, radius, 0));
            default -> BlockPos.betweenClosed(center.offset(0, -radius, -radius), center.offset(0, radius, radius));
        }) {
            if (!pos.equals(center)) {
                area.add(pos.immutable());
            }
        }
        return area;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level worldIn, Entity entityIn, int itemSlot, boolean isSelected) {

        if (!hasActiveTag(stack)) {
            return;
        }
        long activeTime = stack.getOrCreateTag().getLong(TAG_ACTIVE);

        if (entityIn.level.getGameTime() > activeTime) {
            stack.getOrCreateTag().remove(TAG_ACTIVE);
        }
    }

    // region HELPERS
    @Override
    protected void setAttributesFromAugment(ItemStack container, CompoundTag augmentData) {

        CompoundTag subTag = container.getTagElement(TAG_PROPERTIES);
        if (subTag == null) {
            return;
        }
        setAttributeFromAugmentAdd(subTag, augmentData, TAG_AUGMENT_RADIUS);
        setAttributeFromAugmentString(subTag, augmentData, TAG_FILTER_TYPE);

        super.setAttributesFromAugment(container, augmentData);
    }

    protected int getRadius(ItemStack stack) {

        return (int) getPropertyWithDefault(stack, TAG_AUGMENT_RADIUS, 0.0F);
    }
    // endregion

    // region IAugmentableItem
    @Override
    public void updateAugmentState(ItemStack container, List<ItemStack> augments) {

        super.updateAugmentState(container, augments);

        if (getMode(container) >= getNumModes(container)) {
            setMode(container, getNumModes(container) - 1);
        }
        if (!FilterHelper.hasFilter(container)) {
            container.getOrCreateTag().remove(TAG_FILTER);
        }
        FILTERS.remove(container);
    }
    // endregion

    // region IFilterableItem
    @Override
    public IFilter getFilter(ItemStack stack) {

        String filterType = FilterHelper.getFilterType(stack);
        if (filterType.isEmpty()) {
            return EmptyFilter.INSTANCE;
        }
        IFilter ret = FILTERS.get(stack);
        if (ret != null) {
            return ret;
        }
        if (FILTERS.size() > MAP_CAPACITY) {
            FILTERS.clear();
        }
        FILTERS.put(stack, FilterRegistry.getFilter(filterType, stack.getTag()));
        return FILTERS.get(stack);
    }

    @Override
    public void onFilterChanged(ItemStack stack) {

        FILTERS.remove(stack);
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return 1 + getRadius(stack);
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.4F, 0.8F + 0.4F * getMode(stack));
        int radius = getMode(stack) * 2 + 1;
        if (radius <= 1) {
            ProxyUtils.setOverlayMessage(player, Component.translatable("info.cofh.single_block"));
        } else {
            ProxyUtils.setOverlayMessage(player, Component.translatable("info.cofh.area").append(": " + radius + "x" + radius));
        }
    }
    // endregion

}
