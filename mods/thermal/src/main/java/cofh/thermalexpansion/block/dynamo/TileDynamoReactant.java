package cofh.thermalexpansion.block.dynamo;

import cofh.core.network.packet.client.TileStatePacket;
import cofh.core.util.helpers.FluidHelper;
import cofh.lib.client.model.ModelData;
import cofh.lib.fluid.FluidStack;
import cofh.lib.fluid.FluidStorageCoFH;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.block.entity.DynamoBlockEntity;
import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoReactant;
import cofh.thermalexpansion.init.TEDynamos;
import cofh.thermalexpansion.util.managers.dynamo.ReactantFuelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static cofh.core.client.renderer.model.ModelUtils.FLUID;
import static cofh.lib.api.StorageGroup.INPUT;
import static cofh.lib.util.Constants.BUCKET_VOLUME;
import static cofh.lib.util.Constants.TANK_SMALL;

/**
 * Thermal Expansion 1.12's Reactant Dynamo ({@code TileDynamoReactant}): burns a solid reactant together with 100 mB of
 * a fluid fuel ({@link ReactantFuelManager}); 40 RF/t base, scaled by its level like every dynamo. Built on modern
 * Thermal's dynamo base (fuel throttling, augments, side output, redstone control, security).
 */
public class TileDynamoReactant extends DynamoBlockEntity {

    protected ItemStorageCoFH reactantSlot = new ItemStorageCoFH(item -> filter.valid(item) && ReactantFuelManager.instance().validReactant(item));
    protected FluidStorageCoFH fuelTank = new FluidStorageCoFH(TANK_SMALL, fluid -> filter.valid(fluid) && ReactantFuelManager.instance().validFluid(fluid));

    public TileDynamoReactant(BlockPos pos, BlockState state) {

        super(TEDynamos.DYNAMO_REACTANT_TILE.get(), pos, state);

        inventory.addSlot(reactantSlot, INPUT);
        tankInv.addTank(fuelTank, INPUT);

        renderFluid = new FluidStack(Fluids.LAVA, BUCKET_VOLUME);

        addAugmentSlots(ThermalCoreConfig.dynamoAugments);
        initHandlers();
    }

    @Override
    protected int getBaseProcessTick() {

        return ReactantFuelManager.instance().getBasePower();
    }

    // region PROCESS
    @Override
    protected boolean canProcessStart() {

        return fuelTank.getAmount() >= ReactantFuelManager.FLUID_AMOUNT && ReactantFuelManager.instance().getEnergy(reactantSlot.getItemStack(), fuelTank.getFluidStack()) > 0;
    }

    @Override
    protected void processStart() {

        if (cacheRenderFluid()) {
            TileStatePacket.sendToClient(this);
        }
        fuel += fuelMax = Math.round(ReactantFuelManager.instance().getEnergy(reactantSlot.getItemStack(), fuelTank.getFluidStack()) * energyMod);
        reactantSlot.consume(1);
        fuelTank.modify(-ReactantFuelManager.FLUID_AMOUNT);
    }

    @Override
    protected boolean cacheRenderFluid() {

        FluidStack prevFluid = renderFluid;
        renderFluid = new FluidStack(fuelTank.getFluidStack(), BUCKET_VOLUME);
        return !FluidHelper.fluidsEqual(renderFluid, prevFluid);
    }
    // endregion

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerDynamoReactant(i, level, worldPosition, inventory, player);
    }

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(FLUID, renderFluid)
                .build();
    }

}
