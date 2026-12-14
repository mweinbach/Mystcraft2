package mekanism.common.event;

import java.util.function.Consumer;
import mekanism.common.lib.transmitter.DynamicBufferedNetwork.TransferEvent;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jetbrains.annotations.Nullable;

/**
 * Game hooks Mekanism needs where Fabric API has no callback. The port's mixins fire them at the points Forge fired the matching
 * events, and Mekanism's handlers are the listeners. Where Fabric API has a callback (server lifecycle and ticks, chunk load and
 * unload, player join, respawn, dimension change, tracking, block breaking, block use, commands, tag reloads), Mekanism registers
 * on that callback instead.
 */
public final class MekanismCommonEvents {

    private MekanismCommonEvents() {
    }

    /**
     * At the start of a living entity's tick, on both sides (Forge's {@code LivingTickEvent}).
     */
    public static final Event<LivingTick> LIVING_TICK = EventFactory.createArrayBacked(LivingTick.class, listeners -> entity -> {
        for (LivingTick listener : listeners) {
            listener.onLivingTick(entity);
        }
    });

    /**
     * Before a living entity takes damage (Forge's {@code LivingAttackEvent}). Returning {@code false} cancels the hit as if it never
     * happened.
     */
    public static final Event<LivingAttack> LIVING_ATTACK = EventFactory.createArrayBacked(LivingAttack.class, listeners -> (entity, source, amount) -> {
        for (LivingAttack listener : listeners) {
            if (!listener.allowAttack(entity, source, amount)) {
                return false;
            }
        }
        return true;
    });

    /**
     * When the damage a living entity takes is applied, before armor (Forge's {@code LivingHurtEvent}). Each listener gets the
     * amount the previous one returned; zero or less cancels the damage.
     */
    public static final Event<LivingHurt> LIVING_HURT = EventFactory.createArrayBacked(LivingHurt.class, listeners -> (entity, source, amount) -> {
        for (LivingHurt listener : listeners) {
            amount = listener.onLivingHurt(entity, source, amount);
            if (amount <= 0) {
                return amount;
            }
        }
        return amount;
    });

    /**
     * After a living entity jumps (Forge's {@code LivingJumpEvent}), on both sides.
     */
    public static final Event<LivingJump> LIVING_JUMP = EventFactory.createArrayBacked(LivingJump.class, listeners -> entity -> {
        for (LivingJump listener : listeners) {
            listener.onLivingJump(entity);
        }
    });

    /**
     * At the end of a player's tick (Forge's {@code PlayerTickEvent} in phase {@code END}), on both sides.
     */
    public static final Event<PlayerTick> PLAYER_TICK_END = EventFactory.createArrayBacked(PlayerTick.class, listeners -> player -> {
        for (PlayerTick listener : listeners) {
            listener.onPlayerTick(player);
        }
    });

    /**
     * When a player's speed at breaking a block is worked out (Forge's {@code BreakSpeed}). Each listener gets the speed the previous
     * one returned. The position is {@code null} when the speed is asked for without one.
     */
    public static final Event<BreakSpeed> BREAK_SPEED = EventFactory.createArrayBacked(BreakSpeed.class, listeners -> (player, state, pos, speed) -> {
        for (BreakSpeed listener : listeners) {
            speed = listener.getBreakSpeed(player, state, pos, speed);
        }
        return speed;
    });

    /**
     * After a player takes the result of a crafting grid (Forge's {@code ItemCraftedEvent}), before the grid's ingredients are
     * consumed.
     */
    public static final Event<ItemCrafted> ITEM_CRAFTED = EventFactory.createArrayBacked(ItemCrafted.class, listeners -> (player, crafted, grid) -> {
        for (ItemCrafted listener : listeners) {
            listener.onItemCrafted(player, crafted, grid);
        }
    });

    /**
     * Just before a mob's {@code finalizeSpawn} (Forge's {@code LivingSpawnEvent.SpecialSpawn}), so equipment a listener gives the
     * mob is in place before vanilla fills the empty slots.
     */
    public static final Event<MobSpawn> MOB_SPAWN = EventFactory.createArrayBacked(MobSpawn.class, listeners -> (mob, level, reason) -> {
        for (MobSpawn listener : listeners) {
            listener.onMobSpawn(mob, level, reason);
        }
    });

    /**
     * On the server before an entity is added to a level, fresh or loaded from disk (Forge's {@code EntityJoinLevelEvent}).
     * Returning {@code false} keeps it out of the level.
     */
    public static final Event<EntityJoin> ENTITY_JOIN = EventFactory.createArrayBacked(EntityJoin.class, listeners -> (entity, level, loadedFromDisk) -> {
        for (EntityJoin listener : listeners) {
            if (!listener.allowJoin(entity, level, loadedFromDisk)) {
                return false;
            }
        }
        return true;
    });

    /**
     * When a chunk is read from disk, with the data it was read from (Forge's {@code ChunkDataEvent.Load}).
     */
    public static final Event<ChunkData> CHUNK_DATA_LOAD = EventFactory.createArrayBacked(ChunkData.class, listeners -> (level, chunk, data) -> {
        for (ChunkData listener : listeners) {
            listener.onChunkData(level, chunk, data);
        }
    });

