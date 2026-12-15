/*
 * ProjectE 1.19.2 port - in-world tests of shared transmutation knowledge (/projecte share).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.gametest;

import static moze_intel.projecte.gametest.PEGameTestSupport.TEMPLATE;
import static moze_intel.projecte.gametest.PEGameTestSupport.check;

import java.math.BigInteger;
import java.util.IdentityHashMap;
import java.util.Map;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.impl.capability.PlayerData;
import moze_intel.projecte.impl.share.KnowledgeSharing;
import moze_intel.projecte.impl.share.ShareData;
import moze_intel.projecte.impl.share.ShareGroup;
import moze_intel.projecte.impl.share.ShareLang;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * {@code /projecte share}: invites, one pooled EMC balance and set of learned items for every member, EMC conserved
 * through joins, leaves, removals and disbanding, the groups' saved data, and solo players left alone. The players
 * are fake players, which are not in the server's player list, so the service treats them as offline unless a call
 * passes them in; both paths are covered.
 */
public class ShareGameTests {

    private static final int CONSUME_SLOT = 9;
    private static final int FIRST_OUTPUT_SLOT = 11;

    /** A fake player in no share group, owed nothing, with no knowledge or EMC of their own. */
    private static ServerPlayer fresh(GameTestHelper helper, String name) {
        ServerPlayer player = PEGameTestSupport.player(helper, name);
        ShareGroup group = KnowledgeSharing.groupOf(player);
        if (group != null) {
            if (group.isOwner(player.getUUID())) {
                KnowledgeSharing.disband(player);
            } else {
                KnowledgeSharing.leave(player);
            }
        }
        KnowledgeSharing.onPlayerJoin(player);
        IKnowledgeProvider own = PlayerData.personalKnowledge(player);
        own.clearKnowledge();
        own.setEmc(BigInteger.ZERO);
        return player;
    }

    private static IKnowledgeProvider knowledge(ServerPlayer player) {
        return PEGameTestSupport.knowledge(player);
    }

    private static BigInteger own(ServerPlayer player) {
        return PlayerData.personalKnowledge(player).getEmc();
    }

    private static ShareData data(GameTestHelper helper) {
        return KnowledgeSharing.data(helper.getLevel().getServer());
    }

    /** All EMC the players hold: their own, their groups' pools (once each) and what they are owed. */
    private static BigInteger total(GameTestHelper helper, ServerPlayer... players) {
        BigInteger total = BigInteger.ZERO;
        Map<ShareGroup, Boolean> counted = new IdentityHashMap<>();
        for (ServerPlayer player : players) {
            total = total.add(own(player));
            ShareGroup group = KnowledgeSharing.groupOf(player);
            if (group != null && counted.put(group, true) == null) {
                total = total.add(group.pool().getEmc());
            }
            ShareData.PendingTransfer pending = data(helper).pending(player.getUUID());
            if (pending != null) {
                total = total.add(pending.emc());
            }
        }
        return total;
    }

    private static boolean is(KnowledgeSharing.Outcome outcome, ShareLang lang) {
        Component message = outcome.message();
        return message.getContents() instanceof TranslatableContents contents && contents.getKey().equals(lang.getTranslationKey());
    }

    private static void join(GameTestHelper helper, ServerPlayer owner, ServerPlayer member) {
        check(helper, KnowledgeSharing.invite(owner, member).success(), "Inviting " + member.getScoreboardName() + " failed");
        KnowledgeSharing.Outcome accepted = KnowledgeSharing.accept(member, owner.getGameProfile().getName());
        check(helper, accepted.success(), member.getScoreboardName() + " could not accept: " + accepted.message().getString());
    }

