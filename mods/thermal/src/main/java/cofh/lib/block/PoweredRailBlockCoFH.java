package cofh.lib.block;

import cofh.lib.api.block.IDismantleable;
import cofh.lib.api.block.IRailBlock;
import cofh.lib.api.block.IWrenchable;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MathHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import static cofh.core.config.CoreCommonConfig.returnDismantleDrops;

public class PoweredRailBlockCoFH extends PoweredRailBlock implements IRailBlock, IDismantleable, IWrenchable {

    protected float maxSpeed = 0.4F;

    public PoweredRailBlockCoFH(Properties builder) {

        this(builder, false);
    }

    public PoweredRailBlockCoFH(Properties builder, boolean isPoweredRail) {

        super(builder);
        this.isActivator = !isPoweredRail;
    }

    // Port: Forge's PoweredRailBlock(Properties, boolean isPoweredRail) carries this flag; vanilla tells the two rails
    // apart by block identity.
    protected final boolean isActivator;

    public boolean isActivatorRail() {

        return isActivator;
    }

    public PoweredRailBlockCoFH speed(float maxSpeed) {

        this.maxSpeed = MathHelper.clamp(maxSpeed, 0F, 1F);
        return this;
    }

    @Override
    public float getRailMaxSpeed(BlockState state, Level world, BlockPos pos, AbstractMinecart cart) {

        return maxSpeed;
    }

    @Override
    public InteractionResult use(BlockState state, Level worldIn, BlockPos pos, Player player, InteractionHand handIn, BlockHitResult hit) {

        if (Utils.isWrench(player.getItemInHand(handIn))) {
            if (player.isSecondaryUseActive()) {
                if (canDismantle(worldIn, pos, state, player)) {
                    dismantleBlock(worldIn, pos, state, hit, player, returnDismantleDrops());
                    return InteractionResult.SUCCESS;
                }
            } else {
                BlockState rotState = rotate(state, Rotation.CLOCKWISE_90);
                if (rotState != state) {
                    worldIn.setBlockAndUpdate(pos, rotState);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }

}
