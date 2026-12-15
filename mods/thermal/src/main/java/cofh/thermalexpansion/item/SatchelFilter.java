package cofh.thermalexpansion.item;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static net.minecraft.nbt.Tag.TAG_COMPOUND;

/**
 * CoFH Core 1.12's {@code ItemFilter}/{@code ItemFilterWrapper} as kept on a Satchel ({@code Filter} tag): ghost item
 * slots and four flags - whitelist, ore dictionary (here: any shared item tag), metadata (here: damage) and NBT.
 */
public class SatchelFilter extends SimpleContainer {

    public static final String TAG_FILTER = "Filter";
    public static final int FLAG_WHITELIST = 0;
    public static final int FLAG_ORE_DICT = 1;
    public static final int FLAG_METADATA = 2;
    public static final int FLAG_NBT = 3;

    private final ItemStack holder;
    private final boolean[] flags = new boolean[4];

    public SatchelFilter(ItemStack holder, int size) {

        super(size);
        this.holder = holder;
        CompoundTag tag = holder.getTag() == null ? new CompoundTag() : holder.getTag().getCompound(TAG_FILTER);
        int value = tag.getByte("Flags");
        for (int i = 0; i < flags.length; i++) {
            flags[i] = (value & 1 << i) != 0;
        }
        ListTag list = tag.getList("Items", TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag slotTag = list.getCompound(i);
            int slot = slotTag.getInt("Slot");
            if (slot >= 0 && slot < size) {
                super.setItem(slot, ItemStack.of(slotTag));
            }
        }
    }

    public boolean getFlag(int flag) {

        return flags[flag];
    }

    public void setFlag(int flag, boolean value) {

        flags[flag] = value;
        save();
    }

    @Override
    public int getMaxStackSize() {

        return 1;
    }

    @Override
    public void setChanged() {

        super.setChanged();
        save();
    }

    /** 1.12 {@code ItemFilterWrapper#markDirty}: write the filter back onto the satchel. */
    public void save() {

        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            if (!stack.isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                slotTag.putInt("Slot", i);
                stack.save(slotTag);
                list.add(slotTag);
            }
        }
        tag.put("Items", list);
        int value = 0;
        for (int i = 0; i < flags.length; i++) {
            if (flags[i]) {
                value |= 1 << i;
            }
        }
        tag.putByte("Flags", (byte) value);
        holder.getOrCreateTag().put(TAG_FILTER, tag);
    }

    /** 1.12 {@code ItemFilter#matches}. */
    public boolean matches(ItemStack stack) {

        boolean ret = flags[FLAG_WHITELIST];
        if (flags[FLAG_ORE_DICT]) {
            Set<TagKey<Item>> tags = stack.getTags().collect(Collectors.toSet());
            for (int i = 0; i < getContainerSize(); i++) {
                ItemStack item = getItem(i);
                if (!item.isEmpty() && item.getTags().anyMatch(tags::contains)) {
                    return ret;
                }
            }
        }
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack item = getItem(i);
            if (item.isEmpty() || item.getItem() != stack.getItem()) {
                continue;
            }
            if (flags[FLAG_METADATA] && item.getDamageValue() != stack.getDamageValue()) {
                continue;
            }
            if (flags[FLAG_NBT] && !Objects.equals(item.getTag(), stack.getTag())) {
                continue;
            }
            return ret;
        }
        return !ret;
    }

    static String id(Item item) {

        return Registry.ITEM.getKey(item).toString();
    }

}
