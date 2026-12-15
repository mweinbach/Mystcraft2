package cofh.gametest;

import cofh.lib.api.control.ISecurable.AccessMode;
import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler;
import cofh.thermalexpansion.block.ender.ItemBlockTesseract;
import cofh.thermalexpansion.block.ender.TesseractFrequencies;
import cofh.thermalexpansion.block.ender.TesseractRegistry;
import cofh.thermalexpansion.block.ender.TesseractRegistry.Resource;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.compat.emi.TELegacyEmiInfo;
import cofh.thermalexpansion.gui.container.ender.ContainerTesseract;
import cofh.thermalexpansion.init.TECells;
import cofh.thermalexpansion.init.TETesseract;
import cofh.thermalexpansion.network.TesseractPackets;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import java.util.UUID;

/**
 * Thermal Expansion 4 (1.7.10)'s Tesseract: energy, items and fluids between Tesseracts on the same frequency and
 * channel (and not on others), per-resource modes, access modes, redstone control, persistence, cross-dimension links,
 * recursion safety, the screen's packets, recipes and the EMI page.
 */
public class ThermalExpansionTesseractGameTests implements FabricGameTest {

    static final GameProfile OWNER = new GameProfile(UUID.fromString("6b1b2f3c-1111-4a5e-9a0b-0123456789ab"), "tesseract_owner");
    static final GameProfile OTHER = new GameProfile(UUID.fromString("6b1b2f3c-2222-4a5e-9a0b-0123456789ab"), "tesseract_other");

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static TileTesseract place(GameTestHelper helper, BlockPos pos, int frequency) {

        helper.setBlock(pos, TETesseract.TESSERACT.get());
        TileTesseract tile = (TileTesseract) helper.getBlockEntity(pos);
        tile.setFrequency(frequency);
        return tile;
    }

    static void modes(TileTesseract tile, byte mode) {

        tile.applySettings(tile.getFrequency(), mode, mode, mode);
    }

    static TileCell cellBelow(GameTestHelper helper, BlockPos tesseract) {

        BlockPos pos = tesseract.below();
        helper.setBlock(pos, TECells.CELL.get());
        return (TileCell) helper.getBlockEntity(pos);
    }

    static int sendEnergy(TileTesseract from, int amount) {

        return from.getEnergyStorage(Direction.UP).receiveEnergy(amount, false);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tesseractsLinkEnergyItemsAndFluids(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 3, 1);
        BlockPos b = new BlockPos(5, 3, 1);
        TileTesseract sender = place(helper, a, 5);
        TileTesseract receiver = place(helper, b, 5);
        modes(sender, TileTesseract.MODE_SEND);
        TileCell cell = cellBelow(helper, b);
        helper.setBlock(b.east(), Blocks.CHEST);
        helper.setBlock(b.north(), Blocks.CAULDRON);

        // Energy (Team Reborn Energy, through Fabric's lookup as another mod's cable would push it).
        EnergyStorage energy = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(a), Direction.WEST);
        assertTrue(energy != null && energy.supportsInsertion() && !energy.supportsExtraction(), "The sending Tesseract has no insert-only energy storage");
        try (Transaction tx = Transaction.openOuter()) {
            long moved = energy.insert(800, tx);
            assertTrue(moved == 800, "The Tesseract took " + moved + " of 800 RF");
            tx.commit();
        }
        assertTrue(cell.getEnergyStorage().getEnergyStored() == 800, "The linked cell holds " + cell.getEnergyStorage().getEnergyStored() + " RF");

