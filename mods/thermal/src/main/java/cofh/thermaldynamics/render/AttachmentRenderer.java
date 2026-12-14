package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Client rendering of attachments, moved out of 1.12's {@code Attachment#render} so attachment classes stay loadable
 * on dedicated servers.
 */
@Environment (EnvType.CLIENT)
public final class AttachmentRenderer {

    private AttachmentRenderer() {

    }

    public static void render(QuadSink sink, Attachment attachment, BlockAndTintGetter world, BlockPos pos) {

        if (attachment instanceof Relay relay) {
            sink.render(RenderDuct.modelConnection[1 + (relay.type & 1)][relay.side], 0.5, 0.5, 0.5, DuctSprites.get(DuctSprites.SIGNALLER));
        }
    }

}
