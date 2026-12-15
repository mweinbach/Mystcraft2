# Gridwright — clean-room notice

Gridwright is an original Minecraft mod written for this repository. It offers gameplay *in the
style of* Extra Utilities 2 (a player-owned, cable-free power grid, a family of fuel generators, and
a power-consuming transformation machine) so that a 1.19.2 pack can have those mechanics on Forge and
Fabric. It is **not** a port, fork, decompilation or translation of Extra Utilities 2, and it is not
affiliated with or endorsed by Extra Utilities 2 or its author, RWTema.

## Why clean-room

Extra Utilities 2's source repository states "All rights reserved". Its code, textures, models,
sounds and language files therefore cannot be used here. Unlicensed third-party rewrites of it are
treated the same way.

## What was not used

- No Extra Utilities 2 source code was cloned, read, copied, translated or paraphrased.
- No Extra Utilities 2 textures, models, sounds, language files or other assets were used.
- No unlicensed rewrite of Extra Utilities 2 (for example `Hellish-Mods/reignited-utilities`, which
  has no licence) was cloned, read or used.
- The names "Extra Utilities" and `extrautils2` are not used for this mod's name, mod ID, package,
  registry names or assets.

## What was used

Only public descriptions of how the original *behaves* from a player's point of view, reached through
web search summaries of community wiki pages and forum/video descriptions (the FTB wiki pages
themselves refused automated access during this work):

- Grid Power is owned by a player rather than carried by cables; it is a rate, not stored energy.
- Producers (solar and lunar panels, water and wind mills, and others) add power; machines draw it.
- When demand exceeds supply every consumer on the grid stops, rather than some of them.
- Several producers of one type give diminishing returns.
- The generator family burns different item classes (any furnace fuel, food, lava, potions, ender
  items, redstone) into a standard energy unit, and the "resonator" turns items into other items
  using Grid Power.
- Transfer nodes sit on an inventory or tank and push its contents along pipes to other inventories
  on the network; retrieval nodes pull the other way; upgrades make them faster, move whole stacks or
  let them mine, place, pump and pour at their front; filters limit what moves.

Every number, formula, recipe, item and block name in Gridwright (GP outputs, diminishing-returns
constant, generator rates and durations, buffer sizes, resonator costs and times, crafting recipes)
was chosen for this repository and balanced against its other ports. Where the result resembles the
original's behaviour, that is because it implements the same publicly described idea, not because
any of the original's data was copied.

### Phase 2b (utility items and blocks), 2026-10-23

The same rules applied. The live pages could not be fetched (no network access from the build
machine, and the search tool often answered from its own summary of the wikis rather than a fetched
page), so these are the public, player-facing descriptions that were used, with where they came from:

- Angel Ring: creative-style flight while carried, drawing the owner's Grid Power, lost when the grid
  is short. Search summaries of the FTB Wiki page "Angel Ring (Extra Utilities 2)" and its "Grid
  Power" page. Gridwright's cost (16 GP, only while flying) is its own.
- Golden Lasso: right-click a passive creature to carry it, right-click a block to let it out; no
  hostile creatures, players or bosses. Search summaries of the FTB Wiki "Golden Lasso" page.
- Builder's Wand and Destruction Wand: place, or break, up to 9 blocks matching the clicked block on
  the clicked face. Search snippets of <https://ftb.fandom.com/wiki/Builder%27s_Wand_(Extra_Utilities_2)>
  and <https://ftb.fandom.com/wiki/Destruction_Wand>.
- Watering Can: filled from water, held down on plants to give them extra growth ticks in a small
  area. Search summaries; the area, rate and capacity are Gridwright's.
- Bag of Holding: a portable double chest; a bag cannot go inside a bag. Search summaries.
- Drums: one fluid each, kept when broken; 16, 256, 4,096 and 65,536 buckets. Search snippets of
  <https://ftbwiki.org/Drum_(Extra_Utilities_2)>.
- Trash cans: an item can that voids anything piped in, and fluid and energy versions. Search summaries.
- Compressed blocks: nine make one of the next tier and one crafts back to nine; cobblestone to
  octuple (9^8), dirt to quadruple, gravel and sand to double, netherrack to sextuple. Search summaries
  of the FTB Wiki "Compressed Cobblestone" page.
- Spikes: wooden spikes never kill, iron spikes kill without experience, better spikes count as a
  player's kill (experience and player-only drops). Search summaries; the summaries disagreed on
  which of golden and diamond gives what, so Gridwright gives both the player-kill credit and makes
  diamond hit harder.
- Sound muffler: quietens sounds within about 8 blocks. Search summaries (which were unsure whether
  this block is in Extra Utilities 2 or only its predecessor).
- The **Pocket Workbench** (a carried crafting table) is Gridwright's own reading of "crafting
  blocks/table-style items" in its plan; the summaries found no such item in Extra Utilities 2.
