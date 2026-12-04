# Cloud sound

A distant flash starts in silence. At normal speed the visible front travels two blocks per
tick. A stationary camera 124 blocks away hears the impact at tick 62, about 3.1 seconds after
the flash. The client checks the current camera position each frame, including third-person
offsets. Walking toward the front brings the sound forward. Moving away delays it.

Each cloud plays once. A listener who crosses the front again hears the original tail continue.
The sound still plays with camera shake disabled. Minecraft positions the mono source at the
cloud base. **Blocks** controls its volume. Its subtitle reads “A sharp crack gives way to a
rolling roar.” Other effects keep their usual sounds.

## What plays

Each 18-second mix opens with a short, layered crack over a falling bass impact. A broad rush
of air follows. Uneven reflections return in groups, with low rolling swells underneath.
Scattered knocks and scraping grit fade into the last few seconds. All layers are synthesized
for this project from filtered noise, drifting oscillators and shaped pulses under the project's
MIT license. No recordings, sample libraries or upstream audio are used.

| Camera distance at arrival | Sound event | Mix |
| --- | --- | --- |
| Up to 144 blocks | `icbm_port:cloud.rumble` | Close crack, rushing air and distinct pieces of falling grit |
| Over 144 through 232 blocks | `icbm_port:cloud.rumble.middle` | Softer high frequencies and more prominent echoes |
| Over 232 through 320 blocks | `icbm_port:cloud.rumble.distant` | Muffled impact with the low rolls and long reflections in front |

The three files preload so the first impact can start promptly. Only one plays per event.
The client chooses the mix when the front reaches the camera and sets pitch continuously from
1.00 nearby to 0.91 at the outer edge. The last mix can therefore run for almost 20 seconds.
Minecraft applies normal positional attenuation during playback. Its 420-block attenuation
distance preserves some volume at the 320-block crossing. The old separate impact and thunder
are gone.

## Reproduce and check

Run these commands in the mod directory.

```sh
python3 tools/cloud_rumble.py
python3 tools/cloud_rumble.py --check
python3 -m unittest discover -s tools/tests -p 'test_cloud_audio.py' -v
```

The generator uses a fixed seed. For byte comparisons use NumPy 2.3.5, SciPy 1.17.0 and
FFmpeg 7.1.5 with libvorbis. It checks the decoded duration, high-frequency rolloff, fading
aftermath and oversampled peaks. The installed 48 kHz mono files peak between −4.31 and
−4.19 dBTP before Minecraft volume and distance controls. Actual listening level depends on
device settings and other sounds playing at the same time.

The Python tests inspect the shipped event definitions and Vorbis streams. With FFmpeg available
they also decode the samples. `CloudSoundTest` covers stationary and moving arrivals, range limits,
stale frames and duplicate suppression.
