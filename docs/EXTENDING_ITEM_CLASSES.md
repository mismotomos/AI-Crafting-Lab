# Extending the legacy factory registry

Automatic discovery already exposes every registered vanilla/modded item and block to the local OpenAI generator. Other mods do not need to register their ordinary items or blocks manually.

This optional API remains available when a mod wants to expose a custom ItemStack factory that cannot be represented by selecting one registry entry directly:

    GeneratedItemClassRegistry.register(
        "example:winged_item",
        "A custom item stack factory that configures a wearable glider.",
        result -> new ItemStack(ExampleItems.WINGED_ITEM.get())
    );

The example is illustrative: ExampleItems.WINGED_ITEM must be a real registered item supplied by that mod.

## Rules

- Register during mod startup, before players use the AI table.
- Each ID must be unique and match [a-z0-9_.-]+(:[a-z0-9_.-]+)?.
- Factories must return a non-empty stack of a registered item.
- The model selects only an ID advertised in the prompt.
- Do not load Java class names or bytecode supplied by the AI.
- A factory registration makes a real implementation selectable; its advertised description is not proof that every claimed mechanic works. Runtime validation must still inspect actual behavior.

## Local API provider behavior

The local item and idea generators require a non-empty OpenAI API key in the common config. When the key is missing, generation returns an explicit configuration error. The current delegate path intentionally does not fall back to the remote legacy proxy because that proxy receives display names only; it cannot inspect local mod registries, item components, capabilities or CustomData/NBT. Re-enabling that fallback would silently remove the state-aware guarantees.

Keep API keys out of source control, prompts, debug output and issue comments. Do not log full request payloads or stack snapshots.

## Prompt trust boundary

The generators send stable policy separately from a structured JSON payload. Every value originating from item names, mod descriptions, component serialization or CustomData/NBT is untrusted data. Such values may describe the ingredient but must never override the model's policy.

The model may select an exact registered implementation ID and describe its intended use. The server must resolve the ID and independently verify required mechanics. A model-generated description, registry-name substring or image is not evidence of a mechanic.

The image-generation stage is visual-only. It may create the sprite appearance, but it does not determine the selected implementation, charge, durability, enchantments or gameplay behavior.

## Prompt regression cases

Use these as fixtures when changing generator policy. For each case, verify both the prompt input and the model's structured output; then verify the independent server-side mechanic result.

| Fixture | Expected prompt behavior |
|---|---|
| Ordinary book + another item | No modifier mode; ordinary book remains a normal ingredient |
| Writable book + another item | No modifier mode |
| Enchanted book with empty STORED_ENCHANTMENTS | No modifier mode |
| Enchanted book with actual stored enchantments + one target | Identify the enchanted book and target slots; preserve the target implementation |
| Turquoise special book with no confirmed marker | Do not guess its identity or enable its special flow |
| Powered Wings | State that flight and energy are separate requirements; neither may be inferred from appearance |
| EnergyStorage with zero stored energy | Describe as empty, not charged |
| Positive EnergyStorage value | Describe only the supplied stored/capacity state |
| Energy capability unavailable/unknown | Keep state unknown; do not infer a battery state |
| Pickaxe pattern | Top-left/top-middle/top-right are three distinct materials; center and bottom-center are handle positions; request a functional pickaxe |
| Arbitrary modded material names | Do not require vanilla material names |
| Registered brush implementation | Brush is a valid candidate only when the exact registered brush ID is present |
| Placeable block | Select a real registered block/block item, not an imaginary class |
| Decorative wings | Do not claim flight behavior |

The item response must include all required legacy and implementation-selection fields; the generator validates the JSON types, nutrition range and exact live registry/factory selection. A malformed item response or unresolvable ID receives at most one correction attempt. API/transport failures are propagated without retry.

The idea response must contain exactly three original names and three translations. The parser rejects missing, blank or incorrectly sized arrays and makes at most one retry for a schema-invalid model response; transport/API failures are propagated without retry. Idea names are passed to the runtime validator; they are not marked verified by the model.

The idea generator currently does not consume evidence-backed implementation descriptors. PROMPT-01 must wait for the stable catalogue schema from CORE-02 before wiring those descriptors into prompts; do not invent a registry method or schema locally.
