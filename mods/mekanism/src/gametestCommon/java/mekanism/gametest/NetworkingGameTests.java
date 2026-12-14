/*
 * Mekanism 1.19.2 port - in-world tests.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.gametest;

import static mekanism.gametest.CoreMachineGameTests.TEMPLATE;
import static mekanism.gametest.CoreMachineGameTests.check;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.base.TileEntityMekanism;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.MenuType;

/**
 * Mekanism's menus open through Fabric's screen handler API: every menu type is an {@link ExtendedScreenHandlerType},
 * and a machine's GUI opens its tile container for a server player.
 */
public class NetworkingGameTests {

    private static final Set<String> MODS = Set.of("mekanism", "mekanismgenerators", "mekanismtools", "mekanismadditions");

    @GameTest(template = TEMPLATE)
    public static void everyMenuTypeIsAnExtendedScreenHandlerType(GameTestHelper helper) {
        List<ResourceLocation> plain = new ArrayList<>();
        int checked = 0;
        for (MenuType<?> type : Registry.MENU) {
            ResourceLocation name = Registry.MENU.getKey(type);
            if (name != null && MODS.contains(name.getNamespace())) {
                checked++;
                if (!(type instanceof ExtendedScreenHandlerType<?>)) {
                    plain.add(name);
                }
            }
        }
        check(checked > 50, "Only " + checked + " Mekanism menu types are registered");
        check(plain.isEmpty(), "Menu types Fabric cannot open with extra data: " + plain);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void machineGuiOpensItsTileContainer(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, MekanismBlocks.ENRICHMENT_CHAMBER.getBlock());
        TileEntityMekanism tile = (TileEntityMekanism) helper.getBlockEntity(pos);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
              new GameProfile(UUID.randomUUID(), "menu-opener"), null);
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        int windowBefore = player.containerMenu.containerId;
        InteractionResult result = tile.openGui(player);
        check(result == InteractionResult.CONSUME, "Opening the enrichment chamber returned " + result);
        check(player.containerMenu instanceof MekanismTileContainer<?> container && container.getTileEntity() == tile,
              "The player's open menu is " + player.containerMenu + ", not the enrichment chamber's");
        check(player.containerMenu.containerId != windowBefore, "The menu kept the inventory's window id");
        check(player.containerMenu.getType() instanceof ExtendedScreenHandlerType<?>, "The open menu's type is not an extended screen handler type");
        player.closeContainer();
        helper.succeed();
    }
}
