package cofh.thermalexpansion.entity.projectile;

import cofh.core.util.helpers.FluidHelper;
import cofh.lib.fluid.FluidStack;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.item.ItemFlorb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;

/**
 * Thermal Expansion 1.12's {@code EntityFlorb}: a thrown Florb. Where it lands (next to the block it hits, or above the
 * mob it hits) it places its fluid's source block if the spot is air, fire or replaceable and the thrower may build
 * there; otherwise it drops back as a Florb. Water is not placed in ultra-warm dimensions (1.12: Nether biomes). Fluids
 * lighter than air fall more slowly (1.12 {@code setGravity}).
 */
public class EntityFlorb extends ThrowableItemProjectile {

    protected static final ItemStack BLOCK_CHECK = new ItemStack(Items.STONE);

    public EntityFlorb(EntityType<? extends EntityFlorb> entityType, Level level) {

        super(entityType, level);
    }

    public EntityFlorb(Level level, LivingEntity thrower, ItemStack florb) {

        super(TEDevices.FLORB_ENTITY.get(), thrower, level);
        setItem(florb);
    }

    public EntityFlorb(Level level, double x, double y, double z, ItemStack florb) {

        super(TEDevices.FLORB_ENTITY.get(), x, y, z, level);
        setItem(florb);
    }

    @Nullable
    public Fluid getFluid() {

        return ItemFlorb.getFluidType(getItem());
    }

    @Override
    protected Item getDefaultItem() {

        return TEDevices.FLORB.get();
    }

    @Override
    protected float getGravity() {

        Fluid fluid = getFluid();
        if (fluid != null) {
            int density = FluidHelper.density(new FluidStack(fluid, 1000));
            if (density < 0) {
                return Math.min(0.01F, 0.03F + 0.03F * density / 1000F);
            }
        }
        return 0.03F;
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
        Fluid fluid = getFluid();
        BlockPos pos;
        Direction side = null;
        if (result instanceof EntityHitResult entityHit) {
            pos = entityHit.getEntity().blockPosition().above();
            entityHit.getEntity().hurt(DamageSource.thrown(this, getOwner()), 0.0F);
        } else if (result instanceof BlockHitResult blockHit) {
            pos = blockHit.getBlockPos();
            side = blockHit.getDirection();
        } else {
            pos = blockPosition();
        }
        if (side != null && !level.getBlockState(pos).getMaterial().isReplaceable()) {
            pos = pos.relative(side);
        }
        if (fluid == null) {
            discard();
            return;
        }
        if (side != null && getOwner() instanceof Player player && !player.mayUseItemAt(pos, side, BLOCK_CHECK)) {
            dropFlorb(pos);
            discard();
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getMaterial() == Material.FIRE || state.getMaterial().isReplaceable()) {
            if (!(fluid.isSame(Fluids.WATER) && level.dimensionType().ultraWarm())) {
                level.setBlock(pos, fluid.defaultFluidState().createLegacyBlock(), 3);
            }
        } else {
            dropFlorb(pos);
        }
        discard();
    }

    protected void dropFlorb(BlockPos pos) {

        ItemStack stack = getItem().copy();
        stack.setCount(1);
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    @Override
    public Packet<?> getAddEntityPacket() {

        return new ClientboundAddEntityPacket(this);
    }

}
