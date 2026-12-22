# Original 2.0.0 resource parity notes

Baseline reference: `reference/AICraftingTable-1.21.1-2.0.0 (1).jar` (SHA-256
`6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`).

## Restored in this change
- `data/aicraft/recipe/ai_tool_repair.json` and the registered
  `aicraft:ai_tool_repair` serializer/recipe implementation.
- `assets/aicraft/textures/block/ai_crafting_table_front.png` is present and
  mapped to the north/west faces and particle texture in the current cube
  model. Its bytes still require comparison against the reference archive; this
  entry is not yet a byte-for-byte parity claim.
- `assets/aicraft/textures/block/ai_pool.png` was restored from the upstream
  author's `dev` source tree. Source Git blob: `c7579eeb75a76240c630a2f386659e876b26ba3c`;
  5,703 bytes. The exact 2.0.0 reference-JAR entry has not yet been extracted
  and compared byte-for-byte.
- `assets/aicraft/textures/gui/options_3_buttons.png` was restored from the
  upstream author's `dev` source tree. Source Git blob:
  `40b50dfc61bb69ddc10bc888422bbfcad066df40`; 8,994 bytes. The current
  `OptionsComponent` now uses the original shared three-button sheet,
  hover/focus rows, and original hit-box dimensions while retaining mechanic
  status colors and tooltips. Its exact bytes still need comparison with the
  reference JAR.

## Dynamic food particle
- `assets/aicraft/particles/dyn_food.json` is 2 bytes (`{}`) in the
  upstream source. This is intentional for the custom particle path: the
  particle type is registered with `registerSpecial`, and `DynFoodParticle`
  renders the actual ItemStack texture supplied in `DynFoodParticleOption`
  instead of using a particle-atlas sprite sheet. Do not invent a static
  sprite list for this dynamic particle. Runtime rendering is still NOT TESTED.

This note records asset/source provenance only. It does not claim that all
classes, assets, data entries or runtime behaviors have passed the full release audit.
