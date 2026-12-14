package cofh.thermaldynamics.duct.item;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.multiblock.IGridTile;
import cofh.thermaldynamics.multiblock.MultiBlockGridWithRoutes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class GridItem extends MultiBlockGridWithRoutes<DuctUnitItem, GridItem> {

    public GridItem(Level world) {

        super(world);
    }

    public int travelingItemsCount = 0;
    public static ArrayList<Attachment> toTick = new ArrayList<>();
    public HashMap<BlockPos, StackMap> travelingItems = new HashMap<>();
    public boolean shouldRepoll = true;
    public boolean repoll = false;

    @Override
    public void addInfo(List<Component> info, Player player, boolean debug) {

        super.addInfo(info, player, debug);
        addInfo(info, "items", travelingItemsCount);
    }

    @Override
    public void onMajorGridChange() {

        super.onMajorGridChange();
        shouldRepoll = true;
    }

    @Override
    public void onMinorGridChange() {

        super.onMinorGridChange();
        shouldRepoll = true;
    }

    @Override
    public void tickGrid() {

        super.tickGrid();

        repoll = shouldRepoll;
        if (shouldRepoll) {
            if (!travelingItems.isEmpty()) {
                travelingItems.clear();
            }
            travelingItemsCount = 0;
        }
        shouldRepoll = false;

        for (IGridTile m : nodeSet) {
            if (!m.tickPass(0)) {
                break;
            }
        }
        if (repoll || travelingItemsCount > 0) {
            for (IGridTile m : idleSet) {
                if (!m.tickPass(0)) {
                    break;
                }
            }
        }
        if (!toTick.isEmpty()) {
            for (Attachment attachment : toTick) {
                attachment.tick(1);
            }
            for (Attachment attachment : toTick) {
                attachment.tick(2);
            }
            toTick.clear();
        }
        super.tickGrid();
    }

    @Override
    public boolean canAddBlock(IGridTile aBlock) {

        return aBlock instanceof DuctUnitItem;
    }

    /* HELPERS */
    public void poll(TravelingItem item) {

        travelingItemsCount++;

        if (item.myPath == null) {
            return;
        }
        BlockPos dest = item.getDest();
        StackMap list = travelingItems.computeIfAbsent(dest, k -> new StackMap());
        list.addItemEntry(item.getStackEntry(), item.stack.getCount());
    }

}

