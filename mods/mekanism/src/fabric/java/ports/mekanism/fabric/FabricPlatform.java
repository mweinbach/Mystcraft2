/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import mekanism.api.capabilities.Capability;
import mekanism.api.capabilities.LazyOptional;
import ports.mekanism.platform.Platform;

/**
 * The Fabric implementation of the port's loader services.
 */
public final class FabricPlatform implements Platform.Backend {

    static final FabricPlatform INSTANCE = new FabricPlatform();

    @Nullable
    private volatile MinecraftServer server;

    private FabricPlatform() {
    }

    void setServer(@Nullable MinecraftServer server) {
        this.server = server;
    }

    @Override
    public String loaderName() {
        return "fabric";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Nullable
    @Override
    public MinecraftServer currentServer() {
        return server;
    }

    @Override
    public Path gameDirectory() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public <T> LazyOptional<T> foreignCapability(Object provider, Capability<T> capability, @Nullable Direction side) {
        if (provider instanceof BlockEntity blockEntity) {
            return FabricTransfer.foreignCapability(blockEntity, capability, side);
        } else if (provider instanceof ItemStack stack) {
            return FabricTransfer.foreignCapability(stack, capability);
        }
        return LazyOptional.empty();
    }
}
