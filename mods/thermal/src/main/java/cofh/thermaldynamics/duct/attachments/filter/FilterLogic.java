package cofh.thermaldynamics.duct.attachments.filter;

import cofh.lib.fluid.FluidStack;
import cofh.thermaldynamics.util.FluidHelper;
import cofh.thermaldynamics.util.InventoryHelper;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.material.Fluid;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static cofh.thermaldynamics.duct.attachments.servo.ServoItem.maxSize;

public class FilterLogic implements IFilterItems, IFilterFluid, IFilterConfig {

    public static final int[] maxFilterItems = { 3, 6, 9, 12, 15 };
    public static final int[] maxFilterItemWidth = { 3, 3, 3, 4, 5 };
    private final static int flagBlackList = 0;
    private final static int flagIgnoreMetadata = 1;
    private final static int flagIgnoreNBT = 2;
    private final static int flagIgnoreOreDictionary = 3;
    private final static int flagIgnoreMod = 4;
    public final static String[] flagTypes = { "whiteList", "metadata", "nbt", "oreDict", "modSorting" };

    private final ItemStack[] items;

    public boolean recalc = true;
    public final ConnectionBase connection;
    public final int type;
    public static final boolean[] defaultflags = { true, false, false, true, true };
    boolean[] flags = { true, false, false, true, true };

    Set<TagKey<Item>> oreIds;
    LinkedList<ItemStack> quickItems;

    HashSet<String> modNames;
    HashSet<Fluid> fluidsSimple;
    HashSet<FluidVariant> fluidsNBT;

    public static int[] options = { 0, 1, 6, 6, 6 };
    private final Duct.Type transferType;
    private int[] validFlags;
    public boolean levelsChanged;

    public FilterLogic(int type, Duct.Type transferType, ConnectionBase connection) {

        this.type = type;
        this.transferType = transferType;

        items = new ItemStack[maxFilterItems[type]];
        Arrays.fill(items, ItemStack.EMPTY);

        if (transferType == Duct.Type.ITEM) {
            quickItems = new LinkedList<>();
        } else if (transferType == Duct.Type.FLUID) {
            fluidsSimple = new HashSet<>();
            fluidsNBT = new HashSet<>();
        }
        this.connection = connection;

        initLevels();
    }

    public int[] getValidLevels() {

        return validLevels;
    }

    public void calcItems() {

        synchronized (items) {
            recalc = false;

            if (isItem()) {
                quickItems.clear();

                if (!flags[flagIgnoreOreDictionary]) {
                    if (oreIds == null) {
                        oreIds = new HashSet<>();
                    } else {
                        oreIds.clear();
                    }
                } else {
                    oreIds = null;
                }

                if (!flags[flagIgnoreMod]) {
                    if (modNames == null) {
                        modNames = new HashSet<>();
                    } else {
                        modNames.clear();
                    }
                } else {
                    modNames = null;
                }
            } else if (isFluid()) {
                fluidsSimple.clear();
                fluidsNBT.clear();
            }

            itemLoop:
            for (ItemStack item : items) {
                if (!item.isEmpty()) {
                    if (isItem()) {
                        if (!flags[flagIgnoreMod]) {
                            modNames.add(Registry.ITEM.getKey(item.getItem()).getNamespace());
                        }
                        if (!flags[flagIgnoreOreDictionary]) {
                            oreIds.addAll(oreTags(item));
                        }
                        ItemStack d = item.copy();
                        if (flags[flagIgnoreMetadata] && d.hasTag()) {
                            d.removeTagKey("Damage");
                        }
                        if (flags[flagIgnoreNBT]) {
                            d.setTag(null);
                        }
                        for (ItemStack i : quickItems) {
                            if (InventoryHelper.itemsIdentical(d, i)) {
                                continue itemLoop;
                            }
                        }
                        quickItems.add(d);

                    } else if (isFluid()) {
                        FluidStack fluidStack = FluidHelper.getFluidForFilledItem(item);
                        if (fluidStack != null) {
                            if (!fluidStack.hasTag() || flags[flagIgnoreNBT]) {
                                fluidsSimple.add(fluidStack.getFluid());
                            } else {
                                fluidsNBT.add(fluidStack.variant());
                            }
                        }
                    }
                }
            }
        }
    }

    public boolean isFluid() {

        return transferType == Duct.Type.FLUID;
    }

    public boolean isItem() {

        return transferType == Duct.Type.ITEM;
    }

