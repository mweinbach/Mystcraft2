package dev.icbm.port.client;

/** A single crossing of the visible front, sampled at the actual listener position. */
final class CloudSound {
  enum Mix { NEAR, MIDDLE, DISTANT }

  record Cue(Mix mix, float pitch) {}

  private boolean heard;

  Cue poll(double distance, double age) {
    if (heard || !(distance >= 0 && distance <= Shockwave.RANGE)) return null;
    double sinceArrival = age - distance / Shockwave.SPEED;
    // A slow frame can skip the precise crossing. Do not replay a long-past wave on teleport.
    if (!(sinceArrival >= 0 && sinceArrival < BlastCameraShake.DURATION
        && age < Shockwave.LIFETIME)) return null;
    heard = true;
    Mix mix = distance <= 144 ? Mix.NEAR : distance <= 232 ? Mix.MIDDLE : Mix.DISTANT;
    return new Cue(mix, (float) (1 - .09 * distance / Shockwave.RANGE));
  }
}
