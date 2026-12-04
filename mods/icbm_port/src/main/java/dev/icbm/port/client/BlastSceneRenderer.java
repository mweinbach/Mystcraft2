package dev.icbm.port.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.icbm.port.IcbmPort;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Shader;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vector4f;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;

/** One world-only composite before the hand and HUD. Multiple events share a single
 * exposure and pressure response so overlapping flashes cannot add up to a whiteout. */
final class BlastSceneRenderer {
  private static final boolean FLASH = Boolean.parseBoolean(System.getProperty("icbm_port.flash", "true"));
  private static final BufferBuilder SCREEN = new BufferBuilder(128);
  private static Shader shader;
  private static Matrix4f clip;
  private static BlastView.Light light;
  private static BlastView.Air air;
  private static Vec3d source, origin;
  private static float sourceSize;

  private BlastSceneRenderer() {}

  static void register() {
    CoreShaderRegistrationCallback.EVENT.register(context ->
        context.register(IcbmPort.id("blast_scene"), VertexFormats.POSITION, loaded -> shader = loaded));
    WorldRenderEvents.LAST.register(BlastSceneRenderer::draw);
  }

  static void begin() {
    clip = null;
    light = null;
    air = null;
  }

  private static float intensity() {
    return MinecraftClient.getInstance().options.getDistortionEffectScale().getValue().floatValue();
  }

  static void observe(WorldRenderContext context, Vec3d center, MushroomCloud cloud,
                      MushroomCloud.Frame frame, float age) {
    if (shader == null || intensity() <= 0) {
      cloud.view.clear();
      return;
    }
    if (age >= Math.max(BlastView.LIGHT_END, Shockwave.LIFETIME + BlastView.WAKE_END)) return;
    Vec3d eye = context.camera().getPos();
    Vec3d relative = center.subtract(eye);
    double distance = relative.length();
    if (clip == null) {
      // Capture the exact transform used to render the cloud, including view bob and shake.
      clip = RenderSystem.getProjectionMatrix().copy();
      clip.multiply(RenderSystem.getModelViewMatrix());
      clip.multiply(context.matrixStack().peek().getPositionMatrix());
    }
    if (FLASH && age < BlastView.LIGHT_END) {
      Vec3d fire = relative.add(0, frame.height() * cloud.scale, 0);
      float size = .96f * frame.width() * cloud.scale;
      float visible = cloud.view.visibility(age, eye, () -> visibility(context, eye, fire, size));
      Vector4f point = project(fire);
      boolean inFront = point.getW() > .01f;
      float x = 0, y = 0, radius = 0;
      if (inFront) {
        x = .5f + .5f * point.getX() / point.getW();
        y = .5f + .5f * point.getY() / point.getW();
        Vec3d up = new Vec3d(context.camera().getVerticalPlane());
        Vector4f top = project(fire.add(up.multiply(size)));
        if (top.getW() > .01f) radius = Math.abs(.5f + .5f * top.getY() / top.getW() - y);
      }
      BlastView.Light candidate = cloud.view.light(age, distance, visible, x, y, radius, inFront);
      if (candidate.strength() > (light == null ? 0 : light.strength())) {
        light = candidate;
        source = fire;
        sourceSize = size;
      }
    }
    float ground = 0;
    if (Math.abs(age - distance / Shockwave.SPEED) < BlastView.WAKE_END) {
      BlockPos at = new BlockPos(eye);
      int surface = context.world().getTopY(Heightmap.Type.MOTION_BLOCKING, at.getX(), at.getZ());
      ground = (1 - BlastView.smooth(16, 80, (float) (eye.y - surface)))
          * BlastView.smooth(-9, -1, (float) (eye.y - surface));
    }
    BlastView.Air candidate = BlastView.air(age, distance, ground);
    if (candidate.strength() > (air == null ? 0 : air.strength())) {
      air = candidate;
      origin = relative;
    }
  }