    @Override
    public boolean matchesFilter(ItemStack item) {

        if (recalc) {
            calcItems();
        }

        boolean returnValue = !flags[flagBlackList];

        if (!flags[flagIgnoreMod]) {
            if (modNames.contains(Registry.ITEM.getKey(item.getItem()).getNamespace())) {
                return returnValue;
            }
        }
        if (!flags[flagIgnoreOreDictionary] && !oreIds.isEmpty()) {
            for (TagKey<Item> tag : oreTags(item)) {
                if (oreIds.contains(tag)) {
                    return returnValue;
                }
            }
        }
        for (ItemStack filter : quickItems) {
            if (filter.getItem() != item.getItem()) {
                continue;
            }
            if (!flags[flagIgnoreNBT] && !tagsMatch(item, filter, flags[flagIgnoreMetadata])) {
                continue;
            }

            return returnValue;
        }
        return !returnValue;
    }

    @Override
    public boolean shouldIncRouteItems() {

        return levels[levelConservativeMode] == 1;
    }

    @Override
    public int getMaxStock() {

        return levels[levelRetainSize] == 0 ? Integer.MAX_VALUE : levels[levelRetainSize];
    }

    @Override
    public ItemStack[] getFilterStacks() {

        return items;
    }

    @Override
    public void onChange() {

        recalc = true;
    }

    @Override
    public int filterStackGridWidth() {

        return maxFilterItemWidth[type];
    }

    @Override
    public boolean getFlag(int flagType) {

        return flags[flagType];
    }

    @Override
    public boolean setFlag(int flagType, boolean flag) {

        if (!canAlterFlag(transferType, type, flagType)) {
            return false;
        }
        if (connection.baseTile.world().isClientSide) {
            connection.sendFilterConfigPacketFlag(flagType, flag);
        } else {
            connection.baseTile.setChanged();
        }
        flags[flagType] = flag;
        recalc = true;
        return true;
    }

    @Override
    public String flagType(int flagType) {

        return flagTypes[flagType];
    }

    @Override
    public int numFlags() {

        return flags.length;
    }

    public int[] validFlags() {

        return validFlags;
    }

    @Override
    public boolean canAlterFlag(int flagType) {

        return canAlterFlag(transferType, type, flagType);
    }

    public static boolean canAlterFlag(Duct.Type transferType, int type, int flagType) {

        return (transferType == Duct.Type.ITEM && options[type] >= flagType) || (transferType == Duct.Type.FLUID && (flagType == flagBlackList || flagType == flagIgnoreNBT));
    }

    public void readFromNBT(CompoundTag tag) {

        ListTag list = tag.getList("Inventory", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag nbt = list.getCompound(i);
            int slot = nbt.getInt("Slot");

            if (slot >= 0 && slot < items.length) {
                items[slot] = ItemStack.of(nbt);
            }
        }
        recalc = true;
        handleFlagByte(tag.getByte("Flags"));

        CompoundTag nbt = tag.getCompound("Levels");
        for (int i = 0; i < levels.length; i++) {
            if (nbt.contains("Level" + i)) {
                levels[i] = Math.max(minLevels[type][i], Math.min(maxLevels[type][i], nbt.getInt("Level" + i)));
            } else {
                levels[i] = defaultLevels[i];
            }
        }
    }

    public void writeToNBT(CompoundTag tag) {

        ListTag list = new ListTag();
        for (int i = 0; i < items.length; i++) {
            if (!items[i].isEmpty()) {
                CompoundTag nbt = new CompoundTag();
                nbt.putInt("Slot", i);
                items[i].save(nbt);
                list.add(nbt);
            }
        }
        tag.put("Inventory", list);
        tag.putByte("Flags", (byte) getFlagByte());

        CompoundTag nbt = new CompoundTag();
        for (int i = 0; i < levels.length; i++) {
            nbt.putInt("Level" + i, levels[i]);
        }
        tag.put("Levels", nbt);
    }

    @Override
    public boolean allowFluid(FluidStack fluid) {

        if (fluid == null || fluid.isEmpty()) {
            return flags[flagBlackList];
        }
        if (recalc) {
            calcItems();
        }
        if (!fluid.hasTag() || flags[flagIgnoreNBT]) {
            return !flags[flagBlackList] == fluidsSimple.contains(fluid.getFluid());
        } else {
            return !flags[flagBlackList] == fluidsNBT.contains(fluid.variant());
        }
    }

    public int getFlagByte() {

        int t = 0;
        for (int i = 0; i < flags.length; i++) {
            if (flags[i]) {
                t = t | (1 << i);
            }
        }
        return t;
    }

    public void handleFlagByte(int t) {

        for (int i = 0; i < flags.length; i++) {
            if (canAlterFlag(i)) {
                flags[i] = (t & (1 << i)) != 0;
            } else {
                flags[i] = defaultflags[i];
            }
        }
    }

    public enum Perm {
        FILTER(true, false, Duct.Type.ITEM), SERVO(false, true, Duct.Type.ITEM), ALL(true, true, Duct.Type.ITEM);

        public final boolean filter;
        public final boolean servo;
        public final Duct.Type ductType;

