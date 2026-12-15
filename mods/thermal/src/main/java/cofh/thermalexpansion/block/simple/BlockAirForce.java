package cofh.thermalexpansion.block.simple;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Thermal Expansion 1.7.10's {@code BlockAirForce}: one block of an Excursion Plate's beam. Entities inside it float
 * (no gravity, fall damage cushioned) and drift along {@link #FACING} at 0.1 block per tick, drawn toward the beam's
 * centre line when they are not moving themselves. As in 1.7.10, players are moved by their own client and every
 * other entity by the server.
 */
public class BlockAirForce extends AirBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final Map<Entity, Long> MOVED_SERVER = new WeakHashMap<>();
    private static final Map<Entity, Long> MOVED_CLIENT = new WeakHashMap<>();

    public BlockAirForce(Properties properties) {

        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

        builder.add(FACING);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        if (affects(entity)) {
            repositionEntity(level, pos, entity, state.getValue(FACING), 0.1);
        }
    }

    /** 1.7.10: the server moves everything but players; a client moves only its own player. */
    public static boolean affects(Entity entity) {

        if (entity.level.isClientSide) {
            return entity instanceof Player && entity.isControlledByLocalInstance();
        }
        return !(entity instanceof Player) && !entity.isPassenger();
    }

    private static void absorbFallDamage(Entity ent, BlockPos pos) {

        if (new AABB(pos).contains(ent.position())) {
            ent.fallDistance *= 0.4F;
            Vec3 m = ent.getDeltaMovement();
            ent.setDeltaMovement(m.x, 0, m.z);
        }
    }

    /** 1.7.10 {@code repositionEntity}: move the entity once per tick along {@code dir}. */
    public static void repositionEntity(Level level, BlockPos pos, Entity ent, Direction dir, double amount) {

        double xO = dir.getStepX() * amount, yO = dir.getStepY() * amount, zO = dir.getStepZ() * amount;
        absorbFallDamage(ent, pos);
        // 1.7.10 "te:conveyor" entity data: an entity touching several beam blocks moves once per tick.
        Map<Entity, Long> moved = level.isClientSide ? MOVED_CLIENT : MOVED_SERVER;
        long time = level.getGameTime();
        Long last = moved.get(ent);
        if (last != null && last == time) {
            return;
        }
        moved.put(ent, time);
        if (!level.noCollision(ent, ent.getBoundingBox()) || !level.noCollision(ent, ent.getBoundingBox().move(xO * 2, yO * 2, zO * 2))) {
            xO = yO = zO = 0;
        }
        Vec3 motion = ent.getDeltaMovement();
        if (isZero(motion.x) && isZero(motion.z)) {
            switch (dir.ordinal() >> 1) {
                case 0 -> {
                    xO += clampOffset(level, ent, (pos.getX() - (ent.xo - .5)) / 20, Direction.EAST);
                    zO += clampOffset(level, ent, (pos.getZ() - (ent.zo - .5)) / 20, Direction.SOUTH);
                }
                case 1 -> {
                    xO += clampOffset(level, ent, (pos.getX() - (ent.xo - .5)) / 20, Direction.EAST);
                    yO += clampOffset(level, ent, (pos.getY() - (ent.yo - .1)) / 20, Direction.UP);
                }
                default -> {
                    yO += clampOffset(level, ent, (pos.getY() - (ent.yo - .1)) / 20, Direction.UP);
                    zO += clampOffset(level, ent, (pos.getZ() - (ent.zo - .5)) / 20, Direction.SOUTH);
                }
            }
        } else {
            xO += motion.x;
            zO += motion.z;
        }
        if (dir == Direction.UP && yO > 0 && Mth.floor(ent.yo + yO) != pos.getY()) {
            if (!(level.getBlockState(pos.above()).getBlock() instanceof BlockAirForce)) {
                yO = 0;
            }
        }
        double x = ent.xo + xO, y = ent.yo + yO, z = ent.zo + zO;
        ent.setPos(x, y, z);
        ent.setDeltaMovement(motion.x * .5, 0, motion.z * .5);
        ent.setOnGround(false);
        ent.fallDistance = 0;
    }

    private static double clampOffset(Level level, Entity ent, double offset, Direction axis) {

        double xO = axis.getStepX() * offset, yO = axis.getStepY() * offset, zO = axis.getStepZ() * offset;
        if (!level.noCollision(ent, ent.getBoundingBox()) || !level.noCollision(ent, ent.getBoundingBox().move(xO, yO, zO))) {
            return 0;
        }
        return offset;
    }

    private static boolean isZero(double x) {

        return -.025 <= x && x <= .025;
    }

}
