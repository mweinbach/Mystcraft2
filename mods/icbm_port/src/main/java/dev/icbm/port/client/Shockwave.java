package dev.icbm.port.client;

/** World-space surfaces sampled in blocks and fractional game ticks. No simulation state. */
final class Shockwave {
  static final int SPEED = 2;
  static final int RANGE = 320;
  private static final int END = RANGE / SPEED;
  static final int LIFETIME = END + 12;
  private static final double TAU = 2 * Math.PI;

  interface Terrain {
    /** Surface height relative to the effect, or NaN outside loaded terrain. */
    double height(double x, double z);
  }

  interface Mesh {
    void quad(Point a, Point b, Point c, Point d);
  }

  record Point(double x, double y, double z, double u, double v, int tint, double alpha) {}

  /** Camera position relative to the origin, used for shading and local detail. */
  record Eye(double x, double y, double z) {
    double distance() {
      return Math.sqrt(x * x + y * y + z * z);
    }

    double grazing(double px, double py, double pz, double radius) {
      double dx = x - px, dy = y - py, dz = z - pz;
      double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (distance < .001) return 0;
      double cosine = Math.abs(px * dx + py * dy + pz * dz) / (radius * distance);
      return smooth((.34 - cosine) / .31);
    }
  }

  private final double phase;
  private final int salt;

  Shockwave(long seed) {
    var random = new java.util.Random(seed);
    phase = random.nextDouble() * TAU;
    salt = random.nextInt();
  }

  static double radius(double age) {
    return Math.max(0, Math.min(RANGE, age * SPEED));
  }

  private static double smooth(double x) {
    double t = Math.max(0, Math.min(1, x));
    return t * t * (3 - 2 * t);
  }

  void sample(double age, int stride, Eye eye, Terrain terrain, Mesh mesh) {
    if (!(age > 0 && age < LIFETIME)) return;
    double radius = radius(age);
    double start = smooth(age / 4);
    double front = start * smooth((END + 4 - age) / 6);
    double wake = start * smooth((LIFETIME - age) / 12);
    double passed = age - eye.distance() / SPEED;
    int detail = Math.max(1, Math.min(3, stride));
    // Preserve the crossing time even on minimal particles. Wide shell facets
    // would cut inside the sphere and reach an elevated camera several ticks late.
    if (front > 0 && passed < 4) {
      shell(radius, age, front * smooth((4 - passed) / 5),
          80 - 8 * detail, 36 - 4 * detail, eye, mesh);
    }
    if (front > 0) rim(radius, age, front, 144 / detail, eye, terrain, mesh);
    if (detail < 3) trailingDust(radius, age, wake, 144 / detail, eye, terrain, mesh);
    grit(age, detail, eye, mesh);
  }

  // A faint two-sided skin passes elevated observers at their full 3D distance.
  // Project the texture in world space so neither pole has a pinched UV seam.
  private void shell(double r, double age, double fade, int sides, int bands, Eye eye, Mesh mesh) {
    // Looking along the skin catches a deeper band of vapor. Dissolve that highlight
    // before the camera enters it so the pass leaves only the thin, mottled haze.
    double outside = smooth((eye.distance() - r) / (4 + .045 * r));
    // Keep several distinct wisps even while the front is only a few blocks wide.
    double frequency = Math.max(1, 45 / r);
    Point[] previous = new Point[sides + 1];
    Point[] current = new Point[sides + 1];
    for (int row = 0; row <= bands; row++) {
      double latitude = Math.PI * ((double) row / bands - .5);
      double horizontal = Math.cos(latitude);
      double y = r * Math.sin(latitude);
      for (int i = 0; i < sides; i++) {
        double angle = TAU * i / sides;
        double x = r * horizontal * Math.cos(angle);
        double z = r * horizontal * Math.sin(angle);
        // Condensation gathers in long, broken streaks. Advect their edges at
        // different rates and leave clear air between them, even at the limb.
        double curl = Math.sin(phase + frequency * (.084 * y + .037 * x - .055 * z) + .09 * age);
        double drift = Math.sin(frequency * (.061 * x + .043 * z) + 1.8 * curl - .11 * age);
        double streak = Math.sin(frequency * (.17 * y - .045 * z) + 2 * drift + phase + .16 * age);
        double vapor = smooth((.275 + .19 * curl + .23 * drift + .17 * streak) / .46);
        double rim = outside * eye.grazing(x, y, z, r);
        double opacity = fade * vapor * (.045 + .87 * rim);
        int tint = (224 + (int) (31 * rim)) << 16 | (233 + (int) (20 * rim)) << 8 | 237;
        current[i] = new Point(x, y, z, (x + .45 * z) / 39 + phase + .08 * curl,
            (y + .35 * z) / 10 - age * .037 + .12 * drift, tint, opacity);
      }
      current[sides] = current[0];
      if (row > 0) {
        for (int i = 0; i < sides; i++) {
          mesh.quad(previous[i], previous[i + 1], current[i + 1], current[i]);
        }
      }
      Point[] swap = previous;
      previous = current;
      current = swap;
    }
  }

