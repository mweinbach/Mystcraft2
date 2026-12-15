package cofh.thermal.innovation.entity;

import cofh.lib.util.Utils;
import cofh.thermal.innovation.item.RFGrappleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

import static cofh.thermal.innovation.init.TInoEntities.GRAPPLE_HOOK;

/**
 * The Fluxhook's hook.
 * <p>
 * Port (finished by the port): upstream Thermal Innovation 1.19's {@code GrappleHook} is a commented-out draft (shoot,
 * hook a block or a living entity, retract; a "rope" mode and an "auto" mode; owner/target pulled by their mass, from
 * width, height and knockback resistance) that was never registered. The port finishes it as a server-side entity:
 * <ul>
 *     <li>SHOOT: flies along the owner's look at the grapple's shoot speed; hooks the first living entity or block
 *     collider it meets, or retracts at the grapple's reach.</li>
 *     <li>HOOKED: in <em>Pull</em> mode (0) the owner is drawn to the hook at the pull speed, for up to
 *     {@link #PULL_MAX_DURATION} ticks, until within {@link #ARRIVE_DISTANCE} blocks or stopped by a wall; in
 *     <em>Tether</em> mode (1) the cable keeps its length, pulling the owner back only when taut (so the owner can hang
 *     and swing), and sneaking reels it in. A hooked entity and the owner are pulled towards each other in proportion to
 *     their masses (upstream's {@link #proportion}). Each tick of pulling or reeling costs the grapple's per-tick
 *     energy; fall distance is reset while the cable pulls.</li>
 *     <li>RETRACT: flies back to the owner and disappears. Using the grapple again, running out of energy, the hooked
 *     block breaking, the target dying, switching away from the grapple or leaving its reach retracts it.</li>
 * </ul>
 * The owner's motion is set on the server and sent like knockback ({@code hurtMarked}). Hooks are not saved.
 */
public class GrappleHook extends Projectile {

    public static final int PULL_MAX_DURATION = 80;
    public static final double ARRIVE_DISTANCE = 1.75D;
    public static final double MIN_LENGTH = 1.5D;

