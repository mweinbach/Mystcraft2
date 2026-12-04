package dev.icbm.port.client;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class BlastViewTest {
  @Test
  void oneFinitePulseGivesWayToLongerWarmLight() {
    var view = new BlastView();
    float last = 0;
    for (float t = 0; t <= BlastView.LIGHT_END; t += .25f) {
      var l = view.light(t, 100, 1, .5f, .5f, .1f, true);
      assertTrue(t <= 3 ? l.flash() >= last : l.flash() <= last);
      assertTrue(l.flash() >= 0 && l.flash() <= 1);
      assertTrue(l.fire() >= l.flash());
      last = l.flash();
    }
    assertEquals(0, view.light(150, 100, 1, .5f, .5f, .1f, true).strength());
    assertTrue(view.light(2, 25, 1, .5f, .5f, .1f, true).flash()
        > view.light(2, 300, 1, .5f, .5f, .1f, true).flash());
  }

  @Test
  void lookingAwayOrBeingBehindCoverCannotCreateAnImprint() {
    for (boolean facing : new boolean[]{true, false}) {
      var view = new BlastView();
      float visibility = facing ? 0 : 1;
      var start = view.light(3, 120, visibility, .5f, .5f, .1f, facing);
      // Turning away still lets the landscape catch light.
      assertEquals(!facing, start.flash() > 0);
      var later = view.light(24, 120, 1, .5f, .5f, .1f, true);
      assertEquals(0, later.imprint());
      assertEquals(0, later.exposure());
    }
    var offscreen = new BlastView();
    offscreen.light(3, 120, 1, 1.5f, .5f, .1f, true);
    assertEquals(0, offscreen.light(24, 120, 1, .5f, .5f, .1f, true).imprint());
  }

  @Test
  void rememberedSpotStaysOnScreenAsThePlayerTurnsAndFadesWithGameTime() {
    var view = new BlastView();
    view.light(3, 120, 1, .36f, .28f, .075f, true);
    var turned = view.light(19, 120, 0, .92f, .9f, .3f, false);
    assertTrue(turned.imprint() > .5);
    assertTrue(turned.exposure() > .5);
    assertEquals(.36f, turned.x());
    assertEquals(.28f, turned.y());
    assertEquals(.075f, turned.size());
    assertEquals(turned, view.light(19, 120, 0, .92f, .9f, .3f, false));
    var fading = view.light(52, 120, 0, 0, 0, 0, false);
    assertEquals(0, fading.imprint());
    assertTrue(fading.exposure() < turned.exposure());
    assertEquals(0, view.light(80, 120, 0, 0, 0, 0, false).strength());
    view.light(3, 120, 1, .36f, .28f, .075f, true);
    view.clear();
    assertEquals(0, view.light(19, 120, 0, 0, 0, 0, false).strength());
  }

  @Test
  void coverIsResampledWhenTheCameraMovesOrTheWorldTicks() {
    var view = new BlastView();
    Vec3d eye = new Vec3d(1, 64, 1);
    assertEquals(.5f, view.visibility(2, eye, () -> .5));
    assertEquals(.5f, view.visibility(2.5f, eye, () -> fail("Redundant visibility check")));
    assertEquals(0, view.visibility(2.6f, eye.add(1, 0, 0), () -> 0));
    assertEquals(1, view.visibility(3, eye.add(1, 0, 0), () -> 1));
    view.clear();
    assertEquals(0, view.visibility(3, eye.add(1, 0, 0), () -> 0));
  }

  @Test
  void thePassingFrontPrecedesTheKickAndDustSettlesLast() {
    for (double d : new double[]{37.5, 124, 320}) {
      float arrival = (float) d / Shockwave.SPEED;
      var before = BlastView.air(arrival - .25f, d, 1);
      assertTrue(before.ripple() > 0);
      assertEquals(0, before.pressure());
      assertEquals(0, before.dust());
      var hit = BlastView.air(arrival + 2, d, 1);
      assertTrue(hit.pressure() > 0 && hit.dust() > 0);
      assertEquals(0, hit.ripple());
      var trailing = BlastView.air(arrival + 15, d, 1);
      assertEquals(0, trailing.pressure());
      assertTrue(trailing.dust() > 0);
      assertEquals(0, BlastView.air(arrival + 15, d, 0).dust());
      assertEquals(0, BlastView.air(arrival + BlastView.WAKE_END, d, 1).strength());
    }
    assertEquals(0, BlastView.air(161, 321, 1).strength());
  }
}
