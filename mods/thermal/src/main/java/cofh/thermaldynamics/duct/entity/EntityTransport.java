package cofh.thermaldynamics.duct.entity;

import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.multiblock.Route;
import net.minecraft.core.BlockPos;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
 * 1.12 shrank the rider to 0.25 blocks with a 0.35 eye height so the camera sat in the duct; on 1.19 the rider keeps
 * its size and {@link #positionRider} puts its eyes at the duct centre instead.
 */
public class EntityTransport extends Entity {

    private static final EntityDataAccessor<Byte> DIRECTIONS = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PROGRESS = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<BlockPos> POS = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Byte> STEP = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PAUSE = SynchedEntityData.defineId(EntityTransport.class, EntityDataSerializers.BYTE);

    public static final int DUCT_LENGTH = 100;
    public static final int DUCT_LENGTH2 = 50;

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
        loadRider(passenger);
    }

    @Override
    protected void addPassenger(Entity passenger) {

        super.addPassenger(passenger);

        if (rider == null && passenger instanceof Player) {
            loadRider(passenger);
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
