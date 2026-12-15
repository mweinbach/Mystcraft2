package cofh.thermalexpansion.block.storage;

import cofh.core.config.IBaseConfig;
import cofh.core.network.packet.client.TileStatePacket;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.energy.EnergyStorageRestrictable;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermal.lib.block.entity.StorageCellBlockEntity;
import cofh.thermalexpansion.gui.container.storage.ContainerCell;
import cofh.thermalexpansion.init.TEConfig;
import cofh.thermalexpansion.init.TECells;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.client.model.ModelData;
import cofh.core.client.renderer.model.ModelUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.12's Energy Cell ({@code TileCell}): stores 2,000,000 RF x level scale (1, 4, 9, 16, 25), sends
 * and receives up to 1,000 RF/t x the same scale, outputs every tick to its output sides (default: bottom), and is
 * raised in place by Upgrade and Conversion Kits. The Creative Cell is full and outputs without draining. Built on
 * modern Thermal's storage cell base, which supplies side configuration, redstone control, security and the
 * Holding enchantment (1.12 added half the base capacity per Holding level; modern's Holding multiplier is used).
 */
public class TileCell extends StorageCellBlockEntity implements ITickableTile.IServerTickable {

    public static int CAPACITY_BASE = 2000000;
    public static int XFER_BASE = 1000;
    public static final int[] SCALE = {1, 4, 9, 16, 25};

    /** 1.12 {@code DEFAULT_SIDES = {2, 1, 1, 1, 1, 1}}: bottom outputs, every other side receives. */
    public static final SideConfig[] DEFAULT_SIDES = {SideConfig.SIDE_OUTPUT, SideConfig.SIDE_INPUT, SideConfig.SIDE_INPUT, SideConfig.SIDE_INPUT, SideConfig.SIDE_INPUT, SideConfig.SIDE_INPUT};

    public static boolean enableCreative = true;
    public static boolean enableSecurity = true;
    public static boolean enableClassicRecipes = false;
    public static boolean enableUpgradeKitCrafting = false;

    public TileCell(BlockPos pos, BlockState state) {

        super(TECells.CELL_TILE.get(), pos, state);

        energyStorage = new EnergyStorageRestrictable(CAPACITY_BASE, XFER_BASE, XFER_BASE).setTransferLimits(() -> amountInput, () -> amountOutput);
        amountInput = XFER_BASE;
        amountOutput = XFER_BASE;

        reconfigControl.setSideConfig(DEFAULT_SIDES.clone());
        transferControl.initControl(false, true);
        initHandlers();
        updateAugmentState();
    }

    public static int capacity(int tier) {

        return CAPACITY_BASE * SCALE[MathHelper.clamp(tier, 0, 4)];
    }

    public static int transfer(int tier) {

        return XFER_BASE * SCALE[MathHelper.clamp(tier, 0, 4)];
    }

    // region TIERS
    @Override
    public boolean isTierable() {

        return true;
    }

    @Override
    protected boolean tierCreativeAllowed() {

        return enableCreative;
    }

    @Override
    protected boolean tierClassicRecipes() {

        return enableClassicRecipes;
    }

    @Override
    protected void onTierChanged(int prevTier, boolean prevCreative) {

        // 1.12 TileCell#setLevel: transfer settings keep their share of the tier's maximum.
        amountInput = amountInput * SCALE[tier] / SCALE[prevTier];
        amountOutput = amountOutput * SCALE[tier] / SCALE[prevTier];
        super.onTierChanged(prevTier, prevCreative);
        if (creativeTier && !prevCreative) {
            // 1.12 TileCell#installUpgrade: a cell made creative outputs on every side.
            SideConfig[] sides = new SideConfig[6];
            java.util.Arrays.fill(sides, SideConfig.SIDE_OUTPUT);
            reconfigControl.setSideConfig(sides);
            energyStorage.setEnergyStored(energyStorage.getMaxEnergyStored());
        }
        updateHandlers();
        if (level != null) {
            updateTrackers(true);
        }
    }

    /**
     * The level scales storage and transfer like a base-mod augment (applied before modern's Holding multiplier), and
     * a creative cell has creative energy. Done before the storage is resized, so stored energy is never clipped to a
     * lower level's capacity.
     */
    @Override
    protected void resetAttributes() {

        super.resetAttributes();
        augmentNBT.putFloat(cofh.lib.util.constants.NBTTags.TAG_AUGMENT_BASE_MOD, SCALE[tier]);
        creativeEnergy = creativeTier;
    }
    // endregion

    @Override
    public void tickServer() {

        if (redstoneControl.getState()) {
            transferOut();
        }
        if (Utils.timeCheck()) {
            updateTrackers(true);
        }
    }

    @Override
    public int getLightValue() {

        return MathHelper.clamp(energyStorage.getEnergyStored() > 0 ? 1 + getScaledEnergyStored(8) : 0, 0, 8);
    }

    public int getScaledEnergyStored(int scale) {

        int max = energyStorage.getMaxEnergyStored();
        return max <= 0 ? 0 : (int) Math.round((double) energyStorage.getEnergyStored() * scale / max);
    }

    /** 1.12 {@code transferEnergy}: round-robin over the output sides; a creative cell sends without draining. */
    protected void transferOut() {

        if (!transferControl.getTransferOut() || amountOutput <= 0) {
            return;
        }
        for (int i = outputTracker; i < 6 && energyStorage.getEnergyStored() > 0; ++i) {
            if (reconfigControl.getSideConfig(i).isOutput()) {
                attemptTransferOut(Direction.from3DDataValue(i));
            }
        }
        for (int i = 0; i < outputTracker && energyStorage.getEnergyStored() > 0; ++i) {
            if (reconfigControl.getSideConfig(i).isOutput()) {
                attemptTransferOut(Direction.from3DDataValue(i));
            }
        }
        ++outputTracker;
        outputTracker %= 6;
    }

    protected void attemptTransferOut(Direction side) {

        BlockEntity adjTile = BlockHelper.getAdjacentTileEntity(this, side);
        if (adjTile == null) {
            return;
        }
        var target = FabricTransfer.getEnergyStorage(adjTile, side.getOpposite());
        if (target == null) {
            return;
        }
        if (creativeTier) {
            target.receiveEnergy(amountOutput, false);
        } else {
            int maxTransfer = Math.min(amountOutput, energyStorage.getEnergyStored());
            energyStorage.modify(-target.receiveEnergy(maxTransfer, false));
        }
    }

    @Override
    protected boolean keepEnergy() {

        return true;
    }

    @Override
    public int getMaxInput() {

        return transfer(tier);
    }

    @Override
    public int getMaxOutput() {

        return transfer(tier);
    }

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerCell(i, level, worldPosition, inventory, player);
    }

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(ModelUtils.SIDES, reconfigControl().getRawSideConfig())
                .with(ModelUtils.FACING, reconfigControl.getFacing())
                .with(ModelUtils.LEVEL, levelTracker)
                .with(LegacyModelProps.TIER, creativeTier ? 5 : tier)
                .build();
    }

    @Override
    protected void updateTrackers(boolean send) {

        int prevLight = getLightValue();
        int curScale = energyStorage.getEnergyStored() > 0 ? 1 + getScaledEnergyStored(14) : 0;
        if (curScale != compareTracker) {
            compareTracker = curScale;
            if (send) {
                setChanged();
            }
        }
        curScale = creativeTier ? 9 : energyStorage.getEnergyStored() > 0 ? 1 + Math.min(getScaledEnergyStored(8), 7) : 0;
        if (levelTracker != curScale) {
            levelTracker = curScale;
            if (send) {
                TileStatePacket.sendToClient(this);
            }
        }
        if (send) {
            updateLight(prevLight);
        }
    }

    // region CAPABILITIES
    protected cofh.lib.transfer.IEnergyStorage inputEnergyCap = null;
    protected cofh.lib.transfer.IEnergyStorage outputEnergyCap = null;

    @Override
    protected void updateHandlers() {

        energyCap = energyStorage;
        inputEnergyCap = new cofh.lib.energy.EnergyHandlerRestrictionWrapper(energyStorage, true, false);
        outputEnergyCap = new cofh.lib.energy.EnergyHandlerRestrictionWrapper(energyStorage, false, true);
    }

    @Override
    protected cofh.lib.transfer.IEnergyStorage getEnergyCapability(@Nullable Direction side) {

        if (side == null) {
            return super.getEnergyCapability(side);
        }
        return switch (reconfigControl.getSideConfig(side)) {
            case SIDE_NONE -> null;
            case SIDE_INPUT -> inputEnergyCap;
            case SIDE_OUTPUT -> outputEnergyCap;
            default -> super.getEnergyCapability(side);
        };
    }
    // endregion

    // region CONFIG
    /** 1.12 {@code [Storage.Cell]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> creative;
        private Supplier<Boolean> security;
        private Supplier<Boolean> classic;
        private Supplier<Boolean> kitCrafting;
        private Supplier<Integer> capacity;
        private Supplier<Integer> xfer;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Storage").push("Cell");
            creative = builder.comment("If TRUE, Energy Cells may be turned into Creative versions using a Creative Conversion Kit.").define("Creative", true);
            security = builder.comment("If TRUE, Energy Cells are securable.").define("Securable", true);
            classic = builder.comment("If TRUE, 'Classic' Crafting is enabled - Non-Creative Upgrade Kits WILL NOT WORK in a Crafting Grid.").define("ClassicCrafting", false);
            kitCrafting = builder.comment("If TRUE, Energy Cells can be upgraded in a Crafting Grid using Kits. If Classic Crafting is enabled, only the Creative Conversion Kit may be used in this fashion.").define("UpgradeKitCrafting", false);
            capacity = builder.comment("Adjust this value to change the amount of Energy (in RF) stored by a Basic Cell. This base value will scale with block level.").defineInRange("BaseCapacity", 2000000, 50000, 20000000);
            xfer = builder.comment("Adjust this value to change the amount of Energy (in RF/t) that can be sent and received by a Basic Cell. This base value will scale with block level. (1.12 had separate BaseReceive and BaseSend options.)").defineInRange("BaseTransfer", 1000, 100, 10000);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            enableCreative = creative.get();
            enableSecurity = security.get();
            enableClassicRecipes = classic.get();
            enableUpgradeKitCrafting = kitCrafting.get();
            CAPACITY_BASE = capacity.get();
            XFER_BASE = xfer.get();
        }
    };

    static {
        TEConfig.addCondition("CellUpgradeKitCrafting", () -> enableUpgradeKitCrafting && !enableClassicRecipes);
        TEConfig.addCondition("CellClassicCrafting", () -> enableClassicRecipes);
    }
    // endregion

}
