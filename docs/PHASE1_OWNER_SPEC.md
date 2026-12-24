# Stage 1 Owner Specification — Improved AICraftingTable 2.0.0 creation system

**Status:** binding specification for Stage 1 of an improved original AICraftingTable 2.0.0 system; later stages are governed by [ROADMAP_PHASES.md](ROADMAP_PHASES.md) and implementation detail by [IMPLEMENTATION_BLUEPRINT.md](IMPLEMENTATION_BLUEPRINT.md). Listed features are requirements, not claims that they are already implemented.  
**Functional baseline:** the original `AICraftingTable-1.21.1-2.0.0 (1).jar` in `reference/`.  
**Target:** Minecraft 1.21.1 / NeoForge >= 21.1.244 / Java 21.  
**Primary intelligence:** AICraft-AI.  
**Current implementation scope:** Stage 1 — designing and creating the base functionality of a new item/block during crafting. Stage 2 begins only after Stage 1 is completed; Stage 3 remains unspecified. See [ROADMAP_PHASES.md](ROADMAP_PHASES.md).

> **Preservation rule:** AI Crafting Lab is built on the working AICraftingTable 2.0.0. Extend its existing flow. Do not replace the mod with a different crafting system or rewrite whole subsystems without a demonstrated technical need. The original JAR is the foundation and behavioral reference, not a disposable example.

---

## 1. The central idea

The player places ingredients in the AICraftingTable 3×3 grid and asks for a particular result. AICraft-AI interprets the requested item using the exact ingredient positions, ingredient identities, stack state, and all available implementation templates. It investigates the complete set of classes and implementations discoverable in the current Minecraft instance, chooses a suitable implementation/template, plans the base behavior, and requests an appropriate visual.

The server validates the plan and creates a **new AICraft item or block** with its own stable identity, display name, data, texture, and recipe provenance.

This is not a recipe that returns an existing vanilla/mod item. Existing items, blocks, and classes are implementation templates and evidence sources only.

### Stage 1 — the initial development stage

Phase 1 includes:
- interpreting the requested result and its intended name;
- understanding all nine crafting slots and ingredient roles;
- discovering and evaluating all available templates;
- choosing a compatible implementation adapter;
- designing the base behavior and base properties;
- transferring compatible state from actual input stacks;
- creating the new AICraft item/block;
- generating a native Minecraft inventory texture whose resolution is selected by the Visual Architect (16×16 by default; 24×24 or another justified size is allowed);
- saving the exact recipe, selected template, adapter, evidence, and output provenance;
- validating the result and displaying its mechanic status.

Stage 1 is the current implementation milestone, not the entire lifetime roadmap. After Stage 1 is completed and validated, Stage 2 will refine and balance the created item, add/configure settings for Stage 3, and may add new capabilities such as particles or a 3D item model. Stage 3's responsibilities have not yet been defined. Quality profiles are separate from development stages: they change analysis depth, not which development stage is active. See `ROADMAP_PHASES.md`.

A simple item that requires no special behavior should still be creatable as a normal base AICraft item/block. A requested special mechanic must be implemented by a real compatible adapter. If that cannot be done, the result must not pretend to work.

## 2. Non-negotiable output rules