  private static Vector4f project(Vec3d p) {
    Vector4f v = new Vector4f((float) p.x, (float) p.y, (float) p.z, 1);
    v.transform(clip);
    return v;
  }

  // Sample across the near side of the luminous volume. A ridge can hide part of
  // the light. The test also works when the source is off screen or behind the player.
  private static float visibility(WorldRenderContext context, Vec3d eye, Vec3d fire, float size) {
    if (fire.lengthSquared() < size * size * .36) return 1;
    Vec3d axis = fire.normalize();
    Vec3d right = axis.crossProduct(Math.abs(axis.y) > .98 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
    Vec3d up = right.crossProduct(axis);
    Vec3d front = eye.add(fire).subtract(axis.multiply(size * .57));
    int clear = unobstructed(context, eye, front) ? 2 : 0;
    for (int i = 0; i < 8; i++) {
      double angle = i * Math.PI / 4;
      Vec3d sample = front.add(right.multiply(size * .58 * Math.cos(angle)))
          .add(up.multiply(size * .58 * Math.sin(angle)));
      if (unobstructed(context, eye, sample)) clear++;
    }
    return clear / 10f;
  }

  private static boolean unobstructed(WorldRenderContext context, Vec3d eye, Vec3d target) {
    return context.world().raycast(new RaycastContext(eye, target, RaycastContext.ShapeType.VISUAL,
        RaycastContext.FluidHandling.NONE, context.camera().getFocusedEntity())).getType() == HitResult.Type.MISS;
  }

  private static void draw(WorldRenderContext context) {
    if (light == null && air == null) return;
    Matrix4f inverse = clip.copy();
    if (!inverse.invert()) return;
    Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
    Framebuffer scene = MushroomCloudRenderer.copyScene(main);
    double sun = Math.cos(context.world().getSkyAngle(context.tickDelta()) * Math.PI * 2);
    float day = context.world().getDimension().hasSkyLight()
        ? (float) Math.max(.12, Math.min(1, sun * 1.5 + .25)) : .35f;
    shader.addSampler("Scene", scene.getColorAttachment());
    shader.addSampler("Depth", scene.getDepthAttachment());
    shader.getUniformOrDefault("InverseClip").set(inverse);
    shader.getUniformOrDefault("Clip").set(clip);
    shader.getUniformOrDefault("Viewport").set((float) main.textureWidth, (float) main.textureHeight);
    shader.getUniformOrDefault("Intensity").set(intensity());
    shader.getUniformOrDefault("Daylight").set(day);
    var lamp = shader.getUniformOrDefault("Lamp");
    var response = shader.getUniformOrDefault("Response");
    var imprint = shader.getUniformOrDefault("Imprint");
    if (light != null) {
      lamp.set((float) source.x, (float) source.y, (float) source.z, sourceSize);
      response.set(light.flash(), light.fire(), light.exposure(), light.imprint());
      imprint.set(light.x(), light.y(), light.size());
    } else {
      lamp.set(0f, 0f, 0f, 1f);
      response.set(0f, 0f, 0f, 0f);
      imprint.set(0f, 0f, 0f);
    }
    var wave = shader.getUniformOrDefault("Wave");
    var wake = shader.getUniformOrDefault("Wake");
    if (air != null) {
      wave.set((float) origin.x, (float) origin.y, (float) origin.z, air.radius());
      wake.set(air.passage(), air.ripple(), air.pressure(), air.dust());
    } else {
      wave.set(0f, 0f, 0f, 0f);
      wake.set(0f, 0f, 0f, 0f);
    }

    SCREEN.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION);
    SCREEN.vertex(-1, -1, 0).next();
    SCREEN.vertex(3, -1, 0).next();
    SCREEN.vertex(-1, 3, 0).next();
    RenderSystem.disableBlend();
    RenderSystem.disableDepthTest();
    RenderSystem.depthMask(false);
    try {
      shader.bind();
      BufferRenderer.drawWithoutShader(SCREEN.end());
    } finally {
      shader.unbind();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
    }
  }
}
