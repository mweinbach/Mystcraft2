package moze_intel.projecte.gameObjs.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Armor that acts every tick it is worn. Upstream overrode Forge's {@code onArmorTick}; on Fabric ProjectE's mixin calls
 * this for each worn armor stack after the player's inventory ticks.
 */
public interface IArmorTicker {

	void onWornTick(ItemStack stack, Level level, Player player);
}
