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
| Thermal Dynamics | https://github.com/CoFH/ThermalDynamics | `1cb824003705` | 10.3.1 |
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

The jar also carries five Team CoFH add-on mods, from their public repositories, branch `1.19.x`, under the same
"Don't Be a Jerk" License v2 (upstream's `mods.toml` names it "CoFH - Don't Be A Jerk (Learn, Don't Steal)"):

| Mod | Repository | Revision | Mod id provided |
| --- | --- | --- | --- |
| Ensorcellation | https://github.com/CoFH/Ensorcellation | `f5ebfc1c8913` | `ensorcellation` |
| Archer's Paradox | https://github.com/CoFH/ArchersParadox | `9b3c9ec47760` | `archers_paradox` |
| Tools Complement | https://github.com/CoFH/ToolsComplement | `d71448177a89` | `tools_complement` |
| Redstone Arsenal | https://github.com/CoFH/RedstoneArsenal | `d9a4cd73d7bc` | `redstone_arsenal` |
| Thermal Integration | https://github.com/CoFH/ThermalIntegration | `22a975d5c94a` | `thermal_integration` |

These add-ons were added at the repository owner's request, under the same permission arrangement with Team CoFH as
the Thermal Series above. The permission recorded above was asked for and reported for the Thermal Series; Team CoFH
has not been recorded as approving these five add-ons specifically. **The repository owner should confirm with Team
CoFH that the permission covers them before they are distributed.** The same terms apply: the source stays public,
Team CoFH keeps every right to its code and art, and only the Fabric adaptation work (listed in `UPSTREAM.md`) was
written for this repository. Only Team CoFH's official repositories were used.

## Bundled libraries

The Fabric jar nests Team Reborn Energy 2.3.0 (MIT), MixinExtras 0.4.1 (MIT), night-config 3.6.6 (LGPL-3.0) and this
repository's Fluid Physics library (`mods/fluidphysics`).
