package ports.gridwright.block;

import ports.gridwright.grid.GridBlockEntity;
import ports.gridwright.grid.ProducerBlockEntity;
import ports.gridwright.grid.ProducerKind;
import ports.gridwright.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** A solar or lunar panel, water mill or wind mill. Using it shows its output and its grid's totals. */
public class ProducerBlock extends GridMemberBlock {

    // These fixed-orientation shapes serve selection, collision and support. ProducerGameTests
    // compares them with the baked model cuboids, including the gaps between spokes and sails.
    private static final VoxelShape PANEL = Shapes.or(
            box(0, 2, 0, 16, 4, 16),
            box(2, 0, 2, 4, 2, 14), box(12, 0, 2, 14, 2, 14));
    private static final VoxelShape WATER_MILL = Shapes.or(
            // Plinth, post, bearing, shaft and hub.
            box(3, 0, 9, 13, 2, 14), box(7, 2, 10, 9, 10, 13),
            box(6, 6, 13, 10, 10, 14), box(7, 7, 6, 9, 9, 10), box(6, 6, 2, 10, 10, 4),
            // Spokes and stepped paddle wheel.
            box(3, 7, 4, 13, 9, 6), box(7, 3, 4, 9, 13, 6),
            box(4, 1, 3, 12, 3, 6), box(4, 13, 3, 12, 15, 6),
            box(1, 5, 3, 3, 11, 6), box(13, 5, 3, 15, 11, 6),
            box(2, 3, 3, 5, 5, 6), box(11, 3, 3, 14, 5, 6),
            box(2, 11, 3, 5, 13, 6), box(11, 11, 3, 14, 13, 6));
    private static final VoxelShape WIND_MILL = Shapes.or(
            // Plinth, collar, mast, shaft and hub.
            box(4, 0, 7, 12, 2, 13), box(6, 2, 8, 10, 4, 12), box(7, 4, 9, 9, 14, 11),
            box(7, 8, 6, 9, 10, 9), box(6, 7, 3, 10, 11, 5),
            // Cross and four linen sails.
            box(1, 8, 5, 15, 10, 6), box(7, 2, 5, 9, 16, 6),
            box(1, 10, 5, 5, 13, 6), box(5, 10, 5, 7, 11, 6),
            box(9, 12, 5, 12, 16, 6), box(9, 10, 5, 10, 12, 6),
            box(11, 5, 5, 15, 8, 6), box(9, 7, 5, 11, 8, 6),
            box(4, 2, 5, 7, 6, 6), box(6, 6, 5, 7, 8, 6));

    private final ProducerKind kind;

    public ProducerBlock(ProducerKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public ProducerKind kind() {
        return kind;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case SOLAR_PANEL, LUNAR_PANEL -> PANEL;
            case WATER_MILL -> WATER_MILL;
            case WIND_MILL -> WIND_MILL;
        };
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProducerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.PRODUCER.get(), ProducerBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof ProducerBlockEntity producer) {
            player.displayClientMessage(Component.translatable("message.gridwright.producer.output",
                    GridBlockEntity.format(producer.output())).append(" | ").append(producer.gridStatus(server.getServer())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
