package cofh.thermal.innovation.item;

import cofh.core.reach.ReachHelper;
import cofh.core.util.ProxyUtils;
import cofh.core.util.helpers.AreaEffectHelper;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Thermal Innovation 1.12's Excavation Beam ({@code thermalinnovation:laser}, {@code ItemLaser}), which 1.12 never
 * registered and left unfinished (its "use" handler only printed a debug line). What 1.12's code did define is kept:
 * a Fluxbore-class RF mining tool (pickaxe and shovel blocks, the Fluxbore's augments, including Smelting and Insight,
 * which the 1.12 laser also took), a block reach of 16 while charged ({@code getReachDistance}), modes Single and
 * Cross (the hit block and its four neighbours on the hit face, {@code getAOEBlocksCross1}, mining slower in Cross:
 * {@code MODE_EFF}), and a zoom while use is held ({@code IFOVUpdateItem#getFOVMod}: up to 10% over one second).
 * <p>
 * Reach: with Reach Entity Attributes (Tekxit 4 has it through Create) as a main-hand attribute modifier; without it
 * through {@code cofh.core.reach}'s block reach provider. The zoom is
 * {@code cofh.thermal.core.mixin.client.AbstractClientPlayerBeamMixin}.
 */
public class ExcavationBeamItem extends RFDrillItem {

    public static final float BEAM_REACH = 16.0F;
    /** Vanilla's survival block pick range, which the bonus extends to {@link #BEAM_REACH}. */
    public static final float BASE_REACH = 4.5F;
    public static final float CROSS_EFFICIENCY_PENALTY = 2.0F;
    public static final int MAX_ZOOM_TICKS = 20;

    private static final UUID BEAM_REACH_UUID = UUID.fromString("5d6b3e94-6c0d-4b6a-8f0e-1a4c2e7b9f31");

    public ExcavationBeamItem(Properties builder, int maxEnergy, int maxTransfer) {

        super(builder, maxEnergy, maxTransfer);
    }

    /**
     * The block reach bonus for {@code player} (registered with {@link ReachHelper#registerBlockReach}).
     */
    public static double getReachBonus(Player player) {

        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof ExcavationBeamItem beam && beam.hasEnergy(stack) ? BEAM_REACH - BASE_REACH : 0.0D;
    }

    public static float getZoom(LivingEntity entity) {

        if (!entity.isUsingItem() || !(entity.getUseItem().getItem() instanceof ExcavationBeamItem)) {
            return 0.0F;
        }
        float progress = Mth.clamp((entity.getUseItem().getUseDuration() - entity.getUseItemRemainingTicks()) / (float) MAX_ZOOM_TICKS, 0.0F, 1.0F);
        return progress * progress * 0.1F;
    }

    public static boolean isCross(ItemStack stack) {

        return stack.getItem() instanceof ExcavationBeamItem beam && beam.getMode(stack) > 0;
    }

    @Override
    protected void addModeTooltip(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermal.excavation_beam.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(describe(stack).withStyle(ChatFormatting.ITALIC));
        addModeChangeTooltip(this, stack, worldIn, tooltip, flagIn);
    }

    private MutableComponent describe(ItemStack stack) {

        return getMode(stack) > 0 ? Component.translatable("info.cofh.area").append(": ").append(Component.translatable("info.thermal.excavation_beam.cross")) : Component.translatable("info.cofh.single_block");
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {

        float speed = super.getDestroySpeed(stack, state);
        return isCross(stack) && speed > 1.0F ? Math.max(1.0F, speed - CROSS_EFFICIENCY_PENALTY) : speed;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {

        Multimap<Attribute, AttributeModifier> modifiers = super.getAttributeModifiers(slot, stack);
        Attribute reach = ReachHelper.blockReachAttribute();
        if (slot == EquipmentSlot.MAINHAND && reach != null && hasEnergy(stack)) {
            modifiers.put(reach, new AttributeModifier(BEAM_REACH_UUID, "Excavation Beam reach", BEAM_REACH - BASE_REACH, AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    // region USE (zoom)
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (!player.abilities.instabuild && !hasEnergy(stack)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {

        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {

        return UseAnim.NONE;
    }
    // endregion

    // region IAreaEffectItem
    @Override
    public ImmutableList<BlockPos> getAreaEffectBlocks(ItemStack stack, BlockPos pos, Player player) {

        if (getMode(stack) <= 0) {
            return ImmutableList.of();
        }
        // 1.12 getAOEBlocksCross1: the four blocks next to the hit block on the hit face.
        return ImmutableList.copyOf(AreaEffectHelper.getBreakableBlocksRadius(stack, pos, player, 1).stream().filter(p -> p.distManhattan(pos) == 1).toList());
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return 2;
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4F, 1.0F - 0.1F * getMode(stack));
        ProxyUtils.setOverlayMessage(player, describe(stack));
    }
    // endregion

}
