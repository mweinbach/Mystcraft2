# Thermal Series port: notice and provenance

This directory contains a port of Team CoFH's Thermal Series for Minecraft 1.19.2 from Forge to Fabric.

## Upstream

All code and assets come from Team CoFH's public repositories, branch `1.19.x`:

| Mod | Repository | Revision | Upstream version |
| --- | --- | --- | --- |
| CoFH Core | https://github.com/CoFH/CoFHCore | `58b83bd0ef16` | 10.3.x |
| Thermal Core | https://github.com/CoFH/ThermalCore | `a6844ec60c81` | 10.3.x |
| Thermal Foundation | https://github.com/CoFH/ThermalFoundation | `55fdee67b26b` | 10.3.x |
| Thermal Expansion | https://github.com/CoFH/ThermalExpansion | `dd34d744a219` | 10.3.1 |
| Thermal Innovation | https://github.com/CoFH/ThermalInnovation | `4ba5918df437` | 10.3.0 |
| Thermal Cultivation | https://github.com/CoFH/ThermalCultivation | `5205a6fd464d` | 10.3.0 |
| Thermal Locomotion | https://github.com/CoFH/ThermalLocomotion | `5c2c76f4c892` | 10.3.0 |

©2012-2021 Cult of the Full Hub / Team CoFH / CoFH. Original authors: King Lemming, covers1624 and the Team CoFH
contributors.

## License and permission

Team CoFH publishes these repositories under the CoFH "Don't Be a Jerk" License v2 (`LICENSE`, copied verbatim from
upstream). That license reserves all rights and does not on its own allow redistributing the code in its entirety.

