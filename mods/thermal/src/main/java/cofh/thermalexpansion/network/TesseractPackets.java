package cofh.thermalexpansion.network;

import cofh.lib.network.PacketHandler;
import cofh.lib.network.packet.IPacketClient;
import cofh.lib.network.packet.IPacketServer;
import cofh.lib.network.packet.PacketBase;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.ender.TesseractFrequencies;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.gui.container.ender.ContainerTesseract;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The Tesseract's network traffic (1.7.10: {@code TileTesseract}'s tile info packets and CoFH Core's
 * {@code RegistryEnderAttuned.Packet}), on its own channel {@code thermalexpansion:tesseract}. The screen sends the
 * chosen frequency and modes and frequency name changes; the server checks that the player has that Tesseract's
 * screen open, applies them and sends the named frequencies of a channel to every player whose open Tesseract screen
 * uses it.
 */
public final class TesseractPackets {

    public static final PacketHandler HANDLER = new PacketHandler(new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "tesseract"), ThermalExpansionLegacy.LOG);

    static final int ID_CONFIG = 1;
    static final int ID_CHANNEL = 2;

    static final byte OP_SETTINGS = 0;
    static final byte OP_NAME = 1;
    static final byte OP_REMOVE = 2;

    private TesseractPackets() {

    }

    public static void register() {

        HANDLER.registerPacket(ID_CONFIG, ConfigPacket::new);
        HANDLER.registerPacket(ID_CHANNEL, ChannelPacket::new);
    }

    // region CLIENT -> SERVER
    public static void sendSettings(TileTesseract tile, int frequency, byte modeItem, byte modeFluid, byte modeEnergy) {

        ConfigPacket packet = new ConfigPacket();
        packet.pos = tile.getBlockPos();
        packet.op = OP_SETTINGS;
        packet.frequency = frequency;
        packet.modes = new byte[]{modeItem, modeFluid, modeEnergy};
        packet.sendToServer();
    }

    public static void sendName(TileTesseract tile, int frequency, String name) {

        ConfigPacket packet = new ConfigPacket();
        packet.pos = tile.getBlockPos();
        packet.op = OP_NAME;
        packet.frequency = frequency;
        packet.name = name;
        packet.sendToServer();
    }

    public static void sendRemove(TileTesseract tile, int frequency) {

        ConfigPacket packet = new ConfigPacket();
        packet.pos = tile.getBlockPos();
        packet.op = OP_REMOVE;
        packet.frequency = frequency;
        packet.sendToServer();
    }

    /** Applies a screen's request; the player must have {@code tile}'s screen open (and so access to it). */
    public static boolean handle(ServerPlayer player, BlockPos pos, byte op, int frequency, byte[] modes, String name) {

        if (!(player.containerMenu instanceof ContainerTesseract container) || container.tile == null || !container.tile.getBlockPos().equals(pos)
                || !container.stillValid(player)) {
            return false;
        }
        TileTesseract tile = container.tile;
        switch (op) {
            case OP_SETTINGS -> {
                if (frequency < -1 || frequency > TesseractFrequencies.MAX_FREQUENCY || modes == null || modes.length != 3) {
                    return false;
                }
                tile.applySettings(frequency, modes[0], modes[1], modes[2]);
                return true;
            }
            case OP_NAME, OP_REMOVE -> {
                if (frequency < 0 || frequency > TesseractFrequencies.MAX_FREQUENCY) {
                    return false;
                }
                String channel = tile.channel();
                TesseractFrequencies data = TesseractFrequencies.get(player.server);
                boolean changed = op == OP_NAME ? data.setName(channel, frequency, name) : data.removeName(channel, frequency);
                if (changed) {
                    broadcastChannel(player.server, channel);
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    static class ConfigPacket extends PacketBase implements IPacketServer {

        BlockPos pos;
        byte op;
        int frequency;
        byte[] modes;
        String name = "";

        ConfigPacket() {

            super(ID_CONFIG, HANDLER);
        }

        @Override
        public void handleServer(ServerPlayer player) {

            handle(player, pos, op, frequency, modes, name);
        }

        @Override
        public void write(FriendlyByteBuf buf) {

            buf.writeBlockPos(pos);
            buf.writeByte(op);
            buf.writeInt(frequency);
            if (op == OP_SETTINGS) {
                buf.writeByteArray(modes);
            } else if (op == OP_NAME) {
                buf.writeUtf(name, TesseractFrequencies.MAX_NAME_LENGTH);
            }
        }

        @Override
        public void read(FriendlyByteBuf buf) {

            pos = buf.readBlockPos();
            op = buf.readByte();
            frequency = buf.readInt();
            if (op == OP_SETTINGS) {
                modes = buf.readByteArray(3);
            } else if (op == OP_NAME) {
                name = buf.readUtf(TesseractFrequencies.MAX_NAME_LENGTH);
            }
        }

    }
    // endregion

    // region SERVER -> CLIENT
    /** Sends the named frequencies of {@code channel} to one player. */
    public static void sendChannel(ServerPlayer player, String channel) {

        ChannelPacket packet = new ChannelPacket();
        packet.channel = channel;
        packet.names = new TreeMap<>(TesseractFrequencies.get(player.server).names(channel));
        packet.sendToPlayer(player);
    }

    /** Sends the named frequencies of {@code channel} to every player whose open Tesseract screen uses it. */
    public static void broadcastChannel(MinecraftServer server, String channel) {

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof ContainerTesseract container && container.tile != null && channel.equals(container.tile.channel())) {
                sendChannel(player, channel);
            }
        }
    }

    static class ChannelPacket extends PacketBase implements IPacketClient {

        String channel;
        SortedMap<Integer, String> names;

        ChannelPacket() {

            super(ID_CHANNEL, HANDLER);
        }

        @Override
        public void handleClient() {

            ClientChannel.set(channel, names);
        }

        @Override
        public void write(FriendlyByteBuf buf) {

            buf.writeUtf(channel);
            buf.writeVarInt(names.size());
            names.forEach((freq, name) -> {
                buf.writeVarInt(freq);
                buf.writeUtf(name, TesseractFrequencies.MAX_NAME_LENGTH);
            });
        }

        @Override
        public void read(FriendlyByteBuf buf) {

            channel = buf.readUtf();
            names = new TreeMap<>();
            int size = buf.readVarInt();
            for (int i = 0; i < size; ++i) {
                names.put(buf.readVarInt(), buf.readUtf(TesseractFrequencies.MAX_NAME_LENGTH));
            }
        }

    }

    /** The client's copy of the named frequencies of the channel its open Tesseract screen uses. */
    public static final class ClientChannel {

        private static String channel = "";
        private static SortedMap<Integer, String> names = Collections.emptySortedMap();
        private static int version;

        private ClientChannel() {

        }

        static void set(String channel, SortedMap<Integer, String> names) {

            ClientChannel.channel = channel;
            ClientChannel.names = Collections.unmodifiableSortedMap(names);
            ++version;
        }

        public static String channel() {

            return channel;
        }

        /** Changes every time a list arrives. */
        public static int version() {

            return version;
        }

        public static List<Map.Entry<Integer, String>> entries(String channel) {

            return channel.equals(ClientChannel.channel) ? new ArrayList<>(names.entrySet()) : Collections.emptyList();
        }

        public static String name(String channel, int frequency) {

            return channel.equals(ClientChannel.channel) ? names.get(frequency) : null;
        }

    }
    // endregion

}