    protected static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> DATA_HOOKED_ENTITY = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> DATA_OFF_HAND = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.BOOLEAN);

    /** The hook each player has out, per side. */
    protected static final Map<Entity, GrappleHook> SERVER_HOOKS = new WeakHashMap<>();
    protected static final Map<Entity, GrappleHook> CLIENT_HOOKS = new WeakHashMap<>();

    @Nullable
    protected Player player;
    protected InteractionHand hand = InteractionHand.MAIN_HAND;
    protected HookState state = HookState.SHOOT;
    protected int stateAge;
    protected double length;
    protected double travelled;
    @Nullable
    protected BlockPos hookedBlock;
    @Nullable
    protected Entity hookedIn;
    protected Vec3 lastOwnerPos = Vec3.ZERO;
    protected int stuckTicks;

    public GrappleHook(EntityType<? extends GrappleHook> type, Level level) {

        super(type, level);
        noPhysics = true;
    }

    public GrappleHook(Level level, Player owner, InteractionHand hand, Vec3 velocity) {

        this(GRAPPLE_HOOK.get(), level);
        setOwner(owner);
        this.player = owner;
        this.hand = hand;
        entityData.set(DATA_OFF_HAND, hand == InteractionHand.OFF_HAND);
        Vec3 eye = owner.getEyePosition();
        setPos(eye.x, eye.y - 0.1D, eye.z);
        setDeltaMovement(velocity);
        updateRotation(velocity);
        yRotO = getYRot();
        xRotO = getXRot();
        lastOwnerPos = owner.position();
        track();
    }

    // region STATIC ACCESS
    /**
     * The hook {@code player} has out on this side, or null.
     */
    @Nullable
    public static GrappleHook getHook(Entity player) {

        Map<Entity, GrappleHook> hooks = player.level.isClientSide ? CLIENT_HOOKS : SERVER_HOOKS;
        GrappleHook hook = hooks.get(player);
        if (hook != null && hook.isRemoved()) {
            hooks.remove(player);
            return null;
        }
        return hook;
    }

    protected void track() {

        Entity owner = getOwnerEntity();
        if (owner != null) {
            (level.isClientSide ? CLIENT_HOOKS : SERVER_HOOKS).put(owner, this);
        }
    }

    @Override
    public void remove(RemovalReason reason) {

        Entity owner = getOwnerEntity();
        if (owner != null) {
            Map<Entity, GrappleHook> hooks = level.isClientSide ? CLIENT_HOOKS : SERVER_HOOKS;
            if (hooks.get(owner) == this) {
                hooks.remove(owner);
            }
        }
        super.remove(reason);
    }
    // endregion

    @Override
    protected void defineSynchedData() {

        entityData.define(DATA_STATE, HookState.SHOOT.ordinal());
        entityData.define(DATA_HOOKED_ENTITY, 0);
        entityData.define(DATA_OFF_HAND, false);
    }

    @Override
    public boolean isAttackable() {

        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {

        return distance < 4096.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {

    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {

    }

    @Nullable
    public Entity getOwnerEntity() {

        return player != null ? player : getOwner();
    }

    @Nullable
    public Player getPlayerOwner() {

        return getOwnerEntity() instanceof Player owner ? owner : null;
    }

    public InteractionHand getHand() {

        return level.isClientSide ? (entityData.get(DATA_OFF_HAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND) : hand;
    }

    public HookState getState() {

        return HookState.values()[Mth.clamp(entityData.get(DATA_STATE), 0, HookState.values().length - 1)];
    }

    public double getLength() {

        return length;
    }

    @Nullable
    public Entity getHookedEntity() {

        if (!level.isClientSide) {
            return hookedIn;
        }
        int id = entityData.get(DATA_HOOKED_ENTITY);
        return id > 0 ? level.getEntity(id - 1) : null;
    }

    protected void setState(HookState state) {

        this.state = state;
        this.stateAge = 0;
        this.stuckTicks = 0;
        entityData.set(DATA_STATE, state.ordinal());
        if (state == HookState.RETRACT) {
            hookedIn = null;
            hookedBlock = null;
            entityData.set(DATA_HOOKED_ENTITY, 0);
            noPhysics = true;
        }
    }

    /**
     * Sends the hook back to its owner (no-op if it is already on its way).
     */
    public void retract() {

        if (state != HookState.RETRACT) {
            setState(HookState.RETRACT);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
    }

    @Override
    public void tick() {

        super.tick();
        if (level.isClientSide) {
            clientTick();
            return;
        }
        Player owner = getPlayerOwner();
        if (owner == null || !owner.isAlive() || owner.level != level) {
            discard();
            return;
        }
        track();
        ItemStack stack = owner.getItemInHand(hand);
        if (!(stack.getItem() instanceof RFGrappleItem grapple)) {
            discard();
            return;
        }
        float reach = grapple.getReach(stack);
        if (state != HookState.RETRACT && position().distanceToSqr(owner.getEyePosition()) > reach * reach * 1.5625D) {
            retract();
        }
        ++stateAge;
        switch (state) {
            case SHOOT -> shootTick(owner, stack, grapple, reach);
            case HOOKED_BLOCK -> {
                if (hookedBlock == null || level.isEmptyBlock(hookedBlock)) {
                    retract();
                } else if (!pullTick(owner, null, stack, grapple)) {
                    retract();
                }
            }
            case HOOKED_ENTITY -> {
                if (hookedIn == null || !hookedIn.isAlive() || hookedIn.level != level || !canHitEntity(hookedIn)) {
                    retract();
                } else {
                    setPos(midPos(hookedIn));
                    if (!pullTick(owner, hookedIn, stack, grapple)) {
                        retract();
                    }
                }
            }
            case RETRACT -> {
                Vec3 disp = owner.getEyePosition().subtract(position());
                double speed = Math.max(1.0D, grapple.getShootSpeed(stack));
                if (disp.lengthSqr() <= speed * speed) {
                    grapple.onHookReturned(owner, stack);
                    discard();
                    return;
                }
                Vec3 velocity = disp.normalize().scale(speed);
                setDeltaMovement(velocity);
                updateRotation(velocity.reverse());
                setPos(position().add(velocity));
            }
        }
        lastOwnerPos = owner.position();
    }

    protected void clientTick() {

        track();
        if (getState() == HookState.SHOOT) {
            Vec3 velocity = getDeltaMovement();
            if (isInWater()) {
                for (int i = 0; i < 2; ++i) {
                    level.addParticle(ParticleTypes.BUBBLE, getX(), getY(), getZ(), -velocity.x * 0.1D, -velocity.y * 0.1D, -velocity.z * 0.1D);
                }
            }
        }
    }

    // region SHOOT
    protected void shootTick(Player owner, ItemStack stack, RFGrappleItem grapple, float reach) {

        Vec3 start = position();
        Vec3 velocity = getDeltaMovement();
        Vec3 end = start.add(velocity);
        BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, this, start, end, getBoundingBox().expandTowards(velocity).inflate(1.0D), this::canHitEntity);
        if (entityHit != null) {
            hookEntity(owner, entityHit.getEntity());
            return;
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            hookBlock(owner, blockHit);
            return;
        }
        setPos(end);
        travelled += velocity.length();
        if (travelled >= reach) {
            retract();
        }
    }

    protected void hookBlock(Player owner, BlockHitResult hit) {

        Vec3 loc = hit.getLocation();
        Vec3 back = getDeltaMovement().normalize().scale(0.05D);
        setPos(loc.x - back.x, loc.y - back.y, loc.z - back.z);
        setDeltaMovement(Vec3.ZERO);
        hookedBlock = hit.getBlockPos();
        length = Math.max(MIN_LENGTH, position().distanceTo(midPos(owner)));
        setState(HookState.HOOKED_BLOCK);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    protected void hookEntity(Player owner, Entity target) {

        hookedIn = target;
        entityData.set(DATA_HOOKED_ENTITY, target.getId() + 1);
        setPos(midPos(target));
        setDeltaMovement(Vec3.ZERO);
        length = Math.max(MIN_LENGTH, position().distanceTo(midPos(owner)));
        setState(HookState.HOOKED_ENTITY);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {

        Player owner = getPlayerOwner();
        return entity instanceof LivingEntity && entity != owner && !entity.isSpectator() && entity.isAlive() && entity.isPickable()
                && (owner == null || !owner.isPassengerOfSameVehicle(entity));
    }
    // endregion

    // region PULL
    /**
     * One tick of cable force.
     *
     * @return false to retract.
     */
    protected boolean pullTick(Player owner, @Nullable Entity target, ItemStack stack, RFGrappleItem grapple) {

        Vec3 toHook = position().subtract(midPos(owner));
        double dist = toHook.length();
        if (dist < 1.0E-4D) {
            return false;
        }
        Vec3 dir = toHook.scale(1.0D / dist);
        boolean creative = Utils.isCreativePlayer(owner);
        double speed = grapple.getPullSpeed(stack);

        if (grapple.getMode(stack) <= 0) {
            // PULL
            if (stateAge > PULL_MAX_DURATION || (target == null && dist <= ARRIVE_DISTANCE) || (target != null && dist <= ARRIVE_DISTANCE + target.getBbWidth())) {
                if (target == null) {
                    // Arrived: stop instead of flying past the hook.
                    owner.setDeltaMovement(owner.getDeltaMovement().scale(0.2D));
                    owner.hurtMarked = true;
                }
                return false;
            }
            if (stateAge > 5 && owner.position().distanceToSqr(lastOwnerPos) < 1.0E-4D && owner == player && owner.isAlive() && isOwnerTicking(owner)) {
                if (++stuckTicks > 10) {
                    return false;
                }
            }
            if (!grapple.useEnergyPerTick(stack, creative)) {
                return false;
            }
            if (target == null) {
                setMotion(owner, dir.scale(Math.min(speed, dist)));
            } else {
                double share = proportion(owner, target);
                setMotion(owner, dir.scale(speed * share));
                setMotion(target, dir.scale(-speed * (1.0D - share)));
            }
            return true;
        }
        // TETHER
        if (owner.isShiftKeyDown() && length > MIN_LENGTH) {
            if (!grapple.useEnergyPerTick(stack, creative)) {
                return false;
            }
            length = Math.max(MIN_LENGTH, length - speed * 0.5D);
        }
        if (dist > length) {
            double excess = dist - length;
            if (target == null) {
                // The server does not know a player's own velocity; use how far it moved last tick.
                Vec3 velocity = owner.position().subtract(lastOwnerPos);
                double away = velocity.dot(dir);
                Vec3 tangential = away < 0 ? velocity.subtract(dir.scale(away)) : velocity;
                setMotion(owner, tangential.add(dir.scale(Math.min(speed, excess * 0.5D))));
            } else {
                double share = proportion(owner, target);
                Vec3 force = dir.scale(Math.min(speed, excess * 0.5D));
                setMotion(owner, owner.getDeltaMovement().add(force.scale(share)));
                setMotion(target, target.getDeltaMovement().subtract(force.scale(1.0D - share)));
            }
        }
        return true;
    }

    /**
     * Fake players and players not in the level do not move; only real players can be "stuck".
     */
    protected boolean isOwnerTicking(Player owner) {

        return level.players().contains(owner);
    }

    protected static void setMotion(Entity entity, Vec3 motion) {

        entity.setDeltaMovement(motion);
        entity.hurtMarked = true;
        entity.hasImpulse = true;
        if (motion.y > -0.5D) {
            entity.resetFallDistance();
        }
    }
    // endregion

    // region HELPERS
    protected void updateRotation(Vec3 velocity) {

        double horizontal = velocity.horizontalDistance();
        setYRot((float) (Mth.atan2(velocity.x, velocity.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(velocity.y, horizontal) * Mth.RAD_TO_DEG));
    }

    public static Vec3 midPos(Entity entity) {

        return entity.position().add(0, entity.getBbHeight() * 0.5F, 0);
    }

    /**
     * Upstream's mass split: the share of the pull the owner takes (1 = only the owner moves).
     */
    public static double proportion(Entity owner, Entity target) {

        double v1 = volume(owner);
        double v2 = volume(target);
        double m1 = v1 / (1.0D - knockbackResistance(owner));
        double m2 = v2 / (1.0D - knockbackResistance(target));
        if (Double.isInfinite(m1)) {
            if (Double.isInfinite(m2)) {
                return v2 / (v1 + v2);
            }
            return 0.0D;
        } else if (Double.isInfinite(m2)) {
            return 1.0D;
        }
        return m2 / (m1 + m2);
    }

    protected static double knockbackResistance(Entity entity) {

        return entity instanceof LivingEntity living ? Mth.clamp(living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0D, 1.0D) : 0.0D;
    }

    public static double volume(Entity entity) {

        float width = entity.getBbWidth();
        return entity.getBbHeight() * width * width;
    }

    @Override
    public AABB getBoundingBoxForCulling() {

        Entity owner = getOwnerEntity();
        return owner == null ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().minmax(owner.getBoundingBox());
    }
    // endregion

    public enum HookState {
        SHOOT,
        HOOKED_ENTITY,
        HOOKED_BLOCK,
        RETRACT
    }

}
