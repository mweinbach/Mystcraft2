package cofh.thermaldynamics.block;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;

import java.util.function.Predicate;

/**
 * Hooks shared by duct blocks. Entities travelling inside Viaducts pass through duct collision boxes, as 1.12's
 * {@code BlockDuct#addCollisionBoxToList} skipped {@code EntityTransport}.
 */
public final class TileGridHooks {

    public static Predicate<Entity> passesThroughDucts = entity -> false;

    private TileGridHooks() {

    }

    public static boolean ignoresCollision(CollisionContext context) {

        return context instanceof EntityCollisionContext entityContext && entityContext.getEntity() != null && passesThroughDucts.test(entityContext.getEntity());
    }

}
