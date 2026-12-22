# Original 2.0.0 resource parity notes

Baseline: `AICraftingTable-1.21.1-2.0.0 (1)(5).jar` (SHA-256
`6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`).

## Restored in this change
- `data/aicraft/recipe/ai_tool_repair.json` and the registered
  `aicraft:ai_tool_repair` serializer/recipe implementation.
- `assets/aicraft/textures/block/ai_crafting_table_front.png`; the
  crafting-table block model uses it again on its original north/west faces
  and as the particle texture.

## Retained as an unused compatibility resource
- `assets/aicraft/textures/gui/options_3_buttons.png` is not shipped. The
  current options UI is built from native Minecraft `Button` widgets and
  does not reference the legacy button-sheet texture. This is an intentional
  rendering replacement; the old sheet was unused in the active screen code.

This note records asset-level parity only. It does not claim that all classes,
assets, data entries or runtime behaviors have passed the full release audit.
