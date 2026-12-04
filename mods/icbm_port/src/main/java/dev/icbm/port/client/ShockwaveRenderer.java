package dev.icbm.port.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;

/** One sorted vanilla draw. Read terrain depth on both sides, without writing transparent depth. */
final class ShockwaveRenderer {
  private static final Heightmap.Type SURFACE = Heightmap.Type.MOTION_BLOCKING;
  private static RenderLayer layer;

  private ShockwaveRenderer() {}

  static void render(WorldRenderContext context, Vec3d center, Shockwave wave, int age) {
    double time = age + context.tickDelta();
    if (time <= 0 || time >= Shockwave.LIFETIME) return;
    Vec3d origin = center.subtract(context.camera().getPos());
    // Beyond the vanilla fog boundary even the innermost curl is invisible.
    float fogEnd = RenderSystem.getShaderFogEnd();
    if (fogEnd > 0 && Math.abs(origin.length() - Shockwave.radius(time)) > fogEnd + 80) return;
    MinecraftClient client = MinecraftClient.getInstance();
    if (layer == null) layer = new WaveLayer(texture(client));
    int stride = switch (client.options.getParticles().getValue()) {
      case ALL -> 1;
      case DECREASED -> 2;
      case MINIMAL -> 3;
    };
    ClientWorld world = context.world();
    Matrix4f pose = context.matrixStack().peek().getPositionMatrix();
    VertexConsumer vertices = context.consumers().getBuffer(layer);
    double sun = Math.cos(world.getSkyAngle(context.tickDelta()) * Math.PI * 2);
    double light = world.getDimension().hasSkyLight()
        ? .49 + .51 * Math.max(0, Math.min(1, sun * 1.5 + .25)) : .65;
    wave.sample(time, stride, new Shockwave.Eye(-origin.x, -origin.y, -origin.z),
        (x, z) -> ground(world, center.x + x, center.z + z) - center.y,
        (a, b, c, d) -> {
          if (Math.max(Math.max(a.alpha(), b.alpha()), Math.max(c.alpha(), d.alpha())) < 1.0 / 255) return;
          vertex(vertices, pose, origin, light, a);
          vertex(vertices, pose, origin, light, b);
          vertex(vertices, pose, origin, light, c);
          vertex(vertices, pose, origin, light, d);
        });
  }

  private static void vertex(VertexConsumer out, Matrix4f pose, Vec3d origin,
                             double light, Shockwave.Point p) {
    int tint = p.tint();
    out.vertex(pose, (float) (origin.x + p.x()), (float) (origin.y + p.y()),
            (float) (origin.z + p.z()))
        .color((int) ((tint >> 16) * light), (int) (((tint >> 8) & 255) * light),
            (int) ((tint & 255) * light), (int) (255 * p.alpha()))
        .texture((float) p.u(), (float) p.v()).overlay(OverlayTexture.DEFAULT_UV)
        .light(0xf000f0).normal(0, 1, 0).next();
  }

  // Interpolate a sparse grid to smooth block steps. Never request or generate missing chunks.
  private static double ground(ClientWorld world, double x, double z) {
    int ix = (int) Math.floor(x) & ~3, iz = (int) Math.floor(z) & ~3;
    double u = (x - ix) / 4, v = (z - iz) / 4;
    return (1 - v) * ((1 - u) * height(world, ix, iz) + u * height(world, ix + 4, iz))
        + v * ((1 - u) * height(world, ix, iz + 4) + u * height(world, ix + 4, iz + 4));
  }

  private static double height(ClientWorld world, int x, int z) {
    var chunk = world.getChunkManager().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false);
    if (chunk == null || !chunk.hasHeightmap(SURFACE)) return Double.NaN;
    int top = chunk.sampleHeightmap(SURFACE, x & 15, z & 15);
    return top < world.getBottomY() ? Double.NaN : top + 1;
  }

  // Generate one seamless density field for the whole client. The warped octaves give
  // the translucent surfaces fine torn edges even when particle detail is reduced.
  private static Identifier texture(MinecraftClient client) {
    int size = 128;
    NativeImage image = new NativeImage(size, size, false);
    for (int y = 0; y < size; y++) {
      for (int x = 0; x < size; x++) {
        double u = (double) x / size, v = (double) y / size;
        double warp = noise(u, v, 4);
        u += .09 * warp;
        v += .15 * warp + .04 * noise(u, v, 8);
        double mist = .52 * noise(u, v, 8) + .27 * noise(u, v, 16)
            + .14 * noise(u, v, 32) + .07 * noise(u, v, 64);
        double density = Math.max(0, Math.min(1, (mist - .23) * 2.4));
        // Let the thinnest parts fall through vanilla's alpha test, leaving holes in each wisp.
        int alpha = (int) (255 * density * density);
        image.setColor(x, y, alpha << 24 | 0xffffff);
      }
    }
    return client.getTextureManager().registerDynamicTexture(
        "icbm_port_shockwave", new NativeImageBackedTexture(image));
  }

  private static double noise(double x, double y, int period) {
    double u = x * period, v = y * period;
    int i = (int) Math.floor(u), j = (int) Math.floor(v);
    u -= i;
    v -= j;
    u *= u * (3 - 2 * u);
    v *= v * (3 - 2 * v);
    int mask = period - 1;
    return (1 - v) * ((1 - u) * hash(i & mask, j & mask) + u * hash((i + 1) & mask, j & mask))
        + v * ((1 - u) * hash(i & mask, (j + 1) & mask) + u * hash((i + 1) & mask, (j + 1) & mask));
  }

  private static double hash(int x, int y) {
    int value = x * 0x9e3779b9 + y * 0x85ebca6b + 0x165667b1;
    return (Shockwave.mix(value) >>> 8) / 16777215.0;
  }

  private static final class WaveLayer extends RenderLayer {
    WaveLayer(Identifier texture) {
      this(List.of(new Texture(texture, true, false), ENTITY_TRANSLUCENT_EMISSIVE_SHADER,
          TRANSLUCENT_TRANSPARENCY, LEQUAL_DEPTH_TEST, DISABLE_CULLING,
          ENABLE_OVERLAY_COLOR, COLOR_MASK));
    }

    private WaveLayer(List<RenderPhase> phases) {
      super("icbm_port_shockwave", VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,
          VertexFormat.DrawMode.QUADS, 1 << 18, false, true,
          () -> phases.forEach(RenderPhase::startDrawing),
          () -> phases.forEach(RenderPhase::endDrawing));
    }
  }
}
