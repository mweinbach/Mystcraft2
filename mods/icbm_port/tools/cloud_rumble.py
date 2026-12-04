#!/usr/bin/env python3
"""Synthesize three positional cloud mixes. See docs/CLOUD_AUDIO.md."""

import argparse
from pathlib import Path
import subprocess

import numpy as np
from scipy.interpolate import PchipInterpolator
from scipy.signal import butter, resample_poly, sosfilt


OUTPUT = (Path(__file__).resolve().parents[1] / "src/main/resources/assets"
          / "icbm_port/sounds/cloud")
RATE = 48000
TIME = np.arange(18 * RATE) / RATE


def band(samples, low, high, order=2):
    return sosfilt(butter(order, (low, high), btype="bandpass", fs=RATE, output="sos"), samples)


def curve(*points):
    return PchipInterpolator(*zip(*points))(TIME)


def pulse(t, attack, decay):
    return -np.expm1(-t / attack) * np.exp(-t / decay)


def place(track, seconds, samples):
    start = round(seconds * RATE)
    count = min(samples.size, track.size - start)
    if count > 0:
        track[start:start + count] += samples[:count]


def noise(rng, t, low, high):
    samples = band(rng.standard_normal(t.size), low, high)
    return samples / samples.std()


def impact(rng):
    # A torn leading edge. Several short snaps fuse into one broad crack.
    t = TIME[:RATE * 3]
    crack = np.zeros_like(t)
    for start, gain, decay in ((0, 1, .034), (.014, .59, .056), (.051, .47, .078), (.113, .28, .12)):
        snap = .76 * noise(rng, t, 320, 1450) + .31 * noise(rng, t, 1200, 4100)
        snap += .39 * np.sin(2 * np.pi * (188 * t + 26 * (1 - np.exp(-t / .027))))
        place(crack, start, gain * np.tanh(snap) * pulse(t, .0018, decay))

    # A fast fall into a broad chest note. The upper partials survive on small speakers.
    body = .43 * noise(rng, t, 43, 135) + .26 * noise(rng, t, 118, 370)
    for root, drop, bend, gain in ((47, 111, .084, .82), (55, 73, .15, .45), (39, 53, .21, .33)):
        phase = 2 * np.pi * (root * t + drop * bend * (1 - np.exp(-t / bend)))
        body += gain * (np.sin(phase) + .36 * np.sin(2 * phase + .3)
                        + .16 * np.sin(3 * phase + .6))
    body = np.tanh(body) * pulse(t, .009, .52)
    place(body, .157, .37 * band(body, 43, 280))
    return crack, body


def turbulence(rng):
    # Rushing air blooms just after the leading edge and darkens as it dies away.
    t = TIME
    flutter = np.clip(.87 + .18 * noise(rng, t, 1.1, 5) + .09 * noise(rng, t, 7, 18), .3, 1.4)
    gust = curve((0, 0), (.07, .12), (.28, 1), (.57, .80), (1.1, .95), (1.76, .38),
                 (2.55, .59), (4, .16), (5.9, .28), (8, .07), (11, .025), (18, 0))
    air = .62 * noise(rng, t, 105, 340) + .32 * noise(rng, t, 310, 830)
    air += .20 * noise(rng, t, 740, 2650) * np.exp(-t / 2.2)
    air = np.tanh(air * flutter) * gust

    # Broad, uneven rolls beneath the sharper reflected impacts.
    swell = curve((0, 0), (.09, .46), (.44, 1), (1.15, .65), (1.68, .91), (2.4, .49),
                  (3.21, .73), (4.67, .26), (5.36, .50), (6.4, .24), (7.93, .39),
                  (9.5, .15), (10.9, .21), (12.8, .08), (14.4, .12), (16.8, .025), (18, 0))
    floor = .78 * noise(rng, t, 32, 84) + .52 * noise(rng, t, 73, 190)
    for base, bend in ((42, 19), (53, 12)):
        hz = base + bend * np.exp(-t / 2.5) + 3.1 * noise(rng, t, .37, 3.2)
        phase = np.cumsum(hz) * (2 * np.pi / RATE)
        floor += .38 * (np.sin(phase) + .44 * np.sin(2 * phase + .7))
    return air, np.tanh(.89 * floor) * swell


def reflections(rng, crack, body):
    # Each return is stretched, scattered and darkened independently. Small clusters
    # interrupt the longer rolls and leave quiet gaps between the later reflections.
    echoes = np.zeros_like(TIME)
    for start, gain in ((.32, .48), (.79, .38), (1.38, .49), (1.65, .22), (2.76, .36),
                        (3.38, .23), (4.87, .30), (5.22, .12), (7.38, .21), (9.94, .14),
                        (10.61, .085), (13.05, .068)):
        stretch = rng.uniform(1.03, 1.34) + start * .027
        t = TIME[:round(body.size * stretch)]
        source = np.interp(t / stretch, TIME[:body.size], body + .43 * crack)
        scatter = noise(rng, t, 45, 270) * pulse(t, .036 + start * .016, .52)
        echo = band(source + .53 * scatter, 31, 1250 / (1 + .56 * start))
        place(echoes, start, gain * echo)
        place(echoes, start + rng.uniform(.07, .26), gain * .42 * echo)
    return echoes


