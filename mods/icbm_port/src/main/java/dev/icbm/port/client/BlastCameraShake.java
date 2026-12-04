package dev.icbm.port.client;

/** One rendered frame. Sampling fractional game time keeps a still or paused view stable. */
public final class BlastCameraShake {
  public record Angles(float pitch, float yaw, float roll) {
    public static final Angles STILL = new Angles(0, 0, 0);
  }

  static final double DURATION = 26;
  static final double MAX_DEGREES = 3.5;

  private double pitch;
  private double yaw;
  private double roll;

  /** Add a passing wave at the camera's current distance, in blocks. */
  public void add(double distance, double age) {
    if (!(distance >= 0 && distance <= Shockwave.RANGE)) return;
    double t = age - distance / Shockwave.SPEED;
    if (!(t > 0 && t < DURATION)) return;

    // A short vertical kick, a slower sideways rock and a small settling tremor. Ease both
    // endpoints to zero so crossing the wave between frames never starts with a jump.
    double strength = (1 - .98 * distance / Shockwave.RANGE)
        * ease(t / 1.35) * Math.exp(-t / 8) * ease((DURATION - t) / 8);
    pitch += strength * (2.85 * Math.sin(1.13 * t) + .42 * Math.sin(2.31 * t));
    yaw += strength * (.95 * Math.sin(.79 * t) - .33 * Math.sin(1.91 * t));
    roll += strength * (1.6 * Math.sin(.61 * t) + .24 * Math.sin(1.67 * t));
  }

  /** Limit the combined rotation smoothly, then apply the player's motion preference. */
  public Angles angles(double scale) {
    double squared = pitch * pitch + yaw * yaw + roll * roll;
    if (!(scale > 0) || squared == 0) return Angles.STILL;
    double factor = Math.min(1, scale) / Math.sqrt(1 + squared / (MAX_DEGREES * MAX_DEGREES));
    return new Angles((float) (pitch * factor), (float) (yaw * factor), (float) (roll * factor));
  }

  private static double ease(double t) {
    t = Math.min(1, t);
    return t * t * (3 - 2 * t);
  }
}
