package cofh.thermalfoundation.gui.container;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.lib.inventory.container.slot.SlotLocked;
import cofh.thermalfoundation.init.TFLexicon;
import cofh.thermalfoundation.util.LexiconManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Thermal Foundation 1.12's {@code ContainerLexiconStudy} (the Forge Lexicon's "Knowledge" screen): the selected item
 * group's entry shown at (95, 33), stepped with the arrows, and the player's preference for the group set or cleared.
 * The client sends its commands in container config packets; the preference flag is synced back as a data slot.
 */
public class ContainerLexiconStudy extends ContainerCoFH {

    public static final byte ORE_PREV = 0;
    public static final byte ORE_NEXT = 1;
    public static final byte SET_PREFERRED = 2;
    public static final byte CLEAR_PREFERRED = 3;
    public static final byte SELECT_ORE = 4;

    protected List<ItemStack> oreList = new ArrayList<>();
    protected int oreSelection = -1;
    protected final DataSlot hasPreferredStack = DataSlot.standalone();

    public final SimpleContainer lexiconInv = new SimpleContainer(1);

    /** Client side: the command and group name for the next config packet. */
    protected byte command = -1;
    protected String commandName = "";

    public ContainerLexiconStudy(int windowId, Inventory inventory) {

        super(TFLexicon.LEXICON_STUDY_CONTAINER.get(), windowId, inventory, inventory.player);
        addSlot(new SlotLocked(lexiconInv, 0, 95, 33));
        addDataSlot(hasPreferredStack);
    }

    @Override
    protected int getMergeableSlotCount() {

        return 0;
    }

    @Override
    protected boolean supportsShiftClick(Player player, int index) {

        return false;
    }

    public boolean canSetPreferred() {

        ItemStack input = lexiconInv.getItem(0);
        return !input.isEmpty() && LexiconManager.validOre(input);
    }

    public boolean hasMultipleOres() {

        return oreList != null && oreList.size() > 1;
    }

    public boolean hasPreferredOre() {

        return hasPreferredStack.get() == 1;
    }

    // region COMMANDS
    public void sendCommand(byte command, String name) {

        this.command = command;
        this.commandName = name;
        cofh.core.network.packet.server.ContainerConfigPacket.sendToServer(this);
        this.command = -1;
    }

    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        buffer.writeByte(command);
        buffer.writeUtf(commandName);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        byte cmd = buffer.readByte();
        String name = buffer.readUtf();
        switch (cmd) {
            case ORE_PREV -> prevOre();
            case ORE_NEXT -> nextOre();
            case SET_PREFERRED -> doSetPreferred();
            case CLEAR_PREFERRED -> doClearPreferred();
            case SELECT_ORE -> selectOre(name);
            default -> {
            }
        }
    }

    public void prevOre() {

        if (oreList.isEmpty()) {
            return;
        }
        oreSelection = Math.floorMod(oreSelection - 1, oreList.size());
        lexiconInv.setItem(0, oreList.get(oreSelection).copy());
    }

    public void nextOre() {

        if (oreList.isEmpty()) {
            return;
        }
        oreSelection = Math.floorMod(oreSelection + 1, oreList.size());
        lexiconInv.setItem(0, oreList.get(oreSelection).copy());
    }

    public boolean doSetPreferred() {

        if (!canSetPreferred()) {
            return false;
        }
        LexiconManager.setPreferredStack(player, lexiconInv.getItem(0));
        hasPreferredStack.set(1);
        return true;
    }

    public boolean doClearPreferred() {

        if (!hasPreferredOre()) {
            return false;
        }
        LexiconManager.clearPreferredStack(player, lexiconInv.getItem(0));
        hasPreferredStack.set(0);
        return true;
    }

    /** 1.12 {@code SELECT_ORE}: shows the player's preferred entry of the group, or its first. */
    public void selectOre(String oreName) {

        TagKey<Item> tag = LexiconManager.tag(oreName);
        if (tag == null || !LexiconManager.validTag(tag)) {
            return;
        }
        oreList = LexiconManager.getOres(tag);
        if (oreList.isEmpty()) {
            return;
        }
        if (LexiconManager.hasPreferredStack(player, tag)) {
            ItemStack ore = LexiconManager.getPreferredStack(player, tag);
            lexiconInv.setItem(0, ore);
            oreSelection = 0;
            for (int i = 0; i < oreList.size(); ++i) {
                if (ItemStack.isSameItemSameTags(oreList.get(i), ore)) {
                    oreSelection = i;
                    break;
                }
            }
            hasPreferredStack.set(1);
        } else {
            lexiconInv.setItem(0, oreList.get(0).copy());
            oreSelection = 0;
            hasPreferredStack.set(0);
        }
    }

    /** The client keeps the group list to enable the arrows. */
    public void onSelectionChanged(String oreName) {

        TagKey<Item> tag = LexiconManager.tag(oreName);
        oreList = tag == null ? new ArrayList<>() : LexiconManager.getOres(tag);
        sendCommand(SELECT_ORE, oreName);
    }
    // endregion

    @Override
    public boolean stillValid(Player player) {

        return true;
    }

}