def debris(rng):
    # Loose grit, small groups of dull knocks and softer skids fill the gaps as the air clears.
    track = np.zeros_like(TIME)
    for start in (.58, 1.03, 1.95, 2.48, 3.72, 4.66, 6.12, 7.06, 8.82, 10.38, 11.9, 13.76, 15.58):
        gain = np.exp(-start / 7)
        t = TIME[:round(RATE * rng.uniform(.48, 1.7))]
        scrape = noise(rng, t, 220, 1380) * np.abs(noise(rng, t, 4, 26))
        place(track, start, .20 * gain * scrape * pulse(t, .06, .24))
        for _ in range(rng.integers(12, 32)):
            t = TIME[:round(RATE * rng.uniform(.09, .53))]
            base = rng.uniform(105, 520)
            tone = np.sin(2 * np.pi * base * (t + .004 * (1 - np.exp(-t / .009))))
            grain = noise(rng, t, base, rng.uniform(890, 2900)) + .53 * tone
            grain *= pulse(t, rng.uniform(.001, .006), t[-1] / 7)
            at = start + rng.exponential(.27)
            level = gain * rng.uniform(.10, .56)
            place(track, at, level * grain)
            place(track, at + rng.uniform(.038, .12), .26 * level * grain)
    return np.tanh(track)


def synthesize():
    rng = np.random.Generator(np.random.PCG64(0xC10D))
    crack, body = impact(rng)
    air, rolls = turbulence(rng)
    echoes = reflections(rng, crack, body)
    grit = debris(rng)
    fade = np.sin(.5 * np.pi * np.clip((18 - TIME) / 1.8, 0, 1)) ** 2

    # Keep the original arrival at sample zero. Distance changes the balance of direct sound
    # and reflections, the presence of the grit and the upper bandwidth of the entire mix.
    for name, edge, rush, returns, grains, high in (
            ("rumble", 1.08, .44, .88, .49, 4950),
            ("middle", .79, .34, 1.02, .29, 2360),
            ("distant", .55, .24, 1.16, .15, 1150)):
        mix = .47 * rolls + rush * air + returns * echoes + grains * grit
        place(mix, 0, edge * crack)
        place(mix, .008, 1.12 * body)
        mix = band(np.tanh(1.06 * mix), 28, high, order=4) * fade
        yield name, (.62 * mix / np.max(np.abs(mix))).astype("<f4")


def encode(pcm):
    # Bitexact muxing fixes the Ogg stream serial and omits version metadata.
    common = ["ffmpeg", "-v", "error", "-nostdin"]
    encoded = subprocess.check_output(common + [
        "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "pipe:0",
        "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "6",
        "-fflags", "+bitexact", "-flags:a", "+bitexact", "-f", "ogg", "pipe:1",
    ], input=pcm.tobytes())
    decoded = subprocess.check_output(common + [
        "-i", "pipe:0", "-f", "f32le", "pipe:1",
    ], input=encoded)
    audio = np.frombuffer(decoded, dtype="<f4")
    peak = np.max(np.abs(resample_poly(audio, 4, 1)))
    if abs(audio.size - pcm.size) > 256 or not .5 < peak < .75:
        raise ValueError("Unexpected decoded length or peak")
    if np.max(np.abs(audio[-RATE // 20:])) > .001:
        raise ValueError("The tail should fade to silence")
    return encoded, audio, peak


def rms(samples):
    return np.sqrt(np.mean(samples ** 2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify the installed files without writing")
    args = parser.parse_args()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    last_edge = np.inf
    for name, pcm in synthesize():
        encoded, audio, peak = encode(pcm)
        edge = rms(band(audio[:RATE // 10], 1300, 4600))
        if not .01 < edge < last_edge:
            raise ValueError("The crack should arrive immediately and soften with distance")
        last_edge = edge
        if not rms(audio[:RATE]) > rms(audio[5 * RATE:9 * RATE]) > rms(audio[13 * RATE:16 * RATE]) > .001:
            raise ValueError("Expected a fading but audible aftermath")
        path = OUTPUT / (name + ".ogg")
        if args.check:
            if path.read_bytes() != encoded:
                raise ValueError(f"{path} differs from synthesis")
        else:
            path.write_bytes(encoded)
        print(f"{path.name}  {audio.size / RATE:.3f} s  {20 * np.log10(peak):.2f} dBTP")


if __name__ == "__main__":
    main()
