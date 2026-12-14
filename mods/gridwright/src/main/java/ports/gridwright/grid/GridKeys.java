package ports.gridwright.grid;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.scores.PlayerTeam;

import java.util.UUID;

/**
 * Grid keys. A player's blocks report to, in order of precedence:
 * <ol>
 *     <li>their Grid Power share group's grid ({@code share:<group id>}) while they are in one, see
 *     {@link ShareGroups}; an explicit share group wins over a scoreboard team;</li>
 *     <li>their scoreboard team's grid ({@code team:<team name>}) while they are on a team;</li>
 *     <li>their own grid ({@code player:<uuid>}).</li>
 * </ol>
 * Keys are resolved on every lookup, so blocks follow their owner between grids without being re-placed.
 */
public final class GridKeys {

    private GridKeys() { }

    /** The grid of the player {@code id} called {@code name}; an empty name never matches a team. */
    public static String of(MinecraftServer server, UUID id, String name) {
        String shared = ShareGroups.get(server).key(id);
        if (shared != null) return shared;
        PlayerTeam team = name.isEmpty() ? null : server.getScoreboard().getPlayersTeam(name);
        return team != null ? "team:" + team.getName() : "player:" + id;
    }
}