1. A template is never the crafting output.
2. Never return `new ItemStack(templateItem)`, `new ItemStack(templateBlock.asItem())`, or an external ingredient stack as the result of an ordinary generated craft.
3. A template provides class, hierarchy, interface, component, attribute, capability, behavior, and visual/reference information. The output is a fresh AICraft implementation: an existing dynamic AICraft base item/food/brush, a newly installed AICraft block, or another compiled AICraft output adapter.
4. Every output gets its own stable AICraft ID, exact requested display name, texture ID, saved data, and provenance. The source template's registry ID is stored as provenance only.
5. The result name, recipe pattern, selected template, output adapter, and requested mechanic must agree. Do not call a decorative placeholder a functional turquoise book/tool/armor piece.
6. Existing AICraft-item modifier behavior (including the original special-book flow) is a narrowly-scoped compatibility exception: the existing AICraft item is the object being modified, but the operation still produces a new result identity and saves the modifier provenance. It does not authorize returning an arbitrary vanilla/mod item as an ordinary output.
7. Do not combine unrelated mechanics from different candidates into one imaginary implementation. A candidate is evaluated as one coherent output plan. Any combined adapters must have an explicit compatibility contract and be validated together on the same resulting AICraft item/block.
8. The model must never execute generated Java, load arbitrary bytecode, or define runtime classes. New mechanics require trusted compiled code.
9. Preserve the feel and working behavior of the original 2.0.0 generator: idea generation, item/block generation, dynamic AICraft identity, recipes, assets, synchronization, persistence, and its visual direction. New checks extend that behavior; they do not replace it with a restricted registry-item picker.

## 3. Preserve the original mod — extend, do not rewrite

This is the foundation rule for every agent and every PR.

- Start from the user's original JAR and the current restart branch's forensic source/parity work.
- Preserve existing original classes, assets, data, network flow, block/item rendering, recipes, menus, idea generation, image processing, and persistence wherever possible.
- Prefer a small adapter, interface, validator, data field, or focused patch over replacing an entire generator or subsystem.
- Before changing a working subsystem, identify the exact defect or missing requirement, the current behavior, the original 2.0.0 behavior, and the smallest change that solves it.
- A full rewrite is justified only when there is a specific demonstrated architectural blocker that cannot be fixed safely with an additive or localized change. Document the evidence, migration plan, compatibility risks, and parity tests before/with that rewrite.
- Do not use "clean architecture" or code-style preference as the reason to discard working behavior.
- Do not silently drop old APIs, constructors, config keys, packet behavior, texture conventions, saved data, or modpack compatibility.
- If an old system already works, wrap or extend it. Do not rebuild it just because the new AI features need an extra input.
- Any changed original behavior needs a regression test that compares it with the original JAR or a known-good fixture.
- Keep `main` frozen and make focused commits on the restart branch through PR #14. Do not rewrite historical branches.

Each implementation commit must record: problem, affected existing behavior, why the change is necessary, files changed, original behavior preserved, new behavior, test results, exact workflow IDs/SHA, runtime gaps, and rollback path.

## 4. AICraft-AI is the main executor

The primary reasoning and design work belongs to **AICraft-AI**. Minecraft code supplies reliable game data and enforces the result; it should not become a second unrelated planner.

### AICraft-AI responsibilities
- understand what the player is trying to craft, not merely match one word;
- reason over the full 3×3 layout, item roles, mod/class context, stack state, and requested name;
- search the complete available template catalog, request additional pages when necessary, and not treat an initial top-N response as the complete universe;
- compare classes and interfaces using observed evidence;
- distinguish a template from a new AICraft output implementation;
- identify tool/armor/brush/staff-like/food/block/ordinary-item patterns precisely;
- select the output adapter and describe only the behavior it can actually support;
- design base properties and a context-correct name;
- produce distinct variants of the same requested concept when the same recipe is repeated;
- generate a visual plan and recommend a justified final inventory-icon resolution to the strict Visual Architect (16×16 by default, not fixed);
- use deeper review/critique passes at higher quality settings;
- return structured provenance, candidate references, confidence, and unknown reasons.

### Minecraft mod responsibilities
- scan actual registered items, blocks, and relevant runtime classes from vanilla and every loaded mod;
- supply exact slot snapshots and structured implementation evidence;
- expose a full local index with search and pagination;
- validate every selected ID and output adapter server-side;
- create a new AICraft output instead of a source template;
- test the resulting output's actual mechanic;
- safely transfer compatible ingredient state;
- persist recipe/design provenance and synchronize it to clients;
- provide debug commands and local regression checks.

