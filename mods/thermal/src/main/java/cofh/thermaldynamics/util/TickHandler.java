package cofh.thermaldynamics.util;

import cofh.lib.util.Utils;
import cofh.thermaldynamics.multiblock.ISingleTick;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.WeakHashMap;

public class TickHandler {

    public static final TickHandler INSTANCE = new TickHandler();
    public static final WeakHashMap<Level, WorldGridList> HANDLERS = new WeakHashMap<>();
    public static final LinkedHashSet<WeakReference<ISingleTick>> MULTI_BLOCKS_TO_CALCULATE = new LinkedHashSet<>();

    public static void addMultiBlockToCalculate(ISingleTick multiBlock) {

        if (multiBlock.world() != null) {
            if (Utils.isServerWorld(multiBlock.world())) {
                getTickHandler(multiBlock.world()).tickingBlocks.add(multiBlock);
            }
        } else {
            addMultiBlockToNextTickBatch(multiBlock);
        }
    }

    public static void addMultiBlockToNextTickBatch(ISingleTick multiBlock) {

        synchronized (MULTI_BLOCKS_TO_CALCULATE) {
            MULTI_BLOCKS_TO_CALCULATE.add(new WeakReference<>(multiBlock));
        }
    }

    public static WorldGridList getTickHandler(Level world) {

        if (Utils.isClientWorld(world)) {
            throw new IllegalStateException("World Grid called Client-side");
        }
        synchronized (HANDLERS) {
            WorldGridList worldGridList = HANDLERS.get(world);

            if (worldGridList != null) {
                return worldGridList;
            }
            worldGridList = new WorldGridList(world);
            HANDLERS.put(world, worldGridList);
            return worldGridList;
        }
    }

    /**
     * Forge's server and world tick events and world unload event became Fabric lifecycle callbacks.
     */
    public static void register() {

        ServerTickEvents.END_SERVER_TICK.register(server -> INSTANCE.onServerTick());
        ServerTickEvents.START_WORLD_TICK.register(world -> INSTANCE.tick(world, true));
        ServerTickEvents.END_WORLD_TICK.register(world -> INSTANCE.tick(world, false));
        ServerWorldEvents.UNLOAD.register((server, world) -> INSTANCE.worldUnload(world));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            synchronized (HANDLERS) {
                HANDLERS.clear();
            }
            synchronized (MULTI_BLOCKS_TO_CALCULATE) {
                MULTI_BLOCKS_TO_CALCULATE.clear();
            }
        });
    }

    public void onServerTick() {

        synchronized (MULTI_BLOCKS_TO_CALCULATE) {
            if (!MULTI_BLOCKS_TO_CALCULATE.isEmpty()) {
                Iterator<WeakReference<ISingleTick>> iterator = MULTI_BLOCKS_TO_CALCULATE.iterator();
                while (iterator.hasNext()) {
                    ISingleTick multiBlock = iterator.next().get();
                    if (multiBlock == null) {
                        iterator.remove();
                    } else if (multiBlock.world() != null) {
                        if (Utils.isServerWorld(multiBlock.world())) {
                            getTickHandler(multiBlock.world()).tickingBlocks.add(multiBlock);
                        }
                        iterator.remove();
                    }
                }
            }
        }

    }

    public void tick(Level world, boolean start) {

        synchronized (HANDLERS) {
            WorldGridList worldGridList = HANDLERS.get(world);

            if (worldGridList == null) {
                return;
            }
            if (start) {
                worldGridList.tickStart();
            } else {
                worldGridList.tickEnd();
            }
        }
    }

    public void worldUnload(Level world) {

        if (world.isClientSide) {
            return;
        }
        synchronized (HANDLERS) {
            HANDLERS.remove(world);
            HANDLERS.isEmpty();
        }
        synchronized (MULTI_BLOCKS_TO_CALCULATE) {
            if (!MULTI_BLOCKS_TO_CALCULATE.isEmpty()) {
                Iterator<WeakReference<ISingleTick>> iterator = MULTI_BLOCKS_TO_CALCULATE.iterator();
                while (iterator.hasNext()) {
                    ISingleTick multiBlock = iterator.next().get();
                    if (multiBlock == null || multiBlock.world() == world) {
                        iterator.remove();
                    }
                }
            }
        }
    }

}
