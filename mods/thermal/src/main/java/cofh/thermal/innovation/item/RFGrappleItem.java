package cofh.thermal.innovation.item;

import cofh.core.item.IMultiModeItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.util.Utils;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.innovation.entity.GrappleHook;
import cofh.thermal.lib.item.EnergyContainerItemAugmentable;
import cofh.thermal.lib.item.IFlexibleEnergyContainerItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

import static cofh.lib.util.constants.NBTTags.TAG_AUGMENT_TYPE_RF;
import static cofh.lib.util.constants.NBTTags.TAG_AUGMENT_TYPE_UPGRADE;
import static cofh.lib.util.helpers.StringHelper.getTextComponent;
import static cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator;

/**
 * The Fluxhook ({@code thermal:flux_grapple}).
 * <p>
 * Port (finished by the port): upstream Thermal Innovation 1.19's {@code RFGrappleItem} is commented out and never
 * registered (shipping only its item models); Thermal Innovation 1.20.1 later registered a reworked, entity-less version.
 * The port finishes the 1.19 design around its {@link GrappleHook} entity, with 1.20.1's numbers and recipe:
 * using it fires the hook (200 RF, {@link #energyPerUse}); using it again, or switching away, sends the hook back; while
 * the cable pulls or reels it costs 50 RF a tick ({@link #energyPerTick}). Two modes (CoFH mode key): <em>Pull</em>
 * draws the user to the hook, <em>Tether</em> holds the cable at its length and reels in while sneaking. Reach is 24
 * blocks; shoot speed {@code 0.75 * base + 1.25}, pull speed {@code 0.4 * base + 0.6} blocks a tick, where
 * {@code base} is the Upgrade augments' base modifier; RF augments raise capacity and transfer. Reloads in
 * {@code 20 / base} ticks after the hook returns.
 */
public class RFGrappleItem extends EnergyContainerItemAugmentable implements IMultiModeItem, IFlexibleEnergyContainerItem {

    public static final float BASE_REACH = 24.0F;

    protected int energyPerUse = 200;
    protected int energyPerTick = 50;

    public RFGrappleItem(Properties builder, int maxEnergy, int maxTransfer) {

        super(builder, maxEnergy, maxTransfer);

        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("state"), this::getModelState);

        numSlots = () -> ThermalCoreConfig.toolAugments;
        augValidator = createAllowValidator(TAG_AUGMENT_TYPE_UPGRADE, TAG_AUGMENT_TYPE_RF);
        tierProfile = cofh.thermal.lib.util.ThermalTiers.INTEGRAL; // Port: took Integral Components; now has levels.
    }

    public RFGrappleItem setEnergyPerUse(int energyPerUse) {

        this.energyPerUse = energyPerUse;
        return this;
    }

    public RFGrappleItem setEnergyPerTick(int energyPerTick) {

        this.energyPerTick = energyPerTick;
        return this;
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(getTextComponent("info.thermal.grapple.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(getTextComponent("info.thermal.grapple.mode." + getMode(stack)).withStyle(ChatFormatting.ITALIC));
        addModeChangeTooltip(this, stack, worldIn, tooltip, flagIn);

        super.tooltipDelegate(stack, worldIn, tooltip, flagIn);
    }

    /**
     * 0.25: a hook is out; 0.5: charged; 0.75 both.
     */
    protected float getModelState(ItemStack stack, @Nullable Level level, @Nullable LivingEntity entity, int seed) {

        float state = getEnergyStored(stack) > 0 ? 0.5F : 0.0F;
        if (entity != null) {
            GrappleHook hook = GrappleHook.getHook(entity);
            if (hook != null && entity.getItemInHand(hook.getHand()) == stack) {
                state += 0.25F;
            }
        }
        return state;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (Utils.isFakePlayer(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return GrappleHook.getHook(player) != null || canFire(stack, player) ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
        }
        GrappleHook existing = GrappleHook.getHook(player);
        if (existing != null) {
            existing.retract();
            return InteractionResultHolder.success(stack);
        }
        if (!canFire(stack, player)) {
            return InteractionResultHolder.fail(stack);
        }
        extractEnergy(stack, energyPerUse, Utils.isCreativePlayer(player));
        GrappleHook hook = new GrappleHook(level, player, hand, player.getLookAngle().scale(getShootSpeed(stack)));
        level.addFreshEntity(hook);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.4F);
        return InteractionResultHolder.success(stack);
    }

    protected boolean canFire(ItemStack stack, Player player) {

        return !player.getCooldowns().isOnCooldown(this) && (Utils.isCreativePlayer(player) || getEnergyStored(stack) >= energyPerUse);
    }

    /**
     * Called by the hook for each tick the cable pulls or reels.
     *
     * @return false if the grapple ran out of energy.
     */
    public boolean useEnergyPerTick(ItemStack stack, boolean creative) {

        if (creative) {
            return true;
        }
        if (getEnergyStored(stack) < energyPerTick) {
            return false;
        }
        extractEnergy(stack, energyPerTick, false);
        return true;
    }

    /**
     * Called by the hook when it comes back.
     */
    public void onHookReturned(Player player, ItemStack stack) {

        player.getCooldowns().addCooldown(this, Math.max(1, Math.round(20 / getBaseMod(stack))));
    }

    // region HELPERS
    public float getReach(ItemStack stack) {

        return BASE_REACH;
    }

    public float getShootSpeed(ItemStack stack) {

        return getBaseMod(stack) * 0.75F + 1.25F;
    }

    public float getPullSpeed(ItemStack stack) {

        return getBaseMod(stack) * 0.4F + 0.6F;
    }

    public int getEnergyPerUse() {

        return energyPerUse;
    }

    public int getEnergyPerTick() {

        return energyPerTick;
    }
    // endregion

    // region IMultiModeItem
    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4F, 0.8F + 0.4F * getMode(stack));
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.thermal.grapple.mode." + getMode(stack)));
    }
    // endregion
}