### AICraft-AI integration status and honest boundary
At specification time, this repository does not establish a separately available AICraft-AI service URL, protocol, model catalog, or training dataset. Do not invent an endpoint or claim an integration exists. The next integration work must define a versioned client contract and configure the real service only after the owner supplies/identifies its actual endpoint and authentication method. Keep the original AICraftingTable 2.0.0 provider flow as a compatibility fallback until the real AICraft-AI endpoint is confirmed. The fallback must never bypass local mechanic validation or claim unsupported state is VERIFIED.

### Minimum request contract
- protocol version, request ID, quality profile, and bounded time/token/call budget;
- requested result and language;
- all nine crafting slots with immutable slot indices 0–8;
- registry ID, mod ID, Java class, superclass/interface chain, and relevant tags;
- count, durability, components, attributes, enchantments, CustomData/NBT, and live capabilities from the actual stack;
- recipe-pattern candidates and evidence;
- catalog search result/page metadata and exact template IDs;
- available AICraft output adapters and their supported mechanics;
- Stage 1 base creation only, with an explicit instruction to create a new AICraft result while preserving the original 2.0.0 table/generation flow.

### Minimum response contract
- interpretation and exact normalized output name;
- intended output category and detected recipe pattern;
- matched slots and ingredient roles;
- selected template IDs and reasons;
- selected AICraft output adapter;
- required mechanics and catalog evidence references;
- base item/block properties;
- proposed state transfers by source slot;
- visual description and texture request;
- distinct same-concept variants;
- confidence, UNKNOWN reasons, quality trace, and model/profile actually used;
- no self-declared VERIFIED claims. The server alone sets VERIFIED/MISSING/UNKNOWN.

All model output is untrusted input. Validate sizes, schemas, registry IDs, adapter IDs, and recipe identity. Never accept executable code from the model.

## 5. Discover the whole template universe — no fixed whitelist

The template catalog must be generated from the live game, not manually curated as a short list of vanilla classes.

After mod and registry loading, discover:
- every registered entry in `BuiltInRegistries.ITEM`;
- every registered entry in `BuiltInRegistries.BLOCK`;
- every mod that is actually loaded in the current game instance;
- registry ID, namespace/mod ID, description key, and Java implementation class;
- superclass chain and implemented interfaces;
- relevant data components, item/block tags, default properties, attributes, durability, food/equipment/tool properties;
- available capabilities and the exact source of the observed evidence;
- block states, state properties, placeability, block entity presence, destroy speed, light, fluid, sound, render shape, and occlusion;
- known overridden interaction/use/tick hooks as discovery hints only, never automatic proof of a named ability.

Do not maintain a fixed list limited to shovel, staff, brush, armor, or vanilla items. Those are examples the automatic scan should discover among everything installed. A newly installed mod must appear in the catalog without adding its mod ID to AICraft code.

### Full index and model retrieval
- Build the full local index once after registries are ready; refresh on explicit lifecycle changes or debug command, not during rendering or every tooltip.
- Keep every discovered entry available for search and debugging, including disallowed, unsupported, or unknown entries with their status/reason.
- Provide search + cursor/offset pagination. An AI prompt may contain a bounded relevant page, but the complete index must remain queryable. Return total count, page/cursor, query, and a way to fetch more.
- Never silently omit a relevant class just because it falls outside an arbitrary top-N cut-off.
- Rank using actual class/interface/mechanic evidence and recipe context, not name similarity alone.
- Full registry IDs must always include namespaces; same path under different mods is two different candidates.
- Automatic discovery tells the AI what exists. It does not automatically make every discovered class safe or transferable.

### Found vs transferable
A class being discovered is not proof that its behavior can be reproduced by a new AICraft item. Some modded classes use private state, internal systems, block entities, custom networking, or mod-owned capabilities.

