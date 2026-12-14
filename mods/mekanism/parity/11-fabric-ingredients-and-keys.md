## Fabric: custom ingredients and key modifiers

Fabric API 0.77 stores one key mapping per physical key. Its recipe API registers ingredients under `fabric:type`,
which Mekanism's files do not use. The port reads Forge's `type` values in `Ingredient.fromJson` and keeps a modifier
and conflict context on every `KeyMapping`.

Ingredient JSON:

- `forge:nbt` matches item, damage and share tag. A missing tag only equals a missing tag. A new bow is not
  missing its tag: both loaders write `Damage:0` onto a new damageable stack, so `{Damage:0}` matches an undamaged
  bow and rejects a bow with any other damage.
- `forge:partial_nbt` matches when the stack's tag contains the required tags. Extra tags still match.
- `forge:difference` matches the base unless the subtracted ingredient also matches. It is simple when both children
  are, so a tag minus one item is indexed by item. It is empty only when the base is empty, before tags resolve.
- `forge:intersection` matches when every child matches.
- A JSON array that mixes a custom ingredient with vanilla ones becomes a compound ingredient. A single custom entry
  stays that entry. An array of only vanilla ingredients is left to vanilla.
- An object whose type is `forge:compound` throws. Forge does not accept that type; a compound is an array.
- An unknown `forge:` or Mekanism type throws instead of being read as an item. A type in another namespace is
  left to vanilla, which ignores it and reads the item or tag: Fabric mods depend on that, such as Farmer's Delight's
  `{"type": "farmersdelight:tool", "tag": ...}` cutting-board tools. Forge would reject those types.
- `ItemStack.of` reads the stack, including a `ForgeCaps` compound split out of the `nbt` object.
- On the network a custom ingredient is a varint `-1`, the type id, then the serializer payload. Fabric's recipe API
  uses that same `-1` marker and rejects an id it does not know. The port's reader runs first and keeps only its own
  ids; any other `-1` packet is rewound for Fabric, and a normal item list is rewound for vanilla. Partial NBT items
  travel by name. The format round-trips on one loader. Cross-loader multiplayer is not promised.
- Forge sends a tag with no items as one barrier named `Empty Tag: <tag>`. Vanilla, and so Fabric, sends no items,
  which reads back as `Ingredient.EMPTY`, and Mekanism refuses to build an item ingredient from that. One Mekanism
  recipe whose tag is empty on the server used to fail the whole recipe packet and disconnect the client.
  `ItemStackIngredientCreator.read` now reads an empty ingredient as the barrier Forge would have sent, so the recipe
  is listed with no matching inputs, as on Forge.
- There is no tag-invalidation counter. Recipes are built after tags bind, and the shared tests read them then.

The shared GameTests load the white stained-glass painting recipe and the crossbow and trident nucleosynthesizing
recipes, craft blue stained glass into white, leave the subtracted white glass unpainted, craft the tagged bow into a
crossbow, and craft eight white transparent plastic blocks and a black dye into eight black ones. They also round-trip
partial NBT, intersection and a mixed array, and reject an unknown type and `forge:compound`.

Key mappings:

- Mekanism's bindings are vanilla `KeyMapping`s that stay out of vanilla's key lookup: the port's `KeyMappingMixin`
  hands their key back to the vanilla (or other mod's) mapping on it whenever vanilla rebuilds the lookup. Vanilla
  mappings, including sprint on left control and sneak on left shift, behave exactly as without Mekanism. The earlier
  port changed every key mapping, vanilla's included; that is gone.
- Each Mekanism binding polls its own key once per client tick and applies its conflict context (universal, GUI or in
  game) and modifier itself, as upstream's `MekKeyBinding` did through Forge. A press counts only when vanilla routes it to
  key mappings (no screen taking keyboard input), so typing in chat never triggers a binding, as on Forge. A press
  between two ticks is remembered, so a tap shorter than a tick still runs the binding's press and release. Toggleable bindings flip on a press while
  their context and modifier are active. A held modifier blocks an unmodified binding in a screen, so Shift+N shows
  the description instead of the details key; in game an unmodified binding stays active while a modifier is held.
- Modifiers are fixed at their defaults. The controls screen rebinds the key but cannot change or clear a modifier,
  which Forge allowed. Options files written by the earlier port keep the key; a saved `:SHIFT`-style suffix is
  dropped when it is read.
- The displayed name is the key with the modifier in front (`mekanism.key.modifier.*`, `CMD` for control on macOS).
- The controls screen marks a Mekanism binding as conflicting with Forge's rules (contexts conflict and a modifier
  matches the other key, or an in-game binding shares a key with an unmodified one). Other mappings use vanilla's
  plain key comparison.
