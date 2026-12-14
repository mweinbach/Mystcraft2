package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.entity.EntityTransport;
import cofh.thermaldynamics.duct.entity.SoundWoosh;
import cofh.thermaldynamics.duct.entity.TransportHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

/**
 * The client side of 1.12's {@code TransportHandler}: the traveller renderer, the woosh sound, and turning the
 * first-person view towards the direction of travel. 1.12 also swapped the camera to a separate entity; here the
 * vehicle seats the rider with its eyes at the duct centre, which gives the same view.
 */
@Environment (EnvType.CLIENT)
public final class RenderTransportHandler {

    private RenderTransportHandler() {

    }

    public static void register() {

        EntityRendererRegistry.register(TransportHandler.TRANSPORT, RenderTransport::new);
        TransportHandler.clientStart = transport -> Minecraft.getInstance().getSoundManager().play(new SoundWoosh(transport));
        ClientTickEvents.START_CLIENT_TICK.register(RenderTransportHandler::controlPlayer);
    }

    /** 1.12's {@code TransportHandler#controlPlayer}: eases the first-person view towards the travel direction. */
    static void controlPlayer(Minecraft mc) {

        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        Entity ridingEntity = player.getVehicle();
        if (!(ridingEntity instanceof EntityTransport transport)) {
            return;
        }
        if (!mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        double rotationYaw = 0, rotationPitch = 0;

        switch (transport.direction) {
            case 0 -> rotationPitch = 90;
            case 1 -> rotationPitch = -90;
            case 2 -> rotationYaw = 180;
            case 3 -> rotationYaw = 0;
            case 4 -> rotationYaw = 90;
            case 5 -> rotationYaw = 270;
            default -> {
                return;
            }
        }
        player.setXRot((float) (player.getXRot() + Math.sin((rotationPitch - player.getXRot()) / 180 * Math.PI) * 30));
        if (rotationPitch == 0) {
            player.setYRot((float) (player.getYRot() + Math.sin((rotationYaw - player.getYRot()) / 180 * Math.PI) * 30));
        }
    }

}