    @GameTest(template = TEMPLATE)
    public static void soloPlayIsUnchanged(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "share_solo");
        check(helper, KnowledgeSharing.groupOf(player) == null, "A new player is in a share group");
        check(helper, knowledge(player) == PlayerData.personalKnowledge(player), "A solo player's knowledge lookup is not their own knowledge");
        TransmutationContainer menu = new TransmutationContainer(1, player.getInventory());
        menu.getSlot(CONSUME_SLOT).set(new ItemStack(Items.IRON_INGOT, 2));
        check(helper, own(player).equals(BigInteger.valueOf(512)), "Burning 2 iron alone gave " + own(player) + " EMC");
        check(helper, PlayerData.personalKnowledge(player).hasKnowledge(new ItemStack(Items.IRON_INGOT)), "Burning iron alone did not teach it");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void invitesAreAcceptedOrDenied(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_inv_owner");
        ServerPlayer accepter = fresh(helper, "share_inv_yes");
        ServerPlayer denier = fresh(helper, "share_inv_no");
        check(helper, is(KnowledgeSharing.invite(owner, owner), ShareLang.INVITE_SELF), "A player could invite themselves");
        check(helper, is(KnowledgeSharing.accept(accepter, null), ShareLang.INVITE_NONE), "Accepting with no invite did not fail");
        check(helper, KnowledgeSharing.invite(owner, accepter).success() && KnowledgeSharing.invite(owner, denier).success(), "Invites failed");
        check(helper, KnowledgeSharing.hasInvite(denier.getUUID(), owner.getUUID()), "The invite was not kept");
        check(helper, KnowledgeSharing.groupOf(owner) == null, "Inviting made a group before anyone accepted");

        check(helper, KnowledgeSharing.deny(denier, owner.getGameProfile().getName()).success(), "Denying failed");
        check(helper, !KnowledgeSharing.hasInvite(denier.getUUID(), owner.getUUID()), "Denying kept the invite");
        check(helper, KnowledgeSharing.groupOf(denier) == null, "Denying joined the group");

        check(helper, KnowledgeSharing.accept(accepter, null).success(), "Accepting the only invite failed");
        ShareGroup group = KnowledgeSharing.groupOf(owner);
        check(helper, group != null && group == KnowledgeSharing.groupOf(accepter), "Accepting did not put both players in one group");
        check(helper, group.isOwner(owner.getUUID()) && group.members().contains(accepter.getUUID()), "The inviter does not own the group");
        check(helper, is(KnowledgeSharing.invite(owner, accepter), ShareLang.INVITE_ALREADY_MEMBER), "A member could be invited again");
        check(helper, is(KnowledgeSharing.invite(accepter, denier), ShareLang.INVITE_NOT_OWNER), "A member who is not the owner could invite");
        check(helper, KnowledgeSharing.invite(owner, denier).success(), "Inviting again after a denial failed");
        check(helper, is(KnowledgeSharing.accept(accepter, "nobody"), ShareLang.INVITE_NONE), "Accepting an unknown invite did not fail");
        KnowledgeSharing.deny(denier, null);
        KnowledgeSharing.disband(owner);
        check(helper, KnowledgeSharing.groupOf(accepter) == null, "Disbanding left the member in the group");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void expiredInvitesCannotBeAccepted(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_exp_owner");
        ServerPlayer target = fresh(helper, "share_exp_target");
        PlayerData.personalKnowledge(owner).setEmc(BigInteger.valueOf(300));
        check(helper, KnowledgeSharing.invite(owner, target).success(), "Inviting failed");
        KnowledgeSharing.expireInvite(target.getUUID(), owner.getUUID());
        check(helper, is(KnowledgeSharing.accept(target, null), ShareLang.INVITE_EXPIRED), "An expired invite did not say it expired");
        check(helper, KnowledgeSharing.groupOf(target) == null && KnowledgeSharing.groupOf(owner) == null, "An expired invite made a group");
        check(helper, own(owner).equals(BigInteger.valueOf(300)), "An expired invite moved the owner's EMC");
        check(helper, is(KnowledgeSharing.accept(target, null), ShareLang.INVITE_NONE), "The expired invite was kept");
        check(helper, KnowledgeSharing.INVITE_LIFETIME_TICKS == 6_000, "Invites should last five minutes");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void membersShareLearningAndEmc(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_pool_owner");
        ServerPlayer member = fresh(helper, "share_pool_member");
        PlayerData.personalKnowledge(owner).addKnowledge(new ItemStack(Items.DIAMOND));
        PlayerData.personalKnowledge(owner).setEmc(BigInteger.valueOf(10_000));
        PlayerData.personalKnowledge(member).addKnowledge(new ItemStack(Items.GOLD_INGOT));
        PlayerData.personalKnowledge(member).setEmc(BigInteger.valueOf(5_000));
        join(helper, owner, member);

        for (ServerPlayer player : new ServerPlayer[]{owner, member}) {
            IKnowledgeProvider shared = knowledge(player);
            check(helper, shared.hasKnowledge(new ItemStack(Items.DIAMOND)) && shared.hasKnowledge(new ItemStack(Items.GOLD_INGOT)),
                    player.getScoreboardName() + " does not know both players' items");
            check(helper, shared.getEmc().equals(BigInteger.valueOf(15_000)), player.getScoreboardName() + " sees " + shared.getEmc() + " EMC, not 15000");
            check(helper, own(player).signum() == 0, player.getScoreboardName() + "'s own EMC was not moved into the pool");
            check(helper, shared.getInputAndLocks() == PlayerData.personalKnowledge(player).getInputAndLocks(), "Input and lock slots are shared");
        }

        //The member burns iron in their table: both learn it and see the EMC
        TransmutationContainer memberMenu = new TransmutationContainer(1, member.getInventory());
        memberMenu.getSlot(CONSUME_SLOT).set(new ItemStack(Items.IRON_INGOT, 2));
        check(helper, knowledge(owner).hasKnowledge(new ItemStack(Items.IRON_INGOT)), "The owner did not learn what the member burned");
        check(helper, knowledge(owner).getEmc().equals(BigInteger.valueOf(15_512)), "The owner sees " + knowledge(owner).getEmc() + " EMC after the member burned iron");

        //The owner withdraws gold the member taught: the member's balance drops
        TransmutationContainer ownerMenu = new TransmutationContainer(2, owner.getInventory());
        ownerMenu.transmutationInventory.writeIntoOutputSlot(0, new ItemStack(Items.GOLD_INGOT));
        ItemStack taken = ownerMenu.getSlot(FIRST_OUTPUT_SLOT).remove(1);
        check(helper, taken.is(Items.GOLD_INGOT), "The owner could not withdraw the member's gold: " + taken);
        check(helper, knowledge(member).getEmc().equals(BigInteger.valueOf(15_512 - 2_048)), "The member sees " + knowledge(member).getEmc() + " EMC after the owner withdrew gold");

        //Unlearning in one table forgets it for both
        knowledge(owner).removeKnowledge(new ItemStack(Items.DIAMOND));
        check(helper, !knowledge(member).hasKnowledge(new ItemStack(Items.DIAMOND)), "Unlearning did not reach the member");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void opCommandsActOnThePool(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_cmd_owner");
        ServerPlayer member = fresh(helper, "share_cmd_member");
        join(helper, owner, member);
        var commands = helper.getLevel().getServer().getCommands();
        commands.performPrefixedCommand(member.createCommandSourceStack().withPermission(4), "projecte emc add @s 700");
        check(helper, knowledge(owner).getEmc().equals(BigInteger.valueOf(700)), "/projecte emc add on the member gave the owner " + knowledge(owner).getEmc());
        commands.performPrefixedCommand(member.createCommandSourceStack().withPermission(4), "projecte knowledge learn @s minecraft:emerald");
        check(helper, knowledge(owner).hasKnowledge(new ItemStack(Items.EMERALD)), "/projecte knowledge learn on the member did not teach the owner");
        commands.performPrefixedCommand(owner.createCommandSourceStack().withPermission(4), "projecte knowledge clear @s");
        check(helper, knowledge(member).getKnowledge().isEmpty(), "/projecte knowledge clear on the owner left the member's knowledge");
        //Players run /projecte share themselves, without operator rights
        commands.performPrefixedCommand(member.createCommandSourceStack(), "projecte share leave");
        check(helper, KnowledgeSharing.groupOf(member) == null && KnowledgeSharing.groupOf(owner) == null, "/projecte share leave did not end the two-player group");
        //The fake owner is not in the player list, so the pool's EMC waits for its next login
        KnowledgeSharing.onPlayerJoin(owner);
        check(helper, own(owner).equals(BigInteger.valueOf(700)), "The owner did not get the pool's EMC back: " + own(owner));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void emcIsConservedThroughJoinsAndLeaves(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_cons_a");
        ServerPlayer b = fresh(helper, "share_cons_b");
        ServerPlayer c = fresh(helper, "share_cons_c");
        ServerPlayer d = fresh(helper, "share_cons_d");
        PlayerData.personalKnowledge(owner).setEmc(BigInteger.valueOf(1_000));
        PlayerData.personalKnowledge(b).setEmc(BigInteger.valueOf(500));
        PlayerData.personalKnowledge(c).setEmc(BigInteger.valueOf(250));
        PlayerData.personalKnowledge(d).setEmc(BigInteger.valueOf(125));
        PlayerData.personalKnowledge(c).addKnowledge(new ItemStack(Items.EMERALD));
        BigInteger start = total(helper, owner, b, c, d);

        for (int cycle = 0; cycle < 3; cycle++) {
            join(helper, owner, b);
            join(helper, owner, c);
            check(helper, total(helper, owner, b, c, d).equals(start), "Joining changed the total EMC in cycle " + cycle);
            //b leaves (online): keeps a knowledge copy, no EMC
            check(helper, KnowledgeSharing.leave(b).success(), "b could not leave");
            check(helper, own(b).signum() == 0 && PlayerData.personalKnowledge(b).hasKnowledge(new ItemStack(Items.EMERALD)), "b left without the group's knowledge or with EMC");
            check(helper, total(helper, owner, b, c, d).equals(start), "Leaving changed the total EMC in cycle " + cycle);
            //c is removed (online) and, as the last member, ends the group: the owner gets the pool
            check(helper, KnowledgeSharing.remove(owner, c.getUUID(), c).success(), "Removing c failed");
            check(helper, KnowledgeSharing.groupOf(owner) == null, "Removing the last member left the group");
            check(helper, total(helper, owner, b, c, d).equals(start), "Removing changed the total EMC in cycle " + cycle);
            //Hand the EMC back so the next cycle moves it again
            BigInteger all = own(owner);
            PlayerData.personalKnowledge(b).setEmc(BigInteger.valueOf(500));
            PlayerData.personalKnowledge(c).setEmc(BigInteger.valueOf(250));
            PlayerData.personalKnowledge(owner).setEmc(all.subtract(BigInteger.valueOf(750)));
        }

        //Disband with offline members: they get knowledge copies at their next login, the owner gets the pool now
        join(helper, owner, b);
        join(helper, owner, c);
        check(helper, KnowledgeSharing.disband(owner).success(), "Disbanding failed");
        check(helper, data(helper).pending(b.getUUID()) != null && data(helper).pending(b.getUUID()).emc().signum() == 0, "An offline member was owed EMC or nothing");
        check(helper, total(helper, owner, b, c, d).equals(start), "Disbanding changed the total EMC");
        KnowledgeSharing.onPlayerJoin(b);
        KnowledgeSharing.onPlayerJoin(c);
        check(helper, PlayerData.personalKnowledge(b).hasKnowledge(new ItemStack(Items.EMERALD)), "b's next login gave no knowledge copy");

        //The last member leaving while the owner is offline: the owner is owed the pool's EMC
        join(helper, owner, d);
        check(helper, KnowledgeSharing.leave(d).success(), "d could not leave");
        ShareData.PendingTransfer owed = data(helper).pending(owner.getUUID());
        check(helper, owed != null && owed.emc().signum() > 0, "The offline owner was not owed the pool's EMC");
        check(helper, total(helper, owner, b, c, d).equals(start), "Dissolving with the owner offline changed the total EMC");
        KnowledgeSharing.onPlayerJoin(owner);
        check(helper, data(helper).pending(owner.getUUID()) == null, "Logging in did not pay what the owner was owed");
        check(helper, total(helper, owner, b, c, d).equals(start), "Paying the owner at login changed the total EMC");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void offlineRemovalPaysAtNextLogin(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_off_owner");
        ServerPlayer member = fresh(helper, "share_off_member");
        ServerPlayer other = fresh(helper, "share_off_other");
        PlayerData.personalKnowledge(owner).addKnowledge(new ItemStack(Items.LAPIS_LAZULI));
        join(helper, owner, member);
        join(helper, owner, other);
        IKnowledgeProvider before = PlayerData.personalKnowledge(member);
        check(helper, KnowledgeSharing.remove(owner, member.getGameProfile().getName()).success(), "Removing an offline member by name failed");
        check(helper, KnowledgeSharing.groupOf(member) == null, "The removed member is still in the group");
        check(helper, !before.hasKnowledge(new ItemStack(Items.LAPIS_LAZULI)), "An offline member's own data changed before they logged in");
        KnowledgeSharing.onPlayerJoin(member);
        check(helper, PlayerData.personalKnowledge(member).hasKnowledge(new ItemStack(Items.LAPIS_LAZULI)), "The member's next login gave no knowledge copy");
        check(helper, is(KnowledgeSharing.remove(owner, "nobody"), ShareLang.REMOVE_NOT_MEMBER), "Removing a stranger did not fail");
        check(helper, is(KnowledgeSharing.remove(owner, owner.getUUID(), owner), ShareLang.REMOVE_SELF), "The owner could remove themselves");
        KnowledgeSharing.disband(owner);
        KnowledgeSharing.onPlayerJoin(other);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void groupsSurviveSaveAndReload(GameTestHelper helper) {
        ServerPlayer owner = fresh(helper, "share_save_owner");
        ServerPlayer member = fresh(helper, "share_save_member");
        ServerPlayer gone = fresh(helper, "share_save_gone");
        PlayerData.personalKnowledge(owner).addKnowledge(new ItemStack(Items.DIAMOND));
        PlayerData.personalKnowledge(owner).setEmc(BigInteger.valueOf(1_234));
        join(helper, owner, member);
        join(helper, owner, gone);
        KnowledgeSharing.remove(owner, gone.getUUID(), null);

        ShareData loaded = ShareData.load(data(helper).save(new CompoundTag()));
        ShareGroup group = loaded.groupOf(member.getUUID());
        check(helper, group != null && group == loaded.groupOf(owner.getUUID()) && group.isOwner(owner.getUUID()), "The reloaded group lost its owner or member");
        check(helper, group.members().contains(member.getUUID()) && !group.members().contains(gone.getUUID()), "The reloaded group has the wrong members");
        check(helper, group.name(member.getUUID()).equals(member.getGameProfile().getName()), "The reloaded group lost the member's name");
        check(helper, group.pool().getEmc().equals(BigInteger.valueOf(1_234)), "The reloaded pool has " + group.pool().getEmc() + " EMC");
        check(helper, group.pool().hasKnowledge(new ItemStack(Items.DIAMOND)), "The reloaded pool forgot the diamond");
        ShareData.PendingTransfer owed = loaded.pending(gone.getUUID());
        check(helper, owed != null && owed.knowledge() != null && owed.emc().signum() == 0, "The reloaded data lost what the removed offline member is owed");
        KnowledgeSharing.disband(owner);
        KnowledgeSharing.onPlayerJoin(gone);
        helper.succeed();
    }
}
