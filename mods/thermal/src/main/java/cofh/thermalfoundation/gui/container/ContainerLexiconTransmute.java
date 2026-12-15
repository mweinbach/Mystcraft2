package cofh.thermalfoundation.gui.container;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.lib.inventory.container.slot.SlotLocked;
import cofh.lib.inventory.container.slot.SlotRemoveOnly;
import cofh.thermalfoundation.init.TFLexicon;
import cofh.thermalfoundation.util.LexiconManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Thermal Foundation 1.12's {@code ContainerLexiconTransmute} (the empowered Forge Lexicon's "Transmutation" screen):
 * an item placed at (59, 61) can be transmuted into the entry shown at (95, 33), any item sharing one of its groups;
 * the arrows step through the group's entries and through the input's groups. Input and output return to the player
 * when the screen closes. The held Lexicon's hotbar slot is locked, as in 1.12.
 */
public class ContainerLexiconTransmute extends ContainerCoFH {

    public static final byte ORE_PREV = 0;
    public static final byte ORE_NEXT = 1;
    public static final byte NAME_PREV = 2;
    public static final byte NAME_NEXT = 3;
    public static final byte TRANSMUTE = 4;

    protected List<ItemStack> oreList = new ArrayList<>();
    protected List<TagKey<Item>> nameList = new ArrayList<>();
    protected final DataSlot oreSelection = DataSlot.standalone();
    protected final DataSlot nameSelection = DataSlot.standalone();
    @Nullable
    protected TagKey<Item> oreName;
    protected ItemStack oreStack = ItemStack.EMPTY;

    public final SimpleContainer lexiconInv = new SimpleContainer(3) {

        @Override
        public void setChanged() {

            super.setChanged();
            slotsChanged(this);
        }
    };

    protected byte command = -1;

