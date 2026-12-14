package mekanism.common;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.function.Predicate;
import mekanism.api.MekanismAPI;
import mekanism.api.NBTConstants;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.qio.IQIOCraftingWindowHolder;
import mekanism.common.content.qio.QIOGlobalItemLookup;
import mekanism.common.event.MekanismCommonEvents;
import mekanism.common.inventory.container.item.PortableQIODashboardContainer;
import mekanism.common.lib.frequency.FrequencyManager;
import mekanism.common.lib.radiation.RadiationManager;
import mekanism.common.util.WorldUtils;
import mekanism.common.world.GenHandler;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public class CommonWorldTickHandler {

    private static final long maximumDeltaTimeNanoSecs = 16_000_000; // 16 milliseconds

    //TODO: I believe this may be fine as is with just the load and save methods being synchronized
    // but there is a chance this is not the case in which case we should adjust how this is done
    private Map<ResourceLocation, Object2IntMap<ChunkPos>> chunkVersions;
    private Map<ResourceLocation, Queue<ChunkPos>> chunkRegenMap;
    public static boolean flushTagAndRecipeCaches;
    public static boolean monitoringCardboardBox;
    @Nullable
    public static Predicate<ItemStack> fallbackItemCollector;

    public void addRegenChunk(ResourceKey<Level> dimension, ChunkPos chunkCoord) {
        if (chunkRegenMap == null) {
            chunkRegenMap = new Object2ObjectArrayMap<>();
        }
        ResourceLocation dimensionName = dimension.location();
        if (!chunkRegenMap.containsKey(dimensionName)) {
            LinkedList<ChunkPos> list = new LinkedList<>();
            list.add(chunkCoord);
            chunkRegenMap.put(dimensionName, list);
        } else {
            Queue<ChunkPos> regenPositions = chunkRegenMap.get(dimensionName);
            if (!regenPositions.contains(chunkCoord)) {
                regenPositions.add(chunkCoord);
            }
        }
    }

    private boolean registered;

    /**
     * Hooks this handler to Fabric API's callbacks and Mekanism's own events. Forge's bus ran Mekanism's listeners in priority order;
     * the entity join and chunk data hooks only have Mekanism listening, so their {@code HIGHEST} priority is kept by Mekanism being
     * the only listener.
     */
    public void register() {
        if (registered) {
            return;
        }
        registered = true;
        MekanismCommonEvents.ENTITY_JOIN.register((entity, level, loadedFromDisk) -> onEntitySpawn(entity));
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> onBlockBreak(level, pos, state, player));
        MekanismCommonEvents.CHUNK_DATA_SAVE.register(this::chunkSave);
        MekanismCommonEvents.CHUNK_DATA_LOAD.register(this::onChunkDataLoad);
        ServerChunkEvents.CHUNK_UNLOAD.register(this::chunkUnloadEvent);
        MekanismCommonEvents.LEVEL_UNLOAD.register(this::worldUnloadEvent);
        MekanismCommonEvents.LEVEL_LOAD.register(this::worldLoadEvent);
        ServerTickEvents.END_SERVER_TICK.register(server -> serverTick());
        ServerTickEvents.END_WORLD_TICK.register(this::tickEnd);
    }

    public void resetChunkData() {
        chunkRegenMap = null;
        chunkVersions = null;
    }

    /**
     * @return {@code false} when the entity must not be added
     */
    public boolean onEntitySpawn(Entity entity) {
        //If we are in the middle of breaking a block using a cardboard box, cancel any items
        // that are dropped, we do this at highest priority to ensure we cancel it the same tick
        // before forge replaces items with custom item entities with a tick delay
        // We also cancel any experience orbs from spawning as things like the furnace will store
        // how much xp they have but also try to drop it on replace
        if (monitoringCardboardBox) {
            if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
                entity.discard();
                return false;
            }
        } else if (fallbackItemCollector != null && entity instanceof ItemEntity item && fallbackItemCollector.test(item.getItem())) {
            //If we have a fallback item collector active and the entity that is being added is an item,
            // try to let our fallback collector handle the item and keep track of it instead of actually adding it to the world
            item.discard();
            return false;
        }
        return true;
    }

    /**
     * @return {@code false} when the block is a locked Mekanism block the player may not access
     */
    public boolean onBlockBreak(Level level, BlockPos pos, @Nullable BlockState state, Player player) {
        //Skip empty block, shouldn't be a null state but the BreakEvent still handles that as the empty block,
        // so we need to skip handling it that way, AND skip and blocks that can never have a block entity
        if (state != null && !state.isAir() && state.hasBlockEntity()) {
            //If the block might have a block entity, look it up from the world and see if the player has access to destroy it
            BlockEntity blockEntity = WorldUtils.getTileEntity(level, pos);
            //If they don't because it is something that is locked, then cancel the event
            return MekanismAPI.getSecurityUtils().canAccess(player, blockEntity);
        }
        return true;
    }

    public synchronized void chunkSave(ServerLevel level, ChunkAccess chunk, CompoundTag data) {
        int chunkVersion = MekanismConfig.world.userGenVersion.get();
        if (chunkVersions != null) {
            chunkVersion = chunkVersions.getOrDefault(level.dimension().location(), Object2IntMaps.emptyMap())
                  .getOrDefault(chunk.getPos(), chunkVersion);
        }
        data.putInt(NBTConstants.WORLD_GEN_VERSION, chunkVersion);
    }

    public synchronized void onChunkDataLoad(ServerLevel level, ChunkAccess chunk, CompoundTag data) {
        int version = data.getInt(NBTConstants.WORLD_GEN_VERSION);
        //When a chunk is loaded, if it has an older version than the latest one
        if (version < MekanismConfig.world.userGenVersion.get()) {
            //Track what version it has so that when we save it, if we haven't gotten a chance to update
            // the chunk yet, then we are able to properly save that we still will need to update it
            if (chunkVersions == null) {
                chunkVersions = new Object2ObjectArrayMap<>();
            }
            ChunkPos chunkCoord = chunk.getPos();
            ResourceKey<Level> dimension = level.dimension();
            chunkVersions.computeIfAbsent(dimension.location(), dim -> new Object2IntOpenHashMap<>())
                  .put(chunkCoord, version);
            if (MekanismConfig.world.enableRegeneration.get()) {
                //If retrogen is enabled, then we also need to mark the chunk as needing retrogen
                addRegenChunk(dimension, chunkCoord);
            }
        }
    }

    public void chunkUnloadEvent(ServerLevel level, LevelChunk chunk) {
        if (chunkVersions != null) {
            //When a chunk unloads, free up the memory tracking what version it has.
            //Dimensions that were never recorded have no map; the empty default is immutable.
            Object2IntMap<ChunkPos> versions = chunkVersions.get(level.dimension().location());
            if (versions != null) {
                versions.removeInt(chunk.getPos());
            }
        }
    }

    public void worldUnloadEvent(LevelAccessor world) {
        if (!world.isClientSide() && world instanceof Level level && chunkVersions != null) {
            //When a world unloads, free up memory tracking the versions of the chunks in it
            chunkVersions.remove(level.dimension().location());
        }
    }

    public void worldLoadEvent(LevelAccessor world) {
        if (!world.isClientSide()) {
            FrequencyManager.load();
            QIOGlobalItemLookup.INSTANCE.createOrLoad();
            RadiationManager.INSTANCE.createOrLoad();
        }
    }

    private void serverTick() {
        FrequencyManager.tick();
        RadiationManager.INSTANCE.tickServer();
    }

    private void tickEnd(ServerLevel world) {
        if (!world.isClientSide) {
            RadiationManager.INSTANCE.tickServerWorld(world);
            if (flushTagAndRecipeCaches) {
                //Loop all open containers and if it is a portable qio dashboard force refresh the window's recipes
                for (ServerPlayer player : world.players()) {
                    if (player.containerMenu instanceof PortableQIODashboardContainer qioDashboard) {
                        for (byte index = 0; index < IQIOCraftingWindowHolder.MAX_CRAFTING_WINDOWS; index++) {
                            qioDashboard.getCraftingWindow(index).invalidateRecipe();
                        }
                    }
                }
                flushTagAndRecipeCaches = false;
            }

            if (chunkRegenMap == null || !MekanismConfig.world.enableRegeneration.get()) {
                return;
            }
            ResourceLocation dimensionName = world.dimension().location();
            //Credit to E. Beef
            if (chunkRegenMap.containsKey(dimensionName)) {
                Queue<ChunkPos> chunksToGen = chunkRegenMap.get(dimensionName);
                //Chunk versions may be null if retrogen is forced by command
                Object2IntMap<ChunkPos> dimensionChunkVersions = chunkVersions == null ? Object2IntMaps.emptyMap() : chunkVersions.getOrDefault(dimensionName, Object2IntMaps.emptyMap());
                long startTime = System.nanoTime();
                while (System.nanoTime() - startTime < maximumDeltaTimeNanoSecs && !chunksToGen.isEmpty()) {
                    ChunkPos nextChunk = chunksToGen.poll();
                    if (nextChunk == null) {
                        break;
                    }
                    //Ensure the chunk actually exists and is still loaded before trying to retrogen it
                    if (WorldUtils.isChunkLoaded(world, nextChunk)) {
                        if (GenHandler.generate(world, nextChunk)) {
                            Mekanism.logger.info("Regenerating ores and salt at chunk {}", nextChunk);
                        }
                        //Regardless of whether we were able to generate anything in the chunk, now that we have
                        // handled it, update the chunk version. We do this by removing tracking the chunk's
                        // version so that we can just default it to the latest version when saved and free up the
                        // memory as early as possible
                        if (chunkVersions != null) {
                            dimensionChunkVersions.removeInt(nextChunk);
                        }
                    }
                }
                if (chunksToGen.isEmpty()) {
                    chunkRegenMap.remove(dimensionName);
                }
            }
        }
    }
}