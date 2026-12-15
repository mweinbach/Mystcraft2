package cofh.thermalexpansion.block.device;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.core.config.IBaseConfig;
import cofh.core.util.control.TransferControlModule;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.client.model.ModelData;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.block.entity.Reconfigurable4WayBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;

/**
 * Thermal Expansion 1.12's {@code TileDeviceBase}: an untiered, unaugmentable device with side configuration (the
 * 1.12 side types None, Input, Output, Open and Omni are modern's None, Input, Output, Accessible and Both), auto
 * input/output toggles, redstone control and security. Built on modern Thermal's 4-way reconfigurable block entity
 * with no augment slots; side configuration is always available, as in 1.12.
 */
public abstract class TileDeviceBase extends Reconfigurable4WayBlockEntity implements ITickableTile.IServerTickable {

    /** 1.12 {@code CoreProps.TIME_CONSTANT}: devices act every 32, 16 or 8 ticks. */
    public static final int TIME_CONSTANT = 32;
    public static final int TIME_CONSTANT_HALF = TIME_CONSTANT / 2;
    public static final int TIME_CONSTANT_QUARTER = TIME_CONSTANT / 4;

    public static boolean enableSecurity = true;
    public static boolean disableAutoInput = false;
    public static boolean disableAutoOutput = false;

    public TileDeviceBase(BlockEntityType<?> type, BlockPos pos, BlockState state, SideConfig[] defaultSides) {

        super(type, pos, state);

        transferControl = new TransferControlModule(this) {

            @Override
            public boolean hasTransferIn() {

                return super.hasTransferIn() && !disableAutoInput;
            }

            @Override
            public boolean hasTransferOut() {

                return super.hasTransferOut() && !disableAutoOutput;
            }
        };
        transferControl.setEnabled(() -> reconfigControlFeature);
        // initSideConfig: setSideConfig would run onControlUpdate (and build the inventory handlers) before the
        // subclass has added its slots and tanks.
        reconfigControl.initSideConfig(defaultSides.clone());
        transferControl.initControl(true, true);
    }

    /**
     * 1.12 side cache values (indices into {@code {NONE, INPUT_ALL, OUTPUT_ALL, OPEN, OMNI}}) in 1.12 side order
     * (down, up, north, south, west, east, which is modern's), with the face side cleared as 1.12's
     * {@code setDefaultSides} did (devices are placed facing north and rotated by the block state).
     */
    public static SideConfig[] sides(int... sideCache) {

        SideConfig[] sides = new SideConfig[6];
        for (int i = 0; i < 6; ++i) {
            sides[i] = switch (sideCache[i]) {
                case 1 -> SideConfig.SIDE_INPUT;
                case 2 -> SideConfig.SIDE_OUTPUT;
                case 3 -> SideConfig.SIDE_ACCESSIBLE;
                case 4 -> SideConfig.SIDE_BOTH;
                default -> SideConfig.SIDE_NONE;
            };
        }
        sides[Direction.NORTH.ordinal()] = SideConfig.SIDE_NONE;
        return sides;
    }

    // region 1.12 BEHAVIOUR
    /** 1.12 {@code redstoneControlOrDisable()}. */
    protected boolean redstoneEnabled() {

        return redstoneControl.getState();
    }

    /** Sets the active flag (1.12 {@code isActive}) and updates the block state and clients when it changes. */
    protected void setActive(boolean active) {

        boolean prev = isActive;
        isActive = active;
        updateActiveState(prev);
    }

    @Override
    public void onControlUpdate() {

        super.onControlUpdate();
        if (level != null && !level.isClientSide && !redstoneEnabled() && isActive) {
            // 1.12 onRedstoneUpdate: a disabled device stops at once.
            setActive(false);
        }
    }

    protected boolean timeCheck(int interval) {

        return level != null && level.getGameTime() % interval == 0;
    }

    protected boolean isSideInput(int side) {

        return reconfigControl.getSideConfig(side).isInput();
    }

    protected boolean isSideOutput(int side) {

        return reconfigControl.getSideConfig(side).isOutput();
    }
    // endregion

    // region AUGMENTS
    @Override
    protected boolean defaultReconfigState() {

        return true;
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    @Override
    protected boolean defaultXpStorageState() {

        return false;
    }
    // endregion

    @Override
    public boolean hasSecurity() {

        return enableSecurity && super.hasSecurity();
    }

    @Override
    public boolean canUpgrade(ItemStack upgrade) {

        return false;
    }

    @Override
    public boolean installUpgrade(ItemStack upgrade) {

        return false;
    }

    /** The fluid shown on the face (1.12 {@code getRenderFluid}), or empty. */
    protected FluidStack getModelFluid() {

        return FluidStack.EMPTY;
    }

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(ModelUtils.SIDES, reconfigControl().getRawSideConfig())
                .with(ModelUtils.FACING, reconfigControl.getFacing())
                .with(ModelUtils.FLUID, getModelFluid())
                .with(ModelUtils.LEVEL, getBlockState().hasProperty(ACTIVE) && getBlockState().getValue(ACTIVE) ? 1 : 0)
                .build();
    }

    // region CONFIG
    /** 1.12 {@code [Device]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> security;
        private Supplier<Boolean> autoInput;
        private Supplier<Boolean> autoOutput;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Device");
            security = builder.comment("If TRUE, Devices are securable.").define("Securable", true);
            autoInput = builder.comment("If TRUE, most Devices will no longer have Auto-Input functionality. Not recommended, but knock yourself out.").define("DisableAutoInput", false);
            autoOutput = builder.comment("If TRUE, most Devices will no longer have Auto-Output functionality. Not recommended, but knock yourself out.").define("DisableAutoOutput", false);
            builder.pop();
        }

        @Override
        public void refresh() {

            enableSecurity = security.get();
            disableAutoInput = autoInput.get();
            disableAutoOutput = autoOutput.get();
        }
    };
    // endregion

}