A real adapter must:
1. recognize the source implementation using class/interface/registry rules;
2. read only supported facts from the exact source stack/block state;
3. apply compatible base properties to a new AICraft output;
4. provide actual behavior on the output rather than merely copying a tooltip or icon;
5. serialize and restore that behavior/state;
6. verify the output itself;
7. return evidence and a reason for unsupported/unknown fields.

If no adapter exists, the template remains visible in the catalog but the requested mechanic cannot be green.

## 6. Template / adapter / output separation

Maintain three distinct models:

**Template descriptor:** a discovered vanilla/mod registry entry and the evidence known about its implementation.

**Mechanic/output adapter:** trusted compiled integration code that can apply a specific base mechanic to a new AICraft output and verify it.

**AICraft output implementation:** the new item/block the player actually receives.

Every adapter must expose a stable namespaced ID, supported template classes/IDs, supported mechanics, incompatibilities, source-state extraction, output configuration, output verification, persistence version, and diagnostic evidence.

Build adapter families over time from classes actually found in the complete catalog. Examples include dynamic generic item, food/drink, pickaxe/axe/shovel/hoe, armor equipment slots, brush, staff/rod/wand-like, energy-bearing item, container, block, and other modded types. These are families to discover and implement; not a hardcoded whitelist that hides everything else.

A brush template should produce a fresh AICraft brush output that has real brush behavior, its own ID/name/data/texture, and a tested AICraft adapter. Do the same for tools, armor, food, blocks, and other supported types. Do not claim a type family complete until the output itself performs the behavior.

## 7. Recipe intent and slot-accurate patterns

AICraft-AI must combine the requested result name, grid topology, ingredient roles, class/tags, mod context, and stack characteristics. Name and pattern validate each other:
- asking for a pickaxe does not make an arbitrary layout a pickaxe;
- a pickaxe-shaped recipe does not override an explicit request for a turquoise book;
- an ingredient that resembles a tool does not make the output a tool;
- boards, decorative items, ordinary materials, food, and building blocks must not be classified as tools without evidence.

The grid is always row-major:
- 0 top-left, 1 top-middle, 2 top-right;
- 3 middle-left, 4 center, 5 middle-right;
- 6 bottom-left, 7 bottom-middle, 8 bottom-right.

The pattern engine must account for occupied/empty slots, material/head/handle/binding/core/catalyst roles, exact ingredient types, interfaces and tags, allowed mirrored forms, shaped vs shapeless recipes, result name, language/synonyms, and conflicting evidence.

Test families separately: pickaxe, axe, shovel, hoe, helmet, chestplate, leggings, boots, brush, staff/rod/wand-like when supported by a real adapter, generic tool, food/drink, ordinary item, ordinary block, and the special modifier recipe.

A pickaxe example: slots 0/1/2 provide head materials and slots 4/7 provide compatible handle parts. Mixed materials may be valid. This shape alone must not override a contradictory requested result. Axe, shovel, hoe, staff, and each armor slot require their own slot tests and negative fixtures.

For every classification return the matched pattern, confidence, matching/rejected slots, material roles, name/pattern agreement, and reasons. At low confidence, do not invent a pattern. A requested but unsupported ability remains red/unknown.

## 8. Red / green / ordinary name semantics

This is the owner's explicit meaning and overrides older contradictory internal docs:

- **RED name:** the player requested a special mechanic, but the mechanic is missing, unsupported, not transferred, or cannot be verified on the new AICraft output. The item would be a placeholder/empty shell for its advertised purpose. Show the exact missing/unknown reason in lore and debug.
- **GREEN name:** every required mechanic implied by the player's request and confirmed recipe pattern is actually present on the new AICraft output and passes server-side validation.
- **Normal name color:** a basic item that does not request special mechanics. A basic item is not required to be green.
- AI claims, class names, pictures, and registry names are not proof.
- UNKNOWN must never be treated as VERIFIED. For a requested special mechanic, UNKNOWN also blocks green and shows red so the player is not promised a working item.
- Red/green is a functional mechanic status, not image quality or rarity.

