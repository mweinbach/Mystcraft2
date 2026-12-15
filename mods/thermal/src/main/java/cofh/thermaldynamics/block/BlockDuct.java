package cofh.thermaldynamics.block;

import cofh.lib.api.block.IDismantleable;
import cofh.lib.api.block.ILightEmissionBlock;
import cofh.lib.util.Utils;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.duct.tiles.TileTransportDuct;
import cofh.thermaldynamics.util.TickHandler;
import net.fabricmc.fabric.api.block.BlockPickInteractionAware;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The block of one duct type. 1.12's {@code BlockDuct} (and {@code BlockTDBase}) served sixteen ducts through
 * metadata; here each duct has its own block. Hit boxes come from the block entity, indexed with 1.12's sub-hit
 * numbers so wrenches and GUIs can tell which part was used.
 */
public class BlockDuct extends Block implements EntityBlock, IDismantleable, ILightEmissionBlock, BlockPickInteractionAware {

    private static final VoxelShape CENTER = Shapes.box(0.3, 0.3, 0.3, 0.7, 0.7, 0.7);

    public final Duct duct;

    public BlockDuct(Duct duct) {

        super(Properties.of(Material.GLASS).strength(1.0F, 6.0F).sound(SoundType.STONE).noOcclusion().dynamicShape()
                .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
        this.duct = duct;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {

        return duct.factory.createTileEntity(duct, pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {

        return RenderShape.MODEL;
    }

    // region SHAPES
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        // 1.12's TileTransportDuct#addTraceableCuboids: Viaducts cannot be targeted from inside a Viaduct.
        if (TileGridHooks.ignoresCollision(context) && level.getBlockEntity(pos) instanceof TileTransportDuct) {
            return Shapes.empty();
        }
        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            return tile.getShape();
        }
        return CENTER;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        if (TileGridHooks.ignoresCollision(context)) {
            return Shapes.empty();
        }
        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            return tile.getCollisionShape();
        }
        return CENTER;
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return Shapes.empty();
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {

        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {

        return true;
    }
    // endregion

    // region INTERACTION
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {

        if (!(level.getBlockEntity(pos) instanceof TileGrid tile) || tile.isRemoved()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (Utils.isWrench(held)) {
            if (player.isSecondaryUseActive()) {
                if (Utils.isServerWorld(level)) {
                    dismantleBlock(level, pos, state, hit, player, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (Utils.isServerWorld(level)) {
                tile.onWrench(player, hit.getDirection());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (Utils.isClientWorld(level)) {
            return tile.getSubHit(player) >= TileGrid.ATTACHMENT_SUB_HIT && tile.getSubHit(player) < TileGrid.COVER_SUB_HIT ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return tile.openGui(player) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity living, ItemStack stack) {

        super.setPlacedBy(level, pos, state, living, stack);
        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            tile.onPlacedBy(living, stack);
        }
    }

    /**
     * Queues grid formation for ducts placed without an entity (commands, structures). Queuing twice is harmless: the
     * tick set holds each duct unit once and {@link DuctUnit#formGrid()} only forms a missing grid.
     */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {

        super.onPlace(state, level, pos, oldState, isMoving);
        if (Utils.isServerWorld(level) && !oldState.is(this) && level.getBlockEntity(pos) instanceof TileGrid tile) {
            for (DuctUnit unit : tile.getDuctUnits()) {
                TickHandler.addMultiBlockToCalculate(unit);
            }
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {

        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            tile.onNeighborBlockChange();
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {

        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            tile.randomDisplayTick();
        }
    }
    // endregion

    // region REDSTONE
    @Override
    public boolean isSignalSource(BlockState state) {

        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {

        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            Attachment attachment = tile.getAttachment(side.ordinal() ^ 1);
            if (attachment != null) {
                return attachment.getRSOutput();
            }
        }
        return 0;
    }
    // endregion

    // region DROPS
    @Override
    public List<ItemStack> getDrops(BlockState state, LootContext.Builder builder) {

        BlockEntity tile = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        return getDrops(state, tile);
    }

    public List<ItemStack> getDrops(BlockState state, @Nullable BlockEntity tile) {

        List<ItemStack> ret = new ArrayList<>();
        ret.add(tile instanceof TileGrid grid ? grid.getDrop() : new ItemStack(this));
        if (tile instanceof TileGrid ductBase) {
            TileGrid.AttachmentData attachmentData = ductBase.attachmentData;
            if (attachmentData != null) {
                for (Attachment attachment : attachmentData.attachments) {
                    if (attachment != null) {
                        ret.addAll(attachment.getDrops());
                    }
                }
                for (Cover cover : attachmentData.covers) {
                    if (cover != null) {
                        ret.addAll(cover.getDrops());
                    }
                }
            }
            ductBase.dropAdditional(ret);
        }
        return ret;
    }

    @Override
    public void dismantleBlock(Level level, BlockPos pos, BlockState state, HitResult target, Player player, boolean returnDrops) {

        List<ItemStack> drops = getDrops(state, level.getBlockEntity(pos));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        for (ItemStack stack : drops) {
            if (!returnDrops || player == null || !player.addItem(stack)) {
                Utils.dropDismantleStackIntoWorld(stack, level, pos);
            }
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {

        if (level.getBlockEntity(pos) instanceof TileGrid tile) {
            return tile.getDrop();
        }
        return super.getCloneItemStack(level, pos, state);
    }

    @Override
    public ItemStack getPickedStack(BlockState state, BlockGetter level, BlockPos pos, @Nullable Player player, @Nullable HitResult result) {

        if (player != null && level.getBlockEntity(pos) instanceof TileGrid tile) {
            int subHit = tile.getSubHit(player);
            if (subHit >= TileGrid.ATTACHMENT_SUB_HIT && subHit < TileGrid.COVER_SUB_HIT) {
                Attachment attachment = tile.getAttachment(subHit - TileGrid.ATTACHMENT_SUB_HIT);
                if (attachment != null && !attachment.getPickBlock().isEmpty()) {
                    return attachment.getPickBlock();
                }
            }
            if (subHit >= TileGrid.COVER_SUB_HIT && subHit < TileGrid.COVER_SUB_HIT + 6) {
                Cover cover = tile.getCover(subHit - TileGrid.COVER_SUB_HIT);
                if (cover != null && !cover.getPickBlock().isEmpty()) {
                    return cover.getPickBlock();
                }
            }
        }
        return getCloneItemStack(level, pos, state);
    }
    // endregion

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {

        if (ILightEmissionBlock.blockEntityForLight(level, pos) instanceof TileGrid tile) {
            return tile.getLightValue();
        }
        return 0;
    }

    public float getSize() {

        return duct.isLargeTube() ? 0.05F : 0.3F;
    }

    /* CONNECTIONS */
    public enum ConnectionType {
        // @formatter:off
        NONE(false),
        STRUCTURE_CLEAN,
        DUCT,
        CLEAN_DUCT,
        STRUCTURE_CONNECTION,
        TILE_CONNECTION;
        // @formatter:on

        private final boolean renderDuct;

        public static final ConnectionType[] VALUES = values();

        ConnectionType() {

            this(true);
        }

        ConnectionType(boolean renderDuct) {

            this.renderDuct = renderDuct;
        }

        public static ConnectionType getPriority(ConnectionType a, ConnectionType b) {

            if (a.ordinal() < b.ordinal()) {
                return b;
            }
            return a;
        }

        public boolean renderDuct() {

            return this.renderDuct;
        }
    }

}
