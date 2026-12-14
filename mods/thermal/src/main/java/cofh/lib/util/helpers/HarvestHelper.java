package cofh.lib.util.helpers;

import net.fabricmc.fabric.api.mininglevel.v1.MiningLevelManager;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port: Forge's {@code TierSortingRegistry#isCorrectTierForDrops}, answered by Fabric's mining level API (vanilla's
 * {@code needs_*_tool} tags plus {@code fabric:needs_tool_level_N}).
 */
public final class HarvestHelper {

    private HarvestHelper() {

    }

    public static boolean isCorrectTierForDrops(Tier tier, BlockState state) {

        return MiningLevelManager.getRequiredMiningLevel(state) <= tier.getLevel();
    }

}
