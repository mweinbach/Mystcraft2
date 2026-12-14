package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.entity.DuctUnitTransportBase;
import cofh.thermaldynamics.duct.entity.EntityTransport;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Renders a Viaduct traveller (1.12's {@code RenderTransport}, {@code RenderPlayerRiding} and
 * {@code TransportHandler#renderTravellers}). The vehicle itself is invisible; riders are kept out of the normal
 * entity pass and drawn here instead: players lying along the duct, turning at bends, and other creatures shrunk to
 * fit the duct.
 */
@Environment (EnvType.CLIENT)
public class RenderTransport extends EntityRenderer<EntityTransport> {

    public RenderTransport(EntityRendererProvider.Context context) {

        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTransport entity) {

        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(EntityTransport transport, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {

        Entity passenger = transport.getFirstPassenger();
        if (!(passenger instanceof LivingEntity living)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (passenger == mc.getCameraEntity() && !mc.gameRenderer.getMainCamera().isDetached()) {
            return;
        }
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        EntityRenderer<? super LivingEntity> renderer = dispatcher.getRenderer(living);

        poseStack.pushPose();
        if (living instanceof Player player) {
            renderPlayer(transport, player, renderer, partialTicks, poseStack, buffers, light);
        } else {
            renderCreature(transport, living, renderer, partialTicks, poseStack, buffers, light);
        }
        poseStack.popPose();
    }

    /** 1.12's {@code TransportHandler#renderTravellers}: creatures shrunk to 0.4 blocks. */
    private void renderCreature(EntityTransport transport, LivingEntity entity, EntityRenderer<? super LivingEntity> renderer, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {

        float rotation = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        float max = Math.max(Math.max(Math.max(entity.getBbHeight(), entity.getBbWidth()), transport.originalWidth), transport.originalHeight);
        if (max > 0.4) {
            float h = 0.4F / max;
            poseStack.translate(0, -h / 2, 0);
            poseStack.scale(h, h, h);
        }
        renderer.render(entity, rotation, partialTicks, poseStack, buffers, light);
    }

    /** 1.12's {@code RenderPlayerRiding#applyRotations}: the player lies along the duct, feet first. */
    private void renderPlayer(EntityTransport transport, Player player, EntityRenderer<? super LivingEntity> renderer, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {

        int d = transport.direction;
        int od = transport.oldDirection;
        float stepTime = (transport.progress + (transport.pause > 0 ? 0 : transport.step) * partialTicks) / EntityTransport.DUCT_LENGTH;
        float yaw;
        float pitch;

        float[] rotation = rotationFor(d);
        if (rotation == null) {
            return;
        }
        yaw = rotation[0];
        pitch = rotation[1];

        float scale = 0.85F;
        poseStack.scale(scale, scale, scale);

        if (d != od && d != (od ^ 1)) {
            float[] prev = rotationFor(od);
            if (prev == null) {
                return;
            }
            float prevYaw = prev[0];
            float prevPitch = prev[1];

            if (d < 2) {
                yaw = prevYaw;
            } else if (od < 2) {
                prevYaw = yaw;
            }
            float v = Mth.clamp((stepTime - 0.25F) / (1.0F - 0.25F), 0, 1);

            if (Math.abs(prevYaw - yaw) > Math.abs(prevYaw - yaw - 360)) {
                yaw += 360;
            }
            if (Math.abs(prevYaw - yaw) > Math.abs(prevYaw - yaw + 360)) {
                yaw -= 360;
            }
            yaw = yaw * v + prevYaw * (1 - v);
            pitch = pitch * v + prevPitch * (1 - v);
        }
        poseStack.mulPose(Vector3f.YP.rotationDegrees(yaw));
        poseStack.mulPose(Vector3f.XP.rotationDegrees(pitch));
        poseStack.translate(0, -1F, 0);

        BlockPos pos = transport.getDuctPos();
        if (od != d) {
            poseStack.translate(0, -0.3F, 0);
        } else if (stepTime < 0.5F && pos != null && d >= 0 && d < 6) {
            BlockEntity tile = transport.level.getBlockEntity(pos.relative(Direction.from3DDataValue(d).getOpposite()));
            if (tile instanceof IDuctHolder holder) {
                DuctUnitTransportBase base = holder.getDuct(DuctToken.TRANSPORT);
                if (base != null && base.parent.getVisualConnectionType(d ^ 1).renderDuct()) {
                    poseStack.translate(0, -0.3F * (1 - stepTime * 2), 0);
                }
            } else {
                poseStack.translate(0, -0.3F * (1 - stepTime * 2), 0);
            }
        }
        // The player renderer turns the body by (180 - body yaw); with the body yaw held at 0, undo its 180.
        poseStack.mulPose(Vector3f.YP.rotationDegrees(-180F));

        float yBodyRot = player.yBodyRot, yBodyRotO = player.yBodyRotO;
        float yHeadRot = player.yHeadRot, yHeadRotO = player.yHeadRotO;
        float xRot = player.getXRot(), xRotO = player.xRotO;
        try {
            player.yBodyRot = player.yBodyRotO = 0F;
            player.yHeadRot = player.yHeadRotO = 0F;
            player.setXRot(-90F);
            player.xRotO = -90F;
            renderer.render(player, 0F, partialTicks, poseStack, buffers, light);
        } finally {
            player.yBodyRot = yBodyRot;
            player.yBodyRotO = yBodyRotO;
            player.yHeadRot = yHeadRot;
            player.yHeadRotO = yHeadRotO;
            player.setXRot(xRot);
            player.xRotO = xRotO;
        }
    }

    private static float[] rotationFor(int direction) {

        return switch (direction) {
            case 0 -> new float[]{0, 180};
            case 1 -> new float[]{0, 0};
            case 2 -> new float[]{0, 270};
            case 3 -> new float[]{180, 270};
            case 4 -> new float[]{90, 270};
            case 5 -> new float[]{270, 270};
            default -> null;
        };
    }

}
