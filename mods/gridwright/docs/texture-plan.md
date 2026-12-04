# Gridwright textures and models

Gridwright ships native 128x128 block faces, inventory sprites and animation frames. See
[DESIGN.md](../DESIGN.md) for the palette, symbols and model rules.

![Installed Gridwright models and sprites rendered offline](texture-study/comparison.png)

These offline renders use the real JSON cuboids and UVs with fixed face shading. They show the
first frame of animated sprites. A [Fabric client check](PARITY.md#shared-visuals) covered the
compact producers and selected machines. Neighbor culling, item transforms, the remaining
machine states and the Forge client still need visual review.

## Installed in both loaders

- **Panels and mills.** Solar and lunar collectors sit on two short rails. The water wheel has
  timber paddles around a copper hub. The windmill has four linen sails on a mast. Both rotors
  face north and remain static. Shapes follow the visible parts, including openings between them.
  Production still depends on neighboring water, exposure and weather as before.
- **Generators.** Each of the fifteen fuels has its own symbol. A traveling amber light and
  selected details animate in eight frames while the machine adds energy. A full store pauses
  the burn. The animation and light turn off after a five-tick hold to prevent rapid flicker
  under small loads. Fuel and energy accounting are unchanged.
- **Deep Dark portal.** A violet spiral turns through 24 frames on the existing full cube.
  Each frame lasts three ticks. The portal keeps its original arrival surface and light level.
- **Transfer.** The node stem repeats the arrow and resource mark so connected pipes leave the
  symbol visible. The pipe texture places its fitting on the central 32 pixels sampled by
  the existing multipart core. The arms have matching copper collars.
- **Storage and tools.** Each drum has one to four tier marks on the lid and side. Compressed
  blocks use countable pips across all five materials. Trash cans carry crate, droplet or bolt
  marks. Wards, spikes, tools, upgrades, quarries and machine faces share the new palette.

All 145 production textures have 128px frames. Seventeen are vertical strips with vanilla animation
metadata. The artwork includes slotted fasteners, cut stone edges, timber joints, woven sailcloth
and faceted crystals. The 18 inventory sprites use fully transparent cutouts. Registry IDs and
saved data are unchanged. Machine screens retain their existing layouts.

## Optional static study

The [review page](texture-study/review.html) compares the installed models on the left with the
optional study on the right. The study preserves 92 original 32px textures and 52 models.
The [manifest](texture-study/manifest.json) lists the exact paths.

![Installed models beside the optional study](texture-study/blocks.png)

![Static study fuel symbols, compressed tiers and inventory sprites](texture-study/families.png)

The study pack replaces some animations with static textures and includes alternate panel and
mill designs. Selection, collision, support and lighting always follow the installed code.
Leave the pack disabled for normal play.

The following shapes remain proposals.

| Family | Study design | Remaining work |
| --- | --- | --- |
| Generators | Inset body, plinth and fuel fittings | Match shapes and lighting for all four facings and both lit states. |
| Resonator | Low housing and raised crystal | Match shapes and lighting. Keep the crystal static unless it has live grid data. |
| Manual and heat mills | Raised crank and exposed grates | Match shapes and preserve the manual interaction area. |
| Dragon egg mill | Pedestal with full top plate | Preserve support for the egg. |
| Transfer nodes | Narrower stem and stepped collar | Rotate all six shapes and keep the transfer symbols visible. |
| Converter | Smaller body with direction arrow | Match shapes and preserve both conversion modes. |
| Quarries | Exposed corner frame | Preserve side access and support for the actuator assembly. |
| Drums | Stepped octagonal iron drum | Extend to every tier and preserve stacking and bucket access. |
| Deep Dark portal | Low rim around a recessed pool | Check arrival floor detection before lowering the surface. |

Future moving rotors need real production state on the client so inactive mills can stop.
Review machine screens separately around their existing slots, labels and progress data.

## Review in Minecraft

Run these commands from the repository root. The first check reads the installed assets without
changing them. The study exporter refreshes the offline sheets, HTML and optional resource pack.

```sh
python3 -m pip install -r mods/gridwright/scripts/texture-study-requirements.txt
python3 mods/gridwright/scripts/generate_textures.py --check
python3 mods/gridwright/scripts/texture_study.py --animation mods/gridwright/build/texture-study/installed.gif
python3 mods/gridwright/scripts/check_texture_study.py
```

The optional `--animation` export shows the installed furnace generator, potion generator and
portal using their atlas timing at 20 ticks per second. Like the sheets, it uses fixed lighting.

For an optional comparison, copy `mods/gridwright/build/texture-study/gridwright-texture-study.zip`
or the checked-in [preview pack](texture-study/preview-pack) into a Minecraft 1.19.2 profile's
`resourcepacks` folder. Enable it above other packs only for the study.

With the study disabled, inspect each side against stone, grass, oak, deepslate and glass. Check
the panels from below, aim through the open wheels, and check each model in the inventory and hand.
Run a generator, fill its buffer, then drain it. Check the portal loop and arrival floor, both
converter modes, connected pipe runs in all six directions, a quarry assembly, an egg on its mill
and stacked drums. Capture matching views on Fabric and Forge with default lighting.

Run the loader, parity, EMC and GameTest checks in the [README](../README.md#build-and-test).
Server tests cover shapes and state transitions. They cannot verify the rendered frames.

## Sources

All pixels and models are original work for Gridwright under the repository's MIT license.
See [NOTICE.md](../NOTICE.md) for attribution and the clean-room rules.
