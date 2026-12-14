package moze_intel.projecte.capability;

import java.util.List;
import java.util.Map;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.registries.PEItems;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Registers ProjectE's items with the item lookups they declare. Upstream wraps each item in a capability provider
 * per stack; every one of those wrappers only forwarded to the item, so here the item itself is the API instance. The
 * Evertide Amulet's fluid tank goes on the Transfer API's {@link FluidStorage#ITEM}.
 */
public final class ItemCapabilities {

	private ItemCapabilities() {
	}

	/**
	 * Implemented by ProjectE's items that answer item lookups.
	 */
	public interface Provider {

		/**
		 * The lookups this item answers. The item must implement each lookup's API.
		 */
		List<ItemApiLookup<?, Void>> getItemCapabilities();

		/**
		 * Whether the item ticks in a trinket slot, as upstream's Curios capability does.
		 */
		default boolean isCurioItem() {
			return false;
		}
	}

	public static void register() {
		for (Map.Entry<ResourceKey<Item>, Item> entry : Registry.ITEM.entrySet()) {
			if (entry.getKey().location().getNamespace().equals(PECore.MODID) && entry.getValue() instanceof Provider provider) {
				for (ItemApiLookup<?, Void> lookup : provider.getItemCapabilities()) {
					register(lookup, entry.getValue());
				}
			}
		}
		//Upstream gives the Evertide Amulet an endless water tank as its fluid handler capability
		FluidStorage.ITEM.registerForItems((stack, context) -> InfiniteFluidStorage.water(), PEItems.EVERTIDE_AMULET);
	}

	private static <API> void register(ItemApiLookup<API, Void> lookup, Item item) {
		if (!lookup.apiClass().isInstance(item)) {
			throw new IllegalStateException(item + " declares " + lookup.getId() + " but does not implement " + lookup.apiClass().getName());
		}
		API api = lookup.apiClass().cast(item);
		lookup.registerForItems((stack, context) -> api, item);
	}
}
