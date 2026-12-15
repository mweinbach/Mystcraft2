# ProjectE for Minecraft 1.19.2

An unofficial, in-progress port of [ProjectE](https://github.com/sinkillerj/ProjectE) 1.1.0 (the last 1.19.2 release,
tag `PE1.1.0`) to **Fabric** from upstream's own sources, for Tekxit 4. Upstream ProjectE is Forge-only; this
repository's Forge build was removed in December 2026, and the port's Forge API layer was replaced by native Fabric
code the same month. The mod id stays `projecte`, so pack configs, KubeJS scripts, data
packs (`pe_custom_conversions`) and other mods' ProjectE integrations see the same names as upstream.

Upstream attribution and every edit to upstream files are in [UPSTREAM.md](UPSTREAM.md), credits in
[NOTICE.md](NOTICE.md), and what has been verified in [PARITY.md](PARITY.md).

| Loader | Requirements | EMC storage and items | Accessory slots |
| --- | --- | --- | --- |
| Fabric | Loader 0.16.14+, Fabric API 0.77.0+1.19.2; Commons Math, Night Config, maven-artifact and fabric-permissions-api bundled | ProjectE's API; items through the Transfer API | Trinkets (optional) |

Item Alchemy keeps its own EMC
values and player knowledge. The Fabric build runs beside it in Tekxit 4, and also with it removed
([tekxit4-testing.md](../../docs/tekxit4-testing.md#projecte-fabric-port-in-tekxit-4-2026-10-24)).

## Status

All four phases are done. Every upstream item, block and mechanic, from the EMC mapper and transmutation to the matter
tools, rings, amulets, pedestal, explosives and fuels, has a GameTest of its core effect. The Trinkets slots have GameTests too. Every Fabric port's CI GameTests compare live ProjectE EMC with the port's
expected values. In Tekxit 4 the Fabric jar boots on the dedicated server and in the client, with and without Item
Alchemy. The client opens ProjectE's screens and shows its EMI recipes, EMC tooltips and key bindings.
[PARITY.md](PARITY.md) has the phase plan, the test list and what remains unverified: in-screen interaction, HUD,
and renderers.

Do not install the JAR in a world you care about.

## Sharing knowledge and EMC (`/projecte share`)

Not in upstream ProjectE. Players can join a share group: everyone in it has one EMC balance and one set of learned
items, used by the Transmutation Table and Tablet, the Tome of Knowledge, `/projecte emc`, `/projecte knowledge`,
`/projecte clearknowledge` and anything else that reads a player's knowledge (`PECapabilities.KNOWLEDGE_CAPABILITY` or
`ITransmutationProxy`). Each player keeps their own transmutation input and lock slots, since they hold real items.
Every player may use these commands (permission node `projecte.command.share`, allowed by default):

| Command | Who | Effect |
| --- | --- | --- |
| `/projecte share add <player>` | anyone not a member of someone else's group | Invites an online player. The invite lasts 5 minutes and is dropped if either player disconnects. |
| `/projecte share accept [<owner>]` | the invited player | Joins the inviter's group (creating it on the first accept; the owner must be online then). The owner can be left out when there is only one invite. |
| `/projecte share deny [<owner>]` | the invited player | Declines the invite. |
| `/projecte share remove <player>` | the owner | Removes a member, online or offline. |
| `/projecte share leave` | a member | Leaves the group. For the owner this is `disband`. |
| `/projecte share disband` | the owner | Ends the group. |
| `/projecte share list` | anyone | Shows your group, its EMC, who is online and pending invites. |

EMC is moved between players and the group, never copied or destroyed:

- **Creating a group** (the first accepted invite) moves the owner's EMC and learned items into the group.
- **Joining** adds the member's EMC to the group's and their learned items to the group's. Their own balance becomes 0.
- **Leaving or being removed**: the player keeps a copy of everything the group knows, but the EMC stays with the
  group, so they start again with 0 EMC.
- **Disbanding**, or the last member leaving: the owner keeps everything the group knows and all of its EMC; members
  keep copies of the knowledge.
- A player who is offline when this happens gets their copy (and, for the owner, the EMC) at their next login.

A player can be in only one group. Groups are saved with the world in `data/projecte_shared_knowledge.dat`, so they
last through logouts and restarts. Operators' `/projecte emc` and `/projecte knowledge` commands act on the group of
the player they name, and every online member's client is sent the change, so open transmutation screens update.

## Build and test

```sh
./scripts/gradle.sh -p mods/projecte/fabric build    # jar: mods/projecte/fabric/build/libs
python3 mods/projecte/scripts/check_jar.py           # after the build
./scripts/gradle.sh -p mods/projecte/fabric runGametest
./scripts/gradle.sh -p mods/projecte/fabric runGametest -PwithMekanism   # beside the Mekanism port
./scripts/gradle.sh -p mods/projecte/fabric runGametest -PwithPortingLib # beside Porting Lib
./scripts/gradle.sh -p mods/projecte/fabric runGametest -PwithTrinkets   # adds the trinket-slot tests
python3 mods/projecte/scripts/generate_fabric_tags.py --check
```

The Fabric `build` includes `checkFabricClashes`, which fails if ProjectE's mixins add a method to a vanilla class
that Porting Lib also adds, or patch a call Porting Lib patches (see [UPSTREAM.md](UPSTREAM.md)).

## Layout

| Path | Contents |
| --- | --- |
| `src/main` | Upstream ProjectE API, code, assets and generated data |
| `src/fabric` | Fabric metadata, access widener, entrypoints, mixins, the slot inventories (`ports.projecte.inventory`) and fake players, the Trinkets-backed Curios replacement and the tag bridges |
| `src/test` | Upstream's JUnit tests |
| `src/gametestCommon`, `src/gametestFabric` | The port's GameTests, a development-only mod |
| `fabric/` | The isolated Loom build. |
| `scripts/` | Fabric tag-bridge generator and the jar gate |