  // Cross-sections run up the near face and curl back over the crest. Both edges
  // taper to zero alpha. Warmer, slower curls spread out behind the pale front.
  private record Knot(double back, double height, int tint, double alpha) {}

  private static final Knot[] VAPOR = {
      new Knot(.25, -.30, 0x999e9f, 0),
      new Knot(.06, .09, 0xc0c6c6, .45),
      new Knot(0, .41, 0xf8f9f1, .82),
      new Knot(.15, .76, 0xfffdf3, .72),
      new Knot(.52, .97, 0xe5e7e1, .37),
      new Knot(1, 1.04, 0xd8dedd, 0)
  };
  private static final Knot[] DUST = {
      new Knot(.05, -.35, 0x725f50, 0),
      new Knot(0, .06, 0x91775e, .82),
      new Knot(.15, .40, 0xbba080, .79),
      new Knot(.48, .80, 0xd2bca0, .54),
      new Knot(1, 1, 0xd6c9b4, 0)
  };
  private static final Knot[] EDDY = {
      new Knot(.08, -.35, 0x766450, 0),
      new Knot(0, .12, 0x9c8468, .57),
      new Knot(.24, .63, 0xc0a88c, .44),
      new Knot(.64, .90, 0xd5c5af, .19),
      new Knot(1, .57, 0xded1bd, 0)
  };

  private void rim(double r, double age, double fade, int sides, Eye eye, Terrain terrain, Mesh mesh) {
    double growth = 1 - Math.exp(-r / 45);
    Point[] previous = new Point[VAPOR.length + DUST.length];
    Point[] current = new Point[previous.length];
    double previousHeight = Double.NaN;
    for (int i = 0; i <= sides; i++) {
      double angle = TAU * (i % sides) / sides;
      double dx = Math.cos(angle), dz = Math.sin(angle);
      double ground = terrain.height(dx * r, dz * r);
      if (Math.abs(ground) < r) {
        // Project back onto the sphere on slopes and check the surface there.
        double reach = Math.sqrt(r * r - ground * ground);
        if (r - reach > 1) ground = terrain.height(dx * reach, dz * reach);
      }
      if (!(Math.abs(ground) < r)) {
        previousHeight = Double.NaN;
        continue;
      }
      double reach = Math.sqrt(r * r - ground * ground);
      double swell = .5 + .29 * Math.sin(7 * angle + phase + age * .075)
          + .14 * Math.sin(19 * angle - phase - age * .11)
          + .07 * Math.sin(31 * angle + age * .16);
      double wake = .5 + .28 * Math.cos(11 * angle - phase - age * .08)
          + .22 * Math.sin(23 * angle + phase + age * .12);
      double height = (2.5 + 14 * growth) * (.56 + .75 * swell);
      double width = 1 + 8 * growth;
      double opacity = fade * smooth(reach / 6);
      // Integer repeats meet at the seam even when the geometry detail changes.
      double u = 36.0 * i / sides + phase;
      profile(eye, sides, current, 0, VAPOR, dx, dz, ground, reach, width, height,
          u, -.045 * age + .36 * swell, opacity * (.54 + .46 * swell));
      profile(eye, sides, current, VAPOR.length, DUST, dx, dz, ground,
          reach - width * (.20 + .68 * wake), width * (1.35 + wake),
          height * (.48 + .60 * wake), u + .37, -.026 * age + wake,
          opacity * smooth((wake + .04) / .59));
      // Do not bridge cliffs or unloaded chunks with curtains of dust.
      if (Math.abs(ground - previousHeight) < 12) {
        for (int j = 1; j < current.length; j++) {
          if (j != VAPOR.length) {
            mesh.quad(previous[j - 1], current[j - 1], current[j], previous[j]);
          }
        }
      }
      Point[] swap = previous;
      previous = current;
      current = swap;
      previousHeight = ground;
    }
  }

