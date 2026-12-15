package cofh.thermalexpansion.entity.projectile;

import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.item.ItemMorb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Thermal Expansion 1.12's {@code EntityMorb}: a thrown Morb. Empty, it captures the mob it hits (a valid mob the
 * thrower may affect) and drops as a filled Morb, or drops back empty on a miss. Filled, it releases its mob where it
 * hits and, unless thrown in creative mode or holding a generic mob, drops its Morb back (always for the Reusable
 * Morb, 25% of the time for the Standard one).
 */
public class EntityMorb extends ThrowableItemProjectile {

    protected static final ItemStack BLOCK_CHECK = new ItemStack(Items.STONE);

    protected boolean drop = true;
    protected byte type = 0;
    protected CompoundTag entityData = new CompoundTag();

    public EntityMorb(EntityType<? extends EntityMorb> entityType, Level level) {

        super(entityType, level);
    }

    public EntityMorb(Level level, LivingEntity thrower, byte type, @Nullable CompoundTag entityData) {

        super(TEDevices.MORB_ENTITY.get(), thrower, level);
        init(type, entityData);
        if (thrower instanceof Player player && player.getAbilities().instabuild) {
            drop = false;
        }
    }

    public EntityMorb(Level level, double x, double y, double z, byte type, @Nullable CompoundTag entityData) {

        super(TEDevices.MORB_ENTITY.get(), x, y, z, level);
        init(type, entityData);
    }

    private void init(byte type, @Nullable CompoundTag entityData) {

        this.type = type;
        this.entityData = entityData == null ? new CompoundTag() : entityData;
        if (this.entityData.getBoolean(ItemMorb.GENERIC)) {
            drop = false;
        }
        ItemStack stack = new ItemStack(morbItem());
        if (this.entityData.contains("id")) {
            stack.setTag(this.entityData.copy());
        }
        setItem(stack);
    }

    protected ItemMorb morbItem() {

        return ((ItemMorb) TEDevices.MORB.get()).ofType(type);
    }

    public int getMorbType() {

        return type;
    }

    public CompoundTag getCapturedData() {

        return entityData;
    }

    @Override
    protected Item getDefaultItem() {

        return TEDevices.MORB.get();
    }

    /** Resolves an impact now (dispensers and tests). */
    public void impact(HitResult result) {

        onHit(result);
    }

    @Override
    protected void onHit(HitResult result) {

        super.onHit(result);
        if (level.isClientSide || isRemoved()) {
            return;
        }
        if (entityData == null || !entityData.contains("id")) {
            attemptCapture(result);
        } else {
            attemptRelease(result);
        }
    }

    protected boolean noAccess(BlockPos pos, @Nullable Direction side) {

        return side != null && getOwner() instanceof Player player && !player.mayUseItemAt(pos, side, BLOCK_CHECK);
    }

    protected void attemptCapture(HitResult result) {

        BlockPos pos = new BlockPos(result.getLocation());
        Direction side = result instanceof BlockHitResult blockHit ? blockHit.getDirection() : null;
        Entity hit = result instanceof EntityHitResult entityHit ? entityHit.getEntity() : null;
        if (hit == null || !ItemMorb.isValidMob(hit) || noAccess(pos, side)) {
            dropMorb(ItemMorb.getMorb(morbItem(), null), pos);
            discard();
            return;
        }
        CompoundTag tag = ItemMorb.serializeEntity(hit);
        ((ServerLevel) level).sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 2, 0, 0, 0, 0.0);
        dropMorb(ItemMorb.getMorb(morbItem(), tag), pos);
        hit.discard();
        discard();
    }

    protected void attemptRelease(HitResult result) {

        BlockPos pos = new BlockPos(result.getLocation());
        Direction side = result instanceof BlockHitResult blockHit ? blockHit.getDirection() : null;
        if (result instanceof EntityHitResult entityHit) {
            pos = entityHit.getEntity().blockPosition().above();
            entityHit.getEntity().hurt(net.minecraft.world.damagesource.DamageSource.thrown(this, getOwner()), 0.0F);
        }
        if (noAccess(pos, side)) {
            dropMorb(ItemMorb.getMorb(morbItem(), entityData), pos);
            discard();
            return;
        }
        Vec3 hitVec = result.getLocation();
        double x = hitVec.x;
        double y = hitVec.y;
        double z = hitVec.z;
        if (side != null) {
            x += side.getStepX();
            z += side.getStepZ();
        }
        Entity released = spawnCreature((ServerLevel) level, entityData, x, y, z);
        if (type == ItemMorb.TYPE_STASIS && released instanceof Mob mob) {
            // Finished by the port: the Stasis Morb's mob is held in stasis.
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        if (drop && (random.nextInt(100) < ItemMorb.REUSE_CHANCE || type > 0)) {
            dropMorb(ItemMorb.getMorb(morbItem(), null), pos);
        }
        discard();
    }

    protected void dropMorb(ItemStack stack, BlockPos pos) {

        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    /** 1.12 {@code spawnCreature}: the captured mob from its data, or a fresh mob of the type for a generic Morb. */
    @Nullable
    public static Entity spawnCreature(ServerLevel level, CompoundTag entityData, double x, double y, double z) {

        float yaw = Mth.wrapDegrees(level.random.nextFloat() * 360.0F);
        if (entityData.getBoolean(ItemMorb.GENERIC)) {
            EntityType<?> entityType = EntityType.byString(entityData.getString("id")).orElse(null);
            if (entityType == null) {
                return null;
            }
            Entity entity = entityType.create(level);
            if (entity instanceof Mob mob) {
                mob.moveTo(x, y, z, yaw, 0.0F);
                mob.yHeadRot = mob.getYRot();
                mob.yBodyRot = mob.getYRot();
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
                level.addFreshEntity(mob);
                mob.playAmbientSound();
                return mob;
            }
            return null;
        }
        CompoundTag tag = entityData.copy();
        tag.remove(ItemMorb.GENERIC);
        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(x, y, z, yaw, 0.0F);
            return e;
        });
        if (entity == null) {
            return null;
        }
        level.addFreshEntity(entity);
        if (entity instanceof Mob mob) {
            mob.playAmbientSound();
        }
        return entity;
    }

    // region NBT
    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {

        super.readAdditionalSaveData(nbt);
        drop = nbt.getBoolean("Drop");
        type = nbt.getByte("Type");
        entityData = nbt.getCompound("EntityData");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {

        super.addAdditionalSaveData(nbt);
        nbt.putBoolean("Drop", drop);
        nbt.putByte("Type", type);
        nbt.put("EntityData", entityData);
    }
    // endregion

    @Override
    public Packet<?> getAddEntityPacket() {

        return new ClientboundAddEntityPacket(this);
    }

}
