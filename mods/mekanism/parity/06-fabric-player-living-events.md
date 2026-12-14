## Fabric: player and living events

Mekanism's game-bus listeners are Fabric event listeners. Where Fabric API has the event they use it
(`ServerPlayConnectionEvents`, `ServerPlayerEvents.COPY_FROM` and `AFTER_RESPAWN`,
`ServerEntityWorldChangeEvents`, `EntityTrackingEvents`, `UseBlockCallback`, `PlayerBlockBreakEvents.BEFORE`).
The rest are Fabric events in `mekanism.common.event.MekanismCommonEvents`, fired by the port's mixins from the
vanilla methods Forge 43.5.0 patches. They do not use Forge's or Porting Lib's event classes, so they coexist with
Porting Lib.

- Player tick end (`PLAYER_TICK_END`), from the end of `Player.tick`. The server copy drives the jetpack, scuba tank,
  radiation and step assist. Step assist and the hydrostatic repulsor write the step-height and swim-speed
  attributes. The client publishes the ascend key from its client tick, so a normal-mode jetpack follows the jump key.
  The player tick start is not fired: nothing listens to it.
- Mob spawn (`MOB_SPAWN`), from the start of every `Mob.finalizeSpawn`. It cannot cancel. The tools module listens and
  may fill empty armor slots on a zombie, skeleton or piglin, and a zombie's main hand. A reinforcement or
  village-siege zombie also rolls, because those paths call `finalizeSpawn`. A spawner entity whose NBT is more than
  an id never reaches `finalizeSpawn`, so it does not roll.
- Living tick (`LIVING_TICK`), from the start of `LivingEntity.tick`; radiation uses it. It cannot cancel.
- Living attack (`LIVING_ATTACK`), from `LivingEntity.hurt` for non-players and `Player.hurt` for players. A listener
  that returns false stops the damage; the MekaSuit does when its energy absorbs all of it.
- Living hurt (`LIVING_HURT`), from `actuallyHurt` before armor. Listeners return the new amount; zero or less skips
  the damage. The MekaSuit and the Robit use it.
- Living jump (`LIVING_JUMP`), from the end of `jumpFromGround`. Hydraulic propulsion uses it.
- Break speed (`BREAK_SPEED`), from `Player.getDestroySpeed`. `getDestroyProgress` passes the position it is
  measuring; a direct `getDestroySpeed` call passes no position. Listeners return the new speed. Mekanism scales a
  Meka-Tool by the hardest block in its blast when a position is present, and multiplies by five for MekaSuit
  gyroscopic stabilization when the player is airborne or has their eyes in water without aqua affinity.
- Item crafted (`ITEM_CRAFTED`), after `ItemStack.onCraftedBy` in the crafting result slot, with the grid still
  intact. Bin insert recipes consume the rest of the grid through it.
- Entity join (`ENTITY_JOIN`), from `PersistentEntitySectionManager.addEntity`, before the entity is added. A listener
  that returns false stops the add. A cardboard box swallows dropped items and experience through it. Players join
  through the same method, once.
- Right-clicking a block while sneaking with a cardboard box in hand uses the block first, as upstream's
  `RightClickBlock` listener did.

Dropped events: nothing in Mekanism listens to Forge's living damage, fall, death, entity leave, shield block,
entity place, arrow loose or explosion start events, so the rewrite does not fire them. The laser always damages the
shield it hits, the electric bow's charge is the draw time, a flamethrower's smelted block is placed without a place
event, and a fission meltdown explodes without asking an explosion-start listener. Other mods' Forge-style events for
those still come from their own loaders (Porting Lib), which Mekanism no longer feeds.
