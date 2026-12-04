package dev.icbm.port.client;

import static dev.icbm.port.client.BlastCameraShake.Angles.STILL;
import static org.junit.jupiter.api.Assertions.*;

import dev.icbm.port.client.BlastCameraShake.Angles;
import org.junit.jupiter.api.Test;

class BlastCameraShakeTest {
  private static Angles sample(double distance, double age) {
    var shake = new BlastCameraShake();
    shake.add(distance, age);
    return shake.angles(1);
  }

  private static double magnitude(Angles a) {
    return Math.hypot(Math.hypot(a.pitch(), a.yaw()), a.roll());
  }

  @Test
  void arrivesWithTheWaveEvenBetweenTicksAndEndsAtRest() {
    for (double distance : new double[] {0, 1, 37.5, 160, 320}) {
      double arrival = distance / 2;
      assertEquals(STILL, sample(distance, arrival - .01));
      assertEquals(STILL, sample(distance, arrival));
      assertTrue(magnitude(sample(distance, arrival + .1)) > 0);
      assertEquals(STILL, sample(distance, arrival + BlastCameraShake.DURATION));
    }
    assertEquals(STILL, sample(320.01, 162));
    assertEquals(STILL, sample(Double.NaN, 2));
    assertEquals(STILL, sample(0, Double.NaN));
  }

  @Test
  void attenuatesWithDistanceAndSettlesSmoothly() {
    double near = magnitude(sample(0, 1.5));
    double middle = magnitude(sample(160, 81.5));
    double far = magnitude(sample(320, 161.5));
    assertTrue(near > middle && middle > far && far > 0);
    assertTrue(magnitude(sample(0, .001)) < .0001);
    assertTrue(magnitude(sample(0, BlastCameraShake.DURATION - .001)) < .0001);
    assertTrue(magnitude(sample(0, 19)) < near / 4);
    Angles paused = sample(80, 42.375);
    assertNotEquals(paused, sample(80, 42.5));
    assertEquals(paused, sample(80, 42.375));
  }

  @Test
  void overlappingWavesStayBoundedAndRespectTheLiveSlider() {
    var shake = new BlastCameraShake();
    assertEquals(STILL, shake.angles(1));
    for (int i = 0; i < 12; i++) shake.add(0, 1.5);
    double full = magnitude(shake.angles(1));
    assertTrue(full > 0 && full <= BlastCameraShake.MAX_DEGREES);
    assertEquals(full * .25, magnitude(shake.angles(.25)), 1e-6);
    assertEquals(shake.angles(1), shake.angles(2));
    assertEquals(STILL, shake.angles(0));
    assertEquals(STILL, shake.angles(Double.NaN));
  }
}
