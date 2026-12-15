package cofh.thermalexpansion.block.machine;

import cofh.lib.fluid.FluidStorageCoFH;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.block.entity.MachineBlockEntity;
import cofh.thermalexpansion.gui.container.machine.ContainerEnchanter;
import cofh.thermalexpansion.init.TEEnchanter;
import cofh.thermalexpansion.util.managers.machine.EnchanterManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

import static cofh.core.util.helpers.AugmentableHelper.getAttributeMod;
import static cofh.lib.api.StorageGroup.*;
import static cofh.lib.util.Constants.TANK_LARGE;

/**
 * Thermal Expansion 1.12's Arcane Ensorcellator ({@code TileEnchanter}), which modern Thermal lacks: an arcana (a book)
 * and a reagent plus Liquid Experience make an enchanted book ({@link EnchanterManager}). Built on modern Thermal's
 * machine base, so it has 1.12's machine levels, side configuration, augments and redstone control. As in 1.12 the
 * Arcana Slot (the first input) is locked to arcana by default and the lock can be toggled in the screen; the inputs may
 * be in either slot. The Recombinant Focus augment (1.12's unfinished {@code machineEnchanterEmpowered}, finished by the
 * port) runs the empowered recipes, which write the enchantment at its highest level.
 */
public class TileEnchanter extends MachineBlockEntity {

    public static final String TAG_LOCK = "SlotLock";
    /** Augment attribute of the Recombinant Focus. */
    public static final String TAG_AUGMENT_EMPOWERED = "EnchanterEmpowered";

    protected ItemStorageCoFH arcanaSlot = new ItemStorageCoFH(item -> filter.valid(item) && (this.lockPrimary ? EnchanterManager.instance().isArcana(item) : EnchanterManager.instance().validItem(item)));
    protected ItemStorageCoFH reagentSlot = new ItemStorageCoFH(item -> filter.valid(item) && EnchanterManager.instance().validItem(item));
    protected ItemStorageCoFH outputSlot = new ItemStorageCoFH();
    protected FluidStorageCoFH experienceTank = new FluidStorageCoFH(TANK_LARGE, fluid -> filter.valid(fluid) && EnchanterManager.instance().validFluid(fluid));

    public boolean lockPrimary = true;
    protected boolean empowered;

    public TileEnchanter(BlockPos pos, BlockState state) {

        super(TEEnchanter.MACHINE_ENCHANTER_TILE.get(), pos, state);

        inventory.addSlot(arcanaSlot, INPUT);
        inventory.addSlot(reagentSlot, INPUT);
        inventory.addSlot(outputSlot, OUTPUT);
        inventory.addSlot(chargeSlot, INTERNAL);

        tankInv.addTank(experienceTank, INPUT);

        addAugmentSlots(ThermalCoreConfig.machineAugments);
        initHandlers();
    }

    @Override
    protected int getBaseProcessTick() {

        return EnchanterManager.instance().getBasePower();
    }

    @Override
    protected boolean cacheRecipe() {

        curRecipe = EnchanterManager.instance().getRecipe(this, empowered);
        if (curRecipe != null) {
            itemInputCounts = curRecipe.getInputItemCounts(this);
            fluidInputCounts = curRecipe.getInputFluidCounts(this);
        }
        return curRecipe != null;
    }

    public boolean isEmpowered() {

        return empowered;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerEnchanter(i, level, worldPosition, inventory, player);
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeBoolean(lockPrimary);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        lockPrimary = buffer.readBoolean();
        markChunkUnsaved();
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(lockPrimary);
        buffer.writeBoolean(empowered);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        lockPrimary = buffer.readBoolean();
        empowered = buffer.readBoolean();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        lockPrimary = !nbt.contains(TAG_LOCK) || nbt.getBoolean(TAG_LOCK);
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean(TAG_LOCK, lockPrimary);
    }
    // endregion

    // region AUGMENTS
    @Override
    protected void resetAttributes() {

        super.resetAttributes();
        empowered = false;
    }

    @Override
    protected void setAttributesFromAugment(CompoundTag augmentData) {

        super.setAttributesFromAugment(augmentData);
        empowered |= getAttributeMod(augmentData, TAG_AUGMENT_EMPOWERED) > 0;
    }
    // endregion

}