- **Wards** (spawn ward, greater spawn ward, ender ward) are Gridwright's own design, added to the
  phase at the coordinator's request. The idea of a placed block that keeps hostile spawns or
  endermen out of an area is a common one across mods and was taken only as that general idea; no
  page about any particular mod's ward or spawn-blocking block was consulted. Radii, GP cost and
  recipes are Gridwright's.

No textures, models, sounds, language strings or recipe layouts were taken from any of these pages;
every value and recipe above was chosen for this repository.

### Phase 2c: quarries and mechanical blocks

Again only public behaviour descriptions, read as web-search summaries (2026-10-23) of the FTB wiki
pages *Ender Quarry*, *Ender Quarry Upgrades*, *Ender-Marker*, *Quantum Quarry* and *Quantum Quarry
Actuator*, r/feedthebeast threads about setting them up, and general descriptions of Extra Utilities
2's *Mechanical User* and *Mechanical Miner*:

- The ender quarry (an Extra Utilities 1 block) mines everything inside a closed loop of fences (any
  shape, one height, quarry beside the fence), down to bedrock, with silk touch, fortune and speed
  upgrades that raise its energy cost per block.
- The quantum quarry mines a world generated for it, not real terrain, so it yields worldgen ores
  including modded ones; it needs actuator blocks around it, a lot of power, and a biome marker picks
  the biome it mines.
- The mechanical miner breaks the block in front of it and the mechanical user right-clicks with the
  items it holds; both act through a fake player tied to their owner, so protection mods can refuse
  them.

Gridwright's versions are its own designs and differ where noted in [`docs/PARITY.md`](docs/PARITY.md):
the virtual world is a weighted table (no dimension, no chunk generation), every cost, rate, weight,
recipe and limit was chosen here, upgrades are items in slots, and the ender quarry leaves its hole
open.

### Phase 2c: Deep Dark

Sources: web search summaries of the FTB wiki pages "Portal to the Deep Dark (Extra
Utilities 2)" and "Deep Dark (Extra Utilities 2)", the Extra Utilities 2 wiki's Deep Dark page and
the mod's CurseForge description; no pages were scraped and no code or data was viewed.

- A portal block is right-clicked to travel to the Deep Dark, and using a portal in the Deep Dark
  returns you to the Overworld; a portal is there on arrival so you can get back.
- The Deep Dark is an underground, cave-like dimension of stone with no natural light.
- It has more ores than normal, and hostile mobs spawn there more often.
- Staying in the dark is described as harmful to players (Gridwright deliberately does not do this).

The Deep Dark's terrain, cavern shape, heights, ore counts, mob weights, search and carving rules,
cooldown, recipe and art were all designed for this repository; vanilla 1.19.2 worldgen pieces (ore
features, the `cave_cheese` noise and the noodle-cave density function) are referenced by registry
id rather than copied.

### Phase 2d (power extras), 2026-10-24

The same rules applied, and again only web search summaries of public wiki and forum descriptions were
available. These player-facing descriptions were used:

- Fire, lava and manual mills: GP producers that run while fire is under them, while lava touches
  them, or while a player holds right-click on them. Search summaries of the FTB Wiki "Grid Power" and
  generator/mill pages. Which faces count, the outputs (8, 4 per side up to 16, 16 GP), the crank's
  wind-up and hunger cost, and the "real player only" rule are Gridwright's.
- Dragon egg mill: produces GP while a dragon egg sits on it. Search summaries; 64 GP is Gridwright's.
- Rainbow generator: produces a large amount of GP only while every kind of generator is running near
  it. Search summaries. The 9x9x9 area, the one-second "running" window, the 128 GP and the rule that
  two rainbow generators within 8 blocks stop each other are Gridwright's.
- Generator upgrades that make a generator burn faster. The general idea only; Gridwright's overclock
  trades efficiency for speed (each upgrade adds the base rate and costs a tenth of the total energy)
  so it can never create energy.
- The **power converter** (GP to Forge Energy / Team Reborn Energy and back) is Gridwright's own
  design, requested by the coordinator. No page about any mod's GP or RF converter was consulted; its
  4 energy per GP, 16 energy per GP, buffer and rates were chosen so a round trip keeps at most 25%.
- Recipe viewer plugins were written against the public APIs only: JEI's `IModPlugin` / `@JeiPlugin`
  and `jei_mod_plugin` entrypoint (mezz/JustEnoughItems, MIT), REI's `REIClientPlugin` /
  `@REIPluginClient` and `rei_client` entrypoint (shedaniel/RoughlyEnoughItems, MIT) and EMI's
  `EmiPlugin` / `@EmiEntrypoint` and `emi` entrypoint (emilyploszaj/emi, MIT), read from their
  published API jars' class signatures and public documentation. None of these libraries is shipped.

No textures, models, sounds, language strings or recipe layouts were taken from any of these pages;
every value and recipe above was chosen for this repository.