The output validator, not the model, owns the final status. Preserve status, evidence source, candidate ID, adapter ID, and explanation in provenance.

## 9. Preserve item characteristics from actual ingredients

Use actual ItemStacks from the exact nine recipe slots, never an empty/default probe as a substitute for source state. Record which slot supplied every transferred property.

Transfer only what is compatible with the new output adapter:
- charge/energy: capability type, stored, capacity, receive/extract semantics;
- durability: current damage, max damage, remaining durability;
- active/stored enchantments and compatibility;
- attributes and modifiers;
- item components, CustomData/NBT, relevant names/lore, and mod state;
- count and recipe role.

### Energy
Read charge from the real source stack chosen by the recipe. Preserve exact capacity/stored/canReceive/canExtract where the output supports those semantics. Do not arbitrarily sum unrelated batteries or capability types. Distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN; do not convert missing capability into zero charge. The new AICraft item must expose a real capability and survive save/load, reconnect, and stack movement. Mod-specific energy needs a trusted adapter. If requested charge behavior is not supported, keep the item red.

### Enchantments and durability
If an already-enchanted pickaxe is used as a crafting ingredient and the requested output should preserve its enchantments, transfer compatible enchantments to the new AICraft output. Preserve compatible durability, attributes, and CustomData. Never replace the output with the source pickaxe. Anything that cannot be applied must be explicitly recorded as PRESERVED_NOT_APPLIED / MISSING / UNKNOWN rather than silently discarded.

## 10. Minecraft-native adaptive-resolution texture requirement

The final inventory icon is **16×16 pixels by default**, but 16×16 is not a hard maximum. The strict Visual Architect chooses the final dimensions for each item; 24×24 or another justified resolution is allowed when needed for a clear, harmonious silhouette.

- Transparent ARGB canvas at the architect-selected dimensions (16×16 by default; 24×24 is a valid justified choice).
- Whole item silhouette centered, completely visible, and aspect-preserving.
- Native pixel clusters only; nearest-neighbor; crisp edges; limited readable palette.
- Design follows requested item name, visual description, actual materials, and ingredient positions.
- No photorealism, 3D render, scenery, background, checkerboard, watermark, UI, text, gradients, blur, or glow halo.
- Keep one visual style consistent with the original AICraftingTable.
- If the original modifier-book workflow requires preservation, preserve the original texture ID and base silhouette.
- Use one deliberate pixel-grid recovery/normalization pass at the architect-selected dimensions. Never force a valid non-16×16 result back to 16×16 or pixelize an already pixelized sprite a second time.
- A failed image request must not silently become a blank or unrelated image. Use the original safe fallback or surface a clear generation failure.

Higher quality may improve the visual plan. The Visual Architect, not a hardcoded global constant, chooses the final resolution; 16×16 remains the default.

## 11. Repeat recipes and variants

When the same or a very similar recipe is submitted again, offer several different variants of the same requested concept, preserving the original idea-generation flow (including its original three suggestions where applicable).

Variants can differ in silhouette details, palette, materials, or supported base properties, but must keep the requested purpose and all required mechanics. Never offer an unsupported mechanic just to make a variant look special. Each selected variant gets a stable AICraft ID, variation ID/seed, and saved plan. A repeat craft should not return three identical copies or an unrelated item. Modifier recipes must not accidentally erase original state or texture.

## 12. Provenance and persistence

For every generated output save:
- new AICraft item/block ID and exact name;
- all nine ingredient registry IDs, counts, slot roles, and state snapshots;
- relevant components, durability, enchantments, attributes, charge evidence, and compatible CustomData/NBT;
- shaped/shapeless recipe and detected pattern;
- selected template IDs, class/hierarchy summary, and source mod IDs;
- selected output adapter ID and version;
- requested mechanics and per-mechanic VERIFIED/MISSING/UNKNOWN evidence;
- AICraft-AI protocol/model/quality profile and quality trace;
- design plan, normalized name, variation ID/seed;
- texture ID, dimensions, hash, and pipeline route;
- state-transfer outcome per property: APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN;
- generator and schema version.

