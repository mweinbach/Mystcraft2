package cofh.thermal.cultivation.item;

import cofh.core.item.IMultiModeItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.api.block.IHarvestable;
import cofh.lib.api.item.IAreaEffectItem;
import cofh.lib.util.Utils;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.item.EnergyContainerItemAugmentable;
import com.google.common.collect.ImmutableList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.core.util.helpers.AugmentableHelper.getPropertyWithDefault;
import static cofh.core.util.helpers.AugmentableHelper.setAttributeFromAugmentAdd;
import static cofh.lib.util.constants.NBTTags.*;
import static cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator;

/**
 * Thermal Cultivation 1.12's Harvest Scythe ({@code thermalcultivation:scythe}, {@code ItemScythe}), which 1.12 never
 * registered (its recipe was a commented-out copy of the Fluxbore's). Finished as a modern augmentable RF tool:
 * <ul>
 *     <li>Breaking a fully grown crop with the scythe also harvests every fully grown crop in a square around it on the
 *     same level (1.12's {@code onBlockStartBreak}: {@code IGrowable} plants that can no longer grow); sneaking
 *     harvests one block. Area 3x3 by default, plus one ring per mode; the modes come from Area augments (1.12: one
 *     more mode per tier, 3x3 to 11x11).</li>
 *     <li>50 RF per crop (1.12's {@code ENERGY_PER_USE}); nothing beyond the clicked block without energy.</li>
 *     <li>Fortune applies to the drops (1.12 allowed Fortune and Unbreaking; RF items do not take damage here).</li>
 * </ul>
 * The area is broken through CoFH's area-effect mining ({@code AreaEffectEvents}), as the Fluxbore's.
 */
public class HarvestScytheItem extends EnergyContainerItemAugmentable implements IMultiModeItem, IAreaEffectItem {

    public static final int ENERGY_PER_USE = 50;

    public HarvestScytheItem(Properties builder, int maxEnergy, int maxTransfer) {

        super(builder, maxEnergy, maxTransfer);

        numSlots = () -> ThermalCoreConfig.toolAugments;
        augValidator = createAllowValidator(TAG_AUGMENT_TYPE_UPGRADE, TAG_AUGMENT_TYPE_RF, TAG_AUGMENT_TYPE_AREA_EFFECT);
        tierProfile = cofh.thermal.lib.util.ThermalTiers.INTEGRAL; // Port: took Integral Components; now has levels.
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermal.harvest_scythe.use").withStyle(ChatFormatting.GRAY));
        int size = getHarvestRadius(stack) * 2 + 1;
        tooltip.add(Component.translatable("info.cofh.area").append(": " + size + "x" + size).withStyle(ChatFormatting.ITALIC));
        if (getNumModes(stack) > 1) {
            addModeChangeTooltip(this, stack, worldIn, tooltip, flagIn);
        }
        super.tooltipDelegate(stack, worldIn, tooltip, flagIn);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        return super.canApplyAtEnchantingTable(stack, enchantment) || enchantment == Enchantments.BLOCK_FORTUNE;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {

        Material material = state.getMaterial();
        boolean plant = material == Material.PLANT || material == Material.REPLACEABLE_PLANT || state.is(BlockTags.CROPS);
        return plant && hasEnergy(stack, 1) ? 8.0F + getBaseMod(stack) : super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {

        if (Utils.isServerWorld(level) && entity instanceof Player player && !player.abilities.instabuild && isFullyGrown(level, pos, state)) {
            extractEnergy(stack, ENERGY_PER_USE, false);
        }
        return true;
    }

    // region HELPERS
    /**
     * 1.12: an {@code IGrowable} plant that can no longer grow. Here: a bonemealable plant that is no longer a valid
     * bonemeal target (crops, berries, cocoa), nether wart at full age, or a mature CoFH crop.
     */
    public static boolean isFullyGrown(Level level, BlockPos pos, BlockState state) {

        Block block = state.getBlock();
        if (block instanceof IHarvestable harvestable) {
            return harvestable.canHarvest(state);
        }
        if (block instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) >= 3;
        }
        if (block instanceof BonemealableBlock bonemealable && (block instanceof BushBlock || block instanceof CocoaBlock)) {
            return !bonemealable.isValidBonemealTarget(level, pos, state, level.isClientSide);
        }
        return false;
    }

    protected boolean hasEnergy(ItemStack stack, int uses) {

        return getEnergyStored(stack) >= ENERGY_PER_USE * uses;
    }

    protected int getRadiusAugment(ItemStack stack) {

        return (int) getPropertyWithDefault(stack, TAG_AUGMENT_RADIUS, 0.0F);
    }

    public int getHarvestRadius(ItemStack stack) {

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

    // region IAreaEffectItem
    @Override
    public ImmutableList<BlockPos> getAreaEffectBlocks(ItemStack stack, BlockPos pos, Player player) {

        Level level = player.level;
        if (player.isSecondaryUseActive() || !isFullyGrown(level, pos, level.getBlockState(pos))) {
            return ImmutableList.of();
        }
        int radius = getHarvestRadius(stack);
        int affordable = player.abilities.instabuild ? Integer.MAX_VALUE : getEnergyStored(stack) / ENERGY_PER_USE - 1;
        List<BlockPos> area = new ArrayList<>();
        for (BlockPos target : BlockPos.betweenClosed(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius))) {
            if (area.size() >= affordable) {
                break;
            }
            if (!target.equals(pos) && isFullyGrown(level, target, level.getBlockState(target))) {
                area.add(target.immutable());
            }
        }
        return ImmutableList.copyOf(area);
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return 1 + getRadiusAugment(stack);
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        if (getNumModes(stack) <= 1) {
            return;
        }
        player.level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.0F - 0.1F * getMode(stack));
        int size = getHarvestRadius(stack) * 2 + 1;
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.cofh.area").append(": " + size + "x" + size));
    }
    // endregion

}
