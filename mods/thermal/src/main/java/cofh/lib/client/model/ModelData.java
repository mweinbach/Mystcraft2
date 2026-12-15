package cofh.lib.client.model;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Immutable render data a block entity hands to its baked model. On Fabric it travels as the block entity's render
 * attachment ({@code RenderAttachmentBlockEntity}); CoFH baked models read it from {@code BlockRenderView}.
 * Safe to load on a dedicated server: it references no client classes.
 */
public final class ModelData {

    public static final ModelData EMPTY = new ModelData(Map.of());

    private final Map<ModelProperty<?>, Object> values;

    private ModelData(Map<ModelProperty<?>, Object> values) {

        this.values = values;
    }

    public static Builder builder() {

        return new Builder();
    }

    /**
     * Reads model data from a render attachment object, which may be null or belong to another mod.
     */
    public static ModelData of(@Nullable Object attachment) {

        return attachment instanceof ModelData data ? data : EMPTY;
    }

    @Nullable
    @SuppressWarnings ("unchecked")
    public <T> T get(ModelProperty<T> property) {

        return (T) values.get(property);
    }

    public boolean has(ModelProperty<?> property) {

        return values.containsKey(property);
    }

    /** A copy of this data with one more value (port addition). */
    public <T> ModelData with(ModelProperty<T> property, @Nullable T value) {

        Map<ModelProperty<?>, Object> copy = new java.util.IdentityHashMap<>(values);
        copy.put(property, value);
        return new ModelData(copy);
    }

    /**
     * Asks the client to rebuild the chunk section holding this block entity, so its model picks up new data.
     */
    public static void requestRefresh(@Nullable BlockEntity tile) {

        if (tile == null) {
            return;
        }
        Level level = tile.getLevel();
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(tile.getBlockPos(), tile.getBlockState(), tile.getBlockState(), 8);
        }
    }

    public static final class Builder {

        private final Map<ModelProperty<?>, Object> values = new IdentityHashMap<>();

        public <T> Builder with(ModelProperty<T> property, @Nullable T value) {

            if (value != null) {
                values.put(property, value);
            }
            return this;
        }

        public ModelData build() {

            return values.isEmpty() ? EMPTY : new ModelData(Map.copyOf(values));
        }

    }

}
