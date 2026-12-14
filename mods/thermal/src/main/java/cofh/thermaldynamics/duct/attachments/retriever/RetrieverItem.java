package cofh.thermaldynamics.duct.attachments.retriever;

import cofh.thermaldynamics.util.InventoryHelper;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.duct.item.TravelingItem;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.multiblock.Route;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import cofh.lib.transfer.IItemHandler;

import java.util.Iterator;

public class RetrieverItem extends ServoItem {

    boolean baseTileHasOtherOutputs = false;

    public RetrieverItem(TileGrid tile, byte side) {

        super(tile, side);
    }

    public RetrieverItem(TileGrid tile, byte side, int type) {

        super(tile, side, type);
    }

    @Override
    public boolean canSend() {

        return false;
    }

    @Override
    public String getInfo() {

        return "tab.thermaldynamics.retrieverItem";
    }

    @Override
    public ResourceLocation getId() {

        return AttachmentRegistry.RETRIEVER_ITEM;
    }

    @Override
    public ItemStack getPickBlock() {

        return TDItems.itemRetriever == null ? ItemStack.EMPTY : new ItemStack(TDItems.itemRetriever[type % TDItems.itemRetriever.length]);
    }

    @Override
    public String getName() {

        return "item.thermaldynamics.retriever_" + cofh.thermaldynamics.item.ItemAttachment.TIER_NAMES[type % 5];
    }

    @Override
    public boolean allowDuctConnection() {

        return true;
    }


    @Override
    public void postNeighborChange() {

        baseTileHasOtherOutputs = false;
        for (int i = 0; i < 6; i++) {
            Attachment attachment = baseTile.getAttachment(side);
            if ((itemDuct.isOutput(side) || itemDuct.isInput(side)) && (attachment == null || attachment.canSend())) {
                baseTileHasOtherOutputs = true;
                break;
            }
        }
        super.postNeighborChange();

    }

    @Override
    public void handleItemSending() {

        IItemHandler simulatedInv = getCachedInv();

        for (Route route : routesWithInsertSideList) {
            DuctUnitItem endPoint = (DuctUnitItem) route.endPoint;

            int i = route.getLastSide();

            Attachment attachment = endPoint.parent.getAttachment(i);
            if (attachment != null && !attachment.canSend()) {
                continue;
            }

            DuctUnitItem.Cache cache = endPoint.tileCache[i];

            if (cache == null || (!endPoint.isInput(i) && !endPoint.isOutput(i)) || !endPoint.parent.getConnectionType(i).allowTransfer) {
                continue;
            }

            {
                IItemHandler inv = cache.getItemHandler(i ^ 1);
                if (inv == null) {
                    continue;
                }

                for (int slot = 0; slot < inv.getSlots(); slot++) {
                    ItemStack item = inv.getStackInSlot(slot);
                    if (item.isEmpty()) {
                        continue;
                    }
                    item = limitOutput(InventoryHelper.cloneStack(item, multiStack[type] ? item.getMaxStackSize() : item.getCount()));
                    if (item.isEmpty()) {
                        continue;
                    }
                    if (!filter.matchesFilter(item) || !cache.filter.matchesFilter(item)) {
                        continue;
                    }
                    ItemStack remainder = DuctUnitItem.simulateInsertItemStackIntoInventory(simulatedInv, item.copy(), side ^ 1, filter.getMaxStock());
                    if (!remainder.isEmpty()) {
                        item.shrink(remainder.getCount());
                    }
                    if (item.getCount() <= 0) {
                        continue;
                    }
                    Route route1 = endPoint.getRoute(itemDuct);
                    if (route1 == null) {
                        continue;
                    }
                    int maxStackSize = item.getCount();
                    item = inv.extractItem(slot, maxStackSize, false);
                    if (item.isEmpty()) {
                        continue;
                    }
                    // No turning back now
                    route1 = route1.copy();
                    route1.pathDirections.add(side);

                    if (multiStack[type] && item.getCount() < maxStackSize) {
                        for (; item.getCount() < maxStackSize && slot < inv.getSlots(); slot++) {
                            if (InventoryHelper.itemsEqualWithMetadata(inv.getStackInSlot(slot), item, true)) {
                                ItemStack extract = inv.extractItem(slot, maxStackSize - item.getCount(), false);
                                if (!extract.isEmpty()) {
                                    item.grow(extract.getCount());
                                }
                            }
                        }
                    }

                    endPoint.insertNewItem(new TravelingItem(item, endPoint, route1, (byte) (i ^ 1), getSpeed()));
                    routesWithInsertSideList.advanceCursor();
                    return;
                }
            }

        }
    }

    @Override
    public void handleStuffedItems() {

        for (Iterator<ItemStack> iterator = stuffedItems.iterator(); iterator.hasNext(); ) {
            ItemStack stuffedItem = iterator.next();
            if (!filter.matchesFilter(stuffedItem)) {
                continue;
            }

            stuffedItem.setCount(itemDuct.insertIntoInventory(stuffedItem, side));
            if (stuffedItem.getCount() <= 0) {
                iterator.remove();
            }
        }
        super.handleStuffedItems();
    }

    /* IPortableData */
    @Override
    public void writePortableData(Player player, CompoundTag tag) {

        super.writePortableData(player, tag);
        tag.putString("DisplayType", "item.thermaldynamics.retriever_basic");
    }

}