The state must survive world save/load, server restart, item transfer, player transfer, and network synchronization. Never save API keys or unnecessary private player data in provenance.

## 13. Quality settings — analysis depth, separate from development stages

Quality is a configurable server-side setting. A higher quality setting adds more reasoning, catalog search, comparisons, critique, and checks, and should select a stronger supported AICraft-AI profile when the service exposes one. It does not create later item-development stages.

| Profile | Required reasoning depth | Purpose |
|---|---|---|
| JUST (display label: Just) | weakest setting: one minimal bounded analysis pass; mandatory local validation | Lowest-cost/minimum-depth analysis |
| FAST | one bounded plan, relevant template ranking, mandatory local validation | Quick base item |
| STANDARD | intent classification → template search → base plan/self-check | Default quality |
| HIGH | richer catalog search → multiple candidate comparison → mechanic critique → revised plan → consistency check | More accurate template and mechanics |
| MAXIMUM | independent plan candidates → additional catalog pages → candidate comparison → mechanic/state/pattern critique → final plan → name/texture/provenance checks → bounded visual retry if needed | Strongest available quality |

Use a server-side call/token/time budget with a hard upper bound; never allow unbounded loops. Higher quality must use a genuinely stronger available model/profile when configured. If unavailable, report the downgrade honestly; do not claim MAXIMUM when a lower profile ran. Local server mechanic validation remains mandatory at every quality level.

Suggested server config keys (final names must follow current config conventions):
- `craftingQuality = JUST | FAST | STANDARD | HIGH | MAXIMUM`;
- `maxAiCallsPerCraft`;
- `qualityTimeoutSeconds`;
- `templatePageSize` and page budget (window size does not shrink the full index);
- `maxTextureReviewRetries` (bounded to 0–2);
- `saveCraftingProvenance = true`;
- `offerRecipeVariations = true`;
- actual AICraft-AI endpoint/protocol settings only after its real service contract is confirmed.

A quality change increases scrutiny; it must not randomly change the requested base mechanics.

## 14. Dataset and million-craft goal

The owner wants AICraft-AI to understand millions of crafting examples. Do not claim it is trained on millions until a real dataset, training/retrieval pipeline, training run, and metrics exist.

Build a verifiable corpus by:
1. indexing shaped/shapeless recipes from vanilla and all loaded mods/datapacks;
2. recording exact layout, ingredient roles, registry IDs, tags/classes, output concept, and known mechanics;
3. linking examples to discovered templates and AICraft adapters;
4. adding hard negative examples (pickaxe vs book, boards vs axe, armor vs tool, decorative vs functional, invalid handles, mixed materials);
5. allowing opt-in anonymous real craft feedback without secrets or player identifiers;
6. adding synthetic examples only with explicit synthetic provenance and local validation;
7. tracking source, license, mod version, labels, and dataset version;
8. adding retrieval and/or genuine AICraft-AI fine-tuning; a long prompt is not training;
9. splitting train/validation/test by mod packs and mod versions to test generalization;
10. reporting corpus size, usable labeled examples, sources, model/version/date, and metrics.

Metrics: pattern classification accuracy, slot-role accuracy, template recall@k, green-status precision, false-green rate (critical, target near zero), charge/enchantment/durability transfer correctness, exact 16×16 output rate, and variant diversity without semantic drift.

## 15. Full debug/diagnostic surface

These are target commands; current command coverage must be audited before claiming them implemented. Keep existing original commands:

