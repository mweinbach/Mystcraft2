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

    /**
     * Forge's {@code onNeighborChange}: the block entity at {@code pos} changed (comparator output update), so ducts
     * next to it refresh their cache of it. 1.12's {@code BlockDuct#onNeighborChange} called
     * {@code TileGrid#onNeighborTileChange}.
     */
    public static void onNeighbourBlockEntityChanged(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {

        if (level.isClientSide) {
            return;
        }
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            net.minecraft.core.BlockPos neighbour = pos.relative(direction);
            if (level.isLoaded(neighbour) && level.getBlockState(neighbour).getBlock() instanceof BlockDuct
                    && level.getBlockEntity(neighbour) instanceof cofh.thermaldynamics.duct.tiles.TileGrid tile) {
                tile.onNeighborTileChange(pos);
            }
        }
    }

    public static boolean ignoresCollision(CollisionContext context) {

        return context instanceof EntityCollisionContext entityContext && entityContext.getEntity() != null && passesThroughDucts.test(entityContext.getEntity());
    }

}
