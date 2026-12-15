package cofh.thermalexpansion.block.plate;

import cofh.core.network.packet.client.TileStatePacket;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.client.model.ModelData;
import cofh.lib.client.model.ModelProperty;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateBase}: a plate lies flat against one face of its block space (its
 * alignment, the {@code facing} block state property: DOWN is a floor plate) and points in one of six directions
 * given in the plate's own frame, as if it were a floor plate (0 down, 1 up / "into the room", 2-5 north, south,
 * west, east; 7 is the round, direction-less top of the powered plates). {@link #getVector} turns the plate's
 * direction into world offsets exactly as 1.7.10 did, so a wall or ceiling plate works like a rotated floor plate.
 * <p>
 * The Plate Frame itself is inert. Built on modern Thermal's augmentable block entity for security (secured plates
 * only react to their owner, friends, and items those players threw, as 1.7.10's "filterSecure"), redstone control
 * where 1.7.10 had it, energy and screens.
 */
public class TilePlateBase extends AugmentableBlockEntity implements ITickableTile.IServerTickable {

    public static final ModelProperty<Integer> DIRECTION = new ModelProperty<>();
    public static final ModelProperty<Integer> ALIGNMENT = new ModelProperty<>();

    public static boolean enableSecurity = true;

    protected byte direction = 2;
    protected boolean filterSecure;

    public TilePlateBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {

        super(type, pos, state);
        initHandlers();
        updateAugmentState();
    }

    public BlockPlate.Type getPlateType() {

        return getBlockState().getBlock() instanceof BlockPlate plate ? plate.type : BlockPlate.Type.FRAME;
    }

    public int getAlignment() {

        BlockState state = getBlockState();
        return state.hasProperty(BlockPlate.FACING) ? state.getValue(BlockPlate.FACING).get3DDataValue() : 0;
    }

    public int getFacing() {

        return direction;
    }

    public boolean canRotate() {

        return true;
    }

    /** 1.7.10 {@code setFacing}: the GUI's plate icon cycles the direction. */
    public boolean setFacing(int facing) {

        if (canRotate() && facing != direction && facing >= 0 && facing < 6) {
            rotated();
            direction = (byte) facing;
            onDirectionChanged();
            return true;
        }
        return false;
    }

    /** Called before the direction changes (1.7.10 {@code rotated}: plates remove what they projected). */
    protected void rotated() {

    }

    protected void onDirectionChanged() {

        setChanged();
        if (level != null && !level.isClientSide) {
            TileStatePacket.sendToClient(this);
        }
    }

    /** 1.7.10 {@code setAlignment}: the direction from where the placing player clicked (hit relative to the centre). */
    public void setDirectionFromHit(double hitX, double hitY, double hitZ) {

        int side = getAlignment();
        double x = 0, y = 0;
        switch (side >> 1) {
            case 0 -> {
                x = hitX;
                y = hitZ;
            }
            case 1 -> {
                x = hitX;
                y = hitY;
            }
            case 2 -> {
                x = hitY;
                y = hitZ;
            }
        }
        double degreeCenter = 0.32 / 2;
        if (x * x + y * y < degreeCenter * degreeCenter) {
            direction = 1;
        } else {
            int a = (int) ((Math.atan2(x, y) + Math.PI) * 4 / Math.PI);
            a = ++a & 7;
            direction = switch (a >> 1) {
                case 1 -> 4;
                case 2 -> 3;
                case 3 -> 5;
                default -> 2;
            };
        }
        if (!canRotate()) {
            direction = 7;
        }
        setChanged();
    }

    // region HELPERS (1.7.10 TilePlateBase#getVector, fixVector, fixPosition)
    protected int[] getVector(int distance) {

        int x = 0, y = 0, z = 0;
        if ((direction & 1) == 0) {
            distance = -distance;
        }
        switch (direction >> 1) {
            case 0, 3 -> y = distance;
            case 1 -> z = distance;
            case 2 -> x = distance;
        }
        return fixVector(getAlignment(), x, y, z);
    }

    protected double[] getVector(double x, double y, double z) {

        double t;
        switch (direction) {
            case 0 -> {
                y = -x;
                x = 0;
                z = 0;
            }
            case 1 -> {
                y = x;
                x = 0;
                z = 0;
            }
            case 2 -> {
                x = -x;
                z = -z;
                t = x;
                x = z;
                z = t;
            }
            case 3 -> {
                t = x;
                x = z;
                z = t;
            }
            case 4 -> {
                x = -x;
                z = -z;
            }
            default -> {
            }
        }
        return fixVector(getAlignment(), x, y, z);
    }

    public static int[] fixVector(int alignment, int x, int y, int z) {

        double[] d = fixVector(alignment, (double) x, y, z);
        return new int[]{(int) Math.round(d[0]), (int) Math.round(d[1]), (int) Math.round(d[2])};
    }

    public static double[] fixVector(int alignment, double x, double y, double z) {

        double[] a = {x, y, z};
        double t;
        switch (alignment) {
            case 1 -> a[1] = -a[1];
            case 2 -> {
                a[1] = -a[1];
                t = a[2];
                a[2] = -a[1];
                a[1] = t;
            }
            case 3 -> {
                t = a[2];
                a[2] = -a[1];
                a[1] = t;
            }
            case 4 -> {
                a[1] = -a[1];
                t = a[0];
                a[0] = -a[1];
                a[1] = t;
            }
            case 5 -> {
                t = a[0];
                a[0] = -a[1];
                a[1] = t;
            }
            default -> {
            }
        }
        return a;
    }

    /** A point in the plate's own frame (floor plate, 0-1) to block-local coordinates. */
    public static double[] fixPosition(int alignment, double x, double y, double z) {

        double[] a = {x, y, z};
        double t;
        switch (alignment) {
            case 1 -> a[1] = 1 - a[1];
            case 2 -> {
                a[1] = 1 - a[1];
                t = a[2];
                a[2] = 1 - a[1];
                a[1] = t;
            }
            case 3 -> {
                t = a[2];
                a[2] = 1 - a[1];
                a[1] = t;
            }
            case 4 -> {
                a[1] = 1 - a[1];
                t = a[0];
                a[0] = 1 - a[1];
                a[1] = t;
            }
            case 5 -> {
                t = a[0];
                a[0] = 1 - a[1];
                a[1] = t;
            }
            default -> {
            }
        }
        return a;
    }

    /** 1.7.10 {@code BlockPlate#getCollisionBlockBounds}: the inset box (2/16 deep, or a full block for the powered plates) that triggers the plate. */
    public AABB getTriggerBounds() {

        double a = 1 / 16D, b = 15 / 16D, o = (direction == 7 ? 16 : 2) / 16D;
        AABB box = switch (getAlignment()) {
            case 1 -> new AABB(a, 1 - o, a, b, 1, b);
            case 2 -> new AABB(a, a, 0, b, b, o);
            case 3 -> new AABB(a, a, 1 - o, b, b, 1);
            case 4 -> new AABB(0, a, a, o, b, b);
            case 5 -> new AABB(1 - o, a, a, 1, b, b);
            default -> new AABB(a, 0, a, b, o, b);
        };
        return box.move(worldPosition);
    }

    public List<Entity> getEntitiesOnPlate() {

        return level == null ? List.of() : level.getEntities((Entity) null, getTriggerBounds(), Entity::isAlive);
    }

    /**
     * 1.7.10 "filterSecure": a secured plate only reacts to players who may use it and to items thrown by such
     * players; anything else is ignored.
     */
    protected boolean passesSecurity(Entity entity) {

        if (!filterSecure || !hasSecurity() || getAccess().isPublic()) {
            return true;
        }
        if (entity instanceof Player player) {
            return canAccess(player);
        }
        if (entity instanceof ItemEntity item && item.getThrower() != null && level != null) {
            UUID thrower = item.getThrower();
            if (thrower.equals(getOwner().getId())) {
                return true;
            }
            Player player = level.getPlayerByUUID(thrower);
            return player != null && canAccess(player);
        }
        return false;
    }
    // endregion

    /** Called when an entity touches the plate (from the block's entityInside, on both sides). */
    public void onEntityCollided(Entity entity) {

    }

    @Override
    public void tickServer() {

    }

    /** Called when the plate is broken or replaced (1.7.10 {@code blockBroken}). */
    public void blockBroken() {

    }

    @Override
    public void onReplaced(BlockState state, net.minecraft.world.level.Level worldIn, BlockPos pos, BlockState newState) {

        blockBroken();
        super.onReplaced(state, worldIn, pos, newState);
    }

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return false;
    }

    @Override
    public boolean canOpenGui() {

        return getPlateType() != BlockPlate.Type.FRAME;
    }

    // region GUI
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerPlate(i, level, worldPosition, inventory, player);
    }

    /** A screen action (sent through the plate menu, with the player's access checked). */
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        if (action == ContainerPlate.ACTION_FACING) {
            setFacing(buffer.readByte());
        } else if (action == ContainerPlate.ACTION_FILTER) {
            filterSecure = buffer.readBoolean();
            setChanged();
        }
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeByte(direction);
        buffer.writeBoolean(filterSecure);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        direction = buffer.readByte();
        filterSecure = buffer.readBoolean();
    }

    /** 1.7.10 "filterSecure" (a TODO there; the port's screens have a toggle for it). */
    public boolean isFilterSecure() {

        return filterSecure;
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeByte(direction);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        direction = buffer.readByte();
    }
    // endregion

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder().with(DIRECTION, (int) direction).with(ALIGNMENT, getAlignment()).build();
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        direction = nbt.contains("Dir") ? nbt.getByte("Dir") : direction;
        filterSecure = nbt.contains("SecureFilter") ? nbt.getBoolean("SecureFilter") : filterSecure;
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte("Dir", direction);
        nbt.putBoolean("SecureFilter", filterSecure);
    }
    // endregion

    public static Direction alignmentOf(int alignment) {

        return Direction.from3DDataValue(alignment);
    }

}
