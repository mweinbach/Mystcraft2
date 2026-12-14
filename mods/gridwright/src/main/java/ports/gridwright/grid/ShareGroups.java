package ports.gridwright.grid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Grid Power share groups: players who agreed to pool their grids. Every producer and consumer owned by
 * a member reports to the group's single grid, so its capacity is the sum of every member's producers
 * and its demand the sum of every member's consumers. GP stays a rate; nothing is stored.
 *
 * <p>A group has an owner, who invites and removes players, and at least one other member; a group that
 * drops to one player dissolves. A player is in at most one group. Joining needs the invitee's consent:
 * an invite lasts {@link #INVITE_TICKS} and is accepted or denied by the invitee. Membership is kept
 * with the overworld's saved data, so it survives restarts and applies to offline members' blocks;
 * pending invites are not saved.
 *
 * <p>An explicit share group takes precedence over a scoreboard team: see {@link GridKeys}.
 */
public final class ShareGroups extends SavedData {

    public static final String NAME = "gridwright_share_groups";
    /** How long an invite stays open: five minutes of server ticks. */
    public static final int INVITE_TICKS = 5 * 60 * 20;
    /** Prefix of a share group's grid key; the rest is the group's id. */
    public static final String KEY_PREFIX = "share:";

    /** The outcome of a sharing request; anything but {@link #OK} changed nothing. */
    public enum Result {
        OK,
        /** {@code remove} named a player who had only been invited; the invite was withdrawn. */
        INVITE_CANCELLED,
        SELF,
        NOT_OWNER,
        ALREADY_MEMBER,
        TARGET_IN_GROUP,
        NO_INVITE,
        IN_GROUP,
        STALE_INVITE,
        NOT_IN_GROUP,
        NOT_MEMBER
    }

    /** One share group. Members are kept in the order they joined; the owner is one of them. */
    public static final class Group {
        private final UUID id;
        private UUID owner;
        private final LinkedHashMap<UUID, String> members = new LinkedHashMap<>();

        Group(UUID id, UUID owner) {
            this.id = id;
            this.owner = owner;
        }

        public UUID id() {
            return id;
        }

        public UUID owner() {
            return owner;
        }

        public String ownerName() {
            return name(owner);
        }

        /** Every member, owner included, by UUID and last known name, in joining order. */
        public Map<UUID, String> members() {
            return Collections.unmodifiableMap(members);
        }

        public int size() {
            return members.size();
        }

        public String key() {
            return KEY_PREFIX + id;
        }

        /** The last known name of {@code player}, or its UUID if it has none. */
        public String name(UUID player) {
            String name = members.get(player);
            return name == null || name.isEmpty() ? player.toString() : name;
        }
    }

    /** An open invite from {@code inviter} that lapses at server tick {@code expires}. */
    public record Invite(UUID inviter, String inviterName, UUID invitee, String inviteeName, long expires) {
        boolean live(long now) {
            return now < expires;
        }
    }

    private final Map<UUID, Group> groups = new LinkedHashMap<>();
    private final Map<UUID, Group> byMember = new HashMap<>();
    /** Open invites by invitee, then by inviter. Not saved. */
    private final Map<UUID, Map<UUID, Invite>> invites = new HashMap<>();

    public static ShareGroups get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ShareGroups::load, ShareGroups::new, NAME);
    }

    /** The group {@code player} is in, if any. */
    public Optional<Group> groupOf(UUID player) {
        return Optional.ofNullable(byMember.get(player));
    }

    /** The grid key of {@code player}'s share group, or {@code null} if they share with nobody. */
    @Nullable
    public String key(UUID player) {
        Group group = byMember.get(player);
        return group == null ? null : group.key();
    }

    /** The group whose grid key is {@code key}, if it still exists. */
    public Optional<Group> byKey(String key) {
        if (!key.startsWith(KEY_PREFIX)) return Optional.empty();
        try {
            return Optional.ofNullable(groups.get(UUID.fromString(key.substring(KEY_PREFIX.length()))));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public List<Group> groups() {
        return List.copyOf(groups.values());
    }

    /** Invites {@code invitee} to {@code inviter}'s group (creating it on acceptance), or renews the invite. */
    public Result invite(UUID inviter, String inviterName, UUID invitee, String inviteeName, long now) {
        if (inviter.equals(invitee)) return Result.SELF;
        Group mine = byMember.get(inviter);
        if (mine != null && !mine.owner.equals(inviter)) return Result.NOT_OWNER;
        Group theirs = byMember.get(invitee);
        if (theirs != null) return theirs == mine ? Result.ALREADY_MEMBER : Result.TARGET_IN_GROUP;
        rename(inviter, inviterName);
        invites.computeIfAbsent(invitee, key -> new LinkedHashMap<>())
                .put(inviter, new Invite(inviter, inviterName, invitee, inviteeName, now + INVITE_TICKS));
        return Result.OK;
    }

    /** {@code invitee} accepts {@code inviter}'s invite and joins (or founds) the inviter's group. */
    public Result accept(UUID invitee, String inviteeName, UUID inviter, long now) {
        Invite invite = liveInvite(invitee, inviter, now);
        if (invite == null) return Result.NO_INVITE;
        if (byMember.containsKey(invitee)) return Result.IN_GROUP;
        Group group = byMember.get(inviter);
        if (group != null && !group.owner.equals(inviter)) {
            invites.get(invitee).remove(inviter);
            return Result.STALE_INVITE;
        }
        if (group == null) {
            group = new Group(UUID.randomUUID(), inviter);
            group.members.put(inviter, invite.inviterName());
            groups.put(group.id, group);
            byMember.put(inviter, group);
        }
        group.members.put(invitee, inviteeName);
        byMember.put(invitee, group);
        // A member of one group cannot take up another invite; drop the rest.
        invites.remove(invitee);
        setDirty();
        return Result.OK;
    }

    /** {@code invitee} turns down {@code inviter}'s invite. */
    public Result deny(UUID invitee, UUID inviter, long now) {
        if (liveInvite(invitee, inviter, now) == null) return Result.NO_INVITE;
        invites.get(invitee).remove(inviter);
        return Result.OK;
    }

    /** The owner removes {@code target} from their group, or withdraws an invite they sent to {@code target}. */
    public Result remove(UUID owner, UUID target, long now) {
        if (owner.equals(target)) return Result.SELF;
        Group group = byMember.get(owner);
        if (group != null && !group.owner.equals(owner)) return Result.NOT_OWNER;
        if (group != null && group.members.containsKey(target)) {
            drop(group, target);
            setDirty();
            return Result.OK;
        }
        if (liveInvite(target, owner, now) != null) {
            invites.get(target).remove(owner);
            return Result.INVITE_CANCELLED;
        }
        return group == null ? Result.NOT_IN_GROUP : Result.NOT_MEMBER;
    }

    /**
     * {@code player} leaves their group. When the owner leaves, the longest-standing remaining member owns
     * the group; a group left with one player dissolves.
     */
    public Result leave(UUID player) {
        Group group = byMember.get(player);
        if (group == null) return Result.NOT_IN_GROUP;
        drop(group, player);
        setDirty();
        return Result.OK;
    }

    private void drop(Group group, UUID player) {
        group.members.remove(player);
        byMember.remove(player);
        if (group.members.size() < 2) {
            group.members.keySet().forEach(byMember::remove);
            group.members.clear();
            groups.remove(group.id);
        } else if (group.owner.equals(player)) {
            group.owner = group.members.keySet().iterator().next();
        }
    }

    /** Records {@code player}'s current name if they are in a group. */
    public void rename(UUID player, String name) {
        Group group = byMember.get(player);
        if (group != null && !name.isEmpty() && !name.equals(group.members.get(player))) {
            group.members.put(player, name);
            setDirty();
        }
    }

    @Nullable
    private Invite liveInvite(UUID invitee, UUID inviter, long now) {
        expire(now);
        Map<UUID, Invite> received = invites.get(invitee);
        return received == null ? null : received.get(inviter);
    }

    /** Drops every invite that lapsed before {@code now}. */
    public void expire(long now) {
        invites.values().forEach(received -> received.values().removeIf(invite -> !invite.live(now)));
        invites.values().removeIf(Map::isEmpty);
    }

    /** Open invites {@code invitee} has received, oldest first. */
    public List<Invite> invitesTo(UUID invitee, long now) {
        expire(now);
        return List.copyOf(invites.getOrDefault(invitee, Map.of()).values());
    }

    /** Open invites {@code inviter} has sent. */
    public List<Invite> invitesFrom(UUID inviter, long now) {
        expire(now);
        List<Invite> sent = new ArrayList<>();
        invites.values().forEach(received -> {
            Invite invite = received.get(inviter);
            if (invite != null) sent.add(invite);
        });
        return sent;
    }

    /** Finds a member of {@code player}'s group, or someone they invited, by name (ignoring case). */
    public Optional<UUID> findMemberOrInvitee(UUID player, String name, long now) {
        Group group = byMember.get(player);
        if (group != null) {
            for (Map.Entry<UUID, String> member : group.members.entrySet()) {
                if (member.getValue().equalsIgnoreCase(name) || member.getKey().toString().equals(name)) {
                    return Optional.of(member.getKey());
                }
            }
        }
        return invitesFrom(player, now).stream().filter(invite -> invite.inviteeName().equalsIgnoreCase(name))
                .map(Invite::invitee).findFirst();
    }

    /** Finds who invited {@code invitee} by the inviter's name (ignoring case). */
    public Optional<UUID> findInviter(UUID invitee, String name, long now) {
        return invitesTo(invitee, now).stream().filter(invite -> invite.inviterName().equalsIgnoreCase(name))
                .map(Invite::inviter).findFirst();
    }

    /** Finds any group member on the server by name (ignoring case), for operators inspecting groups. */
    public Optional<UUID> findMember(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (Group group : groups.values()) {
            for (Map.Entry<UUID, String> member : group.members.entrySet()) {
                if (member.getValue().toLowerCase(Locale.ROOT).equals(lower)) return Optional.of(member.getKey());
            }
        }
        return Optional.empty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Group group : groups.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", group.id);
            entry.putUUID("Owner", group.owner);
            ListTag members = new ListTag();
            group.members.forEach((id, name) -> {
                CompoundTag member = new CompoundTag();
                member.putUUID("Id", id);
                member.putString("Name", name);
                members.add(member);
            });
            entry.put("Members", members);
            list.add(entry);
        }
        tag.put("Groups", list);
        return tag;
    }

    /**
     * Reads saved groups. A player listed in two groups stays in the first; a group whose owner is missing
     * is owned by its first member; a group with fewer than two members is dropped.
     */
    public static ShareGroups load(CompoundTag tag) {
        ShareGroups data = new ShareGroups();
        for (Tag element : tag.getList("Groups", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            if (!entry.hasUUID("Id")) continue;
            UUID id = entry.getUUID("Id");
            if (data.groups.containsKey(id)) continue;
            Group group = new Group(id, entry.hasUUID("Owner") ? entry.getUUID("Owner") : null);
            for (Tag memberElement : entry.getList("Members", Tag.TAG_COMPOUND)) {
                CompoundTag member = (CompoundTag) memberElement;
                if (!member.hasUUID("Id")) continue;
                UUID player = member.getUUID("Id");
                if (!data.byMember.containsKey(player)) group.members.put(player, member.getString("Name"));
            }
            if (group.members.size() < 2) continue;
            if (group.owner == null || !group.members.containsKey(group.owner)) {
                group.owner = group.members.keySet().iterator().next();
            }
            data.groups.put(id, group);
            group.members.keySet().forEach(player -> data.byMember.put(player, group));
        }
        return data;
    }
}