    public ContainerLexiconTransmute(int windowId, Inventory inventory) {

        super(TFLexicon.LEXICON_TRANSMUTE_CONTAINER.get(), windowId, inventory, inventory.player);
        addSlot(new Slot(lexiconInv, 0, 59, 61) {

            @Override
            public boolean mayPlace(ItemStack stack) {

                return LexiconManager.validOre(stack);
            }
        });
        addSlot(new SlotRemoveOnly(lexiconInv, 1, 131, 61));
        addSlot(new SlotLocked(lexiconInv, 2, 95, 33));
        int xOffset = 23;
        int yOffset = 114;
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                addSlot(new Slot(inventory, j + i * 9 + 9, xOffset + j * 18, yOffset + i * 18));
            }
        }
        for (int i = 0; i < 9; ++i) {
            addSlot(i == inventory.selected ? new SlotLocked(inventory, i, xOffset + i * 18, yOffset + 58) : new Slot(inventory, i, xOffset + i * 18, yOffset + 58));
        }
        addDataSlot(oreSelection);
        addDataSlot(nameSelection);
        oreSelection.set(-1);
        nameSelection.set(-1);
    }

    @Override
    protected int getMergeableSlotCount() {

        return 2;
    }

    @Override
    protected boolean supportsShiftClick(Player player, int index) {

        return index != 2 && !(slots.get(index) instanceof SlotLocked);
    }

    // region STATE
    private static boolean equivalentOres(ItemStack ore1, ItemStack ore2) {

        return getCommonOreName(ore1, ore2) != null;
    }

    @Nullable
    private static TagKey<Item> getCommonOreName(ItemStack ore1, ItemStack ore2) {

        if (ore1.isEmpty() || ore2.isEmpty()) {
            return null;
        }
        List<TagKey<Item>> names2 = LexiconManager.getAllOreNames(ore2);
        for (TagKey<Item> name : LexiconManager.getAllOreNames(ore1)) {
            if (names2.contains(name)) {
                return name;
            }
        }
        return null;
    }

    @Nullable
    public TagKey<Item> getOreName() {

        int sel = nameSelection.get();
        if (sel >= 0 && sel < nameList.size()) {
            return nameList.get(sel);
        }
        return oreName;
    }

    public boolean canTransmute() {

        ItemStack input = lexiconInv.getItem(0);
        if (input.isEmpty() || !LexiconManager.validOre(input)) {
            return false;
        }
        ItemStack entry = lexiconInv.getItem(2);
        if (entry.isEmpty() || !LexiconManager.validOre(entry)) {
            return false;
        }
        if (ItemStack.isSame(input, entry)) {
            return false;
        }
        if (!equivalentOres(input, entry)) {
            return false;
        }
        ItemStack output = lexiconInv.getItem(1);
        return output.isEmpty() || ItemStack.isSameItemSameTags(output, entry) && output.getCount() < output.getMaxStackSize();
    }

    public boolean doTransmute() {

        if (!canTransmute()) {
            return false;
        }
        ItemStack input = lexiconInv.getItem(0).copy();
        ItemStack output = lexiconInv.getItem(1).copy();
        ItemStack entry = lexiconInv.getItem(2);
        oreStack = entry.copy();
        oreStack.setCount(1);
        if (output.isEmpty()) {
            output = entry.copy();
            output.setCount(input.getCount());
            input = ItemStack.EMPTY;
        } else if (output.getCount() + input.getCount() > output.getMaxStackSize()) {
            int diff = output.getMaxStackSize() - output.getCount();
            output.setCount(output.getMaxStackSize());
            input.shrink(diff);
        } else {
            output.grow(input.getCount());
            input = ItemStack.EMPTY;
        }
        lexiconInv.setItem(1, output);
        lexiconInv.setItem(0, input);
        return true;
    }

    public boolean hasMultipleOres() {

        return oreList.size() > 1;
    }

    public boolean hasMultipleNames() {

        return nameList.size() > 1;
    }

    protected void setEntry() {

        if (!oreList.isEmpty()) {
            oreSelection.set(Math.floorMod(oreSelection.get(), oreList.size()));
            lexiconInv.setItem(2, oreList.get(oreSelection.get()).copy());
        }
    }

    public void prevOre() {

        if (oreList.isEmpty()) {
            return;
        }
        oreSelection.set(oreSelection.get() - 1);
        setEntry();
    }

    public void nextOre() {

        if (oreList.isEmpty()) {
            return;
        }
        oreSelection.set(oreSelection.get() + 1);
        setEntry();
    }

    public void prevName() {

        selectName(nameSelection.get() - 1);
    }

    public void nextName() {

        selectName(nameSelection.get() + 1);
    }

    protected void selectName(int selection) {

        if (nameList.isEmpty()) {
            return;
        }
        nameSelection.set(Math.floorMod(selection, nameList.size()));
        oreName = nameList.get(nameSelection.get());
        oreList = LexiconManager.getOres(oreName);
        setEntry();
    }

    /** Client side: recomputes the group list from the input and the server's selection (data slots). */
    public void refreshClient() {

        nameList = LexiconManager.getAllOreNames(lexiconInv.getItem(0));
        TagKey<Item> name = getOreName();
        oreList = name == null ? new ArrayList<>() : LexiconManager.getOres(name);
    }

    /** 1.12 {@code onCraftMatrixChanged}: a new input picks its groups, keeping a group it shares with the last entry. */
    @Override
    public void slotsChanged(Container inventory) {

        super.slotsChanged(inventory);
        if (player.level.isClientSide) {
            refreshClient();
            return;
        }
        ItemStack input = lexiconInv.getItem(0);
        if (input.isEmpty() || !LexiconManager.validOre(input)) {
            return;
        }
        List<TagKey<Item>> names = LexiconManager.getAllOreNames(input);
        if (names.isEmpty()) {
            return;
        }
        if (!equivalentOres(input, oreStack)) {
            nameList = names;
            oreName = nameList.get(0);
            oreList = LexiconManager.getOres(oreName);
            nameSelection.set(0);
            oreSelection.set(0);
            if (!oreList.isEmpty()) {
                oreStack = oreList.get(0).copy();
                oreStack.setCount(1);
                if (!ItemStack.isSameItemSameTags(lexiconInv.getItem(2), oreList.get(0))) {
                    lexiconInv.setItem(2, oreList.get(0).copy());
                }
            }
        } else {
            nameList = names;
            oreName = getCommonOreName(input, oreStack);
            oreList = LexiconManager.getOres(oreName);
            nameSelection.set(Math.max(0, nameList.indexOf(oreName)));
            if (!oreList.isEmpty()) {
                oreSelection.set(Math.floorMod(oreSelection.get(), oreList.size()));
            }
        }
    }
    // endregion

    // region COMMANDS
    public void sendCommand(byte command) {

        this.command = command;
        cofh.core.network.packet.server.ContainerConfigPacket.sendToServer(this);
        this.command = -1;
    }

    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        buffer.writeByte(command);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        switch (buffer.readByte()) {
            case ORE_PREV -> prevOre();
            case ORE_NEXT -> nextOre();
            case NAME_PREV -> prevName();
            case NAME_NEXT -> nextName();
            case TRANSMUTE -> doTransmute();
            default -> {
            }
        }
    }
    // endregion

    @Override
    public boolean stillValid(Player player) {

        return true;
    }

    @Override
    public void removed(Player player) {

        super.removed(player);
        if (!player.level.isClientSide) {
            for (int i = 0; i < 2; ++i) {
                ItemStack stack = lexiconInv.removeItemNoUpdate(i);
                if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
    }

}
