package dev.icbm.port.client;

import java.util.function.DoubleSupplier;
import net.minecraft.util.math.Vec3d;

/** Game-time envelopes for one observer. The brief imprint stays where it first appeared
 * in the player's view, even if they turn. All distances are Minecraft blocks. */
final class BlastView {
  static final float LIGHT_END = 150;
  static final float WAKE_END = 38;

  record Light(float flash, float fire, float exposure, float imprint,
               float x, float y, float size) {
    float strength() {
      return Math.max(flash + .35f * fire, Math.max(exposure, imprint));
    }
  }

  record Air(float radius, float passage, float ripple, float pressure, float dust) {
    float strength() {
      return Math.max(ripple, Math.max(pressure, dust));
    }
  }

  private float peak, peakAge, x, y, size;
  private float lastAge = -1;
  private Vec3d lastEye;
  private int visibilityTick;
  private float visibility;

  // Block visibility changes at tick speed. Avoid walking the same long rays
  // at display refresh rate, but resample if the eye moves past nearby cover.
  float visibility(float age, Vec3d eye, DoubleSupplier sample) {
    if (lastEye == null || (int) age != visibilityTick || lastEye.squaredDistanceTo(eye) > .0625) {
      visibility = (float) sample.getAsDouble();
      visibilityTick = (int) age;
      lastEye = eye;
    }
    return visibility;
  }

  void clear() {
    lastEye = null;
    peak = 0;
    lastAge = -1;
  }

  // The opening is one smoothly rising pulse. The warm light lasts longer than
  // the initial glare. The slow recovery is only earned by seeing that pulse.
  Light light(float age, double distance, float visible, float screenX, float screenY,
              float screenRadius, boolean inFront) {
    if (age < lastAge) clear();
    lastAge = age;
    float gain = falloff(distance);
    float rise = smooth(0, 2.5f, age);
    float flash = gain * rise * (1 - smooth(3, 23, age));
    float fire = gain * rise * (1 - smooth(15, LIGHT_END, age));
    float extent = Math.min(.32f, Math.max(.035f, screenRadius));
    float edge = Math.max(Math.abs(screenX - .5f), Math.abs(screenY - .5f));
    float seen = inFront ? visible * (1 - smooth(.39f, .52f + extent, edge)) : 0;
    float imprint = flash * seen;
    if (imprint > peak) {
      peak = imprint;
      peakAge = age;
      x = screenX;
      y = screenY;
      size = extent;
    }
    float elapsed = age - peakAge;
    float adaptation = peak * smooth(1, 11, elapsed) * (1 - smooth(12, 75, elapsed));
    float ghost = peak * smooth(4, 14, elapsed) * (1 - smooth(14, 46, elapsed));
    return new Light(flash * visible, fire * visible, adaptation, ghost, x, y, size);
  }

  static Air air(float age, double distance, float ground) {
    float t = (float) (age - distance / Shockwave.SPEED);
    float gain = distance <= Shockwave.RANGE ? falloff(distance) : 0;
    float rim = gain * smooth(1, 7, age) * (1 - smooth(-2, 2, t));
    float push = gain * smooth(0, 1.3f, t) * (1 - smooth(1.3f, 9, t));
    float dust = gain * ground * smooth(0, 3, t) * (1 - smooth(4, WAKE_END, t));
    return new Air((float) Shockwave.radius(age), t, rim, push, dust);
  }

  private static float falloff(double distance) {
    double d = distance / 205;
    return (float) (1 / (1 + d * d));
  }

  static float smooth(float start, float end, float value) {
    float t = Math.min(1, Math.max(0, (value - start) / (end - start)));
    return t * t * (3 - 2 * t);
  }
}
