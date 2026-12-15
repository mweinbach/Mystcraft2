package cofh.thermal.innovation.block.entity;

import cofh.core.compat.trinkets.TrinketsProxy;
import cofh.core.util.helpers.AugmentDataHelper;
import cofh.lib.api.block.entity.IAreaEffectTile;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.energy.EnergyStorageCoFH;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IEnergyStorage;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.innovation.inventory.container.WirelessChargerContainer;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.util.ThermalEnergyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import static cofh.core.util.helpers.AugmentableHelper.getAttributeMod;
import static cofh.lib.api.StorageGroup.INTERNAL;
import static cofh.lib.util.constants.NBTTags.*;
import static cofh.thermal.innovation.init.TInoBlocks.WIRELESS_CHARGER_TILE;
import static cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator;

/**
 * The Wireless Charger ({@code thermal:wireless_charger}).
 * <p>
 * Port (finished by the port): upstream Thermal Innovation 1.19 ships this block entity with an empty
 * {@code tickServer}, no menu, no block and no registration; only its capacity (500,000 RF), transfer (4,000 RF/t) and
 * augment rules (Upgrade, RF, Area) exist. The port's design: while enabled by its redstone control, every tick it
 * sends up to its transfer rate, in total, into the energy items carried by players within its area (armor, off
 * hand, inventory and Trinkets slots; any Team Reborn Energy item, so other mods' tools too), each item that can take
 * more being offered an equal share of what is left. The area is
 * a cube of radius {@link #RADIUS} (9 x 9 x 9) around it; each Area augment adds 1 to the radius. It is filled by cables
 * from any side or by an energy item in its charge slot. It is active (lit, animated) while it charges something.
 * <p>
 * Unlike the Charge Bench (items placed in its nine slots) it charges what players carry; unlike the Flux Capacitor (a
 * battery item charging its holder) it is a powered block serving everyone nearby.
 */
public class WirelessChargerBlockEntity extends AugmentableBlockEntity implements ITickableTile.IServerTickable, IAreaEffectTile {

    public static final BiPredicate<ItemStack, List<ItemStack>> AUG_VALIDATOR = createAllowValidator(TAG_AUGMENT_TYPE_UPGRADE, TAG_AUGMENT_TYPE_RF, TAG_AUGMENT_TYPE_AREA_EFFECT);

    public static final int BASE_CAPACITY = 500000;
    public static final int BASE_XFER = 4000;
    public static final int RADIUS = 4;

    protected ItemStorageCoFH chargeSlot = new ItemStorageCoFH(1, ThermalEnergyHelper::hasEnergyHandlerCap);

    protected int radius = RADIUS;
    protected AABB area;
    /** RF sent last tick and players served last tick, for the GUI. */
    protected int lastTransfer;
    protected int lastPlayers;

    public WirelessChargerBlockEntity(BlockPos pos, BlockState state) {

        super(WIRELESS_CHARGER_TILE.get(), pos, state);

        energyStorage = new EnergyStorageCoFH(BASE_CAPACITY, BASE_XFER);

        inventory.addSlot(chargeSlot, INTERNAL);

        addAugmentSlots(ThermalCoreConfig.storageAugments);
        initHandlers();
    }

    @Override
    public void tickServer() {

        boolean curActive = isActive;
        isActive = false;
        lastTransfer = 0;
        lastPlayers = 0;
        if (redstoneControl().getState() && !energyStorage.isEmpty()) {
            chargePlayers();
        }
        updateActiveState(curActive);
        chargeEnergy();
    }

    protected void chargeEnergy() {

        if (!chargeSlot.isEmpty()) {
            int maxTransfer = Math.min(energyStorage.getMaxReceive(), energyStorage.getSpace());
            IEnergyStorage source = FabricTransfer.getEnergyStorage(chargeSlot.getItemStack(), null);
            if (source != null) {
                energyStorage.receiveEnergy(source.extractEnergy(maxTransfer, false), false);
            }
        }
    }

