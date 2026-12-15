package cofh.thermalexpansion.block.sponge;

import cofh.core.block.TileBlockCoFH;
import cofh.lib.fluid.FluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.7.10's {@code BlockSponge}: one block per sponge type ({@code sponge_basic},
 * {@code sponge_magmatic}, {@code sponge_creative}; 1.7.10 used metadata), with a {@code soaked} state for 1.7.10's
 * "_Soaked" textures. See {@link TileSponge}.
 */
public class BlockSponge extends TileBlockCoFH {

    public enum Type {
        BASIC, MAGMATIC, CREATIVE
    }

    public static final BooleanProperty SOAKED = BooleanProperty.create("soaked");

    public final Type type;

    public BlockSponge(Properties properties, Type type, Supplier<BlockEntityType<?>> tileType) {

        super(properties, TileSponge.class, tileType);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(SOAKED, false));
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.sponge." + type.name().toLowerCase(java.util.Locale.ROOT) + ".name";
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

        super.createBlockStateDefinition(builder);
        builder.add(SOAKED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {

        return defaultBlockState().setValue(SOAKED, type != Type.CREATIVE && ItemBlockSponge.getFluid(context.getItemInHand()) != null);
    }

    /** 1.7.10 {@code onBlockPlacedBy}: a soaked sponge keeps its fluid, a dry one absorbs. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {

        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof TileSponge tile)) {
            return;
        }
        FluidStack fluid = ItemBlockSponge.getFluid(stack);
        if (fluid != null && type != Type.CREATIVE) {
            tile.setFluid(fluid);
        } else {
            tile.absorb();
        }
    }

    /** Sponges have no screen (1.7.10 {@code hasGui() == false}): blocks may be placed against them. */
    @Override
    public net.minecraft.world.InteractionResult use(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {

        return net.minecraft.world.InteractionResult.PASS;
    }

    /** Scheduled by a neighbouring sponge that was broken (1.7.10 {@code updateTick}). */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {

        if (level.getBlockEntity(pos) instanceof TileSponge tile) {
            tile.placeAir();
        }
    }

}
