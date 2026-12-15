package cofh.thermalexpansion.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * CoFH Core 1.7.10's {@code CoFHFakePlayer} ("[CoFH]", the same profile id) for Fabric, whose API for 1.19.2 has no
 * fake player: a server player with no client that is never added to the level or the player list, takes no
 * damage, earns no stats and drops every packet sent to it. Machines act through it so that protection mods see a
 * player and Fabric's interaction and block-break events fire. {@link cofh.lib.util.Utils#isFakePlayer} recognises
 * it.
 */
public class FakePlayer1710 extends ServerPlayer {

    public static final GameProfile PROFILE = new GameProfile(UUID.fromString("5ae51d0b-e8bc-5a02-09f4-b5dbb05963da"), "[CoFH]");

    public FakePlayer1710(ServerLevel level) {

        super(level.getServer(), level, PROFILE, null);
        new NullPacketListener(level.getServer(), this);
    }

    /** Lets a machine finish using an item over several ticks (food, bows), which the player's own tick would do. */
    public void tickUsingItem() {

        if (isUsingItem()) {
            net.minecraft.world.item.ItemStack held = getItemInHand(getUsedItemHand());
            if (net.minecraft.world.item.ItemStack.isSame(held, useItem)) {
                useItem = held;
                updateUsingItem(useItem);
            } else {
                stopUsingItem();
            }
        }
    }

    /** A fresh swing, so attacks hit at full strength (the fake player never ticks its attack cooldown). */
    public void readyAttack() {

        attackStrengthTicker = 100;
    }

    @Override
    public void displayClientMessage(Component message, boolean actionBar) {

    }

    @Override
    public void awardStat(Stat<?> stat, int amount) {

    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {

        return true;
    }

    @Override
    public boolean canHarmPlayer(Player player) {

        return false;
    }

    @Override
    public void die(DamageSource source) {

    }

    @Override
    public void tick() {

    }

    @Override
    public void updateOptions(ServerboundClientInformationPacket packet) {

    }

    /** Takes the player's connection so that packets sent to it (menus, sounds) go nowhere. */
    private static final class NullPacketListener extends ServerGamePacketListenerImpl {

        NullPacketListener(MinecraftServer server, ServerPlayer player) {

            super(server, new Connection(PacketFlow.CLIENTBOUND), player);
        }

        @Override
        public void send(Packet<?> packet) {

        }

        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener listener) {

        }

    }

}
