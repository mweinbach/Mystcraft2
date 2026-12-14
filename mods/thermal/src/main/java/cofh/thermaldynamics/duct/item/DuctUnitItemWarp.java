package cofh.thermaldynamics.duct.item;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import cofh.thermaldynamics.init.TDProps;
import cofh.thermaldynamics.network.PacketTileInfo;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import cofh.lib.util.Utils;

/**
 * The item part of a Warp Itemduct (1.12's {@code DuctUnitItemWarp}, 1.11.2's {@code DuctUnitItemEnder}, 1.7.10's
 * {@code TileItemDuctEnder}).
 * <p>
 * While its energy grid holds at least {@link TDProps#ENDER_TRANSMIT_COST} RF, every item that enters or moves on
 * costs that much and is carried instantly ({@link #multiAdvance}) through all connected Warp Itemducts: into the
 * destination inventory, or onto the first other itemduct of its route. Without energy the duct is a slow itemduct
 * (60 steps per block instead of 40).
 */
public class DuctUnitItemWarp extends DuctUnitItem {

    final DuctUnitEnergy enderEnergy;
    public boolean powered = false;

    public DuctUnitItemWarp(cofh.thermaldynamics.duct.tiles.TileGrid parent, Duct duct, DuctUnitEnergy enderEnergy) {

        super(parent, duct);
        this.enderEnergy = enderEnergy;
    }

    @Override
    public int getDuctLength() {

        return isPowered() ? 1 : 60;
    }

    @Override
    public int getPipeHalfLength() {

        return isPowered() ? 1 : 30;
    }

    @Override
    public boolean acceptingItems() {

        GridEnergy grid = enderEnergy.getGrid();
        return grid != null && grid.isPowered();
    }

    /** Takes the energy for one warp, if the grid has it. */
    boolean useWarpEnergy() {

        GridEnergy energyGrid = enderEnergy.getGrid();
        if (energyGrid != null && energyGrid.myStorage.getEnergyStored() >= TDProps.ENDER_TRANSMIT_COST && energyGrid.myStorage.extractEnergy(TDProps.ENDER_TRANSMIT_COST, true) >= TDProps.ENDER_TRANSMIT_COST) {
            energyGrid.myStorage.extractEnergy(TDProps.ENDER_TRANSMIT_COST, false);
            return true;
        }
        return false;
    }

    @Override
    public void tickItems() {

        if (itemsToAdd.size() > 0) {
            myItems.addAll(itemsToAdd);
            itemsToAdd.clear();
            hasChanged = true;
        }
        if (myItems.size() > 0) {
            for (TravelingItem travelingItem : myItems) {
                if (grid.repoll) {
                    grid.poll(travelingItem);
                }
                if (travelingItem.reRoute || travelingItem.myPath == null) {
                    travelingItem.bounceItem(this);
                } else if (useWarpEnergy()) {
                    multiAdvance(travelingItem, false);
                } else {
                    travelingItem.tickForward(this);
                }
            }
            if (itemsToRemove.size() > 0) {
                myItems.removeAll(itemsToRemove);
                itemsToRemove.clear();
                hasChanged = true;
            }
        }
        if (hasChanged) {
            grid.shouldRepoll = true;
        }
        updateRender();
    }

    /**
     * 1.12 warped a newly inserted item at once. Items inserted through the Fabric transfer API arrive while a
     * transaction is open or closing, when the destination inventory cannot be filled; those are queued like on any
     * itemduct and warp on the duct's next tick.
     */
    @Override
    public void insertNewItem(TravelingItem travelingItem) {

        if (travelingItem.myPath != null && Transaction.getLifecycle() == Transaction.Lifecycle.NONE && useWarpEnergy()) {
            multiAdvance(travelingItem, true);
        } else {
            super.insertNewItem(travelingItem);
        }
    }

