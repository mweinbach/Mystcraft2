package cofh.thermalexpansion.block.plate;

import cofh.core.block.TileBlockCoFH;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.7.10's {@code BlockPlate}: one block per plate type (1.7.10 used metadata), each a 1/16 thick
 * plate against the face given by {@link #FACING} (the plate's alignment; it is placed against the clicked face).
 * Plates have no collision, as in 1.7.10: entities walk onto them and trigger them (see {@link TilePlateBase}).
 */
public class BlockPlate extends TileBlockCoFH {

    public enum Type {
        FRAME, SIGNAL, IMPULSE, TRANSLOCATE, CHARGE, EXCURSION, TELEPORT;

        public String id() {

            return name().toLowerCase(Locale.ROOT);
        }

        public boolean powered() {

            return ordinal() > 3;
        }
    }

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final VoxelShape[] SHAPES = {
            Block.box(0, 0, 0, 16, 1, 16), Block.box(0, 15, 0, 16, 16, 16),
            Block.box(0, 0, 0, 16, 16, 1), Block.box(0, 0, 15, 16, 16, 16),
            Block.box(0, 0, 0, 1, 16, 16), Block.box(15, 0, 0, 16, 16, 16)
    };

    public final Type type;

    public BlockPlate(Properties properties, Type type, Class<?> tileClass, Supplier<BlockEntityType<?>> tileType) {

        super(properties, tileClass, tileType);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.plate." + type.id() + ".name";
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {

        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {

        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return Shapes.empty();
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {

        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {

        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** The Plate Frame has no screen; the others open theirs (a wrench still dismantles). */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {

        if (type == Type.FRAME) {
            return InteractionResult.PASS;
        }
        // 1.7.10 rotateBlock: a wrench turns the plate's direction (sneak-wrenching still dismantles).
        if (cofh.lib.util.Utils.isWrench(player.getItemInHand(hand)) && !player.isSecondaryUseActive() && level.getBlockEntity(pos) instanceof TilePlateBase tile) {
            if (!level.isClientSide && tile.canPlayerChange(player)) {
                tile.setFacing((tile.getFacing() + 1) % 6);
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    /** 1.7.10 {@code onEntityCollidedWithBlock}: only entities inside the plate's trigger box count. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        if (level.getBlockEntity(pos) instanceof TilePlateBase tile && entity.getBoundingBox().intersects(tile.getTriggerBounds())) {
            tile.onEntityCollided(entity);
        }
    }

}
