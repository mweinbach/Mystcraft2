package cofh.thermaldynamics.duct.item;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Iterator;

/**
 * Item counts keyed by item, tag and arrival side. 1.12 used a Trove {@code TObjectIntHashMap}; this is fastutil's
 * equivalent (Minecraft ships fastutil). Item metadata no longer exists.
 */
public class StackMap extends Object2IntOpenHashMap<StackMap.ItemEntry> {

    public boolean addItemstack(ItemStack itemStack, int side) {

        addTo(new ItemEntry(itemStack, side), itemStack.getCount());
        return true;
    }

    public boolean addItemEntry(ItemEntry entry, int amount) {

        if (entry == null) {
            return false;
        }
        addTo(entry, amount);
        return true;
    }

    public IteratorItemstack getItems() {

        return new IteratorItemstack();
    }

    public ObjectIterator<Object2IntMap.Entry<ItemEntry>> entryIterator() {

        return object2IntEntrySet().fastIterator();
    }

    public static final class ItemEntry {

        public final Item item;
        public final int side;
        private final int hash;
        public CompoundTag tag;

        public ItemEntry(ItemStack item, int side) {

            this(item.getItem(), item.getTag(), side);
        }

        public ItemEntry(Item item, CompoundTag tag, int side) {

            this.item = item;
            this.side = side;
            int item_id = Registry.ITEM.getId(item);
            if (tag == null) {
                this.tag = null;
                this.hash = item_id << 3 | side;
            } else {
                this.tag = tag.copy();
                this.hash = (item_id << 3 | side) ^ this.tag.hashCode();
            }
        }

        public ItemStack toItemStack(int amount) {

            ItemStack itemStack = new ItemStack(item, amount);
            if (tag != null) {
                itemStack.setTag(tag.copy());
            }
            return itemStack;
        }

        @Override
        public String toString() {

            return "ItemEntry{" + "item=" + item + ", hash=" + hash + ", tag=" + tag + ", side=" + side + '}';
        }

        @Override
        public boolean equals(Object o) {

            if (this == o) {
                return true;
            }
            if (!(o instanceof ItemEntry itemEntry)) {
                return false;
            }
            if (hash != itemEntry.hash || side != itemEntry.side || !item.equals(itemEntry.item)) {
                return false;
            }
            if (tag != null) {
                if (itemEntry.tag == null) {
                    return false;
                } else if (tag != itemEntry.tag) {
                    if (tag.equals(itemEntry.tag)) {
                        tag = itemEntry.tag;
                    } else {
                        return false;
                    }
                }
            } else {
                return itemEntry.tag == null;
            }
            return true;
        }

        @Override
        public int hashCode() {

            return hash;
        }

    }

    public class IteratorItemstack implements Iterator<ItemStack>, Iterable<ItemStack> {

        public final ObjectIterator<Object2IntMap.Entry<ItemEntry>> iterator;

        public IteratorItemstack() {

            iterator = entryIterator();
        }

        @Override
        public boolean hasNext() {

            return iterator.hasNext();
        }

        @Override
        public ItemStack next() {

            Object2IntMap.Entry<ItemEntry> entry = iterator.next();
            return entry.getKey().toItemStack(entry.getIntValue());
        }

        @Override
        public Iterator<ItemStack> iterator() {

            return this;
        }

        @Override
        public void remove() {

            throw new UnsupportedOperationException("remove");
        }

    }

}
