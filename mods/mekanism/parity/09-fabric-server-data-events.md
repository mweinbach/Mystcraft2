## Fabric: server data events

These are Fabric API events or `MekanismCommonEvents` fired from the vanilla methods Forge 43.5.0 patches, so chunk
retrogen, the saved world-gen version, transmitter networks and the recipe cache reload run on a server.

- Chunk data save (`CHUNK_DATA_SAVE`), from `ChunkMap.save`, after `ChunkSerializer.write` and before that tag is
  written. `CommonWorldTickHandler` writes `mekWorldGenVersion` into that tag.
- Chunk data load (`CHUNK_DATA_LOAD`), from both returns of `ChunkSerializer.read`, with the level that read it. An
  older `mekWorldGenVersion` is remembered, and when regeneration is enabled the chunk is queued. A later save keeps
  the old version until that regeneration has run. Chunk unload is Fabric's `ServerChunkEvents.CHUNK_UNLOAD`.
- Chunk ticket level (`CHUNK_TICKET_LEVEL`), from the end of `ChunkMap.updateChunkScheduling` with the old and new
  level. It is not fired from the early return taken when both levels are past `MAX_CHUNK_DISTANCE`, or when the level
  did not change. `TransmitterNetworkRegistry` uses it to take cables, pipes and transporters out of their networks
  when their chunk stops being accessible (level 34 and above) and to put them back when it is accessible again.
- Reload listeners (`ADD_RELOAD_LISTENERS`), from `ReloadableServerResources.loadResources`, before the reload
  listeners run. Listeners added are appended after vanilla's and run in that same reload. Mekanism registers in the
  `mekanism:late` phase, after the default phase, so its recipe-cache listener runs last: `/reload` clears the cache
  and sets the flag machines read on the next tick.
- Level load and unload (`LEVEL_LOAD`, `LEVEL_UNLOAD`) fire for server levels from Fabric's `ServerWorldEvents` and for
  the client level from the port's client mixins. Server and world ticks are `ServerTickEvents`, commands
  `CommandRegistrationCallback`, tag reloads `CommonLifecycleEvents.TAGS_LOADED`.
- Network transfer events (`NETWORK_TRANSFER`) fire when an energy, fluid or chemical network's buffer changes; the
  client sync listens.
