package cofh.thermalexpansion.block.storage;

import cofh.core.block.TileBlock4Way;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * Thermal Expansion 1.12's {@code BlockStrongbox}: a 14x14x14 chest drawn only by its block entity renderer (1.12
 * {@code EnumBlockRenderType.INVISIBLE} with a TESR), facing the player who placed it, opened with a right click.
 */
public class BlockStrongbox extends TileBlock4Way {

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public BlockStrongbox(Properties builder, Supplier<BlockEntityType<?>> type) {

        super(builder, TileStrongbox.class, type);
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.storage.strongbox.name";
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {

        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {

        return true;
    }

    /** The lid's player count travels as a block event (1.12 {@code receiveClientEvent}), as for vanilla chests. */
    @Override
    public boolean triggerEvent(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, int id, int param) {

        super.triggerEvent(state, level, pos, id, param);
        net.minecraft.world.level.block.entity.BlockEntity tile = level.getBlockEntity(pos);
        return tile != null && tile.triggerEvent(id, param);
    }

}
