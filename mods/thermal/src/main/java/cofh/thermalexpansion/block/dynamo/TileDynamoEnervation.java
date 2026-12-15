package cofh.thermalexpansion.block.dynamo;

import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IEnergyStorage;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.block.entity.DynamoBlockEntity;
import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoEnervation;
import cofh.thermalexpansion.init.TEDynamos;
import cofh.thermalexpansion.util.managers.dynamo.EnervationFuelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

import static cofh.lib.api.StorageGroup.INPUT;

/**
 * Thermal Expansion 1.12's Enervation Dynamo ({@code TileDynamoEnervation}): turns redstone (and anything else with an
 * {@link EnervationFuelManager} fuel) into Redstone Flux, and drains items that store Redstone Flux, leaving them in
 * the slot (1.12 extracted everything the item gave up at once). 40 RF/t base, scaled by its level.
 * <p>
 * 1.12's "Disjunctive Extraction" mode augment (enchanted items as fuel) is not ported: modern Thermal's Disenchantment
 * Dynamo does that.
 */
public class TileDynamoEnervation extends DynamoBlockEntity {

    protected ItemStorageCoFH fuelSlot = new ItemStorageCoFH(item -> filter.valid(item) && EnervationFuelManager.instance().validInput(item));

    public TileDynamoEnervation(BlockPos pos, BlockState state) {

        super(TEDynamos.DYNAMO_ENERVATION_TILE.get(), pos, state);

        inventory.addSlot(fuelSlot, INPUT);

        addAugmentSlots(ThermalCoreConfig.dynamoAugments);
        initHandlers();
    }

    @Override
    protected int getBaseProcessTick() {

        return EnervationFuelManager.instance().getBasePower();
    }

    @Nullable
    protected IEnergyStorage container(ItemStack stack) {

        IEnergyStorage storage = stack.isEmpty() ? null : FabricTransfer.getEnergyStorage(stack, null);
        return storage != null && storage.canExtract() ? storage : null;
    }

    // region PROCESS
    @Override
    protected boolean canProcessStart() {

        ItemStack stack = fuelSlot.getItemStack();
        if (EnervationFuelManager.instance().getEnergy(stack) > 0) {
            return true;
        }
        IEnergyStorage storage = container(stack);
        return storage != null && storage.extractEnergy(storage.getEnergyStored(), true) > 0;
    }

    @Override
    protected void processStart() {

        ItemStack stack = fuelSlot.getItemStack();
        int energy = EnervationFuelManager.instance().getEnergy(stack);
        if (energy > 0) {
            fuel += fuelMax = Math.round(energy * energyMod);
            fuelSlot.consume(1);
            return;
        }
        IEnergyStorage storage = container(stack);
        if (storage != null) {
            // 1.12: an energy container is drained as is; the energy augment multiplier does not apply.
            fuel += fuelMax = storage.extractEnergy(storage.getEnergyStored(), false);
            fuelSlot.setItemStack(stack);
        }
    }
    // endregion

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerDynamoEnervation(i, level, worldPosition, inventory, player);
    }

}
