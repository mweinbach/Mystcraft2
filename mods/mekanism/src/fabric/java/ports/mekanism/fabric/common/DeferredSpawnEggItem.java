/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.common;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;

/**
 * A spawn egg for an entity type that is registered after the item. Vanilla's egg lookup and dispenser behavior are
 * pointed at the supplier by the port's mixins once registration completes.
 */
public class DeferredSpawnEggItem extends SpawnEggItem {

    private static final List<DeferredSpawnEggItem> EGGS = new ArrayList<>();
    private static final Map<EntityType<?>, DeferredSpawnEggItem> RESOLVED = new IdentityHashMap<>();

    private final Supplier<? extends EntityType<? extends Mob>> typeSupplier;

    public DeferredSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int backgroundColor, int highlightColor, Properties props) {
        super(null, backgroundColor, highlightColor, props);
        this.typeSupplier = type;
        EGGS.add(this);
    }

    public EntityType<?> getDefaultType() {
        return typeSupplier.get();
    }

    @Nullable
    public static SpawnEggItem byId(@Nullable EntityType<?> type) {
        if (type == null) {
            return null;
        }
        DeferredSpawnEggItem cached = RESOLVED.get(type);
        if (cached != null) {
            return cached;
        }
        for (DeferredSpawnEggItem egg : EGGS) {
            if (egg.typeSupplier.get() == type) {
                RESOLVED.put(type, egg);
                return egg;
            }
        }
        return null;
    }
}
