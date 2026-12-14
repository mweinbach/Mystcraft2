package cofh.core.mixin;

import cofh.lib.network.ISpawnDataEntity;
import cofh.lib.network.SpawnDataSync;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin (ServerEntity.class)
public abstract class ServerEntityMixin {

    @Shadow
    @Final
    private Entity entity;

    @Inject (method = "sendPairingData", at = @At ("TAIL"))
    private void cofh_core$sendSpawnData(Consumer<Packet<?>> consumer, CallbackInfo ci) {

        if (entity instanceof ISpawnDataEntity data) {
            consumer.accept(SpawnDataSync.createPacket(entity, data));
        }
    }

}
