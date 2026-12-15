package cofh.thermal.cultivation.item;

import cofh.core.util.ProxyUtils;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.inventory.SimpleItemInv;
import cofh.lib.util.Utils;
import cofh.thermal.core.item.SatchelItem;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.core.util.helpers.AugmentableHelper.getPropertyWithDefault;
import static cofh.core.util.helpers.AugmentableHelper.setAttributeFromAugmentAdd;
import static cofh.lib.util.constants.NBTTags.*;
import static cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator;

/**
 * Thermal Cultivation 1.12's Seed Bag ({@code thermalcultivation:seed_bag}, {@code ItemSeedBag} and
 * {@code ContainerSeedBag}), which 1.12 never registered ("TODO: Seed bag."). Finished on the modern Satchel (same
 * menu, securing and Trinkets slots):
 * <ul>
 *     <li>Holds seeds only, one kind at a time (1.12: "Only stores one type of seed at a time."): items that plant a
 *     crop, stem or nether wart. 9 slots, more with Upgrade augments (1.12: tiers and Holding).</li>
 *     <li>Using it on the top of a block plants the stored seed on every free block in a square around it that can
 *     hold the plant (1.12 {@code onItemUse}); 3x3, one ring more per mode, modes from Area augments.</li>
 *     <li>While it holds a seed it collects that seed when the player picks it up (1.12 {@code onItemPickup}).</li>
 *     <li>Using it in the air opens its inventory (1.12: while sneaking).</li>
 * </ul>
 */
public class SeedBagItem extends SatchelItem {

    public SeedBagItem(Properties builder, int slots) {

        super(builder, slots);

        augValidator = createAllowValidator(TAG_AUGMENT_TYPE_UPGRADE, TAG_AUGMENT_TYPE_AREA_EFFECT);
    }

    /**
     * Seeds: items whose block is a crop, a stem or nether wart (1.12: {@code IPlantable} items).
     */
    public static boolean isSeed(ItemStack stack) {

        return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && isPlant(blockItem.getBlock());
    }

    private static boolean isPlant(Block block) {

        return block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock;
    }

