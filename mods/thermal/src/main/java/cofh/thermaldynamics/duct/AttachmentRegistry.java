package cofh.thermaldynamics.duct;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Attachment factories by id. 1.12 also converted the numeric ids of older saves; there are no such saves on 1.19.2.
 */
public class AttachmentRegistry {

    private final static Map<ResourceLocation, BiFunction<TileGrid, Byte, Attachment>> REGISTRY = new HashMap<>();

    public final static ResourceLocation FACADE = new ResourceLocation(ThermalDynamics.MOD_ID, "facade");
    public final static ResourceLocation SERVO_FLUID = new ResourceLocation(ThermalDynamics.MOD_ID, "servo_fluid");
    public final static ResourceLocation SERVO_ITEM = new ResourceLocation(ThermalDynamics.MOD_ID, "servo_item");
    public final static ResourceLocation FILTER_FLUID = new ResourceLocation(ThermalDynamics.MOD_ID, "filter_fluid");
    public final static ResourceLocation FILTER_ITEM = new ResourceLocation(ThermalDynamics.MOD_ID, "filter_item");
    public final static ResourceLocation RETRIEVER_FLUID = new ResourceLocation(ThermalDynamics.MOD_ID, "retriever_fluid");
    public final static ResourceLocation RETRIEVER_ITEM = new ResourceLocation(ThermalDynamics.MOD_ID, "retriever_item");
    public final static ResourceLocation RELAY = new ResourceLocation(ThermalDynamics.MOD_ID, "relay");

    @Nullable
    public static Attachment createAttachment(TileGrid tile, byte side, ResourceLocation id) {

        BiFunction<TileGrid, Byte, Attachment> factory = REGISTRY.get(id);
        if (factory != null) {
            return factory.apply(tile, side);
        }
        ThermalDynamics.LOG.warn("Unknown duct attachment {} at {}", id, tile.getBlockPos());
        return null;
    }

    public static boolean registerAttachment(ResourceLocation id, BiFunction<TileGrid, Byte, Attachment> function) {

        if (!REGISTRY.containsKey(id)) {
            REGISTRY.put(id, function);
            return true;
        }
        return false;
    }

}
