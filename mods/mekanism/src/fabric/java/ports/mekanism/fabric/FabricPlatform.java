/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import ports.mekanism.lib.api.distmarker.Dist;
import ports.mekanism.lib.common.capabilities.Capability;
import ports.mekanism.lib.common.util.LazyOptional;
import ports.mekanism.lib.fluids.FluidStack;
import ports.mekanism.lib.fluids.FluidTypes;
import ports.mekanism.lib.registries.IForgeRegistry;
import ports.mekanism.lib.registries.RegistryBuilder;
import ports.mekanism.lib.registries.VanillaForgeRegistry;
import ports.mekanism.platform.ModMetadata;
import ports.mekanism.platform.Platform;

/**
 * The Fabric implementation of the port's loader services.
 */
public final class FabricPlatform implements Platform.Backend {

    static final FabricPlatform INSTANCE = new FabricPlatform();
    private static final Set<ResourceKey<? extends Registry<?>>> FORGE_TAG_DIRECTORIES = ConcurrentHashMap.newKeySet();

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
    public Dist dist() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? Dist.CLIENT : Dist.DEDICATED_SERVER;
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Optional<ModMetadata> modMetadata(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> new ModMetadata(modId, container.getMetadata().getName(),
              container.getMetadata().getVersion().getFriendlyString(), container.getRootPaths()));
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
    public Component fluidName(FluidStack stack) {
        return FluidTypes.of(stack.getFluid()).getDescription(stack);
    }

    @Override
    public String fluidTranslationKey(FluidStack stack) {
        return FluidTypes.of(stack.getFluid()).getDescriptionId(stack);
    }

    /**
     * Forge registries a mod creates are real vanilla registries on Fabric, so datapack tags load into them.
     */
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <V> IForgeRegistry<V> createRegistry(RegistryBuilder<V> builder) {
        ResourceLocation name = Objects.requireNonNull(builder.getName(), "Registry name");
        FabricRegistryBuilder<V, MappedRegistry<V>> fabricBuilder = builder.getDefault() == null
              ? FabricRegistryBuilder.createSimple((Class) Object.class, name)
              : (FabricRegistryBuilder) FabricRegistryBuilder.createDefaulted((Class) Object.class, name, builder.getDefault());
        if (builder.getSync()) {
            fabricBuilder.attribute(RegistryAttribute.SYNCED);
        }
        if (builder.getSaveToDisc()) {
            fabricBuilder.attribute(RegistryAttribute.PERSISTED);
        }
        Registry<V> registry = fabricBuilder.buildAndRegister();
        if (builder.getHasTags()) {
            FORGE_TAG_DIRECTORIES.add(registry.key());
        }
        return new VanillaForgeRegistry<>(registry);
    }

    /**
     * Forge reads the tags of a modded registry from {@code tags/<namespace>/<path>}, vanilla from {@code tags/<path>}.
     * Registries Mekanism creates keep Forge's layout so the shared data's tags load.
     */
    public static boolean usesForgeTagDirectory(ResourceKey<? extends Registry<?>> registry) {
        return FORGE_TAG_DIRECTORIES.contains(registry);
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