    /**
     * Shares this tick's transfer between every energy item that can take more, in the players' item order: each item is
     * offered an equal part of what is left, so one big battery cannot take it all.
     */
    protected void chargePlayers() {

        List<IEnergyStorage> targets = new ArrayList<>();
        for (Player player : level.getEntitiesOfClass(Player.class, getArea(), EntitySelector.NO_SPECTATORS)) {
            boolean any = false;
            for (ItemStack stack : carriedItems(player)) {
                if (stack.isEmpty()) {
                    continue;
                }
                IEnergyStorage storage = FabricTransfer.getEnergyStorage(stack, null);
                if (storage != null && storage.canReceive() && storage.getEnergyStored() < storage.getMaxEnergyStored()) {
                    targets.add(storage);
                    any = true;
                }
            }
            if (any) {
                ++lastPlayers;
            }
        }
        int budget = Math.min(energyStorage.getMaxExtract(), energyStorage.getEnergyStored());
        for (int i = 0; i < targets.size() && budget > 0; ++i) {
            int share = Math.max(1, budget / (targets.size() - i));
            int received = targets.get(i).receiveEnergy(share, false);
            if (received > 0) {
                energyStorage.extractEnergy(received, false);
                budget -= received;
                lastTransfer += received;
                isActive = true;
            }
        }
    }

    public static List<ItemStack> carriedItems(Player player) {

        Inventory inv = player.getInventory();
        List<ItemStack> items = new ArrayList<>(inv.armor);
        items.addAll(inv.offhand);
        items.addAll(inv.items);
        Container worn = TrinketsProxy.getAllWorn(player);
        for (int i = 0; i < worn.getContainerSize(); ++i) {
            items.add(worn.getItem(i));
        }
        return items;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new WirelessChargerContainer(i, level, worldPosition, inventory, player);
    }

    // region GUI
    public int getRadius() {

        return radius;
    }

    public int getLastTransfer() {

        return lastTransfer;
    }

    public int getLastPlayers() {

        return lastPlayers;
    }

    @Override
    public int getCurSpeed() {

        return lastTransfer;
    }

    @Override
    public int getMaxSpeed() {

        return energyStorage.getMaxExtract();
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);

        buffer.writeInt(radius);
        buffer.writeInt(lastTransfer);
        buffer.writeInt(lastPlayers);

        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);

        radius = buffer.readInt();
        lastTransfer = buffer.readInt();
        lastPlayers = buffer.readInt();
        area = null;
    }
    // endregion

    // region AUGMENTS
    /** Port: took Integral Components (Upgrade augments); levels through the kits instead. */
    @Override
    public cofh.thermal.lib.util.ThermalTiers.Profile tierProfile() {

        return cofh.thermal.lib.util.ThermalTiers.INTEGRAL;
    }

    @Override
    protected Predicate<ItemStack> augValidator() {

        return item -> AugmentDataHelper.hasAugmentData(item) && AUG_VALIDATOR.test(item, getAugmentsAsList());
    }

    @Override
    protected void resetAttributes() {

        super.resetAttributes();

        radius = RADIUS;
    }

    @Override
    protected void setAttributesFromAugment(CompoundTag augmentData) {

        super.setAttributesFromAugment(augmentData);

        radius += getAttributeMod(augmentData, TAG_AUGMENT_RADIUS);
    }

    @Override
    protected void finalizeAttributes(Map<Enchantment, Integer> enchantmentMap) {

        super.finalizeAttributes(enchantmentMap);
        area = null;
    }
    // endregion

    // region IAreaEffectTile
    @Override
    public AABB getArea() {

        if (area == null) {
            area = new AABB(worldPosition.offset(-radius, -radius, -radius), worldPosition.offset(1 + radius, 1 + radius, 1 + radius));
        }
        return area;
    }

    @Override
    public int getColor() {

        return isActive ? 0xE72C1E : 0x555555;
    }
    // endregion
}
