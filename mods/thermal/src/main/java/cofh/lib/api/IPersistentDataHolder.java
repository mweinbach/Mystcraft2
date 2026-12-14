package cofh.lib.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/**
 * Extra NBT kept on every entity and saved with it under "CoFHData" (Forge: Entity#getPersistentData). Added to
 * {@link Entity} by {@code cofh.core.mixin.EntityMixin}.
 */
public interface IPersistentDataHolder {

    CompoundTag cofh$getPersistentData();

    static CompoundTag of(Entity entity) {

        return ((IPersistentDataHolder) entity).cofh$getPersistentData();
    }

}