- `/aicraft debug status` — mod/service/protocol/model/quality state and current generation.
- `/aicraft debug grid` — all nine slots, identities, classes, components, and state.
- `/aicraft debug pattern` — candidate patterns, slot roles, confidence, and accept/reject reasons.
- `/aicraft debug catalog stats` — total item/block/class counts, mod namespaces, snapshot generation.
- `/aicraft debug catalog refresh` — full safe index refresh.
- `/aicraft debug catalog search <query>` — whole-index search with cursor/page.
- `/aicraft debug template <namespace:id>` — class chain, interfaces, tags, components, attributes, capabilities, evidence, adapter.
- `/aicraft debug adapter list|inspect <id>` — registered adapters and supported mechanics.
- `/aicraft debug analyze [JUST|FAST|STANDARD|HIGH|MAXIMUM]` — dry-run analysis of current recipe.
- `/aicraft debug quality` — actual profile/model/calls/budget/timeouts/downgrades.
- `/aicraft debug request last` — safe structured last request/response, no secrets.
- `/aicraft debug held|provenance` — held output identity, template, adapter, recipe snapshot, variation, mechanic status.
- `/aicraft debug state|energy` — charge, capacity, durability, enchantments, attributes, capability origin and transfer result.
- `/aicraft debug texture` — 16×16 dimensions, alpha, palette, bounds, processing route/hash/pass count.
- `/aicraft debug variations` — variant distinction and shared intent.
- `/aicraft debug selftest` — deterministic regression fixtures.
- `/aicraft debug audit` — catalog, adapters, state transfer, provenance, assets, patterns, config.
- `/aicraft debug parity` — original-JAR classes/resources/behavior checks.

Permission level 2. Never print API keys, auth headers, or secrets.

## 16. Required test suites

### Discovery
- vanilla + multiple third-party mod entries discovered;
- same path from different namespaces remains separate;
- class/interface discovery and descriptor correctness;
- full index vs page results and cursor completeness;
- no top-N omission of relevant candidates;
- safe refresh while no crafting task is corrupted;
- invalid/unregistered IDs rejected.

### New output
- every ordinary template selection produces a fresh AICraft output;
- output identity differs from external template identity;
- blocks produce new AICraft AIBlock/AIBlockItem;
- name and template provenance persist;
- missing/unknown adapter cannot become green.

### Recipe patterns
- positive and negative slot fixtures per tool/armor/brush/staff family;
- same- and mixed-material pickaxes;
- invalid handles;
- boards do not become tools;
- name/pattern conflicts;
- exact slot permutations;
- shaped and shapeless behavior;
- English/Russian synonyms.

### Mechanics/state
- energy empty/charged/no capability/unknown;
- exact capacity/stored/receive/extract persistence;
- foreign energy APIs without adapter stay UNKNOWN;
- enchanted pickaxe transfers compatible enchantments to new AICraft output;
- durability/attribute transfer without identity reuse;
- save/load/reconnect/item movement and server restart;
- MISSING/UNKNOWN -> red; all required verified -> green; no requested mechanic -> ordinary name.

### Texture/variants
- output always 16×16;
- tiny and large source art fills a readable centered icon without crop;
- transparency and alpha bounds correct;
- one pixelization pass;
- special-book base texture preserved;
- three variants remain same concept and differ visibly.

### Runtime/parity
- client + dedicated server;
- original working modpack;
- large modpack with many registry entries;
- networking, reconnect, save/load, recipe remainder;
- actual charging mod integration;
- complete latest.log with no NPE/serialization errors;
- original JAR class/resource/behavior parity for every touched subsystem.

A successful Java build is not gameplay PASS. Label every result PASS / FAIL / NOT TESTED and include exact SHA and workflow IDs.

## 17. Implementation order (technical order within Phase 1)

