## Fabric: what runs

The Fabric JAR loads on a dedicated server and in a development client. Its entry points construct Mekanism and fire
Forge's mod-bus events in Forge's order; configs, the network channels and menus work, and entity spawn packets are
wired but not yet exercised. In the
client the enrichment chamber, crusher, energized smelter and metallurgic infuser process their recipes, powered by
creative energy cubes directly and through universal cables, and energy cubes and transmitters render with their
OBJ and custom models. The basic smelting factory's screen opened with its three slots, energy bar and sorting tab.
The infusion bar, gas bar, sawmill's second output row and the wider ultimate factory screen were not opened.
Osmium, tin, lead, uranium, fluorite and salt generate in biomes tagged
`#minecraft:is_overworld`. Fabric reads the shared `forge/biome_modifier` files and adds the placed features those
modifiers contribute, at the same decoration step. Vein size, height, attempts per chunk and the generate toggles are
the shared placement modifiers. Mekanism fluids render from their fluid-type client extensions: each still and flowing
fluid is registered with Fabric's fluid render handler (still texture, flowing texture, overlay and tint) and on the
translucent block render layer, and those textures are stitched into the block atlas that bucket models and fluid
gauges sample. `shouldDisplayFluidOverlay` is called for each Mekanism block's default state, and blocks that return
true (structural glass) are marked transparent so the overlay sprite is drawn against them. Client ticks, the HUD,
fog, living-entity and arm rendering, armor layers, block highlighting, in-game key and scroll input, client level
load and unload, and the client recipe-cache refresh are wired (see below). An anchor upgrade keeps that machine's chunk loaded,
and the same tickets come back when the level loads.
Factories for all nine recipe types and four tiers place their tiles. A basic smelting factory smelts one item in
each of its three slots in the same operation, auto-sort spreads one input stack across those slots, and an advanced
tier installer replaces the block while keeping the items, stored energy and auto-sort flag. The chemical infuser,
oxidizer, dissolution chamber, washer, crystallizer, purification chamber, chemical injection chamber, rotary
condensentrator, pressurized reaction chamber, isotopic centrifuge and solar neutron activator each run one recipe.
Gases and slurries move through the Forge capabilities and the Fabric lookups. The chemical infuser screen,
with its input gauges, output gauge, energy bar and configuration tabs, opened in the development client.
The nutritional liquifier turns one dried kelp into 50 mB of nutritional paste,
the pigment extractor pulls red pigment from red wool, the pigment mixer combines red and yellow into orange, the
painting machine paints dye base into red dye, and the antiprotonic nucleosynthesizer turns a tin ingot and
antimatter into an iron ingot. Pigments move through the pigment lookup. The pigment extractor screen, with its input slot,
progress bar, pigment gauge, drain slot, energy bar and configuration tabs, opened in
the development client; the other chemical machine screens were not opened. A dynamic tank shell of
casing, structural glass and one valve forms at 3×3×3, rejects a missing block or a 2×2×2, and moves fluid through
the valve's loader fluid API. Breaking the blocks and loading their saved cache brings the fluid and the container
edit mode back. The master's render box is that structure. In the development client that formed tank draws the fluid
it is holding through the structural glass. An induction matrix of induction casing, one port, one basic cell and one
basic provider forms at 3×3×4. A missing block, a 2×2×2 shell and stone inside the shell do not. The port moves
energy through Forge Energy and Team Reborn Energy at the provider's transfer rate, and only in the direction its
input or output mode allows. A casing block does not accept energy. An energy tablet in the port's charge slot is
charged from the matrix, and cobblestone is refused. Breaking the blocks and loading their saved data brings the
cell's energy back, and the reloaded port can output it. The master's render box is that structure. Upstream 10.3.9
has no separate induction-matrix renderer, so the formed structure is the casing and port models. The development
client draws that formed casing and port. A formed industrial turbine in that client draws its rotor and blades
through the structural glass. A thermoelectric boiler (`ThermoelectricBoilerGameTests`) forms at 3×5×3 with one
superheating element under a disperser plane and one valve. It rejects a missing block, a 2×2×2, a shell with no
disperser, and a superheating element above the disperser. Water enters through the valve's loader fluid API.
Superheated sodium enters through the gas handler, and the steam produced each tick is the boil rate that temperature,
heat capacity and the superheating element allow. Heat inserted through the casing's heat handler — Forge's heat
capability, and on Fabric the `mekanism:heat_handler` lookup — boils water with no coolant in the tanks. Steam leaves
through the gas handler when the valve is set to output steam; an input valve gives none up. Saved water, steam,
heated and cooled sodium, the temperature and the valve mode come back after the blocks are removed and their NBT is
loaded. The master's render box is the structure. In the development client a formed boiler shows its casing
and valves in input, steam-output and coolant-output modes, and the boiler screen opens. The water and steam
bodies use the same multiblock renderer as the dynamic tank. Boiler casing is opaque, so those bodies are not
visible from outside the shell. A thermal evaporation plant (`ThermalEvaporationGameTests`) forms at 4×3×4. The
frame and floor are thermal evaporation blocks, the walls are structural glass, and the roof centre is the 2×2
opening. One valve and one controller complete it. A missing corner and a 3×3×3 are placed with a block of air
between them so they do not merge; neither forms, the unformed valve accepts no water, and replacing the corner
forms the first plant while the small one stays unformed. Water enters through the valve's loader fluid API. The
casing accepts none, and the valve does not give the input fluid back. Heat through the valve's heat handler —
Forge's heat capability, and on Fabric the `mekanism:heat_handler` lookup — raises the temperature. Water becomes
brine, and brine becomes lithium, at ten millibuckets of input per one of output, scaled by the temperature
multiplier. Saved water, brine and heat come back after the blocks are removed and their NBT is loaded. The
controller is the master and its render box is the structure. An advanced solar panel on a top corner is the
upstream passive heat source; these tests heat the valve directly and do not place one. In the Fabric development
client a formed plant shows its lit controller, and the input fluid renders through the structural glass. In the
development client `/mek build fission` built an 18×18×18 reactor. Reactor glass shows the casing frame and a
checkerboard of fuel assemblies and control rods. A separate development client built a fueled 5×6×5 reactor and
stood against the south glass. The fuel-assembly column and its control rod are visible, a cyan burn glow surrounds
the column, and water sits in the bottom of the shell. That frame does not include the reactor screen. Opening
the screen on that client covers the column; its coolant gauge holds water and its fuel gauge holds fissile fuel. In the development client `/mek build sps` built a 7×7×7
shell. Structural glass shows the casing frame and the empty corner cells of each face. The build has no port and
no coil, so the orb and the coil bolts were not drawn. A digital miner (`DigitalMinerGameTests`) with radius 1 mines an iron ore its item filter accepts and leaves a coal
ore beside it. The raw iron is on the back output port, read through Forge's item capability and, on Fabric,
`ItemStorage`. With auto-eject on, that drop moves into a chest one block past the output port through the same item
API. A `forge:ores/iron` tag filter selects the iron ore and leaves the coal ore. A filter that requires cobblestone
takes that cobblestone from the top input port and leaves cobblestone where the ore was. Silk touch yields the iron
ore block instead of raw iron. An anchor upgrade keeps the miner's chunk loaded. Dropping the runtime ticket and
loading the saved one brings it back, and removing the miner drops the ticket. The area preview's render box is the
mining volume while the preview is on, and the block's own box while it is off. In the Fabric development
client, right-clicking a placed digital miner opens its screen. The screen shows Idle, the search state and the
blocks left to mine, with the eject, pull and silk switches and the config, start and stop buttons. In that client `/mek build fusion` built a 5×5×5 reactor.
The frame and its holes are visible, and the controller is the top centre. The reactor was not fueled, so the plasma
was not drawn, and the controller screen was not opened. A basic logistical transporter pulls items from a chest
and pushes them into a second chest (`TransporterGameTests`). Those chests are the loader item inventory: Forge's
item handler, and on Fabric `ItemStorage.SIDED`. A logistical sorter facing the line applies an item filter that
colours iron red and a tag filter for `forge:ingots/gold` that colours gold dark blue, the blue entry in the
transporter colour list. Iron reaches the chest beyond the red transporter and gold the chest beyond the dark-blue
one. Dirt matches neither filter. Auto-eject is off, so the dirt stays in the source. A diversion transporter in
high mode leaves its output side closed while unpowered, and the item stays in the source; a redstone block beside
it powers that side and the item is delivered. A restrictive transporter is taken once the chest on the basic path
is full. A basic mechanical pipe pulls 500 mB of water from one fluid tank and pushes it into another. A basic
pressurized tube pulls 1,000 hydrogen from a chemical tank with eject off and pushes it into a second tank. The
transporter renderer is registered for the restrictive transporter, the diversion transporter and every logistical
tier. In the Fabric development client a red basic logistical transporter draws the iron, gold, diamonds, emeralds
and redstone it is carrying inside the pipe. A teleporter frame is the upstream 3×4 portal. Two
teleporters on one public frequency move an entity in the same dimension and into the nether, at the destination
portal's position. A private frequency stays with its owner. Trusted is the block's security mode and does not share
that private frequency. A portable teleporter moves its holder onto a frequency it is allowed to use. Quantum
entangloporters on one public inventory frequency share energy, water, hydrogen and items. Fabric moves the entity
with `FabricDimensions.teleport` when `placeEntity` asks to move, and does not build a nether portal. In the Fabric
development client a formed teleporter draws its purple portal inside the frame, and the quantum entangloporter
screen opens beside it with the frequency selector, the energy and heat tabs, and the inventory. A QIO drive array,
importer and exporter on one public frequency store chest items on a drive and return them
(`QIOGameTests`). An item filter selects which stacks move. A private frequency stays with its owner, and a
portable dashboard and a redstone adapter follow that frequency. The shared GameTests (core machines, factories, chemical
machines, pigment machines, transporters, the sorter, mechanical pipes and pressurized tubes, QIO, loader interop, chemical lookups, ore generation, item and block hooks, fluid placement,
chunk loading, render bounds, the digital miner, the player and living events, gear modules, server chunk data and recipe reload, mode-change packets,
a Generators registry smoke test, the simple generators,
the dynamic tank, the induction matrix, the thermoelectric boiler, the thermal evaporation plant, the supercritical
phase shifter, the industrial turbine, the fission reactor, the fusion reactor, lasers, the teleporter and the quantum entangloporter, the dimensional stabilizer, seismic vibrator, industrial alarm, fuelwood heater, resistive heater, chargepad, electric pump, fluidic plenisher, formulaic assemblicator, modification station and personal storage, Tools registration, crafting, tool
actions, shield blocking and mob armor spawns, and Additions
registration, crafting, block behaviour, baby mobs and balloons) pass on both loaders.

