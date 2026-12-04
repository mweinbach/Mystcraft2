package dev.icbm.port.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.icbm.port.IcbmPort;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Shader;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL30;

/** Ray march the interior of a world-aligned mesh, stopping at opaque terrain and entities. */
final class MushroomCloudRenderer {
  private static final Identifier NOISE = IcbmPort.id("textures/effect/cloud_noise.png");
  private static final BufferBuilder BOX = new BufferBuilder(256);
  private static Shader shader;
  private static Framebuffer snapshot;
  private static boolean copied;
  private static int idleTicks;

  private MushroomCloudRenderer() {}

  static void register() {
    CoreShaderRegistrationCallback.EVENT.register(context ->
        context.register(IcbmPort.id("cloud"), VertexFormats.POSITION, loaded -> shader = loaded));
    BlastSceneRenderer.register();
    WorldRenderEvents.START.register(context -> {
      copied = false;
      BlastSceneRenderer.begin();
    });
    ClientTickEvents.END_CLIENT_TICK.register(client -> {
      if (snapshot != null && ++idleTicks > 40) releaseSnapshot();
    });
    ClientLifecycleEvents.CLIENT_STOPPING.register(client -> releaseSnapshot());
  }

  private static void releaseSnapshot() {
    if (snapshot != null) snapshot.delete();
    snapshot = null;
    copied = false;
  }

  // Reading the depth attachment while drawing to the same framebuffer is undefined in GL.
  // Make a single snapshot for all active plumes and release it when the effect is idle.
  private static void ensureSnapshot(Framebuffer main) {
    idleTicks = 0;
    if (snapshot == null || snapshot.textureWidth != main.textureWidth
        || snapshot.textureHeight != main.textureHeight) {
      releaseSnapshot();
      snapshot = new SimpleFramebuffer(main.textureWidth, main.textureHeight, true, MinecraftClient.IS_SYSTEM_MAC);
    }
  }

  private static int sceneDepth(Framebuffer main) {
    ensureSnapshot(main);
    if (!copied) {
      snapshot.copyDepthFrom(main);
      main.beginWrite(false);
      copied = true;
    }
    return snapshot.getDepthAttachment();
  }

  // Once translucent geometry has finished, reuse the same storage for the
  // final scene. The screen pass can safely sample both color and depth.
  static Framebuffer copyScene(Framebuffer main) {
    ensureSnapshot(main);
    int w = main.textureWidth, h = main.textureHeight;
    GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
    GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, snapshot.fbo);
    GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h,
        GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
    main.beginWrite(false);
    return snapshot;
  }

  static void render(WorldRenderContext context, Vec3d center, MushroomCloud cloud, int age) {
    float time = age + context.tickDelta();
    if (time < 0 || time >= MushroomCloud.LIFETIME) return;
    MushroomCloud.Frame frame = cloud.frame(time);
    MushroomCloud.Bounds box = frame.bounds();
    BlastSceneRenderer.observe(context, center, cloud, frame, time);
    float scale = cloud.scale;
    Box worldBox = new Box(center.x + scale * box.minX(), center.y + scale * box.minY(),
        center.z + scale * box.minZ(), center.x + scale * box.maxX(),
        center.y + scale * box.maxY(), center.z + scale * box.maxZ());
    if (context.frustum() == null || context.frustum().isVisible(worldBox)) {
      if (shader != null) drawVolume(context, center, cloud, frame, time);
      CloudEmbers.render(context, center, cloud, age);
    }
    // The wave travels outside the plume, including directly past a viewer looking away.
    ShockwaveRenderer.render(context, center, cloud.wave, age);
  }

  private static void drawVolume(WorldRenderContext context, Vec3d center, MushroomCloud cloud,
                                 MushroomCloud.Frame frame, float age) {
    MinecraftClient client = MinecraftClient.getInstance();
    Framebuffer main = client.getFramebuffer();
    Vec3d eye = context.camera().getPos().subtract(center).multiply(1.0 / cloud.scale);
    MushroomCloud.Bounds box = frame.bounds();
    Matrix4f view = RenderSystem.getModelViewMatrix().copy();
    view.multiply(context.matrixStack().peek().getPositionMatrix());
    double sun = Math.cos(context.world().getSkyAngle(context.tickDelta()) * Math.PI * 2);
    float daylight = context.world().getDimension().hasSkyLight()
        ? (float) Math.max(.12, Math.min(1, sun * 1.5 + .25)) : .35f;
    int steps = switch (client.options.getParticles().getValue()) {
      case ALL -> 80;
      case DECREASED -> 56;
      case MINIMAL -> 36;
    };

    shader.addSampler("SceneDepth", sceneDepth(main));
    shader.addSampler("Noise", client.getTextureManager().getTexture(NOISE));
    shader.getUniformOrDefault("ModelViewMat").set(view);
    shader.getUniformOrDefault("ProjMat").set(RenderSystem.getProjectionMatrix());
    shader.getUniformOrDefault("Eye").set((float) eye.x, (float) eye.y, (float) eye.z);
    shader.getUniformOrDefault("Scale").set(cloud.scale);
    shader.getUniformOrDefault("Shape").set(frame.width(), frame.height(), frame.drift());
    shader.getUniformOrDefault("Age").set(age);
    shader.getUniformOrDefault("Daylight").set(daylight);
    shader.getUniformOrDefault("Wind").set(cloud.windX, cloud.windZ);
    shader.getUniformOrDefault("Seed").set(cloud.seed);
    shader.getUniformOrDefault("BoundsMin").set(box.minX(), box.minY(), box.minZ());
    shader.getUniformOrDefault("BoundsMax").set(box.maxX(), box.maxY(), box.maxZ());
    shader.getUniformOrDefault("Viewport").set((float) main.textureWidth, (float) main.textureHeight);
    shader.getUniformOrDefault("Steps").set(steps);

    BOX.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
    for (int corner : MushroomCloud.FACES) {
      BOX.vertex((corner & 1) == 0 ? box.minX() : box.maxX(),
          (corner & 2) == 0 ? box.minY() : box.maxY(),
          (corner & 4) == 0 ? box.minZ() : box.maxZ()).next();
    }
    RenderSystem.enableCull();
    RenderSystem.enableBlend();
    RenderSystem.defaultBlendFunc();
    RenderSystem.disableDepthTest();
    RenderSystem.depthMask(false);
    try {
      shader.bind();
      BufferRenderer.drawWithoutShader(BOX.end());
    } finally {
      shader.unbind();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
    }
  }
}
