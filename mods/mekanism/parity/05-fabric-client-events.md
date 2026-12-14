## Fabric: client events

These fire at the same points Forge 43.5.0 does. Upstream's client code no longer listens to Forge client events:
where Fabric API has the callback it registers there directly, and the rest are Mekanism-owned Fabric events in
`ports.mekanism.fabric.client.MekanismClientEvents`, fired by the port's mixins (rewrite step 7).

- Client tick start from Fabric's `START_CLIENT_TICK`; `ClientTickHandler` registers there directly.
- `RENDER_TICK_END` after the toast pass, with the partial tick cached just before `GameRenderer.render`, where Forge
  fired its render tick end. The radiation overlay and the fading item-mode line are drawn there. Nothing listened to
  the start phase, so it is not fired.
- HUD overlays: Mekanism's two overlays (MekaSuit energy, the MekaSuit HUD) go through `MekanismHudOverlays`, drawn
  above the hotbar and above the armor row with the left and right heights Forge's GUI tracks. `HIDE_CROSSHAIR` can
  skip the crosshair. Vanilla draws the rest of its HUD unchanged.
- `FOG_COLOR`, then `RENDER_FOG`, after vanilla has computed each. A canceled fog context replaces the near plane,
  far plane and shape, which is how the MekaSuit's vision enhancement pushes fog out.
- Level stage after translucent blocks, from Fabric's `WorldRenderEvents.AFTER_TRANSLUCENT`, and `AFTER_PARTICLES`
  (both the normal and the fabulous path). Sky, solid, cutout, tripwire and weather stages are not fired.
- `RENDER_LIVING_PRE` and `RENDER_LIVING_POST` around a living entity. Mekanism never canceled them, so they cannot be
  canceled. `RENDER_ARM` fires for first-person arms and a `true` result skips vanilla's arm, which is where the
  MekaSuit arm is drawn.
- Entity layers come from Fabric's `LivingEntityFeatureRendererRegistrationCallback`; only the elytra layer is added.
  Worn gear is drawn by Fabric's `ArmorRenderer`, so `MekanismArmorLayer` is never attached.
- Block highlight before vanilla's outline, from Fabric's before-block-outline event. Canceling it skips the outline.
  The configurator side overlay and custom selection boxes use this. The blasted-block outline of the Meka-Tool and
  atomic disassembler draws its extra boxes itself; it no longer re-posts the highlight for each block.
- `MOUSE_SCROLL` in game with no screen open, after a whole notch has accumulated and before the hotbar moves. A
  `true` result consumes the notch. Shift-scroll mode changes use this: while the player is sneaking and the held
  stack is a mode item, `ClientTickHandler` sends `PacketModeChange` for that hand. The server steps the configurator,
  the atomic disassembler and a Meka-Tool that has a module handling mode changes. The earlier port treated a
  horizontal macOS wheel as vertical; that quirk is gone.
- Client level load at the end of the `ClientLevel` constructor. `Mekanism.onWorldLoad` stores that level, which is
  the world player-state sounds read.
- Client level unload at the start of `Minecraft.setLevel`, before the joining screen, while the previous level is
  still current, and inside `Minecraft.clearLevel` after the screen is shown and before the integrated server is
  waited on. Unload drops oredictionificator invalidation listeners that belong to that level.
- `RECIPES_UPDATED` at the end of `ClientPacketListener.handleUpdateRecipes`, after the client recipe book is
  rebuilt. `ClientTickHandler` clears the recipe cache there.
- `PLAY_SOUND` when the sound engine plays a sound (tile sound muffling) and `SOUND_ENGINE_LOADED` when it loads.
- `SCREEN_OPENING` at the start of `Minecraft.setScreen`; the JEI screen watcher listens to it.
- `ATLAS_STITCHED` after a texture atlas is stitched. Sprites are added with Fabric's `ClientSpriteRegistryCallback`.
- Item decorators (MekaSuit energy, chemical and fluid bars) are drawn after vanilla's item decorations through
  `MekanismItemDecorators`. Before step 7 the port registered them but never drew them.
- `REGISTER_ADDITIONAL_MODELS` while Fabric's model loading registry asks for extra models, and `MODELS_BAKED` after
  all models are baked and before the block and item model shapers cache them (Forge's `ModelEvent.RegisterAdditional`
  and `BakingCompleted`). Mekanism's and Additions' model caches and custom baked model wrappers listen there. Each
  module registers its geometry loaders (`mekanism:robit`, `energy_cube`, `transmitter`) during client
  initialization, and the loaders upstream's model JSON names as `forge:obj`, `forge:composite`,
  `forge:fluid_container`, `forge:separate_transforms` and `forge:elements` keep those ids so the JSON stays unchanged.
- Registration is direct: menu screens, block entity and entity renderers, model layers, particle providers, block and item colors,
  render layers, key bindings, core shaders (`CoreShaderRegistrationCallback`), item properties and client reload
  listeners go to Fabric API or vanilla from each module's client entrypoint or client setup.

Key bindings are covered in the ingredients and keys section.

An earlier slice checked fog, the entity layers and the mouse wheel on a development client; step 7 moved them onto
the Mekanism-owned events without changing where they fire. Fabric API 0.77 has no client-world or recipe
callback, so level load, level unload and the recipe refresh are mixins at Forge 43.5.0's patch sites.

The shared GameTests encode and handle the mode-change packet: a forward shift, a backward shift and a shift of zero
on the configurator, the atomic disassembler and a Meka-Tool with one excavation escalation module, a plain item, a
packet with no sender, and a packet aimed at the other hand. A Fabric development client reached the title screen with
these mixins applied: client level load, unload from `setLevel` and `clearLevel`, and the recipe refresh at the end
of `handleUpdateRecipes`. The mouse wheel, fog and armor-layer mixins still applied. No world was joined.

Checked on a Fabric development client in creative and then survival: the MekaSuit module list, jetpack mode,
configurator mode and compass draw, and the survival energy bar draws above the health row. The radiation tint reads
the client dose. That dose is synced from the player tick. The player tick was unwired when the client was checked,
so the tint was not seen. `ArmorRenderer` is the only armor draw. What that draw shows is in the armor rendering section.

Step 7 (Mekanism-owned client events, direct registration, native key bindings, model hooks) was compiled and run
through the server GameTests only. No development client has been started since, so none of it has been seen drawing yet.