### Phase 3 (generator family, automation), 2026-10-24

The same rules applied: web search summaries of public pages only, with no code, data, art or
language files viewed. Searches also returned two third-party remakes, "Excessive Utilities" and
"Extra Utilities: Reutilized"; their licences are unclear, so they were treated like
reignited-utilities and not used.

- The rest of the generator family: the machine registry names that CraftTweaker's and GroovyScript's
  public documentation list for Extra Utilities 2 (`generator_tnt`, `generator_pink`,
  `generator_netherstar`, `generator_death`, `generator_enchant`, `generator_slime`, `generator_ice`,
  `generator_dragon`) and the FTB Wiki page *Halitosis Generator* (burns dragon's breath). Only the
  idea that a generator of each kind burns that class of item was used: every fuel list, rate,
  duration and recipe is Gridwright's, as are the enchant generator's returning the item without its
  enchantments and the pink generator's item tag. The rainbow generator now needs all fifteen kinds;
  its 512 GP is Gridwright's.
- Chunk loading ward: an FTB forum thread about crafting the Extra Utilities 2 chunk loading ward,
  which mentions a villager "under contract" caught with the golden lasso. Gridwright's ward is
  contracted by using it with a lasso holding a villager rather than through a recipe; its 3x3 area,
  4 GP per chunk, grace period and per-player game rule are Gridwright's.
- Mechanical crafter: the FTB Wiki page *Mechanical Crafter* (an autocrafter on Grid Power).
  Gridwright's "the grid is the pattern" design, its refill rules and its GP cost are its own.
- Cursed lasso: like the golden lasso but for hostile creatures (public descriptions of Extra
  Utilities 2's lassos). Gridwright's version also takes passive creatures and refuses the same
  bosses as the golden lasso.
- Energy transfer node and node redstone control: the general idea of a transfer node that moves
  energy along pipes; rates, upgrade effects and the three redstone modes are Gridwright's.

No textures, models, sounds, language strings or recipe layouts were taken from any of these pages.

Sources (search results, 2026-10-24):
<https://docs.blamejared.com/1.12/en/Mods/ExtraUtilities2/CustomMachines/IMachineRegistry>,
<https://cleanroommc.com/groovy-script/mods/extrautils2/generator>,
<https://ftb.fandom.com/wiki/Halitosis_Generator>, <https://ftb.fandom.com/wiki/Mechanical_Crafter>,
<https://forum.feed-the-beast.com/threads/extra-utilities-2-chunk-loading-ward.195723/>.

### Grid Power sharing, 2026-12-14

The same rules applied. No code, data, art or language files were viewed. The only outside input was
one web search summary of public player-facing pages (the FTB Wiki *Grid Power* pages and a Reddit
thread). It said the original has a chat command that lets a player give another player one-way
access to their Grid Power, and that two players must each share with the other to pool power both
ways.

Gridwright does not copy that design. Its design is the repository's own, from the coordinator's
request ("a new command for Gridwright to share GP from generators" with other players):

- the `/gridwright share add|accept|deny|remove|leave|list` command tree and its wording;
- consent-based groups that the invitee must accept, and invites that lapse after 5 minutes;
- full pooling into one grid instead of one-way access;
- owner hand-over, disbanding at one member, and precedence over scoreboard teams;
- storage in world saved data.

Every translation string was written for this repository.

## Art

[The production generator](scripts/generate_textures.py) draws Gridwright's own native 128px
block and item art. It shares the original palette and drawing functions in
[`texture_study_assets.py`](scripts/texture_study_assets.py) with the
[optional static model study](docs/texture-plan.md). The installed art uses original
[material surfaces and fittings](scripts/surfaces.py), [producer art](scripts/producer_art.py),
[utility blocks](scripts/utility_textures.py), [inventory sprites](scripts/inventory_art.py)
and [machine animations](scripts/power_textures.py). The drawing code rasterizes paths directly
at 128px. The optional study retains its original 32px canvases.
The compact panel, water wheel and windmill models were authored for this project, using the
study as a starting point. Machine screens still use plain rectangles.

All of this art, including the optional study, uses Gridwright's MIT license. No external
art, models, Extra Utilities 2 screenshots or assets were used. The study's offline comparison
sheets render this repository's own assets. The optional resource pack contains static alternatives
and additional model proposals. It is outside the production resource roots.

## Name and ID check

Before choosing the name "Gridwright" and the mod ID `gridwright` (2026-10-23):

- Modrinth search for "gridwright" returned no projects, and `modrinth.com/mod/gridwright` was 404.
- CurseForge slug lookup for `gridwright` (via the public cfwidget API) found no project.
- GitHub repository search for "gridwright minecraft" returned no results.

## Licence

Gridwright's code and art are released under the MIT licence in [`LICENSE`](LICENSE). The bundled
Team Reborn Energy library in the Fabric JAR is MIT-licensed by its authors.