- Energy, items and fluids cross block boundaries as Team Reborn Energy (1 E per FE, so Mekanism's FE rate applies)
  and Transfer API storages, in both directions: every block entity the port registers is exposed through
  `EnergyStorage.SIDED`, `ItemStorage.SIDED` and `FluidStorage.SIDED`, and Forge capabilities asked of other block
  entities fall back to those lookups. Item stacks without Mekanism's own fluid or energy capability answer through
  `FluidStorage.ITEM` and `EnergyStorage.ITEM`, so vanilla buckets and other mods' tanks and batteries work in
  Mekanism's slots. The reverse is exposed too: Mekanism's energy items (the energy tablet, energy cubes and anything
  else upstream gives an item energy capability) are `EnergyStorage.ITEM` storages through `ContainerItemContext`, and
  its fluid items (fluid tanks and the other item fluid handlers) are `FluidStorage.ITEM` storages, at 81 droplets per
  mB. Gas, infusion, pigment, slurry and heat are published on Fabric API lookups under `mekanism:*` ids
  (`mekanism:gas_handler`, `mekanism:infusion_handler`, `mekanism:pigment_handler`, `mekanism:slurry_handler`,
  `mekanism:heat_handler`); the ids, context classes and the `ports.mekanism.fabric.api.MekanismChemicalLookups`
  fields are listed in [README.md](../README.md). The handler is the port's capability for that side or stack, in
  Mekanism chemical units. Mekanism registers its own blocks and items. Other mods can register on the same lookups.
  A Forge chemical or heat capability asked of a foreign block falls back to the matching lookup, which is how a
  pressurized tube pulls gas another mod registered. Mekanism's own block entities are skipped, so the fallback does
  not call their lookup providers. Forge `conditions` on a data file are applied while JSON is prepared only when
  every condition is a Forge type this port can read and none is `forge:tag_empty` (tags are not bound yet, and an
  empty condition context would treat every tag as empty). Unknown types and tag conditions stay in the file for
  that mod's own loader conditions.
- `scripts/generate_fabric_tags.py` writes the Fabric tag bridges: the `forge:` tags Forge itself defines (from
  `scripts/forge-tags.json`, Forge 43.5.0's data), each Mekanism `forge:` tag with its `c:` equivalent as an optional
  entry, the `forge:` tags Mekanism's recipes name that another mod defines on Forge (AE2's
  `forge:gems/certus_quartz` holds `c:certus_quartz`), and `c:` tags holding Mekanism's own items. `--check` fails
  when they are stale.
- Server configs. A dedicated server sends its server configs while a client logs in, one login query
  (`mekanism:fabric_config_sync`) per file, as Forge's handshake does. The client applies them on its game thread
  before any play packet, so tick handlers and tooltips never read a server config that has not arrived. It forgets
  them at the end of `clearLevel`, once the level and player are gone, or when the login fails. A world opened
  afterwards loads its own files even if a server's values were somehow still held. The integrated server's owner
  shares the server's config objects and is sent nothing. No GameTest joins a dedicated server, so this handshake is
  checked by joining one from a client.
- Mekanism's own registries (gases, infuse types, pigments, slurries, modules, robit skins) are vanilla registries
  created with Fabric's `FabricRegistryBuilder`, synced and saved as Forge's are. Their tags load from Forge's
  `tags/<namespace>/<path>` directories (`TagManagerMixin`), so upstream's data is unchanged. Registry ids are the
  same as on Forge.
- Chunk tickets. The digital miner, dimensional stabilizer, teleporter and quantum entangloporter use
  `TileComponentChunkLoader`, and any machine with an anchor upgrade does too. Fabric saves those tickets with the
  level and, when the level loads, asks Mekanism to validate them before the chunks are loaded again. The ticket is
  vanilla's `/forceload` level, so the chunk, its entities and its block entities tick.
- Block entity renderers are culled with `getRenderBoundingBox`. The default is Forge's collision shape, with the
  chest, enchanting table, beacon and structure block cases. Multiblocks, the digital miner, the dimensional
  stabilizer, the teleporter, transmitters, the pigment mixer, the seismic vibrator and the industrial alarm override
  that box, so they keep drawing while any of it is in the frustum. `Entity.onRemovedFromWorld` runs when an entity
  leaves the level's tracking lists. A following Robit uses it to hold its chunk for a second after it is unloaded.
