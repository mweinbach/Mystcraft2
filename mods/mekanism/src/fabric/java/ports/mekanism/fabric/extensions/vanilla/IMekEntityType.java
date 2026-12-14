/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import java.util.stream.Stream;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * Forge's {@code EntityType.getTags}, injected into {@link EntityType} on Fabric.
 */
public interface IMekEntityType {

    @SuppressWarnings("deprecation")
    default Stream<TagKey<EntityType<?>>> getTags() {
        return ((EntityType<?>) this).builtInRegistryHolder().tags();
    }
}