  // Each curl rises off the surface, slips behind the faster front, spreads
  // and thins. Sample the ground under the curl itself as it crosses valleys.
  private void trailingDust(double r, double age, double fade, int sides, Eye eye, Terrain terrain, Mesh mesh) {
    Point[] previous = new Point[EDDY.length], current = new Point[EDDY.length];
    double previousHeight = Double.NaN, previousLife = 0;
    // Once the front reaches its limit, let existing curls coast and rise without
    // feeding new ones or pulling them back towards the center.
    double active = Math.min(age, END), coast = age - active;
    double growth = 1 - Math.exp(-r / 42);
    for (int i = 0; i <= sides; i++) {
      double angle = TAU * (i % sides) / sides;
      double dx = Math.cos(angle), dz = Math.sin(angle);
      double twist = Math.sin(5 * angle + phase + .07 * active);
      double cycle = (9 * angle + phase + .19 * active + twist) / TAU;
      double life = cycle - Math.floor(cycle);
      double lag = growth * (5 + 30 * life + 2 * twist);
      double behind = r - lag * Math.exp(-.025 * coast);
      double ground = terrain.height(dx * behind, dz * behind);
      if (!(Math.abs(ground) < behind)) {
        previousHeight = Double.NaN;
        continue;
      }
      double reach = Math.sqrt(behind * behind - ground * ground);
      double alpha = fade * growth * smooth(life / .22) * smooth((1 - life) / .48);
      double lift = growth * (9 * life * life + 2 * life * twist) + .35 * coast;
      profile(eye, sides, current, 0, EDDY, dx, dz, ground + lift, reach,
          growth * (6 + 14 * life), growth * (5 + 9 * life + 2 * twist),
          23.0 * i / sides + .16 * twist, -1.4 * life + phase - .025 * coast, alpha);
      // The reset between successive curls is a gap, not a connecting sheet.
      if (Math.abs(ground - previousHeight) < 12 && Math.abs(life - previousLife) < .5) {
        for (int j = 1; j < current.length; j++) {
          mesh.quad(previous[j - 1], current[j - 1], current[j], previous[j]);
        }
      }
      Point[] swap = previous;
      previous = current;
      current = swap;
      previousHeight = ground;
      previousLife = life;
    }
  }

  private static void profile(Eye eye, int sides, Point[] out, int start, Knot[] shape,
                              double dx, double dz,
                              double ground, double reach, double width, double height,
                              double u, double roll, double opacity) {
    // Fade the whole cross-section before its broad faces reach the near plane.
    // At close range the fine screen mist and individual grains carry the wake.
    // Allow one extra segment of clearance for the wider low-detail facets.
    double along = Math.max(reach - width, Math.min(reach, eye.x * dx + eye.z * dz));
    double x = eye.x - along * dx, z = eye.z - along * dz;
    double y = eye.y - Math.max(ground - .35 * height, Math.min(ground + 1.04 * height, eye.y));
    double clearance = 6 + TAU * reach / sides;
    opacity *= smooth((Math.sqrt(x * x + y * y + z * z) - clearance) / 15);
    for (int i = 0; i < shape.length; i++) {
      Knot k = shape[i];
      double radius = Math.max(0, reach - k.back * width);
      out[start + i] = new Point(dx * radius, ground + k.height * height, dz * radius,
          u, roll + k.height * .7 + k.back * .24, k.tint, opacity * k.alpha);
    }
  }

