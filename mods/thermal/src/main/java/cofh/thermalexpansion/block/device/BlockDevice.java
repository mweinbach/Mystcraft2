package cofh.thermalexpansion.block.device;

import cofh.core.block.TileBlockActive4Way;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/**
 * Thermal Expansion 1.12's {@code BlockDevice} (one meta block for every device) flattened to one block per device
 * ({@code thermalexpansion:device_<type>}, the 1.12 tile entity ids). Each keeps the 1.12 name key and hardness;
 * modern's 4-way active block supplies the facing and the active state (which drives the face texture and the
 * 1.12 {@code LIGHT_VALUES}).
 */
public class BlockDevice extends TileBlockActive4Way {

    protected final String type;

    public BlockDevice(Properties builder, String type, Class<?> tileClass, Supplier<BlockEntityType<?>> blockEntityType) {

        super(builder, tileClass, blockEntityType);
        this.type = type;
    }

    public String getType() {

        return type;
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.device." + type + ".name";
    }

}
