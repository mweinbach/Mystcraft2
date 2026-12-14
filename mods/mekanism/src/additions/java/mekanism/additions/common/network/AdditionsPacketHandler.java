package mekanism.additions.common.network;

import mekanism.additions.common.MekanismAdditions;
import mekanism.additions.common.network.to_client.PacketVoiceSession;
import mekanism.common.network.BasePacketHandler;
import mekanism.common.network.PacketChannel;

public class AdditionsPacketHandler extends BasePacketHandler {

    private final PacketChannel netHandler = createChannel(MekanismAdditions.rl(MekanismAdditions.MODID), MekanismAdditions.instance.versionNumber);

    @Override
    protected PacketChannel getChannel() {
        return netHandler;
    }

    @Override
    public void initialize() {
        registerServerToClient(PacketVoiceSession.class, PacketVoiceSession::decode);
    }
}