  // Scatter in fixed four-block cells. Moving the eye changes which cells are
  // visited, never the position or orientation of a grain shared by two views.
  void grit(double age, int detail, Eye eye, Mesh mesh) {
    double distance = eye.distance();
    double passed = age - distance / SPEED;
    if (detail >= 3 || distance > RANGE || passed <= -1 || passed >= 12) return;
    double fade = smooth((passed + 1) / 2) * smooth((12 - passed) / 5);
    int cx = (int) Math.floor(eye.x / 4);
    int cy = (int) Math.floor(eye.y / 4);
    int cz = (int) Math.floor(eye.z / 4);
    // Nine visible blocks plus the maximum drift fit within five cells.
    for (int i = cx - 5; i <= cx + 5; i++) {
      for (int j = cy - 5; j <= cy + 5; j++) {
        for (int k = cz - 5; k <= cz + 5; k++) {
          int h = mix(salt ^ i * 73856093 ^ j * 19349663 ^ k * 83492791);
          if (detail == 2 && (h & 1) != 0) continue;
          double x = 4 * (i + unit(h)), y = 4 * (j + unit(h << 10)), z = 4 * (k + unit(h << 20));
          double r = Math.sqrt(x * x + y * y + z * z);
          if (r < 1) continue;
          int variation = mix(h);
          double t = age - r / SPEED - 1 - 4.5 * unit(variation);
          if (t <= -2 || t >= 6) continue;
          double dx = x / r, dy = y / r, dz = z / r;
          double spin = TAU * unit(variation << 10) + .83 * t;
          double drift = 1.35 * t;
          x += dx * drift + .35 * Math.cos(spin);
          y += dy * drift + .20 * t - .036 * t * t;
          z += dz * drift + .35 * Math.sin(spin);
          double ex = x - eye.x, ey = y - eye.y, ez = z - eye.z;
          double near = Math.sqrt(ex * ex + ey * ey + ez * ez);
          if (near >= 9 || near <= .35) continue;
          double alpha = fade * smooth((9 - near) / 2) * smooth((near - .35) / .7)
              * smooth((t + 2) / 1.5) * smooth((6 - t) / 2.5);
          if (alpha > .01) grain(mesh, x, y, z, dx, dy, dz, spin, variation, alpha);
        }
      }
    }
  }

  static int mix(int value) {
    value = (value ^ (value >>> 16)) * 0x7feb352d;
    value = (value ^ (value >>> 15)) * 0x846ca68b;
    return value ^ (value >>> 16);
  }

  private static double unit(int bits) {
    return (bits >>> 22) / 1024.0;
  }

  // Tapered, tumbling tetrahedra. The base spins in the plane across the wind.
  // Duplicate the last vertex of each triangle for the shared vanilla quad batch.
  private static void grain(Mesh mesh, double x, double y, double z,
                            double dx, double dy, double dz, double spin, int variation, double alpha) {
    double horizontal = Math.hypot(dx, dz);
    double sx = horizontal > 0 ? -dz / horizontal : 1;
    double sz = horizontal > 0 ? dx / horizontal : 0;
    double size = .018 + .041 * unit(variation << 20);
    double length = size * (3 + 2 * Math.sin(spin));
    double u = unit(variation), v = unit(variation << 10);
    Point tail = new Point(x - dx * length, y - dy * length, z - dz * length,
        u, v, 0x987b5b, alpha * .34);
    Point[] base = new Point[3];
    for (int i = 0; i < 3; i++) {
      double angle = spin + i * TAU / 3;
      double side = size * Math.cos(angle), up = size * Math.sin(angle);
      base[i] = new Point(x + sx * side - dy * sz * up, y + horizontal * up,
          z + sz * side + dy * sx * up, u, v, i == 0 ? 0xe7d4ad : 0x6e5640, alpha);
    }
    mesh.quad(base[0], base[1], base[2], base[2]);
    for (int i = 0; i < 3; i++) mesh.quad(base[i], base[(i + 1) % 3], tail, tail);
  }
}
