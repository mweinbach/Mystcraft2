package ports.gridwright.grid;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.UUID;

/**
 * A block on someone's grid. The player who places it owns it; if that player is in a Grid Power share
 * group the block joins the group's grid, otherwise if they are on a scoreboard team it joins the team's
 * grid (see {@link GridKeys}). It follows the player when they join or leave a group or team.
 * Blocks with no owner (placed by commands, structures or machines) belong to no grid.
 */
public abstract class GridBlockEntity extends BlockEntity {

    private static final String OWNER = "Owner";
    private static final String OWNER_NAME = "OwnerName";

    @Nullable private UUID owner;
    private String ownerName = "";

    protected GridBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public void setOwner(@Nullable UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = owner == null ? "" : ownerName;
        setChanged();
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    /** The grid this block reports to, or {@code null} if it has no owner. */
    @Nullable
    public String gridKey(MinecraftServer server) {
        if (owner == null) return null;
        return GridKeys.of(server, owner, ownerName);
    }

    /** A one-line description of this block's grid for the action bar. */
    public Component gridStatus(MinecraftServer server) {
        String key = gridKey(server);
        if (key == null) return Component.translatable("message.gridwright.grid.no_owner");
        GridSnapshot grid = GridManager.get(server).snapshot(key);
        return Component.translatable(grid.powered() ? "message.gridwright.grid.status" : "message.gridwright.grid.overloaded",
                gridName(server, key, owner, ownerName), format(grid.capacity()), format(grid.demand()));
    }

    /** How the readout names the grid {@code key} of the player {@code owner} called {@code ownerName}. */
    public static Component gridName(MinecraftServer server, String key, UUID owner, String ownerName) {
        if (key.startsWith("team:")) return Component.translatable("message.gridwright.grid.team", key.substring(5));
        ShareGroups.Group group = ShareGroups.get(server).byKey(key).orElse(null);
        if (group != null) return Component.translatable("message.gridwright.grid.shared", group.ownerName(), group.size());
        return Component.literal(ownerName.isEmpty() ? owner.toString() : ownerName);
    }

    public static String format(double gp) {
        return String.format(Locale.ROOT, "%.1f", gp);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) {
            tag.putUUID(OWNER, owner);
            tag.putString(OWNER_NAME, ownerName);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
        ownerName = owner == null ? "" : tag.getString(OWNER_NAME);
    }
}
