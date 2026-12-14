package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.filter.FilterBase;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverFluid;
import cofh.thermaldynamics.duct.attachments.retriever.RetrieverItem;
import cofh.thermaldynamics.duct.attachments.servo.ServoBase;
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
        } else if (attachment instanceof RetrieverItem || attachment instanceof RetrieverFluid) {
            ConnectionBase retriever = (ConnectionBase) attachment;
            int type = retriever.type % 5;
            sink.render(RenderDuct.modelConnection[retriever.isPowered ? 1 : 2][retriever.side], 0.5, 0.5, 0.5, DuctSprites.get(DuctSprites.retriever(retriever.stuffed ? 1 : 0, type)));
        } else if (attachment instanceof ServoBase servo) {
            int type = servo.type % 5;
            sink.render(RenderDuct.modelConnection[servo.isPowered ? 1 : 2][servo.side], 0.5, 0.5, 0.5, DuctSprites.get(DuctSprites.servo(servo.stuffed ? 1 : 0, type)));
        } else if (attachment instanceof FilterBase filter) {
            int type = filter.type % 5;
            sink.render(RenderDuct.modelConnection[filter.stuffed ? 2 : 1][filter.side], 0.5, 0.5, 0.5, DuctSprites.get(DuctSprites.filter(type)));
        }
    }

}
