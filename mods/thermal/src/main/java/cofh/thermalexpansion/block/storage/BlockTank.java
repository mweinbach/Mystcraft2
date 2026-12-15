package cofh.thermalexpansion.block.storage;

import cofh.core.block.TileBlockCoFH;
import cofh.core.util.helpers.FluidHelper;
import cofh.lib.api.block.ILightEmissionBlock;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MenuHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * Thermal Expansion 1.12's {@code BlockTank}: a 12x16x12 glass-and-metal tank. Sneak-using it with an empty hand toggles
 * the lock, a fluid container fills or empties it, a wrench toggles auto-output, and (port) an empty hand opens its
 * configuration screen, which 1.12 opened with Thermal Foundation's Multimeter.
 */
public class BlockTank extends TileBlockCoFH implements ILightEmissionBlock {

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public BlockTank(Properties builder, Supplier<BlockEntityType<?>> type) {

        super(builder, TileTank.class, type);
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.storage.tank.name";
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return SHAPE;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {

        return true;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {

        return ILightEmissionBlock.blockEntityForLight(world, pos) instanceof TileTank tank ? tank.getLightValue() : 0;
    }

    @Override
    protected boolean onBlockActivatedDelegate(Level world, BlockPos pos, BlockState state, Player player, InteractionHand hand, BlockHitResult result) {

        if (!(world.getBlockEntity(pos) instanceof TileTank tile) || !tile.canPlayerChange(player)) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (Utils.isWrench(held)) {
            tile.setTransferOut(!tile.getTransferOut());
            return true;
        }
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (player.isSecondaryUseActive()) {
                tile.setLocked(!tile.isLocked());
                world.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK, SoundSource.BLOCKS, tile.isLocked() ? 0.2F : 0.3F, tile.isLocked() ? 0.8F : 0.5F);
            } else {
                MenuHelper.openScreen((ServerPlayer) player, tile, pos);
            }
            return true;
        }
        if (FabricTransfer.hasFluidHandler(held) || FluidHelper.hasFluidHandlerCap(held)) {
            FluidHelper.interactWithHandler(held, tile.getFluidHandler(null), player, hand);
            return true;
        }
        return false;
    }

}
