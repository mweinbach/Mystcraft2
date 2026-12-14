package cofh.core.mixin.client;

import cofh.core.block.entity.TileCoFH;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets CoFH block entities handle their own update packets, as Forge's {@code onDataPacket} hook did. Other block
 * entities keep vanilla's handling.
 */
@Mixin (ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private Connection connection;

    @Inject (
            method = "handleBlockEntityData",
            at = @At (value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V", shift = At.Shift.AFTER),
            cancellable = true
    )
    private void cofh$handleBlockEntityData(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {

        if (minecraft.level == null) {
            return;
        }
        BlockEntity blockEntity = minecraft.level.getBlockEntity(packet.getPos());
        if (blockEntity instanceof TileCoFH tile && blockEntity.getType() == packet.getType()) {
            tile.onDataPacket(connection, packet);
            ci.cancel();
        }
    }

}