This port is distributed with Team CoFH's permission. On 2026-12-14 the repository owner (Max) asked Team CoFH on the
CoFH Discord (https://discord.gg/uRKrnbH) whether the Thermal Series could be ported to Fabric in this repository and
reported that Team CoFH agreed.

Per the license, this port's source stays public in this repository, Team CoFH keeps every right to its code and art,
and this port claims no ownership of either. Only the Fabric adaptation work (the changes listed in `UPSTREAM.md`)
was written for this repository.

## CoFH add-ons

The jar also carries eight Team CoFH add-on mods, from their public repositories, branch `1.19.x`, under the same
"Don't Be a Jerk" License v2 (upstream's `mods.toml` names it "CoFH - Don't Be A Jerk (Learn, Don't Steal)"):

| Mod | Repository | Revision | Mod id provided |
| --- | --- | --- | --- |
| Ensorcellation | https://github.com/CoFH/Ensorcellation | `f5ebfc1c8913` | `ensorcellation` |
| Archer's Paradox | https://github.com/CoFH/ArchersParadox | `9b3c9ec47760` | `archers_paradox` |
| Tools Complement | https://github.com/CoFH/ToolsComplement | `d71448177a89` | `tools_complement` |
| Redstone Arsenal | https://github.com/CoFH/RedstoneArsenal | `d9a4cd73d7bc` | `redstone_arsenal` |
| Thermal Integration | https://github.com/CoFH/ThermalIntegration | `22a975d5c94a` | `thermal_integration` |
| Oh My Gourd | https://github.com/CoFH/OMGourd | `53354c821ac1` | `omgourd` |
| Uneffectual | https://github.com/CoFH/Uneffectual | `d56e082ca162` | `uneffectual` |
| No Night Vision Flashing | https://github.com/CoFH/NoNVFlash | `58f202f2ac6c` | `no_nv_flash` |

These add-ons were added at the repository owner's request, under the same permission arrangement with Team CoFH as
the Thermal Series above. The permission recorded above was asked for and reported for the Thermal Series; Team CoFH
has not been recorded as approving these eight add-ons specifically. **The repository owner should confirm with Team
CoFH that the permission covers them before they are distributed.** The same terms apply: the source stays public,
Team CoFH keeps every right to its code and art, and only the Fabric adaptation work (listed in `UPSTREAM.md`) was
written for this repository. Only Team CoFH's official repositories were used.

## Thermal Dynamics 1.12 (classic ducts)

The 1.19 Thermal Dynamics module (https://github.com/CoFH/ThermalDynamics, `1cb824003705`) was ported earlier and has
been removed; no files from it remain in the jar.

The `thermaldynamics` content (package `cofh.thermaldynamics`, assets and data under the `thermaldynamics` namespace)
is a port of Team CoFH's Thermal Dynamics for Minecraft 1.12:

| Mod | Repository | Revision | Upstream version |
| --- | --- | --- | --- |
| Thermal Dynamics (1.12 legacy) | https://github.com/CoFH/ThermalDynamics-1.12-Legacy | `c9b70757b1a6` (branch `1.12`) | 2.5.6 |

The Warp Itemduct, Omniduct and Luxduct, which 1.12 left unregistered, were finished with reference to the `1.7.10`,
`1.10.2` and `1.11.2` branches of the same repository (behaviour only; see `PARITY.md`).

Its code is © Team CoFH under the same "Don't Be a Jerk" license; its art and sounds (duct, attachment, GUI and item
textures, `woosh.ogg`) are © Team CoFH under Creative Commons Attribution-NonCommercial-ShareAlike 4.0
(https://creativecommons.org/licenses/by-nc-sa/4.0/), and the generated duct textures in
`textures/block/duct/generated` are derived from them under the same license. Only Team CoFH's official
repositories were used as references.

The 1.12 code was added at the repository owner's request under the same permission arrangement recorded above.
That arrangement was reported for porting the Thermal Series to Fabric; the repository owner should confirm with
Team CoFH that it also covers redistributing this 1.12 legacy code. This notice does not claim that Team CoFH
approved the 1.12 port specifically.


Legacy and derived code (same license and permission caveat as the add-ons above):

- Dispenser behaviours for cauldrons and composters and the composter side storage are derived from Team CoFH's
  Capable Cauldrons (https://github.com/CoFH/CapableCauldrons, branch 1.19.x,
  0e7eff01f81cafc595041f80576eaa15358b86a4) and Capable Composters (https://github.com/CoFH/CapableComposters,
  branch 1.19.x, c8cc3497f760467717c0a8f2170fa1a9337a3c55), © Team CoFH, "Don't Be a Jerk" License v2.
- The Harvest Scythe, Seed Bag, Excavation Beam, the Fluxbore/Fluxsaw Tunnel and Cube modes, Fluxsaw shearing and
  the Smelting/Insight augments come from Thermal Cultivation 1.12 (https://github.com/CoFH/ThermalCultivation-1.12-Legacy,
  1.12, 964ee8509842d44d8b97fe936b403dcdf2225d9e), Thermal Innovation 1.12
  (https://github.com/CoFH/ThermalInnovation-1.12-Legacy, 1.12, 9aade135e8055cc22b39ebcddd46efbe8d8856db) and CoFH
  Core 1.12 (https://github.com/CoFH/CoFHCore-1.12-Legacy, 1.12, 3119c11b853a04a5ff8fa76b97199291f6a40699), © Team
  CoFH. Textures `harvest_scythe.png`, `seed_bag.png`, `excavation_beam*.png` are 1.12's; the two Tool augment
  textures are derived from Thermal's augment art. Rich Phyto-Soil's textures are Thermal Cultivation 1.12's
  `soil_rich`/`soil_rich_top` (charged states overlaid with Phyto-Soil's charge animation); the Flux Pump's textures and
  models are modern Thermal Innovation's (https://github.com/CoFH/ThermalInnovation, 1.19.x,
  4ba5918d), which never registered the item.
- Right Click Harvest (Jamalam, MIT) is an optional runtime integration; no code of it is included (its config is read
  reflectively).

## Thermal Expansion / Foundation 1.12 (classic)

The `thermalexpansion` and `thermalfoundation` content (packages `cofh.thermalexpansion`, `cofh.thermalfoundation`,
assets and data under those namespaces) is a port of Team CoFH's Minecraft 1.12 Thermal Expansion and Thermal
Foundation, with blocks 1.12 dropped taken from the 1.7.10 branch of the same repositories:

| Mod | Repository | Revision |
| --- | --- | --- |
| Thermal Expansion (1.12 legacy) | https://github.com/CoFH/ThermalExpansion-1.12-Legacy | `92b52710c19f` (branch `1.12`); branch `1.7.10` (`5f673af7`) for the Tesseract and other 1.7.10 blocks |
| Thermal Foundation (1.12 legacy) | https://github.com/CoFH/ThermalFoundation-1.12-Legacy | `4f088d8` (branch `1.12`) |
| CoFH Core (1.12 legacy) | https://github.com/CoFH/CoFHCore-1.12-Legacy | `3119c11` (branch `1.12`) |
| CoFH Core (1.7.10) | https://github.com/CoFH/CoFHCore-1.12-Legacy | `4be193a` (branch `1.7.10`): `RegistryEnderAttuned` (the Tesseract's frequency registry and packets, rewritten) and the `info.cofh.*` translations the Tesseract screen uses |
| CoFH Lib (1.7.10) | https://github.com/CoFH/CoFHLib | `6b24c7d` (branch `1.7.10`, LGPLv3): `cofh.lib.transport` (`EnderRegistry`, `ServerEnderChannelRegistry`), used as the reference for the rewritten Tesseract registry; no CoFH Lib code is copied |

Their code is © Team CoFH under the "Don't Be a Jerk" license; their art, sounds and translations (block, item and
GUI textures, sounds, `.lang` files) are © Team CoFH under Creative Commons Attribution-NonCommercial-ShareAlike 4.0
(https://creativecommons.org/licenses/by-nc-sa/4.0/). Only Team CoFH's official repositories were used. The
elemental fluid bucket icons (`textures/item/bucket`) were composited by the port from modern Thermal's redstone bucket
and the 1.12 fluid textures, under the same terms.

As with Thermal Dynamics 1.12, this legacy code was added at the repository owner's request under the permission
arrangement recorded above, which was reported for porting the Thermal Series to Fabric. The repository owner should
confirm with Team CoFH that it also covers this 1.12 and 1.7.10 legacy code; this notice does not claim that Team
CoFH approved it specifically.

## Bundled libraries

The Fabric jar nests Team Reborn Energy 2.3.0 (MIT), MixinExtras 0.4.1 (MIT), night-config 3.6.6 (LGPL-3.0) and this
repository's Fluid Physics library (`mods/fluidphysics`).
