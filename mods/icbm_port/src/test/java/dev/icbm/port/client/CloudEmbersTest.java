package dev.icbm.port.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CloudEmbersTest {
  private static List<CloudEmbers.Spark> frame(MushroomCloud cloud, double age, int stride) {
    var result = new ArrayList<CloudEmbers.Spark>();
    CloudEmbers.sample(cloud, age, stride, result::add);
    return result;
  }

  @Test
  void lowerDetailPreservesTrajectoriesAndMinimalSkipsEmbers() {
    var cloud = new MushroomCloud(50, 42);
    var full = frame(cloud, 76, 1);
    var reduced = frame(cloud, 76, 2);
    assertFalse(reduced.isEmpty());
    assertTrue(reduced.size() < full.size());
    assertTrue(full.containsAll(reduced));
    assertTrue(frame(cloud, 76, 0).isEmpty());
    assertEquals(full, frame(new MushroomCloud(50, 42), 76, 1));
    assertNotEquals(full, frame(new MushroomCloud(50, 43), 76, 1));
  }

  @Test
  void flecksRiseBetweenTicksAndFadeBeforeTheAshDisperses() {
    var cloud = new MushroomCloud(80, 7);
    var previous = frame(cloud, 0, 1);
    for (double t = .5; t < MushroomCloud.LIFETIME; t += .5) {
      var current = frame(cloud, t, 1);
      assertTrue(current.size() <= 20);
      if (t >= 150) assertTrue(current.isEmpty());
      for (var spark : current) {
        assertTrue(spark.light() > 0 && spark.light() <= 1);
        assertTrue(spark.radius() > 0 && spark.length() > spark.radius());
        assertTrue(Double.isFinite(spark.leanX() + spark.leanZ() + spark.x() + spark.z()));
        for (var prior : previous) {
          if (prior.id() == spark.id()) assertTrue(spark.y() > prior.y());
        }
      }
      previous = current;
    }
  }
}
