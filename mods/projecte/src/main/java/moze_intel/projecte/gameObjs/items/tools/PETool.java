package moze_intel.projecte.gameObjs.items.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.capability.ItemCapabilities;
import moze_intel.projecte.gameObjs.EnumMatterType;
import moze_intel.projecte.gameObjs.items.IBarHelper;
import moze_intel.projecte.gameObjs.items.IDurabilityHook;
import moze_intel.projecte.gameObjs.items.IEnchantmentRules;
import moze_intel.projecte.utils.ToolHelper;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public abstract class PETool extends DiggerItem implements IEnchantmentRules, IDurabilityHook, ItemCapabilities.Provider, IItemCharge, IBarHelper {

	private final List<ItemApiLookup<?, Void>> supportedCapabilities = new ArrayList<>();
	protected final EnumMatterType matterType;
	private final int numCharges;

	public PETool(EnumMatterType matterType, TagKey<Block> blocks, float damage, float attackSpeed, int numCharges, Properties props) {
		super(damage, attackSpeed, matterType, blocks, props);
		this.matterType = matterType;
		this.numCharges = numCharges;
		addItemCapability(PECapabilities.CHARGE_ITEM_CAPABILITY);
	}

	protected void addItemCapability(ItemApiLookup<?, Void> capability) {
		supportedCapabilities.add(capability);
	}

	@Override
	public List<ItemApiLookup<?, Void>> getItemCapabilities() {
		return supportedCapabilities;
	}

	@Override
	public boolean isEnchantable(@NotNull ItemStack stack) {
		return false;
	}

	@Override
	public boolean allowsBookEnchantment(ItemStack stack, ItemStack book) {
		return false;
	}

	@Override
	public boolean allowsTableEnchantment(ItemStack stack, Enchantment enchantment) {
		return false;
	}

	@Override
	public <T extends LivingEntity> int adjustDurabilityDamage(ItemStack stack, int amount, T entity, Consumer<T> onBroken) {
		return 0;
	}

	@Override
	public boolean isBarVisible(@NotNull ItemStack stack) {
		return true;
	}

	@Override
	public float getWidthForBar(ItemStack stack) {
		return 1 - getChargePercent(stack);
	}

	@Override
	public int getBarWidth(@NotNull ItemStack stack) {
		return getScaledBarWidth(stack);
	}

	@Override
	public int getBarColor(@NotNull ItemStack stack) {
		return getColorForBar(stack);
	}

	@Override
	public float getDestroySpeed(@NotNull ItemStack stack, @NotNull BlockState state) {
		return ToolHelper.getDestroySpeed(getShortCutDestroySpeed(stack, state), matterType, getCharge(stack));
	}

	@Override
	public int getNumCharges(@NotNull ItemStack stack) {
		return numCharges;
	}


	/**
	 * Override this if we need to also include any "shortcuts" that specific vanilla tool types include for specific blocks/material types.
	 * <p> <p>
	 * For example: Axes are "effective" on all types of wood, but do not automatically allow HARVESTING of all types of wood.
	 */
	protected float getShortCutDestroySpeed(@NotNull ItemStack stack, @NotNull BlockState state) {
		return super.getDestroySpeed(stack, state);
	}
}