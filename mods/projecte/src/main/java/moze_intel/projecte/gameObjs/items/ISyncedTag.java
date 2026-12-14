package moze_intel.projecte.gameObjs.items;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * An item that sends clients less of its stack data than it keeps. Upstream overrode Forge's {@code getShareTag}; on Fabric
 * ProjectE's mixin writes this tag instead of the stack's own when a stack goes over the network.
 */
public interface ISyncedTag {

	@Nullable
	CompoundTag getSyncedTag(ItemStack stack);
}
