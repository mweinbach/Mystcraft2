package cofh.thermal.innovation.client.renderer;

import cofh.thermal.innovation.entity.GrappleHook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Port (finished by the port): upstream's commented-out {@code GrappleHookRenderer} drew the {@code grapple_hook} item
 * at the hook, turned with its flight. The port keeps that and adds the cable: a straight line from the hand holding
 * the Fluxhook to the hook (vanilla {@code FishingHookRenderer}'s hand position and line strip, without the sag), dark
 * steel with a flux-red core while the cable pulls.
 */
@Environment (EnvType.CLIENT)
public class GrappleHookRenderer extends EntityRenderer<GrappleHook> {

    protected static final ResourceLocation HOOK_ITEM = new ResourceLocation("thermal", "grapple_hook");
    protected static final int SEGMENTS = 16;

    protected final ItemRenderer itemRenderer;
    protected ItemStack hookStack = ItemStack.EMPTY;

    public GrappleHookRenderer(EntityRendererProvider.Context ctx) {

        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
    }

    protected ItemStack hookStack() {

        if (hookStack.isEmpty()) {
            hookStack = new ItemStack(Registry.ITEM.get(HOOK_ITEM));
        }
        return hookStack;
    }

    @Override
    public void render(GrappleHook hook, float entityYaw, float partialTicks, PoseStack stack, MultiBufferSource buffer, int packedLight) {

        stack.pushPose();
        // The flat item faces along the flight, so the hook is seen whole from the thrower's side.
        stack.mulPose(Vector3f.YP.rotationDegrees(Mth.lerp(partialTicks, hook.yRotO, hook.getYRot())));
        stack.mulPose(Vector3f.XP.rotationDegrees(-Mth.lerp(partialTicks, hook.xRotO, hook.getXRot())));
        stack.scale(1.6F, 1.6F, 1.6F);
        itemRenderer.renderStatic(hookStack(), ItemTransforms.TransformType.GROUND, packedLight, OverlayTexture.NO_OVERLAY, stack, buffer, hook.getId());
        stack.popPose();

        Player player = hook.getPlayerOwner();
        if (player != null) {
            renderCable(hook, player, partialTicks, stack, buffer);
        }
        super.render(hook, entityYaw, partialTicks, stack, buffer, packedLight);
    }

    protected void renderCable(GrappleHook hook, Player player, float partialTicks, PoseStack stack, MultiBufferSource buffer) {

        HumanoidArm arm = hook.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float swing = Mth.sin(Mth.sqrt(player.getAttackAnim(partialTicks)) * (float) Math.PI);
        float bodyYaw = Mth.lerp(partialTicks, player.yBodyRotO, player.yBodyRot) * ((float) Math.PI / 180F);
        double sin = Mth.sin(bodyYaw);
        double cos = Mth.cos(bodyYaw);
        double sideOffset = side * 0.35D;
        double handX;
        double handY;
        double handZ;
        Minecraft mc = Minecraft.getInstance();
        if ((entityRenderDispatcher.options == null || entityRenderDispatcher.options.getCameraType().isFirstPerson()) && player == mc.player) {
            double fovScale = 960.0D / entityRenderDispatcher.options.fov().get();
            Vec3 near = entityRenderDispatcher.camera.getNearPlane().getPointOnPlane(side * 0.525F, -0.1F);
            near = near.scale(fovScale).yRot(swing * 0.5F).xRot(-swing * 0.7F);
            handX = Mth.lerp(partialTicks, player.xo, player.getX()) + near.x;
            handY = Mth.lerp(partialTicks, player.yo, player.getY()) + near.y + player.getEyeHeight();
            handZ = Mth.lerp(partialTicks, player.zo, player.getZ()) + near.z;
        } else {
            handX = Mth.lerp(partialTicks, player.xo, player.getX()) - cos * sideOffset - sin * 0.8D;
            handY = player.yo + player.getEyeHeight() + (player.getY() - player.yo) * partialTicks - 0.45D + (player.isCrouching() ? -0.1875D : 0.0D);
            handZ = Mth.lerp(partialTicks, player.zo, player.getZ()) - sin * sideOffset + cos * 0.8D;
        }
        double hookX = Mth.lerp(partialTicks, hook.xo, hook.getX());
        double hookY = Mth.lerp(partialTicks, hook.yo, hook.getY());
        double hookZ = Mth.lerp(partialTicks, hook.zo, hook.getZ());
        float dx = (float) (handX - hookX);
        float dy = (float) (handY - hookY);
        float dz = (float) (handZ - hookZ);

        boolean taut = hook.getState() == GrappleHook.HookState.HOOKED_BLOCK || hook.getState() == GrappleHook.HookState.HOOKED_ENTITY;
        VertexConsumer consumer = buffer.getBuffer(RenderType.lineStrip());
        PoseStack.Pose pose = stack.last();
        for (int i = 0; i <= SEGMENTS; ++i) {
            float t = i / (float) SEGMENTS;
            float nx = dx;
            float ny = dy;
            float nz = dz;
            float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 0) {
                nx /= len;
                ny /= len;
                nz /= len;
            }
            boolean red = taut && (i & 1) == 0;
            consumer.vertex(pose.pose(), dx * t, dy * t, dz * t)
                    .color(red ? 200 : 58, red ? 24 : 58, red ? 32 : 68, 255)
                    .normal(pose.normal(), nx, ny, nz)
                    .endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(GrappleHook hook) {

        return InventoryMenu.BLOCK_ATLAS;
    }

}
