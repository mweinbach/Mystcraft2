package dev.icbm.port.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CloudSoundTest {
  @Test
  void silentUntilTheSameFractionalCrossingAsTheCameraThenOnlyOnce() {
    var sound = new CloudSound();
    assertNull(sound.poll(123.98, 0));
    assertNull(sound.poll(123.98, 61.98));
    CloudSound.Cue cue = sound.poll(123.98, 62);
    assertEquals(CloudSound.Mix.NEAR, cue.mix());
    assertEquals(.96513, cue.pitch(), .0001);
    assertNull(sound.poll(123.98, 62));
    assertNull(sound.poll(140, 71));
    assertNull(sound.poll(310, 156));
  }

  @Test
  void movingTowardOrAwayChangesArrivalAndTheMix() {
    var inward = new CloudSound();
    assertNull(inward.poll(220, 40));
    assertEquals(CloudSound.Mix.NEAR, inward.poll(120, 60).mix());
    var outward = new CloudSound();
    assertNull(outward.poll(40, 0));
    assertNull(outward.poll(90, 20));
    assertEquals(CloudSound.Mix.MIDDLE, outward.poll(180, 90.5).mix());
  }

  @Test
  void checksBothRangeLimitsAndIgnoresStaleOrInvalidSamples() {
    var sound = new CloudSound();
    assertNull(sound.poll(Double.NaN, 5));
    assertNull(sound.poll(2, Double.NaN));
    assertNull(sound.poll(320.01, 161));
    var far = sound.poll(320, 160);
    assertEquals(CloudSound.Mix.DISTANT, far.mix());
    assertEquals(.91, far.pitch(), .0001);
    assertEquals(1f, new CloudSound().poll(0, 0).pitch());
    assertNull(new CloudSound().poll(10, 50));
    assertNull(new CloudSound().poll(320, Shockwave.LIFETIME));
  }
}
