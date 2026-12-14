package moze_intel.projecte.gameObjs.items.blocks;

import moze_intel.projecte.gameObjs.EnumFuelType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * A block of alchemical fuel, burning nine times as long as the fuel. Its burn time is registered in Fabric's fuel
 * registry by the port's entrypoint (upstream overrode Forge's {@code getBurnTime}).
 */
public class ItemFuelBlock extends BlockItem {

	@NotNull
	private final EnumFuelType type;

	public ItemFuelBlock(Block block, Properties props, @NotNull EnumFuelType type) {
		super(block, props);
		this.type = type;
	}

	@NotNull
	public EnumFuelType getFuelType() {
		return type;
	}
}
