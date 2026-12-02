# Contributing

Target Minecraft 1.19.2 and Java 17. **Fabric is the primary loader** for every
port (Fabric Loader 0.16.14, Fabric API 0.77.0+1.19.2, Loom 1.7.4); optional
Forge variants use Forge 43.5.0. ICBM, Fluid Physics, and MetalRender are
Fabric-only; Mystcraft, JurassiCraft, BuildCraft, Advanced Genetics, Extreme
Reactors, Gridwright, Mekanism, ProjectE, and AgriCraft build for Fabric from
their `fabric/` Gradle roots and for Forge from the root build. Keep each port
in `mods/<mod-id>` and put its dependencies in that project's `build.gradle`.
Change `gradle/forge-mod.gradle` only for behavior shared by all Forge ports.

Before opening a pull request:

```sh
python3 scripts/ports.py check
python3 scripts/emc.py check
python3 -m unittest discover -s scripts/tests -v
```

Then build and test the affected port(s) on Fabric first, and on Forge +
`check_loader_parity.py` for dual-loader ports; `AGENTS.md` lists the exact
commands for every port.

For gameplay changes, also run the affected mod's client and dedicated server.
Describe what you tried and any known failures. Include regression tests for
ported logic where they exercise behavior; use the port's loader GameTests when world state
matters. The starter contains no gameplay tests.

Use commit scopes such as `feat(mystcraft): ...` or `build(workspace): ...`.
Record the upstream URL and imported revision, preserve license notices, and
update the port README and `port_status` as implementation progresses.
Upstream projects may require their own contributor agreements for patches sent
back to them. The archived Mystcraft CLA automation does not run for this collection.
