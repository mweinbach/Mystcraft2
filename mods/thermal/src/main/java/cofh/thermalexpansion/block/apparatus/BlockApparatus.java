package cofh.thermalexpansion.block.apparatus;

import cofh.core.block.TileBlockActive6Way;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * Thermal Expansion 1.12's {@code BlockApparatus} (one meta block for every apparatus) flattened to one block per
 * apparatus ({@code thermalexpansion:apparatus_<type>}, the 1.12 tile entity ids), with the 1.12 name key and hardness.
 * As in 1.12 it is placed facing the player horizontally ({@code determineXZPlaceFacing}) and a wrench turns it to any
 * of the six directions ({@code allowYAxisFacing}).
 */
public class BlockApparatus extends TileBlockActive6Way {

    protected final String type;

    public BlockApparatus(Properties builder, String type, Class<?> tileClass, Supplier<BlockEntityType<?>> blockEntityType) {

        super(builder, tileClass, blockEntityType);
        this.type = type;
    }

    public String getType() {

        return type;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {

        return this.defaultBlockState().setValue(FACING_ALL, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.apparatus." + type + ".name";
    }

}
