package dev.icbm.port.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShockwaveTest {
  private static final Shockwave.Terrain FLAT = (x, z) -> 0;
  private static final Shockwave.Terrain UNLOADED = (x, z) -> Double.NaN;

  private static List<Shockwave.Point> frame(long seed, double age, int stride, Shockwave.Terrain terrain) {
    return frame(seed, age, stride, terrain, new Shockwave.Eye(400, 0, 0));
  }

  private static List<Shockwave.Point> frame(long seed, double age, int stride,
                                            Shockwave.Terrain terrain, Shockwave.Eye eye) {
    var points = new ArrayList<Shockwave.Point>();
    new Shockwave(seed).sample(age, stride, eye, terrain, (a, b, c, d) -> {
      points.add(a);
      points.add(b);
      points.add(c);
      points.add(d);
    });
    return points;
  }

  @Test
  void grazingVaporBrightensOnlyTheOutsideSilhouetteAndFadesOnApproach() {
    // Minimal detail isolates the airborne front from the local grains.
    var outside = frame(42, 50, 3, UNLOADED, new Shockwave.Eye(200, 0, 0));
    var close = frame(42, 50, 3, UNLOADED, new Shockwave.Eye(102, 0, 0));
    var inside = frame(42, 50, 3, UNLOADED, new Shockwave.Eye(99, 0, 0));
    // The tangent circle of this radius-100 sphere lies in the x=50 plane.
    assertTrue(outside.stream().anyMatch(p -> Math.abs(p.x() - 50) < 3 && p.alpha() > .6));
    assertTrue(outside.stream().anyMatch(p -> Math.abs(p.x() - 50) < 3 && p.alpha() == 0));
    assertTrue(outside.stream().filter(p -> p.x() > 95).allMatch(p -> p.alpha() < .05));
    assertTrue(close.stream().allMatch(p -> p.alpha() < .28));
    assertTrue(inside.stream().allMatch(p -> p.alpha() < .05));
    assertTrue(frame(42, 54, 3, UNLOADED, new Shockwave.Eye(100, 0, 0)).isEmpty());
    assertTrue(frame(42, 90, 1, UNLOADED, new Shockwave.Eye(100, 0, 0)).isEmpty());
    for (int i = 0; i < outside.size(); i++) {
      var a = outside.get(i);
      var b = inside.get(i);
      assertEquals(a.x(), b.x());
      assertEquals(a.y(), b.y());
      assertEquals(a.z(), b.z());
      assertEquals(a.u(), b.u());
      assertEquals(a.v(), b.v());
    }
  }

  private static double reach(Shockwave.Point p) {
    return Math.hypot(p.x(), p.z());
  }

  @Test
  void frontMatchesTravelTimeAtGroundLevelAndAboveIt() {
    assertEquals(2, Shockwave.SPEED);
    assertEquals(320, Shockwave.RANGE);
    assertEquals(0, Shockwave.radius(0));
    assertEquals(93.5, Shockwave.radius(46.75));
    assertEquals(320, Shockwave.radius(160));
    assertEquals(320, Shockwave.radius(200));
    for (double t : new double[] {1, 46.75, 100, 160}) {
      var shell = frame(42, t, 1, UNLOADED);
      assertFalse(shell.isEmpty());
      assertTrue(shell.stream().anyMatch(p -> p.y() > t && p.alpha() > 0));
      for (var p : shell) {
        assertEquals(2 * t, Math.hypot(reach(p), p.y()), 1e-8);
      }
    }
    // At a 120-block elevation the 200-block front reaches 160 blocks horizontally.
    var elevated = frame(42, 100, 1, (x, z) -> 120);
    assertTrue(elevated.stream().anyMatch(p -> p.y() > 120 && p.alpha() > .3
        && Math.abs(reach(p) - 160) < 1e-8));
  }

  @Test
  void chordsBetweenShellVerticesStayWithinOneTickAtMaximumRange() {
    for (int stride = 1; stride <= 3; stride++) {
      var points = frame(7, 160, stride, UNLOADED);
      for (int i = 0; i < points.size(); i += 4) {
        var a = points.get(i);
        var c = points.get(i + 2);
        double midpoint = Math.hypot(Math.hypot(a.x() + c.x(), a.z() + c.z()), a.y() + c.y()) / 2;
        assertTrue(Shockwave.RANGE - midpoint < Shockwave.SPEED);
      }
    }
  }

  @Test
  void groundRollHasHeightDepthSoftEdgesAndABrokenWake() {
    var flat = frame(42, 70, 1, FLAT);
    var rim = flat.subList(frame(42, 70, 1, UNLOADED).size(), flat.size());
    assertTrue(rim.stream().anyMatch(p -> p.y() > 6 && p.alpha() > .15));
    assertTrue(rim.stream().anyMatch(p -> p.y() < 0 && p.alpha() == 0));
    assertTrue(rim.stream().anyMatch(p -> p.y() > 8 && p.alpha() == 0));
    assertTrue(rim.stream().anyMatch(p -> reach(p) < 131 && p.alpha() > .15));
    assertTrue(rim.stream().anyMatch(p -> Math.abs(reach(p) - 140) < 1e-8 && p.alpha() > .4));
    assertTrue(rim.stream().allMatch(p -> reach(p) <= 140.000001));
    assertTrue(rim.stream().map(Shockwave.Point::alpha).distinct().count() > 100);
  }

  @Test
  void terrainFacetsFadeNearTheEyeButRemainVisibleFartherAlongTheCrest() {
    for (int detail = 1; detail <= 3; detail++) {
      var eye = new Shockwave.Eye(132, 7, 0);
      var points = frame(42, 66, detail, FLAT, eye);
      var crest = points.stream().filter(p -> p.tint() == 0xf8f9f1).toList();
      var near = crest.stream().filter(p -> Math.hypot(p.x() - eye.x(), p.z()) < 6).toList();
      assertFalse(near.isEmpty());
      assertTrue(near.stream().allMatch(p -> p.alpha() == 0));
      // Move the viewer across the fade at one fixed vertex. On coarse meshes
      // adjacent vertices can be farther apart than the entire transition.
      double edge = 6 + 2 * Math.PI * 132 / (144 / detail);
      double far = crestOpacity(detail, edge + 15);
      assertTrue(far > 0);
      assertEquals(0, crestOpacity(detail, edge), 1.e-8);
      assertEquals(far * .5, crestOpacity(detail, edge + 7.5), 1.e-8);
      assertTrue(crest.stream().anyMatch(p -> p.alpha() > .4));
    }
  }

  private static double crestOpacity(int detail, double offset) {
    var eye = new Shockwave.Eye(132 + offset, 7, 0);
    return frame(42, 66, detail, FLAT, eye).stream()
        .filter(p -> p.tint() == 0xf8f9f1 && p.x() == 132 && p.z() == 0)
        .findFirst().orElseThrow().alpha();
  }

  @Test
  void neverConnectsDustAcrossACliffOrMissingChunk() {
    var terrain = frame(3, 80, 1, (x, z) -> z < 0 ? Double.NaN : x < 0 ? 40 : 0);
    int start = frame(3, 80, 1, UNLOADED).size();
    assertTrue(terrain.size() > start);
    for (int i = start; i < terrain.size(); i += 4) {
      var quad = terrain.subList(i, i + 4);
      assertTrue(quad.stream().allMatch(p -> p.z() >= -1e-8));
      var bounds = quad.stream().mapToDouble(Shockwave.Point::y).summaryStatistics();
      assertTrue(bounds.getMax() - bounds.getMin() < 12);
    }
  }

  @Test
  void geometryIsDeterministicInterpolatedAndBoundedAtEveryDetail() {
    var full = frame(5, 54, 1, FLAT);
    assertEquals(full, frame(5, 54, 1, FLAT));
    assertNotEquals(full, frame(6, 54, 1, FLAT));
    assertNotEquals(full, frame(5, 54.25, 1, FLAT));
    int previous = 4 * 4200;
    for (int stride = 1; stride <= 3; stride++) {
      var points = frame(5, 54, stride, FLAT);
      assertTrue(points.size() < previous && !points.isEmpty());
      previous = points.size();
      for (var p : points) {
        assertTrue(Double.isFinite(p.x() + p.y() + p.z() + p.u() + p.v()));
        assertTrue(p.alpha() >= 0 && p.alpha() <= 1);
      }
    }
    assertTrue(frame(5, 0, 1, FLAT).isEmpty());
    assertTrue(frame(5, 160, 1, FLAT).stream().anyMatch(p -> p.alpha() > .1));
    assertTrue(frame(5, Shockwave.LIFETIME - .01, 1, FLAT).stream().allMatch(p -> p.alpha() < .001));
    assertTrue(frame(5, Shockwave.LIFETIME, 1, FLAT).isEmpty());
  }

  @Test
  void lastGroundCurlsDissipateAfterTheFrontEnds() {
    var eye = new Shockwave.Eye(0, 0, 0);
    var trailing = frame(14, 165, 1, FLAT, eye);
    assertFalse(trailing.isEmpty());
    assertTrue(trailing.stream().allMatch(p -> reach(p) < Shockwave.RANGE - 2));
    assertTrue(trailing.stream().anyMatch(p -> p.y() > 8 && p.alpha() > .04));
    assertNotEquals(trailing, frame(14, 165.25, 1, FLAT, eye));
    assertTrue(frame(14, 165, 1, UNLOADED, eye).isEmpty());
    assertTrue(frame(14, 165, 3, FLAT, eye).isEmpty());
    assertTrue(frame(14, 172, 1, FLAT, eye).isEmpty());
  }

  private static List<Shockwave.Point> grit(double age, int detail, Shockwave.Eye eye) {
    var points = new ArrayList<Shockwave.Point>();
    new Shockwave(57).grit(age, detail, eye, (a, b, c, d) -> {
      points.add(a);
      points.add(b);
      points.add(c);
      points.add(d);
    });
    return points;
  }

  @Test
  void gritCrossesAnElevatedEyeBrieflyAndRespectsDetail() {
    var eye = new Shockwave.Eye(60, 80, 0);
    assertTrue(grit(49, 1, eye).isEmpty());
    assertFalse(grit(50, 1, eye).isEmpty());
    var full = grit(53, 1, eye);
    var reduced = grit(53, 2, eye);
    assertFalse(reduced.isEmpty());
    assertTrue(reduced.size() < full.size());
    assertTrue(full.containsAll(reduced));
    assertTrue(grit(53, 3, eye).isEmpty());
    assertEquals(full, grit(53, 1, eye));
    assertNotEquals(full, grit(53.25, 1, eye));
    assertTrue(grit(62, 1, eye).isEmpty());
    assertTrue(grit(162, 1, new Shockwave.Eye(321, 0, 0)).isEmpty());
    assertFalse(grit(162, 1, new Shockwave.Eye(320, 0, 0)).isEmpty());
  }

  @Test
  void gritStaysInWorldSpaceWhenTheCameraChangesCells() {
    var left = grit(53, 1, new Shockwave.Eye(60, 80, -.01));
    var right = grit(53, 1, new Shockwave.Eye(60, 80, .01));
    // Exclude grains fading into or out of the local nine-block volume.
    var shared = left.stream().filter(p -> {
      double distance = Math.hypot(Math.hypot(p.x() - 60, p.z()), p.y() - 80);
      return distance > 2 && distance < 6 && p.alpha() > .03;
    }).toList();
    assertFalse(shared.isEmpty());
    for (var p : shared) {
      assertTrue(right.stream().anyMatch(q -> p.x() == q.x() && p.y() == q.y() && p.z() == q.z()));
    }
  }
}
