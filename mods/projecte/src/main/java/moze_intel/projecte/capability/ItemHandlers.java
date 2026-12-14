package moze_intel.projecte.capability;

import java.util.Optional;
import moze_intel.projecte.gameObjs.items.MercurialEye;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ports.projecte.fabric.FabricTransfer;

/**
 * Where upstream asks for Forge's item handler capability: ProjectE's own block entities and items answer directly,
 * players with their inventory, and other mods' block entities through the Fabric Transfer API.
 */
public final class ItemHandlers {

	private ItemHandlers() {
	}

	/**
	 * A block entity's whole automation inventory.
	 */
	@NotNull
	public static Optional<IItemHandler> find(BlockEntity blockEntity) {
		return find(blockEntity, null);
	}

	@NotNull
	public static Optional<IItemHandler> find(BlockEntity blockEntity, @Nullable Direction side) {
		if (blockEntity instanceof IItemHandlerProvider provider) {
			return Optional.ofNullable(provider.getItemHandler(side));
		}
		return Optional.ofNullable(FabricTransfer.foreignItemHandler(blockEntity, side));
	}

	/**
	 * A player's inventory. Other entities have none.
	 */
	@NotNull
	public static Optional<IItemHandler> find(Entity entity) {
		return entity instanceof Player player ? Optional.of(new PlayerInventoryHandler(player.getInventory())) : Optional.empty();
	}

	/**
	 * The inventory an item holds. Of ProjectE's items only the Mercurial Eye has one.
	 */
	@NotNull
	public static Optional<IItemHandler> find(ItemStack stack) {
		return stack.getItem() instanceof MercurialEye ? Optional.of(MercurialEye.getInventory(stack)) : Optional.empty();
	}
}
