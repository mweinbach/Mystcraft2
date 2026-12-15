package cofh.omgourd.event;

import cofh.core.item.KnifeItem;
import cofh.lib.util.Utils;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port: Forge's {@code @Mod.EventBusSubscriber} for {@code PlayerInteractEvent.RightClickBlock} is a Fabric
 * {@link UseBlockCallback}, which runs at the same point (before the block's and the item's use).
 */
public class CommonEvents {

    private static final Object2ObjectOpenHashMap<Block, Block> CARVE_PREV_MAP = new Object2ObjectOpenHashMap<>();
    private static final Object2ObjectOpenHashMap<Block, Block> CARVE_NEXT_MAP = new Object2ObjectOpenHashMap<>();

    private CommonEvents() {

    }

    public static void register() {

        UseBlockCallback.EVENT.register(CommonEvents::handlePlayerRightClickEvent);
    }

    public static boolean registerPrev(Block block, Block prevBlock) {

        if (block instanceof CarvedPumpkinBlock && prevBlock instanceof CarvedPumpkinBlock) {
            CARVE_PREV_MAP.put(block, prevBlock);
            return true;
        }
        return false;
    }

    public static boolean registerNext(Block block, Block nextBlock) {

        if (block instanceof CarvedPumpkinBlock && nextBlock instanceof CarvedPumpkinBlock) {
            CARVE_NEXT_MAP.put(block, nextBlock);
            return true;
        }
        return false;
    }

    /**
     * Port: the carving a pair of shears (or a knife) turns {@code block} into: the previous one while sneaking,
     * otherwise the next one; {@code null} if the block is not part of a carving cycle.
     */
    public static Block getCarving(Block block, boolean previous) {

        return previous ? CARVE_PREV_MAP.get(block) : CARVE_NEXT_MAP.get(block);
    }

    public static InteractionResult handlePlayerRightClickEvent(Player player, Level world, InteractionHand hand, BlockHitResult hit) {

        // Forge did not fire RightClickBlock for spectators; Fabric's callback runs before that check.
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        Direction face = hit.getDirection();
        if (face == null) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        Block block = world.getBlockState(pos).getBlock();

        ItemStack heldStack = player.getItemInHand(hand);
        if (heldStack.getItem() instanceof ShearsItem || heldStack.getItem() instanceof KnifeItem) {
            Block newBlock = getCarving(block, player.isSecondaryUseActive());
            if (newBlock != null) {
                if (!Utils.isClientWorld(world)) {
                    Direction newDir = face.getAxis() == Direction.Axis.Y ? player.getDirection().getOpposite() : face;
                    world.setBlock(pos, newBlock.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, newDir), 11);
                }
                // Port: upstream swung the hand on the client and let the event continue; SUCCESS swings the hand
                // (and sends the use packet) on the client and ends the interaction on both sides, so the other
                // hand or the item's own use do not run after the carving.
                return InteractionResult.sidedSuccess(Utils.isClientWorld(world));
            }
        }
        return InteractionResult.PASS;
    }

}
