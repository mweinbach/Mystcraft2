/*
 * Mekanism 1.19.2 port - native Fabric loading stages.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.common.base;

/**
 * The loading stages each Mekanism module's main class takes part in after construction. On Forge these were mod event bus
 * events; on Fabric the loader adapter calls them directly, for every module, in module order: common setup, then on the
 * client client setup, then IMC enqueue and IMC processing.
 */
public interface IModLifecycle {

    /**
     * Forge's {@code FMLCommonSetupEvent}, including the work upstream enqueued to run on the main thread.
     */
    default void commonSetup() {
    }

    /**
     * Forge's {@code FMLClientSetupEvent}. Only called on the physical client, once the window exists.
     */
    default void clientSetup() {
    }

    /**
     * Forge's {@code InterModEnqueueEvent}: send messages with {@link mekanism.api.MekanismIMC}.
     */
    default void enqueueIMC() {
    }

    /**
     * Forge's {@code InterModProcessEvent}: read the messages sent with {@link mekanism.api.MekanismIMC}.
     */
    default void processIMC() {
    }
}
