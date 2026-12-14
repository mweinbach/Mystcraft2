/*
 * ProjectE 1.19.2 port - in-world tests shared by the Forge and Fabric builds.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.gametest;

import static moze_intel.projecte.gametest.PEGameTestSupport.TEMPLATE;
import static moze_intel.projecte.gametest.PEGameTestSupport.check;

import java.math.BigInteger;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.registries.PEItems;
import moze_intel.projecte.impl.capability.PlayerData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.IItemHandlerModifiable;

/**
 * The transmutation table's server side, driven through its menu as a player's clicks would: burning items teaches
 * them and adds their EMC, taking an output costs its EMC, and unlearning forgets the item.
 */
public class TransmutationGameTests {

    /** Slot indices in {@link TransmutationContainer}: the burn slot, the unlearn slot and the first output. */
    private static final int CONSUME_SLOT = 9;
    private static final int UNLEARN_SLOT = 10;
    private static final int FIRST_OUTPUT_SLOT = 11;

    @GameTest(template = TEMPLATE)
    public static void burningAnItemLearnsItAndAddsItsEmc(GameTestHelper helper) {
        ServerPlayer player = PEGameTestSupport.player(helper, "burn");
        IKnowledgeProvider knowledge = PEGameTestSupport.knowledge(player);
        TransmutationContainer menu = new TransmutationContainer(1, player.getInventory());
        menu.getSlot(CONSUME_SLOT).set(new ItemStack(Items.IRON_INGOT, 3));
        check(helper, knowledge.hasKnowledge(new ItemStack(Items.IRON_INGOT)), "Burning iron did not teach it");
        check(helper, knowledge.getEmc().equals(BigInteger.valueOf(3 * 256)), "Burning 3 iron gave " + knowledge.getEmc() + " EMC, not 768");
        menu.getSlot(CONSUME_SLOT).set(new ItemStack(Items.DIAMOND));
        check(helper, knowledge.getEmc().equals(BigInteger.valueOf(3 * 256 + 8_192)), "Burning a diamond added the wrong EMC: " + knowledge.getEmc());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withdrawingAnItemCostsItsEmc(GameTestHelper helper) {
        ServerPlayer player = PEGameTestSupport.player(helper, "withdraw");
        IKnowledgeProvider knowledge = PEGameTestSupport.knowledge(player);
        knowledge.addKnowledge(new ItemStack(Items.GOLD_INGOT));
        knowledge.setEmc(BigInteger.valueOf(5_000));
        TransmutationContainer menu = new TransmutationContainer(1, player.getInventory());
        TransmutationInventory inventory = menu.transmutationInventory;
        inventory.writeIntoOutputSlot(0, new ItemStack(Items.GOLD_INGOT));
        ItemStack taken = menu.getSlot(FIRST_OUTPUT_SLOT).remove(2);
        check(helper, taken.is(Items.GOLD_INGOT) && taken.getCount() == 2, "Expected 2 gold ingots, took " + taken);
        check(helper, knowledge.getEmc().equals(BigInteger.valueOf(5_000 - 2 * 2_048)), "Taking 2 gold left " + knowledge.getEmc() + " EMC, not 904");
        // 904 EMC is less than one more gold ingot.
        ItemStack refused = menu.getSlot(FIRST_OUTPUT_SLOT).remove(1);
        check(helper, refused.isEmpty(), "Took " + refused + " without enough EMC");
        check(helper, knowledge.getEmc().equals(BigInteger.valueOf(904)), "A refused withdrawal changed EMC to " + knowledge.getEmc());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void unknownItemsCannotBeWithdrawn(GameTestHelper helper) {
        ServerPlayer player = PEGameTestSupport.player(helper, "unknown");
        IKnowledgeProvider knowledge = PEGameTestSupport.knowledge(player);
        knowledge.setEmc(BigInteger.valueOf(100_000));
        TransmutationContainer menu = new TransmutationContainer(1, player.getInventory());
        menu.transmutationInventory.writeIntoOutputSlot(0, new ItemStack(Items.DIAMOND));
        check(helper, menu.getSlot(FIRST_OUTPUT_SLOT).getItem().isEmpty(), "An unlearned diamond was offered as an output");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void unlearningForgetsTheItem(GameTestHelper helper) {
        ServerPlayer player = PEGameTestSupport.player(helper, "unlearn");
        IKnowledgeProvider knowledge = PEGameTestSupport.knowledge(player);
        knowledge.addKnowledge(new ItemStack(Items.REDSTONE));
        TransmutationContainer menu = new TransmutationContainer(1, player.getInventory());
        menu.getSlot(UNLEARN_SLOT).set(new ItemStack(Items.REDSTONE));
        check(helper, !knowledge.hasKnowledge(new ItemStack(Items.REDSTONE)), "Unlearning redstone left it known");
        helper.succeed();
    }

    /** The tablet opens the same menu from the hand it is held in. */
    @GameTest(template = TEMPLATE)
    public static void tabletOpensTheTransmutationMenu(GameTestHelper helper) {
        ServerPlayer player = PEGameTestSupport.player(helper, "tablet");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PEItems.TRANSMUTATION_TABLET.get()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(helper, player.containerMenu instanceof TransmutationContainer, "Using the tablet opened " + player.containerMenu);
        player.closeContainer();
        helper.succeed();
    }

    /** Knowledge, EMC and alchemical bags are saved with the player, under ProjectE's own key, and load back. */
    @GameTest(template = TEMPLATE)
    public static void playerDataSurvivesSaveAndLoad(GameTestHelper helper) {
        ServerPlayer saved = PEGameTestSupport.player(helper, "data_saved");
        PEGameTestSupport.knowledge(saved).addKnowledge(new ItemStack(Items.DIAMOND));
        PEGameTestSupport.knowledge(saved).setEmc(BigInteger.valueOf(4_321));
        bag(saved).setStackInSlot(0, new ItemStack(Items.EMERALD, 3));
        CompoundTag tag = saved.saveWithoutId(new CompoundTag());
        check(helper, tag.getCompound(PlayerData.TAG_KEY).contains("projecte:knowledge"), "The save has no ProjectE knowledge: " + tag.getAllKeys());

        ServerPlayer loaded = PEGameTestSupport.player(helper, "data_loaded");
        bag(loaded).setStackInSlot(0, ItemStack.EMPTY);
        loaded.load(tag);
        IKnowledgeProvider knowledge = PEGameTestSupport.knowledge(loaded);
        check(helper, knowledge.hasKnowledge(new ItemStack(Items.DIAMOND)), "Loading lost the learned diamond");
        check(helper, knowledge.getEmc().equals(BigInteger.valueOf(4_321)), "Loading changed EMC to " + knowledge.getEmc());
        ItemStack bagged = bag(loaded).getStackInSlot(0);
        check(helper, bagged.is(Items.EMERALD) && bagged.getCount() == 3, "Loading changed the bag's first slot to " + bagged);
        helper.succeed();
    }

    /** A player last saved by the port's earlier versions, which kept the same data under Forge's capability key, keeps it. */
    @GameTest(template = TEMPLATE)
    public static void playerDataSavedUnderForgeCapsStillLoads(GameTestHelper helper) {
        ServerPlayer source = PEGameTestSupport.player(helper, "legacy_source");
        PEGameTestSupport.knowledge(source).addKnowledge(new ItemStack(Items.GOLD_INGOT));
        PEGameTestSupport.knowledge(source).setEmc(BigInteger.valueOf(777));
        CompoundTag tag = source.saveWithoutId(new CompoundTag());
        CompoundTag legacy = new CompoundTag();
        legacy.put("projecte:knowledge", tag.getCompound(PlayerData.TAG_KEY).getCompound("projecte:knowledge"));
        tag.remove(PlayerData.TAG_KEY);
        tag.put("ForgeCaps", legacy);

        ServerPlayer loaded = PEGameTestSupport.player(helper, "legacy_loaded");
        loaded.load(tag);
        IKnowledgeProvider knowledge = PEGameTestSupport.knowledge(loaded);
        check(helper, knowledge.hasKnowledge(new ItemStack(Items.GOLD_INGOT)), "The ForgeCaps save lost the learned gold ingot");
        check(helper, knowledge.getEmc().equals(BigInteger.valueOf(777)), "The ForgeCaps save loaded EMC " + knowledge.getEmc());
        helper.succeed();
    }

    private static IItemHandlerModifiable bag(ServerPlayer player) {
        return (IItemHandlerModifiable) PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, player).orElseThrow().getBag(DyeColor.WHITE);
    }
}
