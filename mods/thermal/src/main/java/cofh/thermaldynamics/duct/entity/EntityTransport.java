package cofh.thermaldynamics.duct.entity;

import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.multiblock.Route;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The invisible vehicle a traveller rides through Viaducts. The server moves it from duct to duct along a route
 * (half a duct per tick at the directory's speed) and drops the rider out of the destination's forced side; the
 * client follows the synced position and predicts the next duct. Ported from Thermal Dynamics 1.12.
 * <p>
 * As in 1.12 the rider is shrunk to 0.25 blocks with a 0.35 eye height while it rides ({@code ViaductRiderMixin});
 * 1.12 then viewed from a separate camera entity at the duct centre, while here {@link #positionRider} puts the
 * rider's eyes at the duct centre, which gives the same view.
 */
public class EntityTransport extends Entity {

    private static final EntityDataAccessor<Byte> DIRECTIONS = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PROGRESS = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<BlockPos> POS = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Byte> STEP = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PAUSE = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);

    public static final int DUCT_LENGTH = 100;
    public static final int DUCT_LENGTH2 = 50;

    /** 1.12's {@code DEFAULT_WIDTH}/{@code DEFAULT_HEIGHT} and rider eye height, applied by {@code ViaductRiderMixin}. */
    public static final float DEFAULT_WIDTH = 0.25F;
    public static final float DEFAULT_HEIGHT = 0.25F;
    public static final float RIDER_EYE_HEIGHT = 0.35F;
    public static final EntityDimensions RIDER_DIMENSIONS = EntityDimensions.fixed(DEFAULT_WIDTH, DEFAULT_HEIGHT);

    public int progress = 0;
    public byte direction = 7;
    public byte oldDirection;
    public byte step = 1;
    public boolean reRoute = false;
    public byte pause = 0;

    public float originalWidth = 0;
    public float originalHeight = 0;
    public float originalEyeHeight = 0;
    @Nullable
    public Entity rider = null;

    Route myPath;
    @Nullable
    BlockPos pos;

    /**
     * The leg after a dimensional link: the far Linking Viaduct and the route from it. Set when the destination is in
     * another dimension; the traveller charges at the near Linking Viaduct, then {@link #teleport()}s.
     */
    @Nullable
    ResourceKey<Level> remoteLevel;
    @Nullable
    BlockPos remotePos;
    @Nullable
    Route remotePath;
    boolean teleportPending;

    boolean initSound;
    private boolean dataDirty;

    public EntityTransport(EntityType<? extends EntityTransport> type, Level world) {

        super(type, world);
        step = 0;
        noPhysics = true;
    }

    public EntityTransport(DuctUnitTransportBase origin, Route route, byte startDirection, byte step) {

        this(TransportHandler.TRANSPORT, origin.world());

        this.step = step;
        pos = origin.pos().immutable();
        myPath = route;

        this.direction = route.getNextDirection();
        this.oldDirection = startDirection;

        setPosition(0);
    }

    @Nullable
    public BlockPos getDuctPos() {

        return pos;
    }

    @Nullable
    public Route getPath() {

        return myPath;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {

        return true;
    }

    /**
     * Spawns the vehicle and seats the passenger.
     */
    public void start(Entity passenger) {

        level.addFreshEntity(this);
        passenger.startRiding(this, true);
        if (rider == null) {
            loadRider(passenger);
        }
        positionRider(passenger);
    }

    /** The second leg of a trip through a dimensional link (see {@link DuctUnitTransport#sendEntityToDest}). */
    public void setRemoteLeg(ResourceKey<Level> level, BlockPos pos, Route path) {

        this.remoteLevel = level;
        this.remotePos = pos.immutable();
        this.remotePath = path;
    }

    public boolean hasRemoteLeg() {

        return remoteLevel != null && remotePos != null && remotePath != null;
    }

    /**
     * Records the rider's own size before it is shrunk (1.12 kept it to restore on dismount; here it sizes creatures
     * in the renderer and the drop point below a duct), then shrinks it.
     */
    @Override
    protected void addPassenger(Entity passenger) {

        if (rider == null) {
            loadRider(passenger);
        }
        super.addPassenger(passenger);
        passenger.refreshDimensions();
    }

    /** The rider has already left: recomputing its size restores the vanilla one. */
    @Override
    protected void removePassenger(Entity passenger) {

        super.removePassenger(passenger);
        passenger.refreshDimensions();
        if (passenger == rider) {
            rider = null;
        }
    }

    public void loadRider(Entity passenger) {

        this.rider = passenger;
        this.originalWidth = passenger.getBbWidth();
        this.originalHeight = passenger.getBbHeight();
        this.originalEyeHeight = passenger.getEyeHeight();
    }

    @Override
    public boolean isInvisible() {

        return true;
    }

    @Override
    public void tick() {

        if (!level.isClientSide || rider != null) {
            if (!isVehicle() || getPassengers().get(0).isRemoved()) {
                discard();
                return;
            }
        } else if (!isVehicle()) {
            return;
        }
        if (rider == null) {
            Entity passenger = getPassengers().get(0);
            if (!(passenger instanceof LivingEntity)) {
                passenger.stopRiding();
                discard();
                return;
            }
            loadRider(passenger);
        }
        boolean wasPause = pause > 0;

        if (level.isClientSide) {
            if (!initSound) {
                initSound = true;
                TransportHandler.clientStart.accept(this);
            }
            if (dataDirty) {
                dataDirty = false;
                loadDataParameters();
            }
        }
        if (direction == 7 || pos == null) {
            return;
        }
        BlockEntity tile = level.getBlockEntity(pos);
        DuctUnitTransportBase homeTile = IDuctHolder.getTokenFromTile(tile, DuctToken.TRANSPORT);

        if (homeTile == null) {
            if (level.isClientSide) {
                pos = null;
            } else {
                dropPassenger();
            }
            return;
        }
        if (pause > 0) {
            pause--;
            if (!level.isClientSide) {
                if (pause == 0 && teleportPending) {
                    teleport();
                    return;
                }
                updateDataParameters();
            } else {
                setPosition(0);

                if (isLocalPlayer(getFirstPassenger())) {
                    Player player = (Player) getFirstPassenger();
                    player.displayClientMessage(pause == 0 ? Component.empty() : Component.literal("Charging - " + (DuctUnitTransportLinking.CHARGE_TIME - pause) + " / " + DuctUnitTransportLinking.CHARGE_TIME), true);
                }
                for (int i = 0; i < 10; i++) {
                    level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, random.nextGaussian() * 0.5, random.nextGaussian() * 0.5, random.nextGaussian() * 0.5);
                }
            }
            return;
        }
        if (!level.isClientSide) {
            homeTile.advanceEntity(this);
            if (isRemoved()) {
                return;
            }
            updateDataParameters();
        } else {
            if (wasPause && isLocalPlayer(getFirstPassenger())) {
                ((Player) getFirstPassenger()).displayClientMessage(Component.empty(), true);
            }
            homeTile.advanceEntityClient(this);
        }
        setPosition(0);

        if (isVehicle() && !getPassengers().get(0).isRemoved()) {
            positionRider(getPassengers().get(0));
        }
    }

    private static boolean isLocalPlayer(@Nullable Entity entity) {

        return entity instanceof Player player && player.isLocalPlayer();
    }

    /**
     * Puts the rider's eyes at the duct centre, where 1.12 placed the camera.
     */
    @Override
    public void positionRider(Entity passenger) {

        if (hasPassenger(passenger)) {
            passenger.setPos(getX(), getY() - passenger.getEyeHeight(), getZ());
        }
    }

    public boolean trySimpleAdvance() {

        if (pos == null || direction < 0 || direction >= 6) {
            pos = null;
            return false;
        }
        BlockPos p = pos.relative(Direction.from3DDataValue(direction));

        BlockEntity tileEntity = level.getBlockEntity(p);
        DuctUnitTransportBase transportBase = IDuctHolder.getTokenFromTile(tileEntity, DuctToken.TRANSPORT);

        if (transportBase == null) {
            pos = null;
            return false;
        }
        // Client ducts keep only their synced look, not their connections.
        boolean connected = level.isClientSide ? transportBase.parent.getVisualConnectionType(direction ^ 1).renderDuct() : transportBase.ductCache[direction ^ 1] != null;
        if (!connected) {
            pos = null;
            return false;
        }
        pos = p;
        oldDirection = direction;
        progress %= DUCT_LENGTH;
        return true;
    }

    /**
     * Moves the vehicle to the centre of its duct. 1.12 placed it there too ("a stopgap to prevent camera jerk"), but
     * also reset the previous position each tick; here vanilla's previous position stays, so the camera glides from
     * duct to duct instead of jumping.
     */
    public void setPosition(double frame) {

        if (pos == null) {
            return;
        }
        Vec3 newPos = getPos(frame);
        setPos(newPos.x, newPos.y, newPos.z);
        setDeltaMovement(Vec3.ZERO);
    }

    public Vec3 getPos(double framePos) {

        return new Vec3(0.5D + pos.getX(), 0.5D + pos.getY(), 0.5D + pos.getZ());
    }

    public void dropPassenger() {

        if (level.isClientSide) {
            return;
        }
        Entity rider = this.rider != null ? this.rider : getFirstPassenger();
        if (rider == null) {
            discard();
            return;
        }
        rider.stopRiding();

        if (direction >= 0 && direction < 6 && pos != null) {
            Vec3i vec = Direction.from3DDataValue(direction).getNormal();
            double x = pos.getX() + vec.getX() + 0.5;
            double y = pos.getY() + vec.getY();
            double z = pos.getZ() + vec.getZ() + 0.5;

            if (direction == 0) {
                y = Math.floor(pos.getY() - originalHeight);
            }
            float yaw = switch (direction) {
                case 2 -> 180;
                case 3 -> 0;
                case 4 -> 90;
                case 5 -> 270;
                default -> rider.getYRot();
            };
            float pitch = 0;
            if (rider instanceof ServerPlayer player) {
                player.connection.teleport(x, y, z, yaw, pitch);
            } else if (rider instanceof Player) {
                rider.moveTo(x, y, z, yaw, pitch);
            } else {
                rider.moveTo(x, y, z, rider.getYRot(), rider.getXRot());
            }
        }
        discard();
    }

    public void advanceTile(DuctUnitTransportBase homeTile) {

        if (homeTile.ductCache[direction] != null) {
            DuctUnitTransportBase newHome = (DuctUnitTransportBase) homeTile.getPhysicalConnectedSide(direction);
            if (newHome != null && newHome.ductCache[direction ^ 1] != null) {
                pos = newHome.pos().immutable();

                if (myPath.hasNextDirection()) {
                    oldDirection = direction;
                    direction = myPath.getNextDirection();
                } else {
                    reRoute = true;
                }
            } else {
                reRoute = true;
            }
        } else if (homeTile.parent.getConnectionType(direction) == ConnectionType.FORCED) {
            dropPassenger();
        } else {
            bouncePassenger(homeTile);
        }
    }

    public void bouncePassenger(DuctUnitTransportBase homeTile) {

        if (homeTile.getGrid() == null) {
            return;
        }
        myPath = homeTile.getRoute(this, direction, step);

        if (myPath == null) {
            dropPassenger();
        } else {
            oldDirection = direction;
            direction = myPath.getNextDirection();
            reRoute = false;
        }
    }

    /**
     * Crosses a dimensional link: moves the vehicle and its rider to the far Linking Viaduct, keeping the rider seated,
     * and continues along the far route. 1.12 wrote this as {@code teleport(DuctUnitTransport)} but never called it;
     * the 1.19.2 version recreates the vehicle in the other level as {@code /tp} does for entities, and moves players
     * with {@link ServerPlayer#teleportTo}.
     */
    public void teleport() {

        teleportPending = false;
        if (!(level instanceof ServerLevel serverLevel) || isRemoved() || !hasRemoteLeg()) {
            return;
        }
        Entity rider = this.rider != null ? this.rider : getFirstPassenger();
        ServerLevel destination = serverLevel.getServer().getLevel(remoteLevel);
        DuctUnitTransportLinking far = destination == null ? null : IDuctHolder.getTokenFromTile(destination.getBlockEntity(remotePos), DuctToken.TRANSPORT) instanceof DuctUnitTransportLinking linking ? linking : null;
        BlockEntity near = pos == null ? null : level.getBlockEntity(pos);
        boolean linked = far != null && near != null && IDuctHolder.getTokenFromTile(near, DuctToken.TRANSPORT) instanceof DuctUnitTransportLinking nearLinking && nearLinking.getDimensionalLink(false) == far;
        // A mock player (GameTests) cannot be moved to another level.
        if (rider == null || !linked || (rider instanceof Player && !(rider instanceof ServerPlayer))) {
            dropPassenger();
            return;
        }
        Route path = remotePath;
        double x = remotePos.getX() + 0.5, y = remotePos.getY() + 0.5, z = remotePos.getZ() + 0.5;

        rider.stopRiding();
        EntityTransport moved = TransportHandler.TRANSPORT.create(destination);
        if (moved == null) {
            discard();
            return;
        }
        moved.restoreFrom(this);
        moved.pos = remotePos;
        moved.myPath = path;
        moved.remoteLevel = null;
        moved.remotePos = null;
        moved.remotePath = null;
        moved.teleportPending = false;
        moved.reRoute = false;
        moved.progress = DUCT_LENGTH2;
        moved.pause = 0;
        moved.oldDirection = direction;
        if (path.hasNextDirection()) {
            moved.direction = path.getNextDirection();
        } else {
            moved.reRoute = true;
        }
        moved.moveTo(x, y, z, getYRot(), getXRot());
        destination.addDuringTeleport(moved);
        remove(RemovalReason.CHANGED_DIMENSION);

        destination.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(remotePos), 3, remotePos);

        Entity movedRider;
        if (rider instanceof ServerPlayer player) {
            player.teleportTo(destination, x, y - player.getEyeHeight(), z, player.getYRot(), player.getXRot());
            movedRider = player;
        } else {
            movedRider = rider.getType().create(destination);
            if (movedRider == null) {
                moved.discard();
                return;
            }
            movedRider.restoreFrom(rider);
            movedRider.moveTo(x, y - rider.getEyeHeight(), z, rider.getYRot(), rider.getXRot());
            destination.addDuringTeleport(movedRider);
            rider.remove(RemovalReason.CHANGED_DIMENSION);
        }
        moved.rider = null;
        movedRider.startRiding(moved, true);
        // Keep the rider's own size from before the trip, not the shrunk one it had while riding.
        moved.originalWidth = originalWidth;
        moved.originalHeight = originalHeight;
        moved.originalEyeHeight = originalEyeHeight;
        moved.updateDataParameters();
    }

    // region DATA
    @Override
    protected void defineSynchedData() {

        this.entityData.define(DIRECTIONS, (byte) 0);
        this.entityData.define(PROGRESS, (byte) 0);
        this.entityData.define(POS, BlockPos.ZERO);
        this.entityData.define(STEP, (byte) 1);
        this.entityData.define(PAUSE, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {

        super.onSyncedDataUpdated(key);
        dataDirty = true;
    }

    public void updateDataParameters() {

        if (pos == null) {
            return;
        }
        byte dir = (byte) ((direction & 7) | (oldDirection << 3));
        this.entityData.set(DIRECTIONS, dir);
        this.entityData.set(PROGRESS, (byte) progress);
        this.entityData.set(POS, pos);
        this.entityData.set(STEP, step);
        this.entityData.set(PAUSE, pause);
    }

    public void loadDataParameters() {

        byte b = this.entityData.get(DIRECTIONS);
        direction = (byte) (b & 7);
        oldDirection = (byte) (b >> 3);
        progress = this.entityData.get(PROGRESS);
        pos = this.entityData.get(POS);
        step = this.entityData.get(STEP);
        pause = this.entityData.get(PAUSE);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {

        if (tag.contains("route", Tag.TAG_BYTE_ARRAY)) {
            myPath = new Route(tag.getByteArray("route"));
        }
        pos = new BlockPos(tag.getInt("posx"), tag.getInt("posy"), tag.getInt("posz"));

        progress = tag.getByte("progress");
        direction = tag.getByte("direction");
        oldDirection = tag.getByte("oldDirection");
        step = tag.getByte("step");
        reRoute = tag.getBoolean("reRoute");

        if (tag.contains("remoteDim", Tag.TAG_STRING) && tag.contains("remotePath", Tag.TAG_BYTE_ARRAY)) {
            remoteLevel = ResourceKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(tag.getString("remoteDim")));
            remotePos = new BlockPos(tag.getInt("remotex"), tag.getInt("remotey"), tag.getInt("remotez"));
            remotePath = new Route(tag.getByteArray("remotePath"));
            teleportPending = tag.getBoolean("teleportPending");
        }
        pause = tag.getByte("pause");

        originalWidth = tag.getFloat("originalWidth");
        originalHeight = tag.getFloat("originalHeight");
        originalEyeHeight = tag.getFloat("originalEyeHeight");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {

        if (myPath != null) {
            tag.putByteArray("route", myPath.toByteArray());
        }
        if (pos != null) {
            tag.putInt("posx", pos.getX());
            tag.putInt("posy", pos.getY());
            tag.putInt("posz", pos.getZ());
        }
        tag.putByte("progress", (byte) progress);
        tag.putByte("direction", direction);
        tag.putByte("oldDirection", oldDirection);
        tag.putByte("step", step);
        tag.putBoolean("reRoute", reRoute);

        if (hasRemoteLeg()) {
            tag.putString("remoteDim", remoteLevel.location().toString());
            tag.putInt("remotex", remotePos.getX());
            tag.putInt("remotey", remotePos.getY());
            tag.putInt("remotez", remotePos.getZ());
            tag.putByteArray("remotePath", remotePath.toByteArray());
            tag.putBoolean("teleportPending", teleportPending);
        }
        tag.putByte("pause", pause);

        tag.putFloat("originalWidth", originalWidth);
        tag.putFloat("originalHeight", originalHeight);
        tag.putFloat("originalEyeHeight", originalEyeHeight);
    }

    @Override
    public Packet<?> getAddEntityPacket() {

        return new ClientboundAddEntityPacket(this);
    }
    // endregion

    // region MOVEMENT
    @Override
    public boolean isPickable() {

        return false;
    }

    @Override
    public boolean isPushable() {

        return false;
    }

    @Override
    public boolean isPushedByFluid() {

        return false;
    }

    @Override
    public void push(double x, double y, double z) {

    }

    @Override
    public void move(MoverType type, Vec3 movement) {

        setPosition(0);
    }

    /**
     * The client computes its own position from the synced duct position, as in 1.12.
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {

    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {

        return distance < 4096;
    }

    @Override
    protected MovementEmission getMovementEmission() {

        return MovementEmission.NONE;
    }

    @Override
    public boolean canChangeDimensions() {

        return false;
    }
    // endregion

}