1. Protect and audit original 2.0.0 behavior; preserve existing generator and full flow.
2. Define AICraft-AI protocol/client, quality profiles, budgets, and actual endpoint/auth only when confirmed.
3. Complete whole-registry runtime discovery, class/interface evidence, searchable pagination.
4. Enforce Template → Adapter → New AICraft Output separation across every path.
5. Improve slot-aware intent and pattern detection with positive/negative fixtures.
6. Feed AICraft-AI exact ingredient state, full catalog query access, and evidence.
7. Implement/test output adapters for actual discovered families (generic item/block, food/drink, tools, armor, brush, staff-like, energy, container, additional mods).
8. Verify real output mechanics and red/green/ordinary status.
9. Complete exact state transfer and provenance persistence.
10. Finish single-pass 16×16 art pipeline while preserving original look.
11. Add repeat-recipe variations and persistence.
12. Build dataset/retrieval/training/evaluation with measured claims.
13. Complete debug commands.
14. Run focused regression, client/server, modpack, persistence, network, and parity testing.

## 18. Current state at specification creation

- Original JAR SHA-256: `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- Active branch: `chief/restart-2.0.0-from-original`.
- Draft PR: #14; `main` remains unchanged.
- `RuntimeImplementationCatalog` already builds a live index over registered items and blocks from the current modpack. Audit candidate-list truncation and add query/pagination; do not replace it with a manual whitelist.
- The current source contains parts of template resolution, state inspection, mechanic evidence, and debug commands. These are starting points, not proof the whole spec is done.
- The source still contains historical documentation that incorrectly describes returning an existing external ItemStack as output. Correct that documentation and audit all code paths before calling the design complete.
- The image path was changed to avoid pre-pixelizing before `TextureManager`; the final texture path now normalizes to 16×16. CI passed on commit `e635b6073c3a6df0980314e5593e2383e97ec6e9` (runs `51609876829` and `51609873500`). In-game visual testing remains NOT TESTED.
- A previous CI failure on commit `7bc09067e78068a68ac70da2c4839ea62fd66553` was caused by an invalid Java character literal (`'\\\\n'`) in `GPTItemGenerator`; it was corrected in `100101a4f0089106b7b040a6f3a0550d2cda64b8`. Do not hide the failed run; use the later successful exact-SHA runs.
- AICraft-AI endpoint, protocol, supported model tiers, and real training corpus are not yet established in this repository. Do not claim integration/training until proven.
- No client/server/modpack or live third-party capability test is claimed.


## Latest owner clarification — charged state + adaptive visual architecture (2026-12-24)

This section is binding and is further specified in [OWNER_CLARIFICATION_2026-12-24.md](OWNER_CLARIFICATION_2026-12-24.md). It supersedes older strict-16×16 wording.

- **Real state transfer:** a charged battery ingredient must produce a new AICraft output that starts with the compatible transferred charge and capacity semantics, not an item reset to zero. Read the actual source ItemStack/capability. Distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN; never treat missing/unreadable capability as zero. Apply state to a real output capability, record APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN, and verify save/load/network/stack movement.
- **Visual Architect:** a separate strict visual-architecture role chooses composition *and final resolution*. 16×16 is the default, not a hard ceiling. It may choose 24×24 or another justified size when the item's silhouette/detail needs it. Preserve transparent Minecraft pixel art and do not force a valid non-16 result back to 16×16.
- **Craft-learning for visuals:** the architect must reason from actual crafting examples—ingredient identities, exact slots, materials, recipe shape, output concept and resulting art. For example, gold + gold + rails should teach reusable golden/metallic and rail-like visual associations for similar recipes, not literal sprite collage or a hardcoded gold/rail rule. Build a traceable dataset/retrieval/training path; never claim model training until a real dataset, run, model and evaluation exist.
- Charged-state preservation and Visual Architect/craft-example reasoning are Stage 1 requirements. Stage 2 and Stage 3 are separate later development stages defined by `ROADMAP_PHASES.md`; do not implement Stage 2 features before Stage 1 is complete. Stage 3 remains unspecified.
- Record these requirements in the canonical addendum and update the handoff for future agents. Requirements are not proof that the features are already implemented.
