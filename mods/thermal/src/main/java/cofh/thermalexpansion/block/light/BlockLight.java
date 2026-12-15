package cofh.thermalexpansion.block.light;

import cofh.core.block.TileBlockCoFH;
import cofh.lib.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.7.10's {@code BlockLight} (1.12's commented-out {@code BlockLight} has the same three types,
 * full blocks only): the Glowstone Illuminator, Lumium Lamp and Radiant Lumium Lamp, one block each, in nine styles
 * kept on the block entity (see {@link LightShapes}). The emitted light is the {@link #LIGHT} state property; a dye
 * recolours the light (1.7.10 {@code recolourBlock}); a wrench cycles the mode of full blocks; the screen holds the
 * rest.
 */
public class BlockLight extends TileBlockCoFH {

    public enum Type {
        ILLUMINATOR("illuminator"), LUMIUM_LAMP("lumium_lamp"), RADIANT_LAMP("radiant_lamp");

        public final String id;

        Type(String id) {

            this.id = id;
        }
    }

    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    public final Type type;

    public BlockLight(Properties properties, Type type, Supplier<BlockEntityType<?>> tileType) {

        super(properties.lightLevel(state -> state.getValue(LIGHT)).dynamicShape(), TileLight.class, tileType);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(LIGHT, 0));
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.light." + type.id + ".name";
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

        super.createBlockStateDefinition(builder);
        builder.add(LIGHT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return level.getBlockEntity(pos) instanceof TileLight tile ? LightShapes.shape(tile.style, tile.alignment) : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        if (level.getBlockEntity(pos) instanceof TileLight tile) {
            return LightShapes.collides(tile.style) ? LightShapes.shape(tile.style, tile.alignment) : Shapes.empty();
        }
        return Shapes.block();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TileLight tile) {
            tile.onPlacedBy(level, pos, state, placer, stack);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {

        ItemStack held = player.getItemInHand(hand);
        if (level.getBlockEntity(pos) instanceof TileLight tile) {
            if (held.getItem() instanceof DyeItem dye) {
                if (!level.isClientSide && tile.setColor(dye.getDyeColor().getTextColor()) && !player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (Utils.isWrench(held) && !player.isSecondaryUseActive()) {
                if (!level.isClientSide) {
                    tile.onWrench(player, hit.getDirection());
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }

}
