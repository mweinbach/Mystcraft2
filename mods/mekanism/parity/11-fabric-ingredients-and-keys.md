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

- A press sets down every mapping on that key whose context and modifier are active. A release clears every mapping on
  the key, including one that is no longer active, so a chord cannot stick. Forge 43.5.0 only updates the active ones
  on release. `click` still updates the single vanilla mapping; Forge 43.5.0 does not fan that call out.
- `NONE` stays active in game and in a universal context while another modifier is held, so sneak plus the hand-mode
  key still changes mode in reverse. In a screen, a held modifier blocks an unmodified key, so Shift+N shows the
  description instead of the details key.
- The options string is the key name plus `:SHIFT`, `:CONTROL` or `:ALT`. Clearing a modifier whose default is not
  `NONE` writes `:NONE`, so reloading does not put the default modifier back. A file saved before modifiers existed,
  whose value is the bare default key, still keeps the mapping's default modifier. Forge would clear the modifier
  whenever the colon is absent.
- The controls screen stores the modifier that is held, and leaves the row selected when the pressed key is itself a
  modifier, so Shift then N can be bound. Releasing that modifier without a following key finishes the binding as the
  modifier alone. Reset restores the default key and the default modifier. Binding with the mouse keeps the modifier
  already stored.
- The displayed name uses Forge's `forge.controlsgui` translations. Control matches the command key on macOS.
- `same` reports a conflict when contexts conflict and a modifier matches the other key, or when an in-game context
  shares a key with an unmodified binding. The controls list marks that conflict. Forge 43.5.0 draws a modifier-only
  conflict in gold and any other conflict in red; both are drawn as a conflict here. The binding buttons are not widened.
- Sorting tolerates a category that is not in vanilla's order, which is Mekanism's category.
- These vanilla keys use the in-game conflict context, matching Forge 43.5.0: movement (up, left, down, right, jump,
  sneak, sprint), attack, chat, the player list, command, toggle perspective and smooth camera.
