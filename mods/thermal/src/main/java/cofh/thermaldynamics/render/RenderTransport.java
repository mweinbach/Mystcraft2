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
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.Deadmau5EarsLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/**
 * Renders a Viaduct traveller (1.12's {@code RenderTransport}, {@code RenderPlayerRiding} and
 * {@code TransportHandler#renderTravellers}). The vehicle itself is invisible; riders are kept out of the normal
 * entity pass and drawn here instead: players lying along the duct, turning at bends, with only their armour and head
 * layers, and other creatures shrunk to fit the duct.
 */
@Environment (EnvType.CLIENT)
public class RenderTransport extends EntityRenderer<EntityTransport> {

    /** The transport being drawn, read by {@link RidingPlayerRenderer#setupRotations} (1.12's static field). */
    @Nullable
    static EntityTransport transport;

    private final RidingPlayerRenderer renderPlayer;
    private final RidingPlayerRenderer renderPlayerSlim;

    public RenderTransport(EntityRendererProvider.Context context) {

        super(context);
        this.shadowRadius = 0;
        this.renderPlayer = new RidingPlayerRenderer(context, false);
        this.renderPlayerSlim = new RidingPlayerRenderer(context, true);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTransport entity) {

        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(EntityTransport entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {

        Entity passenger = entity.getFirstPassenger();
        if (!(passenger instanceof LivingEntity living)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (passenger == mc.getCameraEntity() && !mc.gameRenderer.getMainCamera().isDetached()) {
            return;
        }
        poseStack.pushPose();
        if (living instanceof AbstractClientPlayer player) {
            renderPlayer(entity, player, partialTicks, poseStack, buffers, light);
        } else {
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            renderCreature(entity, living, dispatcher.getRenderer(living), partialTicks, poseStack, buffers, light);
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

    /**
     * 1.12 drew a copy of the player (a "doll") with {@code RenderPlayerRiding}; here the player itself is drawn by
     * {@link RidingPlayerRenderer}, with its head held straight (head yaw 0, pitch -90) for the frame as 1.12 set on the
     * doll.
     */
    private void renderPlayer(EntityTransport entity, AbstractClientPlayer player, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {

        RidingPlayerRenderer renderer = "slim".equals(player.getModelName()) ? renderPlayerSlim : renderPlayer;

        float yBodyRot = player.yBodyRot, yBodyRotO = player.yBodyRotO;
        float yHeadRot = player.yHeadRot, yHeadRotO = player.yHeadRotO;
        float xRot = player.getXRot(), xRotO = player.xRotO;
        transport = entity;
        try {
            player.yBodyRot = player.yBodyRotO = 0F;
            player.yHeadRot = player.yHeadRotO = 0F;
            player.setXRot(-90F);
            player.xRotO = -90F;
            renderer.render(player, 0F, partialTicks, poseStack, buffers, light);
        } finally {
            transport = null;
            player.yBodyRot = yBodyRot;
            player.yBodyRotO = yBodyRotO;
            player.yHeadRot = yHeadRot;
            player.yHeadRotO = yHeadRotO;
            player.setXRot(xRot);
            player.xRotO = xRotO;
        }
    }

    /**
     * 1.12's {@code RenderPlayerRiding}: a player renderer keeping only the armour and head layers (no held items,
     * cape, elytra, arrows or shoulder parrots), whose rotations lay the player along the duct. A separate instance,
     * so the normal player renderer and the layers other mods add to it are untouched.
     */
    static class RidingPlayerRenderer extends PlayerRenderer {

        RidingPlayerRenderer(EntityRendererProvider.Context context, boolean slim) {

            super(context, slim);
            layers.removeIf(layer -> !(layer instanceof HumanoidArmorLayer || layer instanceof Deadmau5EarsLayer || layer instanceof CustomHeadLayer));
        }

        /** 1.12's {@code canRenderName}: other players see the traveller's name, the traveller does not. */
        @Override
        protected boolean shouldShowName(AbstractClientPlayer entity) {

            return transport != null && transport.getFirstPassenger() != Minecraft.getInstance().player && super.shouldShowName(entity);
        }

        /** 1.12's {@code RenderPlayerRiding#applyRotations}: the player lies along the duct, feet first. */
        @Override
        protected void setupRotations(AbstractClientPlayer entity, PoseStack poseStack, float bob, float bodyRot, float partialTicks) {

            EntityTransport transport = RenderTransport.transport;
            if (transport == null) {
                return;
            }
            int d = transport.direction;
            int od = transport.oldDirection;
            float stepTime = (transport.progress + (transport.pause > 0 ? 0 : transport.step) * partialTicks) / EntityTransport.DUCT_LENGTH;

            float[] rotation = rotationFor(d);
            if (rotation == null) {
                return;
            }
            float yaw = rotation[0];
            float pitch = rotation[1];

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
        }

    }

    @Nullable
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
