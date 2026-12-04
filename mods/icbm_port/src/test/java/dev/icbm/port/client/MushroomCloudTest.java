package dev.icbm.port.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class MushroomCloudTest {
  @Test
  void everyRayHasOneExitFaceIncludingFromInsideTheCloud() {
    int[] faces = MushroomCloud.FACES;
    assertEquals(24, faces.length);
    Set<Vec3d> normals = new HashSet<>();
    for (int i = 0; i < faces.length; i += 4) {
      Vec3d a = corner(faces[i]);
      Vec3d b = corner(faces[i + 1]);
      Vec3d c = corner(faces[i + 2]);
      Vec3d d = corner(faces[i + 3]);
      assertEquals(1, a.distanceTo(b));
      assertEquals(1, a.distanceTo(d));
      assertEquals(b.add(d).subtract(a), c);
      Vec3d normal = b.subtract(a).crossProduct(d.subtract(a));
      assertEquals(-.5, normal.dotProduct(a), "The visible face must point into the box");
      // Normalize signed zero before comparing the axis normals.
      assertTrue(normals.add(normal.add(0, 0, 0)));
    }
  }

  private static Vec3d corner(int bits) {
    assertTrue(bits >= 0 && bits < 8);
    return new Vec3d((bits & 1) - .5, ((bits >> 1) & 1) - .5, ((bits >> 2) & 1) - .5);
  }

  @Test
  void seededMotionSurvivesCameraAndDetailChanges() {
    var first = new MushroomCloud(50, 42);
    var same = new MushroomCloud(50, 42);
    assertEquals(first.seed, same.seed);
    assertEquals(first.frame(177.25f), same.frame(177.25f));
    assertEquals(1, Math.hypot(first.windX, first.windZ), 1.e-6);
    assertNotEquals(first.seed, new MushroomCloud(50, 13).seed);
    assertEquals(9, new MushroomCloud(0, 1).scale);
    assertEquals(80, new MushroomCloud(500, 1).scale);
  }

  @Test
  void theFlashGrowsContinuouslyIntoATallBroadCrown() {
    var cloud = new MushroomCloud(50, 42);
    assertEquals(32 * 20, MushroomCloud.LIFETIME);
    assertTrue(cloud.frame(0).width() * cloud.scale < 6);
    var crown = cloud.frame(100);
    assertTrue(crown.height() * cloud.scale > 100);
    assertTrue(crown.width() * cloud.scale > 60);
    var previous = cloud.frame(0);
    for (float age = .5f; age <= MushroomCloud.LIFETIME; age += .5f) {
      var frame = cloud.frame(age);
      assertTrue(frame.width() > previous.width());
      assertTrue(frame.height() > previous.height());
      assertTrue(frame.drift() > previous.drift());
      previous = frame;
    }
  }

  @Test
  void cooledAshKeepsDriftingWhileItsGrowthSlows() {
    var cloud = new MushroomCloud(50, 42);
    var peak = cloud.frame(165);
    var ash = cloud.frame(400);
    var last = cloud.frame(MushroomCloud.LIFETIME);
    assertTrue(last.width() - ash.width() < ash.width() - peak.width());
    assertTrue(last.height() - ash.height() < ash.height() - peak.height());
    assertTrue(last.drift() - ash.drift() > ash.drift() - peak.drift());
    assertTrue(last.drift() > 1);
  }

  @Test
  void theMeshEnclosesTheBaseAndTheDriftingCrownInAllWindDirections() {
    for (int seed : new int[]{0, 19, 1000, 4096, 123456}) {
      var cloud = new MushroomCloud(50, seed);
      for (float age = 0; age <= MushroomCloud.LIFETIME; age += .5f) {
        var frame = cloud.frame(age);
        var box = frame.bounds();
        float x = 1.30f * cloud.windX * frame.drift(), z = 1.30f * cloud.windZ * frame.drift();
        float r = frame.width() * 1.7f;
        assertTrue(box.minX() < Math.min(0, x) - r && box.maxX() > Math.max(0, x) + r);
        assertTrue(box.minZ() < Math.min(0, z) - r && box.maxZ() > Math.max(0, z) + r);
        assertTrue(box.minY() < 0 && box.maxY() > frame.height() + frame.width());
      }
    }
  }
}
