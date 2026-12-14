package cofh.thermaldynamics.duct.light;

import cofh.lib.util.Utils;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The light part of a Luxduct (1.12's {@code DuctUnitLight}, 1.7.10's {@code TileLightDuct}). A Luxduct is lit when a
 * neighbouring block powers it (sides with a Redstone Relay are skipped, as in 1.12) or when any other Luxduct of its
 * grid is lit; {@link GridLight} also lights the grid when a relay puts a signal on the structural network.
 * <p>
 * Lit ducts emit block light 15 through {@code BlockDuct#getLightEmission} (Thermal's positional light hook); every
 * change re-runs the light check at the duct.
 */
public class DuctUnitLight extends DuctUnit<DuctUnitLight, GridLight, Void> {

    private static final Void[] VOIDS = new Void[6];

    // 1.12: "the logic for this field is required to ensure lighting is propagated the full distance for all nearby
    // ducts; the lighting code is incapable of handling when a bunch of adjacent blocks all update state
    // simultaneously". 1.19 checks light asynchronously, so this only matters for synchronous light checks.
    private static DuctUnitLight lightingUpdate = null;

    boolean lit = false;

    public DuctUnitLight(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    protected Void[] createTileCache() {

        return VOIDS;
    }

    @Override
    protected DuctUnitLight[] createDuctCache() {

        return new DuctUnitLight[6];
    }

    @Nonnull
    @Override
    public DuctToken<DuctUnitLight, GridLight, Void> getToken() {

        return DuctToken.LIGHT;
    }

    @Override
    public GridLight createGrid() {

        return new GridLight(world());
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitLight, GridLight, Void> adjDuct, byte side, byte oppositeSide) {

        return true;
    }

    @Nullable
    @Override
    public Void cacheTile(@Nonnull BlockEntity tile, byte side) {

        return null;
    }

    /**
     * 1.12: a neighbouring block that can provide power is shown as a connection. Every duct block can, for its relays,
     * so a neighbouring duct only counts when it has a redstone attachment facing this one.
     */
    @Override
    public boolean isInputTile(@Nullable BlockEntity tile, byte side) {

        Level level = world();
        if (level == null) {
            return false;
        }
        if (tile instanceof TileGrid grid) {
            Attachment attachment = grid.getAttachment(side ^ 1);
            return attachment != null && attachment.shouldRSConnect();
        }
        BlockPos offset = pos().relative(Direction.from3DDataValue(side));
        return level.isLoaded(offset) && level.getBlockState(offset).isSignalSource();
    }

    // region LIGHT
    @Override
    public int getLightValue() {

        if (isLit()) {
            return 15 - (lightingUpdate != null && lightingUpdate != this ? 1 : 0);
        }
        return 0;
    }

    public boolean isLit() {

        Level level = world();
        return level == null || Utils.isClientWorld(level) || grid == null ? lit : grid.lit;
    }

    /** Whether a neighbouring block powers this duct; the duct's own state, saved as 1.12's {@code isLit}. */
    public boolean isPoweredDirectly() {

        return lit;
    }

    public void checkLight() {

        Level level = world();
        if (level == null || !level.isLoaded(pos())) {
            return;
        }
        lightingUpdate = this;
        level.getChunkSource().getLightEngine().checkBlock(pos());
        lightingUpdate = null;
    }

    /** 1.12's {@code onNeighborBlockChange}: re-reads the redstone signal from every side without a relay. */
    void updateSignal() {

        Level level = world();
        if (level == null || Utils.isClientWorld(level)) {
            return;
        }
        boolean wasLit = lit;
        lit = false;
        for (int i = 0; !lit && i < 6; i++) {
            Attachment attachment = parent.getAttachment(i);
            if (attachment != null && attachment.shouldRSConnect()) {
                continue;
            }
            Direction dir = Direction.from3DDataValue(i);
            BlockPos offset = pos().relative(dir);
            lit = level.isLoaded(offset) && level.hasSignal(offset, dir);
        }
        if (grid != null && (grid.lit != lit || wasLit != lit)) {
            grid.upToDate = false;
        }
        if (wasLit != lit) {
            parent.setChanged();
        }
    }
    // endregion

    @Override
    public void updateAllSides(BlockEntity[] tiles, IDuctHolder[] holders) {

        super.updateAllSides(tiles, holders);
        updateSignal();
    }

    @Override
    public void updateSide(BlockEntity tile, IDuctHolder holder, byte side) {

        super.updateSide(tile, holder, side);
        updateSignal();
    }

    @Override
    public void onPlaced(LivingEntity living, ItemStack stack) {

        super.onPlaced(living, stack);
        Level level = world();
        if (level != null && Utils.isServerWorld(level)) {
            lit = level.hasNeighborSignal(pos());
        }
    }

    @Override
    public void writeToTilePacket(FriendlyByteBuf payload) {

        payload.writeBoolean(lit || (grid != null && grid.lit));
    }

    @Override
    public void handleTilePacket(FriendlyByteBuf payload) {

        super.handleTilePacket(payload);
        boolean b = payload.readBoolean();
        if (b != lit) {
            lit = b;
            checkLight();
        }
    }

    /** Client: the grid's light state from {@link PacketLight}. */
    void setLitClient(boolean lit) {

        this.lit = lit;
        checkLight();
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {

        super.writeToNBT(nbt);
        nbt.putBoolean("isLit", lit);
        return nbt;
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {

        super.readFromNBT(nbt);
        lit = nbt.getBoolean("isLit");
    }

}