        // Items (Fabric Transfer API) into the chest beside the receiver.
        Storage<ItemVariant> items = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(a), Direction.WEST);
        assertTrue(items != null, "The sending Tesseract has no item storage");
        try (Transaction tx = Transaction.openOuter()) {
            long moved = items.insert(ItemVariant.of(Items.DIAMOND), 20, tx);
            assertTrue(moved == 20, "The Tesseract took " + moved + " of 20 diamonds");
            tx.commit();
        }
        Container chest = (ChestBlockEntity) helper.getBlockEntity(b.east());
        assertTrue(chest.countItem(Items.DIAMOND) == 20, "The linked chest holds " + chest.countItem(Items.DIAMOND) + " diamonds");

        // Fluids into the cauldron beside the receiver.
        IFluidHandler fluid = sender.getFluidHandler(Direction.UP);
        int filled = fluid.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        assertTrue(filled == 1000, "The Tesseract sent " + filled + " mB of water");
        assertTrue(helper.getBlockState(b.north()).is(Blocks.WATER_CAULDRON) && helper.getBlockState(b.north()).getValue(LayeredCauldronBlock.LEVEL) == 3, "The linked cauldron is " + helper.getBlockState(b.north()));

        // A full chest takes no more: inserts only accept what the receivers can take now.
        helper.setBlock(b.east(), Blocks.AIR);
        helper.setBlock(b.north(), Blocks.AIR);
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(items.insert(ItemVariant.of(Items.DIAMOND), 5, tx) == 0, "The Tesseract took items nothing could receive");
        }
        assertTrue(fluid.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE) == 0, "The Tesseract took fluid nothing could receive");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void otherFrequenciesAndModesDoNotLink(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 3, 1);
        BlockPos b = new BlockPos(5, 3, 1);
        TileTesseract sender = place(helper, a, 7);
        TileTesseract receiver = place(helper, b, 8);
        modes(sender, TileTesseract.MODE_SEND);
        TileCell cell = cellBelow(helper, b);
        assertTrue(sendEnergy(sender, 500) == 0 && cell.getEnergyStorage().getEnergyStored() == 0, "Tesseracts on frequencies 7 and 8 are linked");

        receiver.setFrequency(7);
        assertTrue(sendEnergy(sender, 500) == 500, "Retuning to frequency 7 did not link the Tesseracts");
        // Receive only refuses input; send only and blocked refuse output.
        assertTrue(sendEnergy(receiver, 500) == 0, "A receive-only Tesseract accepted energy");
        modes(receiver, TileTesseract.MODE_SEND);
        assertTrue(sendEnergy(sender, 500) == 0, "A send-only Tesseract received energy");
        modes(receiver, TileTesseract.MODE_BLOCKED);
        assertTrue(sendEnergy(sender, 500) == 0, "A blocked Tesseract received energy");
        modes(receiver, TileTesseract.MODE_SENDRECV);
        assertTrue(sendEnergy(sender, 500) == 500, "A send/receive Tesseract did not receive");
        // Modes are per resource.
        receiver.applySettings(7, TileTesseract.MODE_RECV, TileTesseract.MODE_RECV, TileTesseract.MODE_BLOCKED);
        assertTrue(sendEnergy(sender, 500) == 0, "Energy blocked, but energy arrived");
        helper.setBlock(b.east(), Blocks.CHEST);
        assertTrue(sender.getItemHandler(null).insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty(), "Items not blocked, but did not arrive");
        // Clearing the frequency unlinks.
        sender.setFrequency(-1);
        assertTrue(!sender.getEnergyStorage(null).canReceive() && sendEnergy(sender, 500) == 0, "An untuned Tesseract accepted energy");
        assertTrue(cell.getEnergyStorage().getEnergyStored() == 1000, "The cell holds " + cell.getEnergyStorage().getEnergyStored());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void accessModesChooseTheChannel(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 3, 1);
        BlockPos b = new BlockPos(5, 3, 1);
        TileTesseract sender = place(helper, a, 12);
        TileTesseract receiver = place(helper, b, 12);
        modes(sender, TileTesseract.MODE_SEND);
        TileCell cell = cellBelow(helper, b);
        assertTrue(sender.channel().equals(TesseractRegistry.PUBLIC), "An unowned Tesseract is not public");

        sender.setOwner(OWNER);
        sender.setAccess(AccessMode.PRIVATE);
        assertTrue(sender.channel().equals(OWNER.getId().toString()), "A private Tesseract uses channel " + sender.channel());
        assertTrue(sendEnergy(sender, 100) == 0, "A private Tesseract linked to a public one");

        receiver.setOwner(OWNER);
        receiver.setAccess(AccessMode.FRIENDS);
        assertTrue(sendEnergy(sender, 100) == 100, "Private and friends Tesseracts of one owner are not linked");
        receiver.setAccess(AccessMode.TEAM);
        assertTrue(sendEnergy(sender, 100) == 100, "Private and team Tesseracts of one owner are not linked");

        // Another owner's private Tesseract on the same frequency is a different channel.
        helper.setBlock(b, Blocks.AIR);
        TileTesseract foreign = place(helper, b, 12);
        foreign.setOwner(OTHER);
        foreign.setAccess(AccessMode.PRIVATE);
        assertTrue(sendEnergy(sender, 100) == 0, "Two owners' private Tesseracts are linked");
        // Public again: both public Tesseracts share the public channel.
        sender.setAccess(AccessMode.PUBLIC);
        foreign.setAccess(AccessMode.PUBLIC);
        assertTrue(sendEnergy(sender, 100) == 100, "Public Tesseracts of two owners are not linked");
        assertTrue(cell.getEnergyStorage().getEnergyStored() == 300, "The cell holds " + cell.getEnergyStorage().getEnergyStored());

        // Only players with access may use the screen.
        sender.setAccess(AccessMode.PRIVATE);
        ServerPlayer stranger = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "tesseract_stranger"), null);
        assertTrue(!sender.canAccess(stranger), "A stranger may use a private Tesseract");
        assertTrue(sender.canAccess(new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), OWNER, null)), "The owner may not use their Tesseract");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void screenPacketsNeedTheOpenScreen(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 3, 1);
        TileTesseract tile = place(helper, a, -1);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "tesseract_user"), null);
        BlockPos abs = helper.absolutePos(a);
        player.setPos(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 0.5);
        assertTrue(!TesseractPackets.handle(player, abs, (byte) 0, 42, new byte[]{0, 0, 0}, ""), "Settings were applied without the Tesseract's screen open");
        assertTrue(tile.getFrequency() == -1, "The frequency changed without the screen");

        player.containerMenu = new ContainerTesseract(1, level, abs, player.getInventory(), player);
        assertTrue(TesseractPackets.handle(player, abs, (byte) 0, 42, new byte[]{0, 1, 2}, ""), "The screen's settings were refused");
        assertTrue(tile.getFrequency() == 42 && tile.modeItem == 0 && tile.modeFluid == 1 && tile.modeEnergy == 2, "The screen's settings did not apply");
        assertTrue(!TesseractPackets.handle(player, abs, (byte) 0, 1000, new byte[]{0, 1, 2}, ""), "Frequency 1000 was accepted");

        String channel = tile.channel();
        TesseractFrequencies data = TesseractFrequencies.get(level.getServer());
        assertTrue(TesseractPackets.handle(player, abs, (byte) 1, 42, null, "Base Power"), "Naming a frequency was refused");
        assertTrue("Base Power".equals(data.names(channel).get(42)), "The frequency was not named: " + data.names(channel));
        assertTrue(TesseractPackets.handle(player, abs, (byte) 2, 42, null, ""), "Removing a name was refused");
        assertTrue(!data.names(channel).containsKey(42), "The name was not removed");

        // A player without access is refused even with the screen open.
        tile.setOwner(OWNER);
        tile.setAccess(AccessMode.PRIVATE);
        assertTrue(!TesseractPackets.handle(player, abs, (byte) 0, 43, new byte[]{1, 1, 1}, ""), "A stranger changed a private Tesseract");
        assertTrue(tile.getFrequency() == 42, "A stranger retuned a private Tesseract");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void settingsSurviveSaveAndReload(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 3, 1);
        BlockPos b = new BlockPos(5, 3, 1);
        TileTesseract sender = place(helper, a, 300);
        sender.applySettings(300, TileTesseract.MODE_BLOCKED, TileTesseract.MODE_SENDRECV, TileTesseract.MODE_SEND);
        place(helper, b, 300);
        TileCell cell = cellBelow(helper, b);

        // Block entity NBT, as when the chunk is saved and loaded again (unloading leaves the registry).
        CompoundTag saved = sender.saveWithoutMetadata();
        String channel = sender.channel();
        sender.setRemoved();
        assertTrue(!TesseractRegistry.linked(channel, 300).contains(sender), "A removed (unloaded) Tesseract stayed linked");
        helper.setBlock(a, Blocks.AIR);
        helper.setBlock(a, TETesseract.TESSERACT.get());
        TileTesseract loaded = (TileTesseract) helper.getBlockEntity(a);
        loaded.load(saved);
        assertTrue(loaded.getFrequency() == 300 && loaded.modeItem == TileTesseract.MODE_BLOCKED && loaded.modeFluid == TileTesseract.MODE_SENDRECV && loaded.modeEnergy == TileTesseract.MODE_SEND,
                "The reloaded Tesseract has frequency " + loaded.getFrequency() + " and modes " + loaded.modeItem + loaded.modeFluid + loaded.modeEnergy);
        assertTrue(TesseractRegistry.linked(channel, 300).contains(loaded), "The reloaded Tesseract is not linked");
        assertTrue(sendEnergy(loaded, 250) == 250 && cell.getEnergyStorage().getEnergyStored() == 250, "The reloaded Tesseract does not send");

        // The item keeps frequency and modes (1.7.10 item keys) and a placed item restores them.
        ItemStack drop = loaded.createItemStackTag(new ItemStack(TETesseract.TESSERACT_ITEM.get()));
        assertTrue(ItemBlockTesseract.getFrequency(drop) == 300 && drop.getTag().getByte(TileTesseract.TAG_ITEM_MODE_ENERGY) == TileTesseract.MODE_SEND, "The item tag is " + drop.getTag());
        BlockPos c = new BlockPos(1, 3, 4);
        helper.setBlock(c, TETesseract.TESSERACT.get());
        TileTesseract placed = (TileTesseract) helper.getBlockEntity(c);
        placed.onPlacedBy(helper.getLevel(), helper.absolutePos(c), helper.getBlockState(c), null, drop);
        assertTrue(placed.getFrequency() == 300 && placed.modeEnergy == TileTesseract.MODE_SEND && placed.isActive, "The placed Tesseract has frequency " + placed.getFrequency());
        assertTrue(TesseractRegistry.linked(channel, 300).contains(placed), "The placed Tesseract is not linked");

        // Frequency names are world saved data.
        TesseractFrequencies names = new TesseractFrequencies();
        names.setName(TesseractRegistry.PUBLIC, 300, "Reactor");
        names.setName(OWNER.getId().toString(), 5, "Home");
        TesseractFrequencies reloaded = TesseractFrequencies.load(names.save(new CompoundTag()));
        assertTrue("Reactor".equals(reloaded.names(TesseractRegistry.PUBLIC).get(300)) && "Home".equals(reloaded.names(OWNER.getId().toString()).get(5)), "Frequency names did not survive saving");
        assertTrue(names.isDirty(), "Naming a frequency did not mark the data dirty");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tesseractsLinkAcrossDimensions(GameTestHelper helper) {

        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        assertTrue(nether != null, "No Nether");
        BlockPos far = new BlockPos(8, 70, 8);
        nether.getChunk(far);
        try {
            nether.setBlock(far, TETesseract.TESSERACT.get().defaultBlockState(), 3);
            nether.setBlock(far.below(), TECells.CELL.get().defaultBlockState(), 3);
            TileTesseract remote = (TileTesseract) nether.getBlockEntity(far);
            TileCell cell = (TileCell) nether.getBlockEntity(far.below());
            remote.setFrequency(613);

            TileTesseract sender = place(helper, new BlockPos(1, 3, 1), 613);
            modes(sender, TileTesseract.MODE_SEND);
            assertTrue(sendEnergy(sender, 600) == 600, "Energy did not cross into the Nether");
            assertTrue(cell.getEnergyStorage().getEnergyStored() == 600, "The Nether cell holds " + cell.getEnergyStorage().getEnergyStored());
        } finally {
            nether.setBlock(far, Blocks.AIR.defaultBlockState(), 3);
            nether.setBlock(far.below(), Blocks.AIR.defaultBlockState(), 3);
        }
        assertTrue(TesseractRegistry.linked(TesseractRegistry.PUBLIC, 613).size() == 1, "A broken Tesseract stayed linked");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void redstoneControlStopsTesseracts(GameTestHelper helper) {

        BlockPos a = new BlockPos(1, 3, 1);
        BlockPos b = new BlockPos(5, 3, 1);
        TileTesseract sender = place(helper, a, 21);
        TileTesseract receiver = place(helper, b, 21);
        modes(sender, TileTesseract.MODE_SEND);
        TileCell cell = cellBelow(helper, b);
        assertTrue(sendEnergy(sender, 100) == 100, "The default (low signal) Tesseract does not work without a signal");
        helper.setBlock(a.above(), Blocks.REDSTONE_BLOCK);
        assertTrue(sendEnergy(sender, 100) == 0 && !sender.isFrameActive(), "A powered (low mode) Tesseract still sends");
        helper.setBlock(a.above(), Blocks.AIR);
        helper.setBlock(b.above(), Blocks.REDSTONE_BLOCK);
        assertTrue(sendEnergy(sender, 100) == 0, "A powered (low mode) Tesseract still receives");
        assertTrue(cell.getEnergyStorage().getEnergyStored() == 100, "The cell holds " + cell.getEnergyStorage().getEnergyStored());
        helper.succeed();
    }

    // region RECURSION
    /** A block (a lodestone, in these tests only) that hands energy straight to another position's energy storage. */
    static BlockPos forwardTarget;
    static ServerLevel forwardLevel;
    static int forwardCalls;
    private static boolean forwarderRegistered;

    static void registerForwarder() {

        if (forwarderRegistered) {
            return;
        }
        forwarderRegistered = true;
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, be, dir) -> new EnergyStorage() {

            @Override
            public boolean supportsInsertion() {

                return true;
            }

            @Override
            public long insert(long maxAmount, TransactionContext transaction) {

                ++forwardCalls;
                if (forwardLevel == null || forwardCalls > 64) {
                    return 0;
                }
                EnergyStorage target = EnergyStorage.SIDED.find(forwardLevel, forwardTarget, Direction.UP);
                return target == null ? 0 : target.insert(maxAmount, transaction);
            }

            @Override
            public boolean supportsExtraction() {

                return false;
            }

            @Override
            public long extract(long maxAmount, TransactionContext transaction) {

                return 0;
            }

            @Override
            public long getAmount() {

                return 0;
            }

            @Override
            public long getCapacity() {

                return 1000;
            }
        }, Blocks.LODESTONE);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void sendingLoopsDoNotRecurse(GameTestHelper helper) {

        registerForwarder();
        BlockPos a = new BlockPos(1, 3, 1);
        BlockPos b = new BlockPos(5, 3, 1);
        BlockPos d = new BlockPos(1, 3, 5);
        TileTesseract sender = place(helper, a, 99);
        place(helper, b, 99);
        TileTesseract loopEntry = place(helper, d, 99);
        modes(sender, TileTesseract.MODE_SEND);
        modes(loopEntry, TileTesseract.MODE_SENDRECV);
        // The receiver pushes into the lodestone below it first (sides go down, up, north, south, west, east), which
        // pushes back into a sending Tesseract on the same frequency; the cell east of it takes the energy.
        helper.setBlock(b.below(), Blocks.LODESTONE);
        helper.setBlock(b.east(), TECells.CELL.get());
        TileCell cell = (TileCell) helper.getBlockEntity(b.east());
        forwardLevel = helper.getLevel();
        forwardTarget = helper.absolutePos(d);
        forwardCalls = 0;
        try {
            int moved = sendEnergy(sender, 1000);
            assertTrue(moved == 1000 && cell.getEnergyStorage().getEnergyStored() == 1000, "The loop moved " + moved + " RF; the cell holds " + cell.getEnergyStorage().getEnergyStored());
            assertTrue(forwardCalls > 0 && forwardCalls <= 4, "The loop was entered " + forwardCalls + " times");
            // Entering the loop from the other end is refused at the second Tesseract as well.
            forwardCalls = 0;
            int looped = loopEntry.getEnergyStorage(null).receiveEnergy(500, true);
            assertTrue(looped <= 500 && forwardCalls <= 4, "Simulating into the loop recursed " + forwardCalls + " times");
        } catch (StackOverflowError e) {
            throw new GameTestAssertException("Tesseracts recursed through the loop");
        } finally {
            forwardLevel = null;
        }
        helper.succeed();
    }
    // endregion

    @GameTest (template = EMPTY_STRUCTURE)
    public void tesseractRecipesAndEmiPage(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String id : new String[]{"tesseract", "frame_tesseract_empty", "frame_tesseract_full"}) {
            assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", id)).isPresent(), "No recipe thermalexpansion:" + id);
        }
        var type = net.minecraft.core.Registry.RECIPE_TYPE.getKey(recipes.byKey(new ResourceLocation("thermalexpansion", "frame_tesseract_full")).get().getType());
        assertTrue(new ResourceLocation("thermal", "bottler").equals(type), "The full frame is a " + type + " recipe, not a Fluid Encapsulator one");
        assertTrue(TELegacyEmiInfo.pages().stream().anyMatch(p -> p.id().equals(new ResourceLocation("thermalexpansion", "/info/tesseract"))), "No Tesseract EMI page");
        assertTrue(new ItemStack(TETesseract.TESSERACT_ITEM.get()).getHoverName().getString().equals("Tesseract"), "The Tesseract is named " + new ItemStack(TETesseract.TESSERACT_ITEM.get()).getHoverName().getString());
        assertTrue(TETesseract.TESSERACT_ITEM.get().getMaxStackSize() == 1, "Tesseracts stack");
        helper.succeed();
    }

}
