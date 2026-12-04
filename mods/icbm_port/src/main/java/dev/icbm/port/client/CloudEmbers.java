package dev.icbm.port.client;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;

/** Small incandescent flecks carried up the outside of the column during its hot phase. */
final class CloudEmbers {
  private static final int COUNT = 30;
  private static final int[] X = {1, 0, -1, 0, 1};
  private static final int[] Z = {0, 1, 0, -1, 0};

  private CloudEmbers() {}

  record Spark(int id, double x, double y, double z, double leanX, double leanZ,
               double radius, double length, double light) {}

  static void render(WorldRenderContext context, Vec3d center, MushroomCloud cloud, int age) {
    double time = age + context.tickDelta();
    if (!(time > 3 && time < 150)) return;
    int stride = switch (MinecraftClient.getInstance().options.getParticles().getValue()) {
      case ALL -> 1;
      case DECREASED -> 2;
      case MINIMAL -> 0;
    };
    if (stride == 0) return;
    Vec3d origin = center.subtract(context.camera().getPos());
    Vec3d towardEye = origin.normalize().multiply(-1);
    Matrix4f pose = context.matrixStack().peek().getPositionMatrix();
    VertexConsumer vertices = context.consumers().getBuffer(Glow.LAYER);
    sample(cloud, time, stride, spark -> {
      // The translucent volume has no depth writes. Fade flecks behind its dense central column.
      double facing = (spark.x * towardEye.x + spark.z * towardEye.z)
          / Math.max(.01, Math.hypot(spark.x, spark.z));
      double light = spark.light * smooth((facing + .48) / .66);
      if (light < .01) return;
      Vec3d at = origin.add(spark.x, spark.y, spark.z);
      fleck(vertices, pose, at, spark, spark.radius * 3, light * .11);
      fleck(vertices, pose, at, spark, spark.radius, light);
    });
  }

  // Each trail follows the tangent of its own rising spiral. All settings use the same paths
  // at the same fractional tick, including after pausing or changing the particle setting.
  static void sample(MushroomCloud cloud, double age, int stride, Consumer<Spark> out) {
    if (stride <= 0 || !(age > 3 && age < 150)) return;
    Random random = new Random(Float.floatToIntBits(cloud.seed));
    double drift = MushroomCloud.drift(age);
    double scale = cloud.scale;
    for (int i = 0; i < COUNT; i++) {
      double birth = 3 + 3 * i + 2 * random.nextDouble();
      double span = 32 + 24 * random.nextDouble();
      double phase = 2 * Math.PI * random.nextDouble();
      double spin = 1.6 * random.nextDouble() - .8;
      double reach = .23 + .35 * random.nextDouble();
      double rise = .75 + .90 * random.nextDouble();
      double size = .65 + .65 * random.nextDouble();
      double t = (age - birth) / span;
      if (i % stride != 0 || t <= 0 || t >= 1) continue;

      double turn = phase + spin * t + .09 * Math.sin(phase + 7 * t);
      double angular = spin + .63 * Math.cos(phase + 7 * t);
      double radial = reach * 2 * Math.exp(-2 * t);
      double r = .19 + reach * (1 - Math.exp(-2 * t));
      double x = Math.cos(turn), z = Math.sin(turn);
      double upward = rise * (1.15 - .30 * t);
      double light = smooth(t * 8) * smooth((1 - t) * 2.1)
          * (.86 + .12 * Math.sin(phase + (age - birth) * .72));
      out.accept(new Spark(i, scale * (r * x + drift * cloud.windX),
          scale * (.06 + rise * t * (1.15 - .15 * t)), scale * (r * z + drift * cloud.windZ),
          (radial * x - r * angular * z) / upward, (radial * z + r * angular * x) / upward,
          scale * size * .0055, scale * size * (.044 - .018 * t), light));
    }
  }

  private static double smooth(double t) {
    t = Math.max(0, Math.min(1, t));
    return t * t * (3 - 2 * t);
  }

  // Each quad joins two triangles along a waist edge. Four edges close the solid around
  // a pale hot tip and an orange tail, with no dependence on the camera's orientation.
  private static void fleck(VertexConsumer out, Matrix4f pose, Vec3d at, Spark s,
                            double radius, double light) {
    double head = .25 * s.length, tail = -.75 * s.length;
    for (int i = 0; i < 4; i++) {
      vertex(out, pose, at, X[i] * radius, 0, Z[i] * radius, 0xff941f, light * .84);
      vertex(out, pose, at, s.leanX * head, head, s.leanZ * head, 0xfff4ab, light);
      vertex(out, pose, at, X[i + 1] * radius, 0, Z[i + 1] * radius, 0xff941f, light * .84);
      vertex(out, pose, at, s.leanX * tail, tail, s.leanZ * tail, 0xd22e07, 0);
    }
  }

  private static void vertex(VertexConsumer out, Matrix4f pose, Vec3d at,
                             double x, double y, double z, int tint, double alpha) {
    out.vertex(pose, (float) (at.x + x), (float) (at.y + y), (float) (at.z + z))
        .color(tint >> 16, tint >> 8 & 255, tint & 255, (int) (alpha * 255)).next();
  }

  // Vanilla's additive lightning shader gives hot colors even at night. Test against terrain
  // and leave the depth buffer intact for the other transparent passes.
  private static final class Glow extends RenderLayer {
    static final RenderLayer LAYER = new Glow(List.of(LIGHTNING_SHADER, LIGHTNING_TRANSPARENCY,
        LEQUAL_DEPTH_TEST, ENABLE_CULLING, COLOR_MASK));

    private Glow(List<RenderPhase> phases) {
      super("icbm_port_embers", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS,
          16384, false, false, () -> phases.forEach(RenderPhase::startDrawing),
          () -> phases.forEach(RenderPhase::endDrawing));
    }
  }
}
