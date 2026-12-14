package cofh.core.event;

import cofh.core.util.helpers.AreaEffectHelper;
import cofh.lib.util.Utils;
import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Set;

import static cofh.core.util.helpers.AreaEffectHelper.validAreaEffectMiningItem;

/**
 * Area-effect mining for CoFH tools.
 * <p>
 * Port: Forge's {@code BlockEvent.BreakEvent} became Fabric's {@link PlayerBlockBreakEvents#BEFORE}, the server tick
 * event {@link ServerTickEvents#END_SERVER_TICK}, and {@code PlayerEvent.BreakSpeed} is called by
 * {@code cofh.core.mixin.BlockBehaviourMixin} with the vanilla dig speed.
 */
public class AreaEffectEvents {

    private static final Set<BlockPos> HARVESTED_BLOCKS = new ObjectOpenHashSet<>();

    private AreaEffectEvents() {

    }

    public static void register() {

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            handleBlockBreakEvent(player, pos);
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> HARVESTED_BLOCKS.clear());
    }

    public static void handleBlockBreakEvent(Player eventPlayer, BlockPos origin) {

        if (!(eventPlayer instanceof ServerPlayer player) || Utils.isClientWorld(player.level)) {
            return;
        }
        if (isAreaHarvested(origin)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!validAreaEffectMiningItem(stack)) {
            return;
        }
        ImmutableList<BlockPos> areaBlocks = AreaEffectHelper.getAreaBlocks(stack, origin, player);
        for (BlockPos pos : areaBlocks) {
            if (stack.isEmpty()) {
                break;
            }
            HARVESTED_BLOCKS.add(pos);
            player.gameMode.destroyBlock(pos);
            HARVESTED_BLOCKS.remove(pos);
        }
    }

    /**
     * Slows mining with an area tool by the number and hardness of the blocks it will break.
     */
    public static float handleBreakSpeedEvent(Player player, BlockState state, BlockGetter level, BlockPos pos, float speed) {

        ItemStack stack = player.getMainHandItem();
        if (!validAreaEffectMiningItem(stack)) {
            return speed;
        }
        ImmutableList<BlockPos> areaBlocks = AreaEffectHelper.getAreaBlocks(stack, pos, player);

        float curHardness = state.getDestroySpeed(level, pos);
        if (curHardness <= 0 || areaBlocks.size() <= 1) {
            return speed;
        }
        float areaMod = Mth.clamp(1.0F - 0.01F * areaBlocks.size(), 0.1F, 1.0F);
        speed *= areaMod;

        float maxHardness = getMaxHardness(level, areaBlocks, curHardness);
        if (maxHardness > curHardness) {
            speed = speed * curHardness / maxHardness;
        }
        return speed;
    }

    // region HELPERS
    public static boolean isAreaHarvested(BlockPos pos) {

        return HARVESTED_BLOCKS.contains(pos);
    }

    private static float getMaxHardness(BlockGetter world, List<BlockPos> areaBlocks, float curHardness) {

        float maxHardness = curHardness;
        float testHardness;

        for (BlockPos pos : areaBlocks) {
            testHardness = world.getBlockState(pos).getDestroySpeed(world, pos);
            if (testHardness > maxHardness) {
                maxHardness = testHardness;
            }
        }
        return maxHardness;
    }
    // endregion
}
