package cofh.thermaldynamics.duct.fluid;

import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.util.Utils;
import cofh.lib.util.raytracer.RayTracer;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.filter.IFilterAttachment;
import cofh.thermaldynamics.duct.attachments.filter.IFilterFluid;
import cofh.thermaldynamics.duct.fluid.GridFluid.FluidRenderType;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.network.PacketTileInfo;
import cofh.thermaldynamics.util.FluidHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Fluid part of a Fluiduct. Ported from Thermal Dynamics 1.12: neighbours are CoFH {@link IFluidHandler}s, found
 * through {@link FabricTransfer} for any mod's storage, and the grid tank is exposed the same way.
 */
public class DuctUnitFluid extends DuctUnit<DuctUnitFluid, GridFluid, DuctUnitFluid.Cache> {

    // the logic for this field is required to ensure lighting is propagated the full distance for all nearby ducts
    // the lighting code is incapable of handling when a bunch of adjacent blocks all update state simultaneously
    private static DuctUnitFluid lightingUpdate = null;

    public byte internalSideCounter;

    @Nullable
    public FluidStack mySavedFluid;
    @Nullable
    public FluidStack myRenderFluid;
    @Nullable
    public FluidStack fluidForGrid;
    @Nullable
    public FluidStack myConnectionFluid;

