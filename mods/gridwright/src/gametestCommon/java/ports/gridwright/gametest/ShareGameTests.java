package ports.gridwright.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import ports.gridwright.grid.GridBlockEntity;
import ports.gridwright.grid.GridKeys;
import ports.gridwright.grid.GridManager;
import ports.gridwright.grid.GridShareCommand;
import ports.gridwright.grid.ProducerBlockEntity;
import ports.gridwright.grid.ShareGroups;
import ports.gridwright.grid.ShareGroups.Result;
import ports.gridwright.machine.ResonatorBlockEntity;
import ports.gridwright.machine.ResonatorBlockEntity.Status;
import ports.gridwright.registry.ModBlocks;
import ports.gridwright.registry.ModItems;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static ports.gridwright.gametest.GameTestSupport.Owner;
import static ports.gridwright.gametest.GameTestSupport.TEMPLATE;
import static ports.gridwright.gametest.GameTestSupport.check;
import static ports.gridwright.gametest.GameTestSupport.connectedPlayer;
import static ports.gridwright.gametest.GameTestSupport.place;
import static ports.gridwright.gametest.GameTestSupport.producer;
import static ports.gridwright.gametest.GameTestSupport.resonator;
import static ports.gridwright.gametest.GameTestSupport.snapshot;
import static ports.gridwright.gametest.GameTestSupport.waterColumn;

/** Grid Power share groups: consent, pooled capacity and demand, leaving, teams and persistence. */
public class ShareGameTests {

    /** A water mill with flowing water on its east side (3 GP), and one on its west side. */
    private static final BlockPos WEST_MILL = new BlockPos(1, 2, 1);
    private static final BlockPos EAST_MILL = new BlockPos(6, 2, 6);
    /** A water mill with flowing water on two sides (6 GP). */
    private static final BlockPos MIDDLE_MILL = new BlockPos(3, 2, 3);
    private static final BlockPos RESONATOR = new BlockPos(6, 2, 1);
    private static final double EPSILON = 1e-9;
    /** What two one-sided water mills give on one grid, after diminishing returns. */
    private static final double TWO_MILLS = GridManager.combine(List.of(3.0, 3.0));

    private static void near(double actual, double expected, String what) {
        check(Math.abs(actual - expected) < EPSILON, what + ": expected " + expected + ", got " + actual);
    }

    private static MinecraftServer server(GameTestHelper helper) {
        return helper.getLevel().getServer();
    }

    private static ShareGroups shares(GameTestHelper helper) {
        return ShareGroups.get(server(helper));
    }

    private static long now(GameTestHelper helper) {
        return server(helper).getTickCount();
    }

    private static String key(GameTestHelper helper, Owner owner) {
        return GridKeys.of(server(helper), owner.id(), owner.name());
    }

    private static void expect(Result actual, Result expected, String what) {
        check(actual == expected, what + ": expected " + expected + ", got " + actual);
    }

    /** {@code owner} invites every member and each accepts. */
    private static void share(GameTestHelper helper, Owner owner, Owner... members) {
        ShareGroups shares = shares(helper);
        for (Owner member : members) {
            expect(shares.invite(owner.id(), owner.name(), member.id(), member.name(), now(helper)), Result.OK, "invite " + member.name());
            expect(shares.accept(member.id(), member.name(), owner.id(), now(helper)), Result.OK, "accept by " + member.name());
        }
    }

    private static void leaveAll(GameTestHelper helper, Owner... players) {
        for (Owner player : players) shares(helper).leave(player.id());
    }

    private static ProducerBlockEntity oneSidedMill(GameTestHelper helper, BlockPos pos, Direction water, Owner owner) {
        ProducerBlockEntity mill = producer(helper, ModBlocks.WATER_MILL, pos, owner);
        waterColumn(helper, pos, water);
        return mill;
    }

