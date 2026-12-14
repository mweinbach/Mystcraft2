package cofh.lib.block;

import net.minecraft.world.level.block.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plant categories used by CoFH crops and soils (Fabric has no plant type system; vanilla decides placement through
 * {@code mayPlaceOn}, which CoFH soils extend through {@code cofh.core.mixin.CropBlockMixin}).
 */
public final class PlantType {

    private static final Map<String, PlantType> TYPES = new ConcurrentHashMap<>();

    public static final PlantType PLAINS = get("plains");
    public static final PlantType DESERT = get("desert");
    public static final PlantType BEACH = get("beach");
    public static final PlantType CAVE = get("cave");
    public static final PlantType WATER = get("water");
    public static final PlantType NETHER = get("nether");
    public static final PlantType CROP = get("crop");

    private final String name;

    private PlantType(String name) {

        this.name = name;
    }

    public static PlantType get(String name) {

        return TYPES.computeIfAbsent(name, PlantType::new);
    }

    public String getName() {

        return name;
    }

    /**
     * Whether a block is a plant that grows on soil (Forge: IPlantable).
     */
    public static boolean isPlant(Block block) {

        return block instanceof BushBlock || block instanceof SugarCaneBlock || block instanceof CactusBlock || block instanceof BambooBlock || block instanceof BambooSaplingBlock;
    }

    @Override
    public String toString() {

        return name;
    }

}