    /**
     * When a chunk is serialized for saving, before the data is written (Forge's {@code ChunkDataEvent.Save}). Listeners may add to
     * the data.
     */
    public static final Event<ChunkData> CHUNK_DATA_SAVE = EventFactory.createArrayBacked(ChunkData.class, listeners -> (level, chunk, data) -> {
        for (ChunkData listener : listeners) {
            listener.onChunkData(level, chunk, data);
        }
    });

    /**
     * When the ticket level of a chunk changes (Forge's {@code ChunkTicketLevelUpdatedEvent}).
     */
    public static final Event<ChunkTicketLevel> CHUNK_TICKET_LEVEL = EventFactory.createArrayBacked(ChunkTicketLevel.class,
          listeners -> (level, chunkPos, oldLevel, newLevel) -> {
              for (ChunkTicketLevel listener : listeners) {
                  listener.onTicketLevelChanged(level, chunkPos, oldLevel, newLevel);
              }
          });

    /**
     * The phase of {@link #ADD_RELOAD_LISTENERS} after the default one, for listeners that must reload after other mods change recipes
     * or loot tables (Forge's {@code EventPriority.LOWEST}).
     */
    public static final ResourceLocation LATE_PHASE = new ResourceLocation("mekanism", "late");

    /**
     * While the server's data pack reload listeners are collected (Forge's {@code AddReloadListenerEvent}). Listeners added here
     * reload after vanilla's, in the order they were added.
     */
    public static final Event<AddReloadListeners> ADD_RELOAD_LISTENERS = EventFactory.createWithPhases(AddReloadListeners.class,
          listeners -> (resources, add) -> {
              for (AddReloadListeners listener : listeners) {
                  listener.addReloadListeners(resources, add);
              }
          }, Event.DEFAULT_PHASE, LATE_PHASE);

    /**
     * When a level loads, on both sides (Forge's {@code LevelEvent.Load}).
     */
    public static final Event<LevelChange> LEVEL_LOAD = EventFactory.createArrayBacked(LevelChange.class, listeners -> level -> {
        for (LevelChange listener : listeners) {
            listener.onLevelChange(level);
        }
    });

    /**
     * When a level unloads, on both sides (Forge's {@code LevelEvent.Unload}).
     */
    public static final Event<LevelChange> LEVEL_UNLOAD = EventFactory.createArrayBacked(LevelChange.class, listeners -> level -> {
        for (LevelChange listener : listeners) {
            listener.onLevelChange(level);
        }
    });

    /**
     * When a transmitter network has moved something and its clients need an update.
     */
    public static final Event<NetworkTransfer> NETWORK_TRANSFER = EventFactory.createArrayBacked(NetworkTransfer.class, listeners -> event -> {
        for (NetworkTransfer listener : listeners) {
            listener.onTransfer(event);
        }
    });

    /**
     * Asks whether a player (or Mekanism's fake player) may break a block, which Forge did by posting a {@code BlockEvent.BreakEvent}.
     * On Fabric the protection mods, and Mekanism's own security check, answer {@link PlayerBlockBreakEvents#BEFORE}.
     */
    public static boolean allowBlockBreak(Level level, BlockPos pos, BlockState state, Player player) {
        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos));
    }

    @FunctionalInterface
    public interface LivingTick {

        void onLivingTick(LivingEntity entity);
    }

    @FunctionalInterface
    public interface LivingAttack {

        boolean allowAttack(LivingEntity entity, DamageSource source, float amount);
    }

    @FunctionalInterface
    public interface LivingHurt {

        float onLivingHurt(LivingEntity entity, DamageSource source, float amount);
    }

    @FunctionalInterface
    public interface LivingJump {

        void onLivingJump(LivingEntity entity);
    }

    @FunctionalInterface
    public interface PlayerTick {

        void onPlayerTick(Player player);
    }

    @FunctionalInterface
    public interface BreakSpeed {

        float getBreakSpeed(Player player, BlockState state, @Nullable BlockPos pos, float speed);
    }

    @FunctionalInterface
    public interface ItemCrafted {

        void onItemCrafted(Player player, ItemStack crafted, Container grid);
    }

    @FunctionalInterface
    public interface MobSpawn {

        void onMobSpawn(Mob mob, ServerLevelAccessor level, MobSpawnType reason);
    }

    @FunctionalInterface
    public interface EntityJoin {

        boolean allowJoin(Entity entity, Level level, boolean loadedFromDisk);
    }

    @FunctionalInterface
    public interface ChunkData {

        void onChunkData(ServerLevel level, ChunkAccess chunk, CompoundTag data);
    }

    @FunctionalInterface
    public interface ChunkTicketLevel {

        void onTicketLevelChanged(ServerLevel level, ChunkPos chunkPos, int oldLevel, int newLevel);
    }

    @FunctionalInterface
    public interface AddReloadListeners {

        void addReloadListeners(ReloadableServerResources resources, Consumer<PreparableReloadListener> add);
    }

    @FunctionalInterface
    public interface LevelChange {

        void onLevelChange(LevelAccessor level);
    }

    @FunctionalInterface
    public interface NetworkTransfer {

        void onTransfer(TransferEvent<?> event);
    }
}