    public DuctUnitFluid(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    protected Cache[] createTileCache() {

        return new Cache[6];
    }

    @Override
    protected DuctUnitFluid[] createDuctCache() {

        return new DuctUnitFluid[6];
    }

    @Override
    public boolean tickPass(int pass) {

        if (!super.tickPass(pass)) {
            return false;
        }
        if (parent.attachmentData != null) {
            for (Attachment attachment : parent.attachmentData.attachments) {
                if (attachment != null && attachment.tickUnit() == DuctToken.FLUID) {
                    attachment.tick(pass);
                }
            }
        }
        if (grid == null) {
            return true;
        }
        if (pass == 0) {
            int available = grid.toDistribute;
            int sent = 0;

            for (int i = this.internalSideCounter; i < 6 && sent < available; i++) {
                sent += transfer(i, available - sent, false, grid.myTank.getFluid(), true);
                if (sent >= available) {
                    internalSideCounter = this.tickInternalSideCounter(i + 1);
                    break;
                }
            }
            for (int i = 0; i < this.internalSideCounter && sent < available; i++) {
                sent += transfer(i, available - sent, false, grid.myTank.getFluid(), true);
                if (sent >= available) {
                    internalSideCounter = this.tickInternalSideCounter(i + 1);
                    break;
                }
            }
        }
        return true;
    }

    public int transfer(int available, boolean simulate, FluidStack base, boolean drainGridTank) {

        int sent = 0;

        for (int i = this.internalSideCounter; i < 6 && sent < available; i++) {
            sent += transfer(i, available - sent, simulate, base, drainGridTank);
            if (sent >= available) {
                internalSideCounter = this.tickInternalSideCounter(i + 1);
                break;
            }
        }
        for (int i = 0; i < this.internalSideCounter && sent < available; i++) {
            sent += transfer(i, available - sent, simulate, base, drainGridTank);
            if (sent >= available) {
                internalSideCounter = this.tickInternalSideCounter(i + 1);
                break;
            }
        }
        return sent;
    }

    public int transfer(int bSide, int available, boolean simulate, @Nullable FluidStack fluid, boolean drainGridTank) {

        if (fluid == null || fluid.isEmpty() || available <= 0) {
            return 0;
        }
        DuctUnitFluid.Cache cache = tileCache[bSide];
        if (cache == null) {
            return 0;
        }
        Direction facing = Direction.from3DDataValue(bSide ^ 1);
        IFluidHandler capability = cache.getHandler(facing);
        if (capability == null) {
            return 0;
        }
        if (!cache.filter.allowFluid(fluid)) {
            return 0;
        }
        FluidStack tempFluid = new FluidStack(fluid, available);
        int amountSent = capability.fill(tempFluid, IFluidHandler.FluidAction.SIMULATE);

        if (amountSent > 0) {
            if (simulate) {
                return amountSent;
            } else {
                if (drainGridTank) {
                    tempFluid = grid.myTank.drain(amountSent, true);
                    if (tempFluid == null) {
                        return 0;
                    }
                } else {
                    tempFluid = new FluidStack(fluid, amountSent);
                }
                return capability.fill(tempFluid, IFluidHandler.FluidAction.EXECUTE);
            }
        } else {
            return 0;
        }
    }

    @Override
    public int getLightValue() {

        if (isOpaque()) {
            return 0;
        }
        int fullEnough = FluidRenderType.FULL * 6 / 8;
        int level = Math.min(getRenderFluidLevel(), fullEnough);
        int light = FluidHelper.getFluidLuminosity(getConnectionFluid()) * level / fullEnough;
        if (lightingUpdate != null && lightingUpdate != this) {
            --light;
        }
        return light & (~light >> 31);
    }

    /** 1.12's {@code TileCore#updateLighting}: re-runs the block light check for this position. */
    public void updateLighting() {

        Level level = parent.getLevel();
        if (level == null) {
            return;
        }
        lightingUpdate = this;
        level.getChunkSource().getLightEngine().checkBlock(parent.getBlockPos());
        lightingUpdate = null;
    }

    public void updateFluid() {

        if (!isOpaque()) {
            sendRenderPacket();
        }
    }

    @Nullable
    public FluidStack getFluidForGrid() {

        return fluidForGrid;
    }

    public void setFluidForGrid(@Nullable FluidStack fluidForGrid) {

        this.fluidForGrid = fluidForGrid;
    }

    public boolean isOpaque() {

        return getDuctType().opaque;
    }

    @Nullable
    public FluidStack getConnectionFluid() {

        if (Utils.isClientWorld(parent.getLevel())) {
            return myRenderFluid;
        }
        return grid == null ? myConnectionFluid : grid.getFluid();
    }

    public boolean canStoreFluid() {

        return true;
    }

    @Override
    public void handleInfoPacket(FriendlyByteBuf payload, boolean isServer, Player thePlayer) {

        if (Utils.isClientWorld(world())) {
            byte b = payload.readByte();
            handleTileInfoPacketType(payload, b);
        }
    }

    public void handleTileInfoPacketType(FriendlyByteBuf payload, byte b) {

        if (b == TileFluidPackets.UPDATE_RENDER) {
            myRenderFluid = FluidHelper.readFluid(payload);
            parent.callBlockUpdate();
        }
    }

    @Nonnull
    @Override
    public DuctToken<DuctUnitFluid, GridFluid, Cache> getToken() {

        return DuctToken.FLUID;
    }

    @Override
    public GridFluid createGrid() {

        return new GridFluid(world());
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitFluid, GridFluid, Cache> adjDuct, byte side, byte oppositeSide) {

        DuctUnitFluid ductUnitFluid = adjDuct.cast();
        FluidStack myFluid = getConnectionFluid();
        if (myFluid != null) {
            FluidStack connectionFluid = ductUnitFluid.getConnectionFluid();
            if (connectionFluid != null) {
                return myFluid.isFluidEqual(connectionFluid);
            }
        }
        return true;
    }

    @Nullable
    @Override
    public Cache cacheTile(@Nonnull BlockEntity tile, byte side) {

        if (FabricTransfer.getFluidHandler(tile, Direction.from3DDataValue(side ^ 1)) != null) {
            Attachment attachment = parent.getAttachment(side);
            IFilterFluid filter;
            if (attachment instanceof IFilterAttachment) {
                filter = ((IFilterAttachment) attachment).getFluidFilter();
            } else {
                filter = IFilterFluid.nullFilter;
            }
            return new Cache(tile, filter);
        }
        return null;
    }

    public int getRenderFluidLevel() {

        if (myRenderFluid != null) {
            return myRenderFluid.getAmount();
        } else if (grid == null) {
            if (myConnectionFluid != null) {
                return myConnectionFluid.getAmount();
            }
        } else {
            return grid.getRenderLevel();
        }
        return 0;
    }

    @Override
    public void writeToTilePacket(FriendlyByteBuf payload) {

        if (grid != null) {
            FluidHelper.writeFluid(payload, grid.getRenderFluid());
        } else {
            FluidHelper.writeFluid(payload, myConnectionFluid);
        }
    }

    @Override
    public void handleTilePacket(FriendlyByteBuf payload) {

        myRenderFluid = FluidHelper.readFluid(payload);
    }

    public void sendRenderPacket() {

        if (grid == null) {
            return;
        }
        if (!getDuctType().opaque) {
            updateLighting();
            PacketTileInfo myPayload = newPacketTileInfo();
            myPayload.writeByte(TileFluidPackets.UPDATE_RENDER);
            FluidHelper.writeFluid(myPayload.payload(), grid.getRenderFluid());
            myPayload.sendToAllAround(parent);
        }
    }

    public boolean matchesFilter(@Nullable Direction from, FluidStack resource) {

        if (from == null) {
            return true;
        }
        Cache cache = tileCache[from.ordinal()];
        return cache == null || cache.filter.allowFluid(resource);
    }

    public boolean isOpen(@Nullable Direction from) {

        return grid != null && (from == null || ((isOutput(from.ordinal()) || isInput(from.ordinal())) && parent.getConnectionType(from.ordinal()).allowTransfer));
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {

        super.writeToNBT(nbt);

        if (grid != null && grid.hasValidFluid()) {
            mySavedFluid = grid.getNodeShare(this);
            if (mySavedFluid != null) {
                mySavedFluid.writeToNBT(nbt);
            }
            myConnectionFluid = grid.getConnectionFluid();
            if (myConnectionFluid != null) {
                nbt.put("ConnFluid", myConnectionFluid.writeToNBT(new CompoundTag()));
            }
        } else {
            mySavedFluid = null;
            myConnectionFluid = null;
        }
        return nbt;
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {

        super.readFromNBT(nbt);
        fluidForGrid = FluidHelper.nullIfEmpty(FluidStack.loadFluidStackFromNBT(nbt));
        if (nbt.contains("ConnFluid")) {
            myConnectionFluid = FluidHelper.nullIfEmpty(FluidStack.loadFluidStackFromNBT(nbt.getCompound("ConnFluid")));
        }
    }

    /**
     * A new duct joins the fluid of the duct it was placed against; if its other neighbours carry different fluids,
     * those sides start blocked so grids with different fluids do not touch.
     */
    @Override
    public void onPlaced(@Nullable LivingEntity living, ItemStack stack) {

        Level level = world();
        if (level == null || Utils.isClientWorld(level)) {
            return;
        }
        FluidStack fluidStack = null;
        if (living instanceof Player player) {
            BlockHitResult retrace = RayTracer.retrace(player, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE);
            if (retrace.getType() == HitResult.Type.BLOCK) {
                BlockPos against = retrace.getBlockPos();
                if (against.equals(pos())) {
                    against = pos().relative(retrace.getDirection().getOpposite());
                }
                DuctUnitFluid fluids = IDuctHolder.getTokenFromTile(level.getBlockEntity(against), DuctToken.FLUID);
                if (fluids != null && fluids != this) {
                    fluidStack = fluids.getConnectionFluid();
                }
            }
        }
        for (Direction facing : Direction.values()) {
            BlockEntity tileEntity = level.getBlockEntity(pos().relative(facing));
            DuctUnitFluid fluids = IDuctHolder.getTokenFromTile(tileEntity, DuctToken.FLUID);
            if (fluids != null) {
                FluidStack connectionFluid = fluids.getConnectionFluid();
                if (fluidStack == null) {
                    fluidStack = connectionFluid;
                } else if (connectionFluid != null && !fluidStack.isFluidEqual(connectionFluid)) {
                    parent.setConnectionType(facing.ordinal(), ConnectionType.BLOCKED);
                    ((TileGrid) tileEntity).setConnectionType(facing.ordinal() ^ 1, ConnectionType.BLOCKED);
                    ((TileGrid) tileEntity).callBlockUpdate();
                }
            }
        }
    }

    @Override
    public boolean isInputTile(@Nullable BlockEntity tile, byte side) {

        Attachment attachment = parent.getAttachment(side);
        return !(tile instanceof IDuctHolder) && attachment != null && AttachmentRegistry.SERVO_FLUID.equals(attachment.getId());
    }

    public int[] getRenderFluidConnections() {

        int[] connections = new int[6];
        for (int i = 0; i < 6; i++) {
            connections[i] = parent.getVisualConnectionType(i).ordinal();
        }
        return connections;
    }

    /* HANDLERS */
    @Override
    public IFluidHandler getFluidHandler(Direction facing) {

        return getFluidCapability(facing);
    }

    public IFluidHandler getFluidCapability(@Nullable final Direction from) {

        if (this.grid == null) {
            return IFluidHandler.EMPTY;
        }
        return new GridHandler(from);
    }

    /** The grid tank as seen from one side (1.12's anonymous capability handler). */
    protected class GridHandler implements IFluidHandler {

        @Nullable
        protected final Direction from;

        protected GridHandler(@Nullable Direction from) {

            this.from = from;
        }

        @Override
        public int getTanks() {

            return 1;
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {

            return grid == null ? FluidStack.EMPTY : FluidHelper.emptyIfNull(grid.myTank.getFluid());
        }

        @Override
        public int getTankCapacity(int tank) {

            return grid == null ? 0 : grid.myTank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {

            return isOpen(from) && matchesFilter(from, stack) && (grid == null || FluidHelper.isFluidEqualOrNull(grid.myTank.getFluid(), stack));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            if (grid != null && resource != null && !resource.isEmpty() && isOpen(from) && matchesFilter(from, resource)) {
                return grid.myTank.fill(resource, action.execute());
            }
            return 0;
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            if (grid != null && isOpen(from)) {
                return FluidHelper.emptyIfNull(grid.myTank.drain(resource, action.execute()));
            }
            return FluidStack.EMPTY;
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            if (grid != null && isOpen(from)) {
                return FluidHelper.emptyIfNull(grid.myTank.drain(maxDrain, action.execute()));
            }
            return FluidStack.EMPTY;
        }

    }

    /* CACHE CLASS */
    public static class Cache {

        public BlockEntity tile;
        public IFilterFluid filter;

        public Cache(BlockEntity tile, @Nonnull IFilterFluid filter) {

            this.tile = tile;
            this.filter = filter;
        }

        @Nullable
        public IFluidHandler getHandler(Direction side) {

            return tile.isRemoved() ? null : FabricTransfer.getFluidHandler(tile, side);
        }

    }

    public static class TileFluidPackets {

        public static final byte GUI_BUTTON = 0;
        public static final byte SET_FILTER = 1;
        public static final byte FILTERS = 2;
        public static final byte UPDATE_RENDER = 3;
        public static final byte TEMPERATURE = 4;

    }

}