        Perm(boolean filter, boolean servo, Duct.Type ductType) {

            this.filter = filter;
            this.servo = servo;
            this.ductType = ductType;
        }

        public boolean appliesTo(FilterLogic base) {

            return base.transferType == ductType && ((base.connection.isFilter() && filter) || (base.connection.isServo() && servo));
        }
    }

    public static final Perm[] levelPerms = { Perm.SERVO, Perm.SERVO, Perm.FILTER, Perm.ALL };
    public static final int[][] minLevels = { { 1, 0, 0, 0 }, { 1, 0, 0, 0 }, { 1, 0, 0, 0 }, { 1, 0, 0, 0 }, { 1, 0, 0, 0 }, };

    public static final int[][] maxLevels = { { maxSize[0], 0, 1, 0 }, { maxSize[1], 0, 1, 0 }, { maxSize[2], 3, 1, 64 }, { maxSize[3], 3, 1, 128 }, { maxSize[4], 3, 1, 320 } };

    public static final int[] defaultLevels = { 64, 0, 1, 0 };
    public int[] validLevels;
    public final static String[] levelNames = { "stacksize", "routeType", "antiSpam", "stockSize" };

    private final int[] levels = new int[defaultLevels.length];

    private void initLevels() {

        IntArrayList vLevels = new IntArrayList(levels.length);

        for (int i = 0; i < levels.length; i++) {
            levels[i] = Math.max(Math.min(defaultLevels[i], maxLevels[type][i]), minLevels[type][i]);
            if (i != levelStackSize && i != levelRetainSize && levelPerms[i].appliesTo(this) && minLevels[type][i] < maxLevels[type][i]) {
                vLevels.add(i);
            }
        }
        validLevels = vLevels.toIntArray();
        vLevels.clear();

        for (int i = 0; i < numFlags(); i++) {
            if (canAlterFlag(i)) {
                vLevels.add(i);
            }
        }
        validFlags = vLevels.toIntArray();
    }

    public final static int levelStackSize = 0;
    public final static int levelRouteMode = 1;
    public final static int levelConservativeMode = 2;
    public final static int levelRetainSize = 3;

    public void incLevel(int i) {

        incLevel(i, 1, true);
    }

    public void decLevel(int i) {

        decLevel(i, 1, true);
    }

    public void incLevel(int i, int amount, boolean wrap) {

        int l = getLevel(i) + amount;
        if (l > maxLevels[type][i]) {
            if (wrap) {
                l = minLevels[type][i];
            } else {
                l = maxLevels[type][i];
            }
        }
        setLevel(i, l);
    }

    public void decLevel(int i, int amount, boolean wrap) {

        int l = getLevel(i) - amount;
        if (l < minLevels[type][i]) {
            if (wrap) {
                l = maxLevels[type][i];
            } else {
                l = minLevels[type][i];
            }
        }
        setLevel(i, l);
    }

    public void setLevel(int i, int level) {

        setLevel(i, level, true);
    }

    public void setLevel(int i, int level, boolean sendUpdate) {

        if (level < minLevels[type][i]) {
            level = minLevels[type][i];
        }
        if (level > maxLevels[type][i]) {
            level = maxLevels[type][i];
        }
        if (levels[i] == level) {
            return;
        }
        if (!levelPerms[i].appliesTo(this)) {
            return;
        }
        if (connection.baseTile.world().isClientSide && sendUpdate) {
            connection.sendFilterConfigPacketLevel(i, level);
        } else {
            connection.baseTile.setChanged();
            levelsChanged = true;
        }
        levels[i] = level;
    }

    public int getLevel(int i) {

        return levels[i];
    }

    /**
     * 1.12's ore dictionary names became Forge-style item tags: the {@code forge:} tags with a path such as
     * {@code ingots/tin}, the closest match to ore dictionary entries like {@code ingotTin}.
     */
    static Set<TagKey<Item>> oreTags(ItemStack stack) {

        return stack.getTags().filter(tag -> tag.location().getNamespace().equals("forge") && tag.location().getPath().contains("/")).collect(Collectors.toSet());
    }

    /**
     * Item tags compared as 1.12 compared NBT; "ignore metadata" leaves out the damage value, which was metadata in
     * 1.12.
     */
    static boolean tagsMatch(ItemStack a, ItemStack b, boolean ignoreDamage) {

        CompoundTag ta = a.getTag();
        CompoundTag tb = b.getTag();
        if (ignoreDamage) {
            ta = withoutDamage(ta);
            tb = withoutDamage(tb);
        }
        if (ta == null || ta.isEmpty()) {
            return tb == null || tb.isEmpty();
        }
        return ta.equals(tb);
    }

    static CompoundTag withoutDamage(CompoundTag tag) {

        if (tag == null || !tag.contains("Damage")) {
            return tag;
        }
        CompoundTag copy = tag.copy();
        copy.remove("Damage");
        return copy;
    }

}
