package cofh.thermaldynamics.duct.attachments.filter;

import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.init.TDItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;

public abstract class FilterBase extends ConnectionBase {

    public FilterBase(TileGrid tile, byte side) {

        super(tile, side);
    }

    public FilterBase(TileGrid tile, byte side, int type) {

        super(tile, side, type);

    }

    @Override
    public boolean isFilter() {

        return true;
    }

    @Override
    public boolean isServo() {

        return false;
    }

    @Override
    public boolean canSend() {

        return true;
    }

    @Override
    public String getName() {

        return "item.thermaldynamics.filter_" + cofh.thermaldynamics.item.ItemAttachment.TIER_NAMES[type % 5];
    }

    @Override
    public ItemStack getPickBlock() {

        return TDItems.itemFilter == null ? ItemStack.EMPTY : new ItemStack(TDItems.itemFilter[type % TDItems.itemFilter.length]);
    }


    /* IPortableData */
    @Override
    public void writePortableData(Player player, CompoundTag tag) {

        super.writePortableData(player, tag);
        tag.putString("DisplayType", "item.thermaldynamics.filter_basic");
    }

}
