package cofh.thermalexpansion.block.plate;

import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateCharge}: charges the held items and armour of living things standing on
 * it, and (unless set to players only) energy items lying on it, sharing at most 1,000 RF per tick from its 80,000 RF
 * buffer. Unsecured it charges any living thing; secured, only players who may use it (and their dropped items).
 * Items are charged through Team Reborn Energy's item API.
 */
public class TilePlateCharge extends TilePlatePoweredBase {

    public static final int CHARGE_RATE = 1000;
    public static final int CAPACITY = 80000;

    public boolean chargeItems = true;
    protected int chargeLeft;

    public TilePlateCharge(BlockPos pos, BlockState state) {

        super(TE1710Plates.PLATE_CHARGE_TILE.get(), pos, state, CAPACITY, CHARGE_RATE);
        filterSecure = true;
    }

    @Override
    public void tickServer() {

        chargeLeft = Math.min(CHARGE_RATE, energyStorage.getEnergyStored());
        if (chargeLeft <= 0) {
            return;
        }
        for (Entity entity : getEntitiesOnPlate()) {
            if (chargeLeft <= 0) {
                break;
            }
            boolean living = hasSecurity() && !getAccess().isPublic() ? entity instanceof Player : entity instanceof LivingEntity;
            if (!living && !(chargeItems && entity instanceof ItemEntity)) {
                continue;
            }
            if (!passesSecurity(entity)) {
                continue;
            }
            if (entity instanceof ItemEntity item) {
                if (chargeItem(item::getItem, item::setItem)) {
                    item.setExtendedLifetime();
                }
            } else if (entity instanceof LivingEntity livingEntity) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    chargeItem(() -> livingEntity.getItemBySlot(slot), stack -> livingEntity.setItemSlot(slot, stack));
                }
            }
        }
    }

    /** Charges one stack in place (an entity slot seen as a one-slot storage); returns whether it took energy. */
    protected boolean chargeItem(Supplier<ItemStack> getter, Consumer<ItemStack> setter) {

        ItemStack stack = getter.get();
        if (stack.isEmpty()) {
            return false;
        }
        SingleStackStorage slot = new SingleStackStorage() {

            @Override
            protected ItemStack getStack() {

                return getter.get();
            }

            @Override
            protected void setStack(ItemStack stack) {

                setter.accept(stack);
            }
        };
        EnergyStorage target = EnergyStorage.ITEM.find(stack, ContainerItemContext.ofSingleSlot(slot));
        if (target == null || !target.supportsInsertion()) {
            return false;
        }
        long inserted;
        try (Transaction tx = Transaction.openOuter()) {
            inserted = target.insert(chargeLeft, tx);
            if (inserted > 0) {
                tx.commit();
            }
        }
        if (inserted > 0) {
            energyStorage.modify(-(int) inserted);
            chargeLeft -= (int) inserted;
            return true;
        }
        return false;
    }

    @Override
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        if (action == ContainerPlate.ACTION_SETTINGS) {
            chargeItems = buffer.readBoolean();
            setChanged();
        } else {
            super.handleAction(player, action, buffer);
        }
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(chargeItems);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        chargeItems = buffer.readBoolean();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        chargeItems = !nbt.contains("chargeItems") || nbt.getBoolean("chargeItems");
        if (!nbt.contains("SecureFilter")) {
            filterSecure = true;
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean("chargeItems", chargeItems);
    }
    // endregion

}
