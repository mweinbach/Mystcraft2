/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import ports.mekanism.fabric.FabricGameEvents;
import ports.mekanism.fabric.FabricNetworking;
import ports.mekanism.fabric.FabricPlatform;
import ports.mekanism.lib.entity.IEntityAdditionalSpawnData;
import mekanism.common.config.MekanismConfigTracker;
import ports.mekanism.lib.network.IContainerFactory;
import ports.mekanism.lib.network.NetworkDirection;
import ports.mekanism.platform.Platform;

/**
 * The client half of the port's networking: the mod channels, menus opened with extra data, entities spawned with
 * extra data, and the server configs a dedicated server sends.
 */
final class FabricClientNetworking implements FabricPlatform.ClientSide {

    private FabricClientNetworking() {
    }

    static void install() {
        FabricPlatform.installClient(new FabricClientNetworking());
        ClientPlayNetworking.registerGlobalReceiver(FabricNetworking.OPEN_MENU, (client, handler, buf, responseSender) -> {
            ResourceLocation typeName = buf.readResourceLocation();
            int windowId = buf.readVarInt();
            Component title = buf.readComponent();
            FriendlyByteBuf extraData = new FriendlyByteBuf(buf.readBytes(buf.readVarInt()));
            client.execute(() -> {
                try {
                    openMenu(client, Registry.MENU.get(typeName), windowId, title, extraData);
                } finally {
                    extraData.release();
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(FabricNetworking.SPAWN_ENTITY, (client, handler, buf, responseSender) -> {
            ClientboundAddEntityPacket packet = new ClientboundAddEntityPacket(buf);
            FriendlyByteBuf spawnData = new FriendlyByteBuf(buf.readBytes(buf.readableBytes()));
            client.execute(() -> {
                try {
                    spawnEntity(handler, packet, spawnData);
                } finally {
                    spawnData.release();
                }
            });
        });
        // The server sends its configs during login. Applying them is queued on the client thread ahead of every play
        // packet, which the client also handles on that thread, so they are in place before the world loads.
        ClientLoginNetworking.registerGlobalReceiver(FabricGameEvents.CONFIG_SYNC, (client, handler, buf, listenerAdder) -> {
            String fileName = buf.readUtf();
            byte[] contents = buf.readByteArray();
            client.execute(() -> MekanismConfigTracker.INSTANCE.receiveSyncedConfig(fileName, contents));
            return CompletableFuture.completedFuture(PacketByteBufs.empty());
        });
        // A login that fails after the configs arrived never reaches a world. Leaving a world clears them in
        // MinecraftMixin, once the level and player are gone.
        ClientLoginConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(MekanismConfigTracker.INSTANCE::clearSyncedConfigs));
    }

    @Override
    public void registerReceiver(ResourceLocation channel, Platform.PacketReceiver receiver) {
        ClientPlayNetworking.registerGlobalReceiver(channel, (client, handler, buf, responseSender) ->
              receiver.receive(buf, NetworkDirection.PLAY_TO_CLIENT, null));
    }

    @Override
    public void sendToServer(ResourceLocation channel, FriendlyByteBuf payload) {
        ClientPlayNetworking.send(channel, payload);
    }

    @Override
    public CompletableFuture<Void> execute(Runnable runnable) {
        return Minecraft.getInstance().submit(runnable);
    }

    /**
     * Mirrors {@link MenuScreens#create}, but builds the menu with its extra data as Forge does.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void openMenu(Minecraft minecraft, MenuType<?> type, int windowId, Component title, FriendlyByteBuf extraData) {
        if (minecraft.player == null) {
            return;
        }
        MenuScreens.ScreenConstructor constructor = MenuScreens.getConstructor(type);
        if (constructor == null) {
            return;
        }
        AbstractContainerMenu menu = type.constructor instanceof IContainerFactory<?> factory ? factory.create(windowId, minecraft.player.getInventory(), extraData)
                                                                                                : type.create(windowId, minecraft.player.getInventory());
        minecraft.player.containerMenu = menu;
        minecraft.setScreen(constructor.create(menu, minecraft.player.getInventory(), title));
    }

    private static void spawnEntity(ClientPacketListener handler, ClientboundAddEntityPacket packet, FriendlyByteBuf spawnData) {
        handler.handleAddEntity(packet);
        if (handler.getLevel() != null) {
            Entity entity = handler.getLevel().getEntity(packet.getId());
            if (entity instanceof IEntityAdditionalSpawnData additional) {
                additional.readSpawnData(spawnData);
            }
        }
    }
}