    @GameTest(template = TEMPLATE)
    public static void invitesNeedConsentAndExpire(GameTestHelper helper) {
        ShareGroups shares = shares(helper);
        Owner a = Owner.random("gsA");
        Owner b = Owner.random("gsB");
        Owner c = Owner.random("gsC");
        Owner d = Owner.random("gsD");
        long now = now(helper);

        // An invite alone changes nothing; the invitee has to agree.
        expect(shares.invite(a.id(), a.name(), b.id(), b.name(), now), Result.OK, "invite");
        check(b.gridKey().equals(key(helper, b)), "An invite moved the invitee's grid: " + key(helper, b));
        check(shares.invitesTo(b.id(), now).size() == 1 && shares.invitesFrom(a.id(), now).size() == 1, "Invite not listed");
        expect(shares.deny(b.id(), a.id(), now), Result.OK, "deny");
        expect(shares.accept(b.id(), b.name(), a.id(), now), Result.NO_INVITE, "accept after deny");
        expect(shares.deny(b.id(), a.id(), now), Result.NO_INVITE, "second deny");
        check(shares.groupOf(a.id()).isEmpty(), "Denying created a group");

        // Invites lapse after five minutes.
        expect(shares.invite(a.id(), a.name(), b.id(), b.name(), now), Result.OK, "invite again");
        expect(shares.accept(b.id(), b.name(), a.id(), now + ShareGroups.INVITE_TICKS - 1), Result.OK, "accept just in time");
        expect(shares.leave(b.id()), Result.OK, "leave");
        check(shares.groupOf(a.id()).isEmpty(), "A group of one should dissolve");
        expect(shares.invite(a.id(), a.name(), b.id(), b.name(), now), Result.OK, "invite to expire");
        expect(shares.accept(b.id(), b.name(), a.id(), now + ShareGroups.INVITE_TICKS), Result.NO_INVITE, "accept after expiry");
        check(shares.invitesTo(b.id(), now + ShareGroups.INVITE_TICKS).isEmpty(), "Expired invite still listed");

        // Accepting forms one grid; other invitees are unaffected until they accept.
        expect(shares.invite(a.id(), a.name(), b.id(), b.name(), now), Result.OK, "invite b");
        expect(shares.invite(a.id(), a.name(), c.id(), c.name(), now), Result.OK, "invite c");
        expect(shares.accept(b.id(), b.name(), a.id(), now), Result.OK, "b accepts");
        String shared = key(helper, a);
        check(shared.startsWith(ShareGroups.KEY_PREFIX) && shared.equals(key(helper, b)), "Not one grid: " + shared + " / " + key(helper, b));
        check(c.gridKey().equals(key(helper, c)), "A pending invitee joined early");

        expect(shares.invite(a.id(), a.name(), a.id(), a.name(), now), Result.SELF, "self invite");
        expect(shares.invite(b.id(), b.name(), d.id(), d.name(), now), Result.NOT_OWNER, "member invites");
        expect(shares.invite(a.id(), a.name(), b.id(), b.name(), now), Result.ALREADY_MEMBER, "re-invite member");
        expect(shares.invite(d.id(), d.name(), a.id(), a.name(), now), Result.TARGET_IN_GROUP, "invite someone else's member");
        expect(shares.remove(b.id(), a.id(), now), Result.NOT_OWNER, "member removes owner");
        expect(shares.accept(c.id(), c.name(), a.id(), now), Result.OK, "c accepts");
        check(shares.groupOf(a.id()).orElseThrow().size() == 3 && shared.equals(key(helper, c)), "c should be on the shared grid");

        // An invite goes stale once its sender joins someone else's group.
        Owner x = Owner.random("gsX");
        Owner y = Owner.random("gsY");
        Owner z = Owner.random("gsZ");
        expect(shares.invite(x.id(), x.name(), y.id(), y.name(), now), Result.OK, "x invites y");
        share(helper, z, x);
        expect(shares.accept(y.id(), y.name(), x.id(), now), Result.STALE_INVITE, "accept a stale invite");

        // Someone who founded a group must leave it before accepting another invite.
        Owner p = Owner.random("gsP");
        Owner q = Owner.random("gsQ");
        Owner r = Owner.random("gsR");
        expect(shares.invite(p.id(), p.name(), q.id(), q.name(), now), Result.OK, "p invites q");
        share(helper, q, r);
        expect(shares.accept(q.id(), q.name(), p.id(), now), Result.IN_GROUP, "accept while in a group");

        leaveAll(helper, a, b, c, x, z, q, r);
        check(a.gridKey().equals(key(helper, a)) && q.gridKey().equals(key(helper, q)), "Leaving should restore personal grids");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void shareCommandsManageGroups(GameTestHelper helper) throws CommandSyntaxException {
        MinecraftServer server = server(helper);
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        Owner a = Owner.random("gsA");
        Owner b = Owner.random("gsB");
        ServerPlayer playerA = connectedPlayer(helper, a);
        ServerPlayer playerB = connectedPlayer(helper, b);
        CommandSourceStack sourceA = playerA.createCommandSourceStack().withPermission(0);
        CommandSourceStack sourceB = playerB.createCommandSourceStack().withPermission(0);
        ShareGroups shares = shares(helper);

        check(GridShareCommand.invite(sourceA, playerB) == 1, "add failed");
        check(dispatcher.execute("gridwright share accept " + a.name(), sourceB) == 1, "accept failed");
        check(key(helper, a).equals(key(helper, b)) && key(helper, a).startsWith(ShareGroups.KEY_PREFIX), "accept did not share");
        check(dispatcher.execute("gridwright share list", sourceA) == 1, "list failed");
        check(dispatcher.execute("gridwright share remove " + b.name().toUpperCase(java.util.Locale.ROOT), sourceB) == 0,
                "A member removed someone");
        check(dispatcher.execute("gridwright share remove " + b.name(), sourceA) == 1, "remove failed");
        check(b.gridKey().equals(key(helper, b)) && a.gridKey().equals(key(helper, a)), "remove did not split the grid");

        check(GridShareCommand.invite(sourceA, playerB) == 1, "second add failed");
        check(dispatcher.execute("gridwright share deny " + a.name(), sourceB) == 1, "deny failed");
        check(dispatcher.execute("gridwright share accept " + a.name(), sourceB) == 0, "accepted a denied invite");
        check(shares.groupOf(b.id()).isEmpty(), "deny joined the group");

        check(GridShareCommand.invite(sourceA, playerB) == 1, "third add failed");
        check(dispatcher.execute("gridwright share remove " + b.name(), sourceA) == 1, "withdrawing the invite failed");
        check(shares.invitesTo(b.id(), now(helper)).isEmpty(), "remove did not withdraw the invite");

        check(GridShareCommand.invite(sourceA, playerB) == 1, "fourth add failed");
        check(dispatcher.execute("gridwright share accept " + a.name(), sourceB) == 1, "second accept failed");
        // Inspecting someone else's group is for operators.
        boolean refused = false;
        try {
            dispatcher.execute("gridwright share list " + a.name(), sourceB);
        } catch (CommandSyntaxException e) {
            refused = true;
        }
        check(refused, "A non-operator inspected another player's group");
        check(dispatcher.execute("gridwright share list " + a.name(), sourceB.withPermission(2)) == 1, "operator list failed");
        check(dispatcher.execute("gridwright share leave", sourceB) == 1, "leave failed");
        check(shares.groupOf(a.id()).isEmpty() && b.gridKey().equals(key(helper, b)), "leave did not dissolve the pair");
        check(dispatcher.execute("gridwright share leave", sourceB) == 0, "left twice");

        boolean unknown = false;
        try {
            dispatcher.execute("gridwright share add gwNobodyHere", sourceA);
        } catch (CommandSyntaxException e) {
            unknown = true;
        }
        check(unknown, "Invited a player who is not online");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void sharedProducersSumIntoOneGrid(GameTestHelper helper) {
        Owner a = Owner.random("gsA");
        Owner b = Owner.random("gsB");
        ProducerBlockEntity millA = oneSidedMill(helper, WEST_MILL, Direction.EAST, a);
        ProducerBlockEntity millB = oneSidedMill(helper, EAST_MILL, Direction.WEST, b);
        ResonatorBlockEntity resonator = resonator(helper, RESONATOR, b);
        resonator.setItem(0, new ItemStack(Items.REDSTONE, 16));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    near(millA.output(), 3.0, "a's mill");
                    near(millB.output(), 3.0, "b's mill");
                })
                .thenIdle(3)
                .thenExecuteFor(20, () -> {
                    // Apart, neither 3 GP grid covers the resonator's 4 GP.
                    near(snapshot(helper, a.gridKey()).capacity(), 3.0, "a's own capacity");
                    near(snapshot(helper, b.gridKey()).capacity(), 3.0, "b's own capacity");
                    check(resonator.status() == Status.OVERLOADED && resonator.progress() == 0, "Resonator ran on 3 GP: " + resonator.status());
                })
                .thenExecute(() -> share(helper, a, b))
                .thenWaitUntil(() -> {
                    var shared = snapshot(helper, key(helper, a));
                    near(shared.capacity(), TWO_MILLS, "shared capacity");
                    near(shared.demand(), 4.0, "shared demand");
                    check(shared.producers() == 2 && shared.consumers() == 1, "Shared grid members: " + shared);
                    check(resonator.status() == Status.RUNNING && resonator.progress() > 0, "Pooled GP should run the resonator: "
                            + resonator.status());
                    near(snapshot(helper, a.gridKey()).capacity(), 0.0, "a's own grid while sharing");
                    near(snapshot(helper, b.gridKey()).capacity(), 0.0, "b's own grid while sharing");
                })
                .thenExecute(() -> {
                    // The readout names the group's owner and size.
                    Component status = millB.gridStatus(server(helper));
                    Object name = ((TranslatableContents) status.getContents()).getArgs()[0];
                    check(name instanceof Component component && component.getContents() instanceof TranslatableContents shared
                                    && shared.getKey().equals("message.gridwright.grid.shared")
                                    && a.name().equals(shared.getArgs()[0]) && Integer.valueOf(2).equals(shared.getArgs()[1]),
                            "Readout should name the share group: " + status.getString());
                    leaveAll(helper, a, b);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void memberRunsOnAnotherMembersGenerator(GameTestHelper helper) {
        Owner generatorOwner = Owner.random("gsG");
        Owner machineOwner = Owner.random("gsM");
        ProducerBlockEntity mill = producer(helper, ModBlocks.WATER_MILL, MIDDLE_MILL, generatorOwner);
        waterColumn(helper, MIDDLE_MILL, Direction.EAST);
        waterColumn(helper, MIDDLE_MILL, Direction.WEST);
        ResonatorBlockEntity resonator = resonator(helper, EAST_MILL, machineOwner);
        resonator.setItem(0, new ItemStack(Items.REDSTONE, 2));
        // The machine's owner owns the group; the generator belongs to an invited member.
        share(helper, machineOwner, generatorOwner);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    near(mill.output(), 6.0, "two-sided water mill");
                    check(resonator.getItem(1).is(ModItems.GRID_CRYSTAL.get()), "The member's mill should power the resonator: "
                            + resonator.status());
                    near(snapshot(helper, key(helper, machineOwner)).capacity(), 6.0, "shared capacity");
                    near(snapshot(helper, machineOwner.gridKey()).capacity(), 0.0, "machine owner's own grid");
                })
                .thenExecute(() -> leaveAll(helper, generatorOwner, machineOwner))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void leavingAndRemovalSplitTheGrid(GameTestHelper helper) {
        Owner a = Owner.random("gsA");
        Owner b = Owner.random("gsB");
        Owner c = Owner.random("gsC");
        ProducerBlockEntity millA = oneSidedMill(helper, WEST_MILL, Direction.EAST, a);
        ProducerBlockEntity millB = oneSidedMill(helper, EAST_MILL, Direction.WEST, b);
        ResonatorBlockEntity resonator = resonator(helper, RESONATOR, c);
        resonator.setItem(0, new ItemStack(Items.REDSTONE, 64));
        share(helper, a, b, c);
        String shared = key(helper, a);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    near(millA.output() + millB.output(), 6.0, "mills");
                    near(snapshot(helper, shared).capacity(), TWO_MILLS, "three-member capacity");
                    check(resonator.status() == Status.RUNNING, "Resonator should run on the pooled grid: " + resonator.status());
                })
                .thenExecute(() -> expect(shares(helper).remove(a.id(), b.id(), now(helper)), Result.OK, "remove b"))
                .thenWaitUntil(() -> {
                    check(b.gridKey().equals(key(helper, b)), "b should be back on their own grid");
                    near(snapshot(helper, b.gridKey()).capacity(), 3.0, "b's own capacity");
                    near(snapshot(helper, shared).capacity(), 3.0, "capacity without b");
                    check(resonator.status() == Status.OVERLOADED, "3 GP should not run the resonator: " + resonator.status());
                })
                .thenExecute(() -> expect(shares(helper).leave(c.id()), Result.OK, "c leaves"))
                .thenWaitUntil(() -> {
                    check(shares(helper).groupOf(a.id()).isEmpty(), "A group of one should dissolve");
                    near(snapshot(helper, a.gridKey()).capacity(), 3.0, "a's own capacity");
                    var own = snapshot(helper, c.gridKey());
                    near(own.capacity(), 0.0, "c's own capacity");
                    near(own.demand(), 4.0, "c's own demand");
                    near(snapshot(helper, shared).capacity(), 0.0, "dissolved grid");
                    check(resonator.status() == Status.OVERLOADED, "Resonator ran without its owner's GP: " + resonator.status());
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void shareGroupWinsOverTeam(GameTestHelper helper) {
        Owner a = Owner.random("gsA");
        Owner b = Owner.random("gsB");
        Owner teammate = Owner.random("gsT");
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.addPlayerTeam("gs" + a.id().toString().substring(0, 8));
        PlayerTeam otherTeam = scoreboard.addPlayerTeam("gs" + b.id().toString().substring(0, 8));
        scoreboard.addPlayerToTeam(a.name(), team);
        scoreboard.addPlayerToTeam(teammate.name(), team);
        scoreboard.addPlayerToTeam(b.name(), otherTeam);
        String teamKey = "team:" + team.getName();
        ProducerBlockEntity mill = producer(helper, ModBlocks.WATER_MILL, MIDDLE_MILL, a);
        waterColumn(helper, MIDDLE_MILL, Direction.EAST);
        waterColumn(helper, MIDDLE_MILL, Direction.WEST);
        check(teamKey.equals(mill.gridKey(server(helper))), "Before sharing the mill should be on " + teamKey);
        share(helper, a, b);
        String shared = key(helper, a);
        check(shared.startsWith(ShareGroups.KEY_PREFIX) && shared.equals(key(helper, b)), "Both teams' members should share: "
                + shared + " / " + key(helper, b));
        check(teamKey.equals(key(helper, teammate)), "A teammate outside the group should stay on the team grid");
        helper.startSequence()
                .thenWaitUntil(() -> {
                    near(mill.output(), 6.0, "two-sided water mill");
                    near(snapshot(helper, shared).capacity(), 6.0, "shared capacity");
                    near(snapshot(helper, teamKey).capacity(), 0.0, "team capacity while a shares");
                })
                .thenExecute(() -> expect(shares(helper).leave(a.id()), Result.OK, "a leaves"))
                .thenWaitUntil(() -> {
                    check(teamKey.equals(mill.gridKey(server(helper))), "Leaving should return the mill to the team grid");
                    near(snapshot(helper, teamKey).capacity(), 6.0, "team capacity after leaving");
                    check(("team:" + otherTeam.getName()).equals(key(helper, b)), "b should be back on their team grid");
                })
                .thenExecute(() -> {
                    scoreboard.removePlayerTeam(team);
                    scoreboard.removePlayerTeam(otherTeam);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public static void shareGroupsSurviveSaveAndReload(GameTestHelper helper) throws IOException {
        MinecraftServer server = server(helper);
        ShareGroups shares = shares(helper);
        Owner a = Owner.random("gsA");
        Owner b = Owner.random("gsB");
        Owner c = Owner.random("gsC");
        Owner d = Owner.random("gsD");
        share(helper, a, b, c);
        String shared = key(helper, a);
        // The owner leaves: the longest-standing member takes over and the grid stays the same.
        expect(shares.leave(a.id()), Result.OK, "owner leaves");
        ShareGroups.Group group = shares.groupOf(b.id()).orElseThrow();
        check(group.owner().equals(b.id()) && group.size() == 2 && shared.equals(key(helper, c)), "Ownership did not pass to b");
        expect(shares.invite(b.id(), b.name(), d.id(), d.name(), now(helper)), Result.OK, "pending invite");
        check(shares.isDirty(), "Membership changes must mark the data dirty");

        // Through NBT, as the world save does.
        ShareGroups copy = ShareGroups.load(shares.save(new CompoundTag()));
        ShareGroups.Group loaded = copy.groupOf(c.id()).orElseThrow();
        check(shared.equals(copy.key(b.id())) && shared.equals(copy.key(c.id())), "Group key changed on reload");
        check(loaded.owner().equals(b.id()) && loaded.members().equals(group.members()), "Members changed on reload: " + loaded.members());
        check(copy.key(a.id()) == null, "A former member came back");
        check(copy.invitesTo(d.id(), now(helper)).isEmpty(), "Invites are not saved");

        // Through the real world save file.
        server.overworld().getDataStorage().save();
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(ShareGroups.NAME + ".dat");
        CompoundTag saved = NbtIo.readCompressed(new File(file.toString()));
        ShareGroups fromDisk = ShareGroups.load(saved.getCompound("data"));
        check(shared.equals(fromDisk.key(c.id())) && b.id().equals(fromDisk.groupOf(c.id()).orElseThrow().owner()),
                "The saved file lost the group");

        // A block keeps its owner across a reload, and its owner's group decides its grid.
        GridBlockEntity mill = producer(helper, ModBlocks.WATER_MILL, MIDDLE_MILL, c);
        GridBlockEntity reloaded = (GridBlockEntity) place(helper, ModBlocks.WATER_MILL, EAST_MILL);
        reloaded.load(mill.saveWithoutMetadata());
        check(shared.equals(reloaded.gridKey(server)), "A reloaded block left its group's grid: " + reloaded.gridKey(server));

        // Damaged data: a group of one is dropped and a player listed twice stays in the first group.
        CompoundTag damaged = shares.save(new CompoundTag());
        ListTag groups = damaged.getList("Groups", 10);
        CompoundTag lonely = new CompoundTag();
        lonely.putUUID("Id", java.util.UUID.randomUUID());
        lonely.putUUID("Owner", d.id());
        ListTag lonelyMembers = new ListTag();
        CompoundTag dEntry = new CompoundTag();
        dEntry.putUUID("Id", d.id());
        dEntry.putString("Name", d.name());
        lonelyMembers.add(dEntry);
        CompoundTag cEntry = new CompoundTag();
        cEntry.putUUID("Id", c.id());
        cEntry.putString("Name", c.name());
        lonelyMembers.add(cEntry);
        lonely.put("Members", lonelyMembers);
        groups.add(lonely);
        ShareGroups repaired = ShareGroups.load(damaged);
        check(repaired.key(d.id()) == null && shared.equals(repaired.key(c.id())), "Damaged data was not repaired");

        leaveAll(helper, b, c);
        check(shares.groupOf(b.id()).isEmpty(), "Cleanup failed");
        helper.succeed();
    }
}
