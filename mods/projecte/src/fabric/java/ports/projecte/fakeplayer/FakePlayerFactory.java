/*
 * ProjectE 1.19.2 port - the server player ProjectE acts through when no player is there (Fabric API 0.77 has none).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fakeplayer;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.server.level.ServerLevel;

/**
 * One cached {@link FakePlayer} per level and profile, as Forge keeps. The cache for a level is dropped when it
 * unloads: each fake player holds its level, so the weak keys alone would never let a level go.
 */
public final class FakePlayerFactory {

    private static final Map<ServerLevel, Map<GameProfile, FakePlayer>> PLAYERS = new WeakHashMap<>();

    private FakePlayerFactory() {
    }

    /** Drops each level's fake players when the level unloads. */
    public static void register() {
        ServerWorldEvents.UNLOAD.register((server, level) -> unloadLevel(level));
    }

    public static synchronized FakePlayer get(ServerLevel level, GameProfile profile) {
        return PLAYERS.computeIfAbsent(level, l -> new java.util.HashMap<>()).computeIfAbsent(profile, p -> new FakePlayer(level, p));
    }

    public static synchronized void unloadLevel(ServerLevel level) {
        PLAYERS.remove(level);
    }
}
