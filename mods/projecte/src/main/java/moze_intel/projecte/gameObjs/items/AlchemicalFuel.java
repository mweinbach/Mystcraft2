package moze_intel.projecte.gameObjs.items;

import moze_intel.projecte.gameObjs.EnumFuelType;
import org.jetbrains.annotations.NotNull;

/**
 * An alchemical fuel. Its burn time is registered in Fabric's fuel registry by the port's entrypoint (upstream overrode
 * Forge's {@code getBurnTime}).
 */
public class AlchemicalFuel extends ItemPE {

	@NotNull
	private final EnumFuelType fuelType;

	public AlchemicalFuel(Properties props, @NotNull EnumFuelType type) {
		super(props);
		this.fuelType = type;
	}

	@NotNull
	public EnumFuelType getFuelType() {
		return fuelType;
	}
}
