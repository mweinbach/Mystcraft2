package cofh.thermaldynamics.duct.fluid;

import cofh.lib.fluid.FluidStack;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.network.PacketTileInfo;
import cofh.thermaldynamics.util.FluidHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;

/**
 * Basic Fluiduct: its walls take on the temperature of what flows through and the duct bursts, spilling its contents,
 * when that gets too hot or too cold.
 */
public class DuctUnitFluidTemperate extends DuctUnitFluid {

    public static final int ROOM_TEMPERATURE = 300;
    public static final int FREEZING_TEMPERATURE = 250;
    public static final int MELTING_TEMPERATURE = 800;

    public float internalTemperature = ROOM_TEMPERATURE;

    public DuctUnitFluidTemperate(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {

        super.writeToNBT(nbt);
        nbt.putFloat("temp", internalTemperature);
        return nbt;
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {

        super.readFromNBT(nbt);
        internalTemperature = nbt.contains("temp") ? nbt.getFloat("temp") : ROOM_TEMPERATURE;
    }

    @Override
    public void updateFluid() {

        if (!getDuctType().opaque) {
            sendRenderPacket();
        } else {
            sendOpaqueTempPacket();
        }
    }

    int prevTemperature = 0;

    public void sendOpaqueTempPacket() {

        if (grid == null) {
            return;
        }
        int temp = getTemperature(grid.getRenderFluid());
        if (temp != prevTemperature) {
            prevTemperature = temp;
            PacketTileInfo myPayload = newPacketTileInfo();
            myPayload.writeByte(TileFluidPackets.TEMPERATURE);
            myPayload.writeInt(temp);
            myPayload.sendToAllAround(parent);
        }
    }

    @Override
    public void handleTileInfoPacketType(FriendlyByteBuf payload, byte b) {

        if (b == TileFluidPackets.TEMPERATURE) {
            internalTemperature = payload.readInt();
        } else {
            super.handleTileInfoPacketType(payload, b);
        }
    }

    @Override
    public GridFluid createGrid() {

        GridFluid grid = new GridFluid(world());
        grid.doesPassiveTicking = true;
        return grid;
    }

    @Override
    public void randomDisplayTick() {

        if (getDuctType().opaque ? internalTemperature > MELTING_TEMPERATURE : myRenderFluid != null && myRenderFluid.getAmount() > 0 && getTemperature(myRenderFluid) > MELTING_TEMPERATURE) {
            Level level = world();
            RandomSource rand = level.random;
            BlockPos pos = pos();
            double x = pos.getX() + 0.3 + 0.4 * rand.nextDouble();
            double y = pos.getY() + 0.3 + 0.4 * rand.nextDouble();
            double z = pos.getZ() + 0.3 + 0.4 * rand.nextDouble();
            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
        }
        super.randomDisplayTick();
    }

    @Override
    public boolean tickPass(int pass) {

        if (!super.tickPass(pass)) {
            return false;
        }
        if (pass == 2 && grid != null) {
            FluidStack fluid = grid.getFluid();
            int fluidTemp = getTemperature(fluid);

            internalTemperature = internalTemperature + (fluidTemp - internalTemperature) * 0.0005F;

            if (internalTemperature < FREEZING_TEMPERATURE || internalTemperature > MELTING_TEMPERATURE) {
                if (world().random.nextInt(50) == 0) {
                    if (fluid != null && fluid.getAmount() > 0) {
                        fluid = fluid.copy();
                        if (fluid.getAmount() < 100 || world().random.nextInt(5) == 0) {
                            grid.myTank.setFluid(null);
                        } else {
                            grid.myTank.drain(world().random.nextInt(fluid.getAmount()), false);
                        }
                    }
                    breakAndSpill(fluid);
                    return false;
                }
            }
        }
        return true;
    }

    public static int getTemperature(@Nullable FluidStack fluid) {

        return fluid == null ? ROOM_TEMPERATURE : FluidHelper.getTemperature(fluid);
    }

    public void breakAndSpill(@Nullable FluidStack fluidStack) {

        Level level = world();
        BlockPos pos = pos();
        BlockState state = level.getBlockState(pos);
        Block.dropResources(state, level, pos, parent);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0.5F, Explosion.BlockInteraction.NONE);

        if (fluidStack != null && !fluidStack.isEmpty() && fluidStack.getFluid() instanceof FlowingFluid flowing) {
            Fluid fluid = fluidStack.getFluid();
            boolean fullBucket = fluidStack.getAmount() >= FluidStack.BUCKET_VOLUME && level.random.nextInt(6) == 0;
            if (fluid.isSame(Fluids.WATER) && level.dimensionType().ultraWarm()) {
                return;
            }
            FluidState fluidState = fullBucket ? flowing.getSource(false) : flowing.getFlowing(1 + level.random.nextInt(6), false);
            BlockState fluidBlock = fluidState.createLegacyBlock();
            if (fluidBlock.isAir()) {
                return;
            }
            level.setBlock(pos, fluidBlock, Block.UPDATE_ALL);
            level.scheduleTick(pos, fluidState.getType(), level.random.nextInt(30) + 10);
        }
    }

}