    /**
     * Moves an item through every connected Warp Itemduct along its route in one go. It ends in the destination
     * inventory, on the first duct that is not a Warp Itemduct, or (re-routing) on the duct where the route breaks.
     */
    public void multiAdvance(TravelingItem travelingItem, boolean newInsert) {

        DuctUnitItem duct = this;

        while (true) {
            duct.pulseLine(travelingItem.direction, (byte) (travelingItem.oldDirection ^ 1));
            DuctUnitItem newHome = duct.getConnectedSide(travelingItem.direction);
            if (newHome != null) {
                if (newHome.getConnectedSide(travelingItem.direction ^ 1) != null) {
                    duct = newHome;
                    if (travelingItem.myPath.hasNextDirection()) {
                        travelingItem.oldDirection = travelingItem.direction;
                        travelingItem.direction = travelingItem.myPath.getNextDirection();
                    } else {
                        travelingItem.reRoute = true;
                        transferItem(travelingItem, duct, newInsert);
                        return;
                    }
                    if (duct.getClass() != DuctUnitItemWarp.class) {
                        transferItem(travelingItem, duct, newInsert);
                        return;
                    }
                } else {
                    travelingItem.reRoute = true;
                    transferItem(travelingItem, duct, newInsert);
                    return;
                }
            } else if (duct.isOutput(travelingItem.direction) && duct.parent.getConnectionType(travelingItem.direction).allowTransfer) {
                travelingItem.stack.setCount(duct.insertIntoInventory(travelingItem.stack.copy(), travelingItem.direction));

                if (travelingItem.stack.getCount() > 0) {
                    travelingItem.reRoute = true;
                    transferItem(travelingItem, duct, newInsert);
                } else if (!newInsert) {
                    itemsToRemove.add(travelingItem);
                }
                return;
            } else {
                travelingItem.reRoute = true;
                transferItem(travelingItem, duct, newInsert);
                return;
            }
        }
    }

    public void transferItem(TravelingItem travelingItem, DuctUnitItem duct, boolean newInsert) {

        if (newInsert) {
            if (grid != null) {
                grid.shouldRepoll = true;
            }
            duct.transferItem(travelingItem);
        } else if (duct != this) {
            duct.transferItem(travelingItem);
            itemsToRemove.add(travelingItem);
        }
    }

    // region RENDER STATE
    public boolean isPowered() {

        GridEnergy energyGrid = enderEnergy.getGrid();
        return energyGrid != null ? energyGrid.isPowered() : powered;
    }

    public void sendPowerPacket() {

        PacketTileInfo myPayload = newPacketTileInfo();
        myPayload.writeByte(TileInfoPackets.ENDER_POWER);
        myPayload.writeBoolean(powered);
        myPayload.sendToAllAround(parent);
    }

    @Override
    public void handlePacketType(FriendlyByteBuf payload, int b) {

        if (b == TileInfoPackets.ENDER_POWER) {
            powered = payload.readBoolean();
            centerLine = 0;
            for (int i = 0; i < centerLineSub.length; i++) {
                centerLineSub[i] = 0;
            }
        } else {
            super.handlePacketType(payload, b);
        }
    }

    @Override
    public boolean shouldRenderInPass(int pass) {

        return pass == 0 && (powered || super.shouldRenderInPass(pass));
    }

    /** 1.12 replaced the item duct's description with the power flag; the port keeps both (and so the dense look). */
    @Override
    public void writeToTilePacket(FriendlyByteBuf payload) {

        super.writeToTilePacket(payload);
        payload.writeBoolean(isPowered());
    }

    @Override
    public void handleTilePacket(FriendlyByteBuf payload) {

        super.handleTilePacket(payload);
        powered = payload.readBoolean();
    }

    /** Server: tells clients when the power state changes, and sends travelling items while unpowered. */
    public void updateRender() {

        Level level = parent.getLevel();
        if (level == null || Utils.isClientWorld(level)) {
            return;
        }
        GridEnergy energyGrid = enderEnergy.getGrid();
        if (energyGrid != null && energyGrid.isPowered() != powered) {
            powered = energyGrid.isPowered();
            sendPowerPacket();
        }
        if (!powered && hasChanged) {
            hasChanged = false;
            sendTravelingItemsPacket();
        }
    }
    // endregion

}
