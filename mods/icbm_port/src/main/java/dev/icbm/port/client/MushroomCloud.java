package dev.icbm.port.client;

import java.util.Random;

/** Stable world-space coordinates for one plume. The shader evaluates its interior at render time. */
final class MushroomCloud {
  static final int LIFETIME = 640;

  // Inward winding draws only the exit face of each ray, even from inside the volume.
  // Corner bits select the high X, Y and Z bounds respectively.
  static final int[] FACES = {
      0, 2, 6, 4,  1, 5, 7, 3,
      0, 4, 5, 1,  2, 3, 7, 6,
      0, 1, 3, 2,  4, 6, 7, 5
  };

  final float scale;
  final float windX;
  final float windZ;
  final float seed;
  final Shockwave wave;
  final BlastView view = new BlastView();

  MushroomCloud(double radius, long seed) {
    scale = (float) Math.max(9, Math.min(80, radius));
    Random random = new Random(seed);
    double wind = random.nextDouble() * Math.PI * 2;
    windX = (float) Math.cos(wind);
    windZ = (float) Math.sin(wind);
    this.seed = random.nextFloat();
    wave = new Shockwave(seed);
  }

  // Fit the proxy to the growing field. This avoids marching a full late-stage box through
  // the tiny initial flash and gives the drifting crown room to break up at the end.
  record Bounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {}

  record Frame(float width, float height, float drift, Bounds bounds) {}

  static float drift(double age) {
    double tail = Math.max(0, age - 180);
    return (float) (.00145 * age * (1 - Math.exp(-age / 67)) + .001 * tail * tail / (tail + 155));
  }

  Frame frame(float age) {
    // Once the crown cools, it expands more slowly while the wind keeps carrying it.
    // The quadratic onset keeps both position and speed continuous at the transition.
    float tail = Math.max(0, age - 165);
    float growth = age - .46f * tail * tail / (tail + 86);
    float open = (float) (1 - Math.exp(-age / 4));
    float width = .10f + .31f * open + .91f * (float) (1 - Math.exp(-growth / 43)) + .00085f * growth;
    float height = .04f + .18f * open + 2.25f * (float) (1 - Math.exp(-growth / 67)) + .00075f * growth;
    float drift = drift(age);
    // The upper wisps can travel 30% farther downwind than the middle of the cap.
    float x = 1.30f * drift * windX, z = 1.30f * drift * windZ;
    float r = 1.82f * width;
    Bounds bounds = new Bounds(-r + Math.min(0, x), -.29f * width,
        -r + Math.min(0, z), r + Math.max(0, x),
        height + 1.26f * width, r + Math.max(0, z));
    return new Frame(width, height, drift, bounds);
  }
}
