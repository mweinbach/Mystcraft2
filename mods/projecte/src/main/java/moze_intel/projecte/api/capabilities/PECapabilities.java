package moze_intel.projecte.api.capabilities;

import java.util.Optional;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage;
import moze_intel.projecte.api.capabilities.item.IAlchBagItem;
import moze_intel.projecte.api.capabilities.item.IAlchChestItem;
import moze_intel.projecte.api.capabilities.item.IExtraFunction;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import moze_intel.projecte.api.capabilities.item.IModeChanger;
import moze_intel.projecte.api.capabilities.item.IPedestalItem;
import moze_intel.projecte.api.capabilities.item.IProjectileShooter;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.lookup.v1.entity.EntityApiLookup;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * ProjectE's capabilities, as Fabric API lookups. Item lookups take no context, block entity lookups take the side
 * being accessed (or {@code null} for no particular side), and the player lookups take no context.
 */
public class PECapabilities {

	private PECapabilities() {
	}

	/**
	 * The lookup for IEmcStorage, answered by every {@link moze_intel.projecte.api.block_entity.BaseEmcBlockEntity}
	 */
	public static final BlockApiLookup<IEmcStorage, Direction> EMC_STORAGE_CAPABILITY = BlockApiLookup.get(rl("emc_storage"), IEmcStorage.class, Direction.class);

	/**
	 * The lookup for IAlchBagProvider, answered by players
	 */
	public static final EntityApiLookup<IAlchBagProvider, Void> ALCH_BAG_CAPABILITY = EntityApiLookup.get(rl("alch_bags"), IAlchBagProvider.class, Void.class);

	/**
	 * The lookup for IKnowledgeProvider, answered by players
	 */
	public static final EntityApiLookup<IKnowledgeProvider, Void> KNOWLEDGE_CAPABILITY = EntityApiLookup.get(rl("knowledge"), IKnowledgeProvider.class, Void.class);

	/**
	 * The lookup for IAlchBagItem
	 */
	public static final ItemApiLookup<IAlchBagItem, Void> ALCH_BAG_ITEM_CAPABILITY = ItemApiLookup.get(rl("alch_bag_item"), IAlchBagItem.class, Void.class);

	/**
	 * The lookup for IAlchChestItem
	 */
	public static final ItemApiLookup<IAlchChestItem, Void> ALCH_CHEST_ITEM_CAPABILITY = ItemApiLookup.get(rl("alch_chest_item"), IAlchChestItem.class, Void.class);

	/**
	 * The lookup for IExtraFunction
	 */
	public static final ItemApiLookup<IExtraFunction, Void> EXTRA_FUNCTION_ITEM_CAPABILITY = ItemApiLookup.get(rl("extra_function_item"), IExtraFunction.class, Void.class);

	/**
	 * The lookup for IItemCharge
	 */
	public static final ItemApiLookup<IItemCharge, Void> CHARGE_ITEM_CAPABILITY = ItemApiLookup.get(rl("charge_item"), IItemCharge.class, Void.class);

	/**
	 * The lookup for IItemEmcHolder
	 */
	public static final ItemApiLookup<IItemEmcHolder, Void> EMC_HOLDER_ITEM_CAPABILITY = ItemApiLookup.get(rl("emc_holder_item"), IItemEmcHolder.class, Void.class);

	/**
	 * The lookup for IModeChanger
	 */
	public static final ItemApiLookup<IModeChanger, Void> MODE_CHANGER_ITEM_CAPABILITY = ItemApiLookup.get(rl("mode_changer_item"), IModeChanger.class, Void.class);

	/**
	 * The lookup for IPedestalItem
	 */
	public static final ItemApiLookup<IPedestalItem, Void> PEDESTAL_ITEM_CAPABILITY = ItemApiLookup.get(rl("pedestal_item"), IPedestalItem.class, Void.class);

	/**
	 * The lookup for IProjectileShooter
	 */
	public static final ItemApiLookup<IProjectileShooter, Void> PROJECTILE_SHOOTER_ITEM_CAPABILITY = ItemApiLookup.get(rl("projectile_shooter_item"), IProjectileShooter.class, Void.class);

	/**
	 * Looks an item capability up on a stack. Empty stacks have none.
	 */
	@NotNull
	public static <T> Optional<T> find(ItemApiLookup<T, Void> lookup, ItemStack stack) {
		return stack.isEmpty() ? Optional.empty() : Optional.ofNullable(lookup.find(stack, null));
	}

	/**
	 * Looks an entity capability up.
	 */
	@NotNull
	public static <T> Optional<T> find(EntityApiLookup<T, Void> lookup, Entity entity) {
		return Optional.ofNullable(lookup.find(entity, null));
	}

	/**
	 * Looks a block capability up on a block entity, from the given side.
	 */
	@NotNull
	public static <T> Optional<T> find(BlockApiLookup<T, Direction> lookup, BlockEntity blockEntity, @Nullable Direction side) {
		if (blockEntity.getLevel() == null) {
			return Optional.empty();
		}
		return Optional.ofNullable(lookup.find(blockEntity.getLevel(), blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity, side));
	}

	private static ResourceLocation rl(String path) {
		return new ResourceLocation(ProjectEAPI.PROJECTE_MODID, path);
	}
}