    @Nullable
    public Item getCurrentSeed(ItemStack container) {

        SimpleItemInv inventory = getContainerInventory(container);
        for (int i = 0; i < inventory.getSlots(); ++i) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                return stack.getItem();
            }
        }
        return null;
    }

    @Override
    protected void addUseTooltip(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermal.seed_bag.use").withStyle(ChatFormatting.GRAY));
        Item seed = getCurrentSeed(stack);
        if (seed != null) {
            tooltip.add(Component.translatable("info.thermal.seed_bag.seed").append(": ").append(seed.getDescription()).withStyle(ChatFormatting.GRAY));
        }
        int size = getRange(stack) * 2 + 1;
        tooltip.add(Component.translatable("info.cofh.area").append(": " + size + "x" + size).withStyle(ChatFormatting.ITALIC));
        if (getNumModes(stack) > 1) {
            addModeChangeTooltip(this, stack, worldIn, tooltip, flagIn);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (Utils.isFakePlayer(player) || hand == InteractionHand.OFF_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!canPlayerAccess(stack, player)) {
                return InteractionResultHolder.pass(stack);
            }
            openGui(serverPlayer, stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {

        Player player = context.getPlayer();
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        if (player == null || Utils.isFakePlayer(player) || context.getHand() != InteractionHand.MAIN_HAND || context.getClickedFace() != Direction.UP || !canPlayerAccess(stack, player)) {
            return InteractionResult.PASS;
        }
        if (getCurrentSeed(stack) == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            int planted = plant(level, player, stack, context.getClickedPos());
            if (planted <= 0) {
                return InteractionResult.PASS;
            }
            level.playSound(null, context.getClickedPos().above(), SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Plants the stored seeds around {@code center} (the block clicked on); the number planted.
     */
    public int plant(Level level, Player player, ItemStack container, BlockPos center) {

        SimpleItemInv inventory = getContainerInventory(container);
        int range = getRange(container);
        int planted = 0;
        for (BlockPos soil : BlockPos.betweenClosed(center.offset(-range, 0, -range), center.offset(range, 0, range))) {
            BlockPos above = soil.above();
            if (!level.isEmptyBlock(above) || !player.mayUseItemAt(above, Direction.UP, container)) {
                continue;
            }
            for (int i = 0; i < inventory.getSlots(); ++i) {
                ItemStack seed = inventory.getStackInSlot(i);
                if (!isSeed(seed)) {
                    continue;
                }
                BlockState plant = ((BlockItem) seed.getItem()).getBlock().defaultBlockState();
                if (!plant.canSurvive(level, above)) {
                    break;
                }
                level.setBlock(above, plant, 11);
                level.gameEvent(GameEvent.BLOCK_PLACE, above, GameEvent.Context.of(player, plant));
                if (player instanceof ServerPlayer serverPlayer) {
                    CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, above, seed);
                }
                if (!player.abilities.instabuild) {
                    inventory.extractItem(i, 1, false);
                }
                ++planted;
                break;
            }
        }
        if (planted > 0) {
            inventory.write(getOrCreateInvTag(container));
            onContainerInventoryChanged(container);
        }
        return planted;
    }

    // region HELPERS
    @Override
    protected boolean collects(ItemStack container, Player player, ItemStack item) {

        Item seed = getCurrentSeed(container);
        return seed != null && item.is(seed) && canPlayerAccess(container, player);
    }

    @Override
    protected SimpleItemInv readInventoryFromNBT(ItemStack container) {

        CompoundTag containerTag = getOrCreateInvTag(container);
        int numSlots = getContainerSlots(container);
        ArrayList<ItemStorageCoFH> invSlots = new ArrayList<>(numSlots);
        for (int i = 0; i < numSlots; ++i) {
            invSlots.add(new ItemStorageCoFH(SeedBagItem::isSeed));
        }
        SimpleItemInv inventory = new SimpleItemInv(invSlots) {

            private boolean sameKind(int slot, ItemStack stack) {

                for (int i = 0; i < getSlots(); ++i) {
                    ItemStack held = getStackInSlot(i);
                    if (i != slot && !held.isEmpty() && !held.is(stack.getItem())) {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

                return slot >= 0 && slot < getSlots() && isSeed(stack) && sameKind(slot, stack);
            }

            @Override
            public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

                return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
            }
        };
        inventory.read(containerTag);
        return inventory;
    }

    public int getRange(ItemStack stack) {

        return 1 + getMode(stack);
    }

    @Override
    protected void setAttributesFromAugment(ItemStack container, CompoundTag augmentData) {

        CompoundTag subTag = container.getTagElement(TAG_PROPERTIES);
        if (subTag == null) {
            return;
        }
        setAttributeFromAugmentAdd(subTag, augmentData, TAG_AUGMENT_RADIUS);

        super.setAttributesFromAugment(container, augmentData);
    }

    @Override
    public void updateAugmentState(ItemStack container, List<ItemStack> augments) {

        super.updateAugmentState(container, augments);

        if (getMode(container) >= getNumModes(container)) {
            setMode(container, getNumModes(container) - 1);
        }
    }
    // endregion

    // region MenuProvider
    @Override
    public Component getDisplayName() {

        return Component.translatable("item.thermal.seed_bag");
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return 1 + (int) getPropertyWithDefault(stack, TAG_AUGMENT_RADIUS, 0.0F);
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        if (getNumModes(stack) <= 1) {
            return;
        }
        player.level.playSound(null, player.blockPosition(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.6F, 1.0F - 0.1F * getMode(stack));
        int size = getRange(stack) * 2 + 1;
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.cofh.area").append(": " + size + "x" + size));
    }
    // endregion

}
