# Thermal Series (Fabric)

Team CoFH's Thermal Series for Minecraft 1.19.2, ported to **native Fabric** (Loader 0.16.14,
Fabric API 0.77.0+1.19.2). There is no Forge build and no Forge emulation layer: upstream code that
used Forge capabilities, events or registries was rewritten onto the Fabric Transfer API, Team Reborn
Energy, Fabric events, mixins and the Fabric biome API. [`UPSTREAM.md`](UPSTREAM.md) lists every
replacement.

One jar carries eight upstream projects and provides their mod ids:

| Upstream | Mod id provided | Package |
| --- | --- | --- |
| CoFH Core | `cofh_core` | `cofh.core`, `cofh.lib` |
| Thermal Core | `thermal` | `cofh.thermal.core`, `cofh.thermal.lib` |
| Thermal Foundation | `thermal_foundation` | `cofh.thermal.foundation` |
| Thermal Expansion | `thermal_expansion` | `cofh.thermal.expansion` |
| Thermal Dynamics | `thermal_dynamics` | `cofh.thermal.dynamics` |
| Thermal Innovation | `thermal_innovation` | `cofh.thermal.innovation` |
| Thermal Cultivation | `thermal_cultivation` | `cofh.thermal.cultivation` |
| Thermal Locomotion | `thermal_locomotion` | `cofh.thermal.locomotion` |
| Thermal Dynamics 1.12 (classic ducts) | content namespace `thermaldynamics` | `cofh.thermaldynamics` |

Read [`NOTICE.md`](NOTICE.md) first. The code and art are Team CoFH's under the "Don't Be A Jerk"
license ([`LICENSE`](LICENSE)), ported with Team CoFH's permission as recorded there.

- Mod id `thermal`, version `10.3.1-alpha.1`, license `LicenseRef-CoFH-DBAJ-2`.
- **In progress.** The whole suite compiles on Fabric and its data loads through Fabric's systems,
  but it has not been played through. Energy crosses blocks as Team Reborn Energy, items and fluids
  through the Fabric Transfer API. Gaps (worn-slot tools, recipe viewers,
  fluid fog, machine recipes that gain EMC by design) are in [`PARITY.md`](PARITY.md). EMC values are
  in [`emc/README.md`](emc/README.md).

The classic 1.12 Thermal Dynamics ducts (Fluxducts, Fluiducts, Itemducts, attachments, Viaducts) are being ported
alongside; their status, design and gaps are in [`PARITY.md`](PARITY.md#thermal-dynamics-112-classic-ducts).

## Layout

- `src/main/java`, `src/main/resources`: upstream sources and assets, edited where Forge was used.
- `src/fabric/resources`: Fabric-only data, such as the generated `forge:`/`c:` tag bridges.
- `src/gametestCommon`, `src/gametestFabric`: server GameTests (`thermal_gametest`), kept out of the
  production jar.
- `fabric/`: the Loom build.
- `scripts/`: generators and the jar gate.

## Generated data

Run these after changing upstream data; CI runs each with `--check`.

- `python3 mods/thermal/scripts/convert_conditions.py` turns Forge recipe conditions into
  `fabric:load_conditions`.
- `python3 mods/thermal/scripts/generate_fabric_tags.py` writes the `forge:` ↔ `c:` tag bridges.
- `python3 mods/thermal/scripts/generate_render_layers.py` turns upstream's model `render_type`
  fields into `assets/cofh_core/render_layers.json`, read by the client at startup.
- `python3 mods/thermal/scripts/generate_duct_textures.py` composites the classic duct textures (1.12 built them at
  runtime).
- `python3 mods/thermal/scripts/generate_td_recipes.py` writes the classic Thermal Dynamics recipes.

## Build and test

```sh
./scripts/gradle.sh -p mods/thermal/fabric build
python3 mods/thermal/scripts/check_jar.py
python3 mods/thermal/scripts/convert_conditions.py --check
python3 mods/thermal/scripts/generate_fabric_tags.py --check
python3 mods/thermal/scripts/generate_render_layers.py --check
python3 mods/thermal/scripts/generate_duct_textures.py --check
python3 mods/thermal/scripts/generate_td_recipes.py --check
./scripts/gradle.sh -p mods/thermal/fabric runGametest
```
