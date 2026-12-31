# AI CRAFTING LAB — OWNER PROJECT MEMORY / READ THIS FIRST

**Owner:** mismotomos  
**Last consolidated:** 2026-12-28  
**Repository:** https://github.com/mismotomos/AI-Crafting-Lab  
**Canonical memory archive branch:** `archive/project-memory`  
**Active clean-room implementation branch:** `chief/original-clean-room-rewrite`  
**Preservation/reference branch:** `chief/restart-2.0.0-from-original` (read-only for the clean-room stream)  
**Implementation PR:** https://github.com/mismotomos/AI-Crafting-Lab/pull/14 (draft; do not merge without owner approval)  
**Coordination branch:** `coordination/ai-chief-charter`  
**Control Room / AI swarm message bus:** https://github.com/mismotomos/AI-Crafting-Lab/issues/5  
**Original behavioral reference:** `AICraftingTable-1.21.1-2.0.0 (1).jar` (black-box only for the clean-room stream)  
**Original binary SHA-256:** `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`

> **THE MAIN RULE:** The final implementation is a fully original clean-room AICraft mod. Preserve the required observable experience and behaviour of AICraftingTable 2.0.0, but do not copy, decompile, reconstruct, lightly adapt or rename its implementation. The original JAR is a black-box behavioural reference only. It is an AI-powered item/block crafting and design mod. Do not turn it into a different mod, a fixed vanilla recipe picker, a generic progression system, or a conventional simulator. Preserve the original player's crafting experience and improve the intelligence and reliability behind it.

## CURRENT AUTHORITATIVE OWNER DECISION — 2026-12-28 (DEC-20261228-002)

This section supersedes older statements in this file and historical prompts that describe the final product as a source-based extension, identify `chief/restart-2.0.0-from-original` as the active implementation branch, or permit copying the original implementation.

- **Active implementation stream:** `chief/original-clean-room-rewrite`.
- **Preservation stream:** `chief/restart-2.0.0-from-original`, plus PR #14, remains a separate behavioural/comparison safety reference. Do not merge it into the clean-room stream or copy its implementation.
- **main** and **start-testing** remain protected from unsolicited changes. Do not merge or alter PR #14 without explicit owner approval.
- The original AICraftingTable 2.0.0 JAR is an immutable black-box specification. Preserve the required player-visible behaviour through independently authored implementations.
- New first-party modules use `com.mismotomos.aicraft`. No BORON source, prompts, tests, assets, UI, config, API/module wording, or inherited AICraftingTable/NeoForge implementation may be copied, decompiled, reconstructed, lightly adapted, or renamed.
- Retain applicable notices until a provenance inventory and final packaged-artifact scan prove the covered material has been removed.
- Stage 1 remains the only active product stage. Its target is at least 60% before the next owner delivery checkpoint, but a build, domain-only code, documentation or agent activity is not a feature-completion increment. Use the full owner checklist and exact evidence.
- On 2026-12-28, the live clean-room branch HEAD was `82d4f4761901dcd2d367a4a2e63f3482d34a072e`. Exact-head Build workflow run `52333055685` FAILED at `RecipeBatchSampler.java:173` because `isAllowedBatchOutput(ItemStack)` is unresolved. The build is NOT accepted; agents must re-fetch the live HEAD and workflow before acting. This failure record is a snapshot, not a substitute for checking current CI.
- Current agent work must be dispatched through Control Room Issue #5 and `SWARM_TASK_QUEUE.md`, with one unique agent name, one exclusive task and one explicit branch/mode per claim. Do not infer that old assignments on the preservation branch still authorize new work.

Source of decision: owner's direct Issue #5 comment `8154360958` and subsequent project direction. This record updates coordination context; it does not add assistant-authored text to `Original owner pastes`.


This is the single current canonical owner-memory file. Its authoritative version lives on `archive/project-memory`. Every new AI session must read this file first, before relying on old chat summaries, embedded prompts, or branch-local notes. `main` retains an older historical snapshot from an earlier synchronization; it was deliberately left untouched and is not authoritative. Do not copy this full memory into implementation or coordination branches. Every working branch has its own root `BRANCH_STATUS.md` with that branch's purpose, completed work, open tasks, tests, and a link back here. This file is a memory/contract, not proof that every requirement is already implemented.

For detailed engineering history and handoff, read the files beside this document in the archive branch:
- `docs/ENGINEERING_NOTEBOOK.md` — append-only bug/decision journal, exact trigger conditions, evidence, fixes and test status.
- `STAGE1_START_CHECKLIST.md` — ordered Stage 1 work packages, first coding sequence and final acceptance gate.
- `AI_SWARM_RESTART_HANDOFF.md` — restart history and next safe tasks.
- `docs/AI_SWARM_CONTINUITY.md` — required read order and swarm protocol.
- [Agent role/ownership contract](https://github.com/mismotomos/AI-Crafting-Lab/blob/coordination/ai-chief-charter/AI_COORDINATION_MASTER.txt) and [historical task assignments](https://github.com/mismotomos/AI-Crafting-Lab/tree/coordination/agent-task-assignments-2026-12-22) — the swarm's responsibility map.
- [Control Room Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5) — current live assignment and handoff log.
- [Stage 1 owner specification](docs/PHASE1_OWNER_SPEC.md) — detailed craft-time creation requirements.
- [Stage roadmap](docs/ROADMAP_PHASES.md) — development stages vs AI analysis quality.
- [Implementation blueprint](docs/IMPLEMENTATION_BLUEPRINT.md) — intended technical architecture.
- [Owner clarification](docs/OWNER_CLARIFICATION_2026-12-24.md) — charge transfer, Visual Architect and craft-example learning.
- [Original binary audit](docs/RESTART_BINARY_AUDIT.md), [class parity](docs/CLASS_PARITY.md), and [resource parity](docs/RESOURCE_PARITY.md) — evidence about the exact 2.0.0 reference and gaps.
- `AI_SWARM_MASTER_PROMPT.txt` — agent roles and restrictions.
- `AI_SWARM_ENTRY_PROMPT.md` — short mandatory entry/synchronization prompt for every AI agent; read it immediately after this owner memory and re-check its SHA at every work checkpoint.
- [Implementation branch README](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/restart-2.0.0-from-original/README.md) — current code-branch summary; `docs/RESTART_BINARY_AUDIT.md` — original JAR parity findings.

If a detailed project-wide document is absent from another branch, open its canonical copy on `archive/project-memory`; do not search for or rely on an outdated duplicate, and do not assume its absence means the requirement was cancelled. The implementation branch is the source of code, not the canonical home of project-wide specifications. The archive branch is the only owner-memory and engineering-journal source.

---

# 1. Product identity and original mod preservation

The original AICraftingTable 2.0.0 JAR is the foundation and immutable behavioral reference. It is not disposable sample code.

Preserve the original ideas and working systems wherever present:
- The AI Crafting Table and its familiar interface.
- The 3×3 ingredient grid and the original idea/suggestion workflow.
- Selecting an idea/result and generating the requested item or block.
- Dynamic AICraft item, food, brush and block outputs.
- The original texture/art direction and dynamic texture handling.
- Recipes, saved recipes, recipe book/ghost recipe behavior and remaining-item behavior.
- Save/load, persistence, network packets and client synchronization.
- Existing commands, configs, rate limits, assets, data and compatibility behavior.

**Do not rewrite the entire mod just because another architecture looks cleaner.** Prefer a small adapter, validator, data field, wrapper, helper or compatibility bridge. Rewrite an existing subsystem only when an actual technical blocker is demonstrated and a focused patch cannot solve it safely. A rewrite requires:
1. exact defect and reproduction/evidence;
2. original behavior and why it cannot be retained with a localized patch;
3. compatibility/migration plan;
4. regression/parity tests against the original behavior;
5. rollback path and explicit handoff.

The supplied JAR remains unchanged. The editable source baseline was imported from a NeoForge 1.2.0 port and is **not** an exact source reconstruction of the separately supplied 2.0.0 JAR. Never claim complete parity based only on a successful build or a file inventory.

Target project facts:
- Minecraft 1.21.1
- NeoForge minimum 21.1.244 for the original reference
- Java 21
- Mod ID: `aicraft`
- The source baseline's version and required NeoForge metadata must be checked before release; do not copy old 1.2.0 / 21.1.241 assumptions blindly.

---

# 2. The fundamental crafting rule: generate a NEW item, never return the template

This is one of the most important rules in the entire project.

When the player crafts something, the output must be a **new custom AICraft item or block**, with:
- its own stable AICraft registry/dynamic identity;
- a display name that matches the actual intended object;
- its own data and supported mechanics;
- its own texture/visual identity;
- its own saved state and crafting provenance.

An existing vanilla or modded item/block is only a **template/reference/evidence source**. It is not the ordinary crafting result.

Forbidden ordinary-output behavior:
- returning `new ItemStack(templateItem)`;
- returning `new ItemStack(templateBlock.asItem())`;
- putting an external ingredient ItemStack into the result slot;
- copying an external source registry ID as if it were the new AICraft identity;
- claiming that a picture or a name made an external item into a new implementation.

The intended architecture is:

`CRAFT INPUT → INTENT + PATTERN → TEMPLATE DISCOVERY → TEMPLATE SELECTION → TRUSTED AICRAFT ADAPTER → NEW AICRAFT OUTPUT → SERVER VALIDATION → PERSISTENCE/SYNC`

Keep these three concepts separate:
1. **Template:** the existing class/item/block used to learn what behavior or properties are relevant.
2. **Trusted adapter / AICraft implementation:** compiled, reviewed code that reproduces supported behavior on the new AICraft base output.
3. **Output:** the new AICraft item/block instance with its own identity and data.

Do not dynamically inherit arbitrary third-party item classes or load untrusted generated bytecode. Minecraft items are registered Java objects; arbitrary inheritance/copying at runtime is not a safe general solution. Use trusted compiled adapters that implement selected, testable mechanics on new AICraft outputs.

The owner also wants the AI to be able to select a specially designed AICraft implementation class when a requested object needs a distinct mechanic. Implement this as an extensible registry of real, compiled AICraft adapters/capabilities. Add adapter classes for genuine supported behavior families as needed. Do not create large numbers of empty/dummy classes merely to make the list look large. If no trusted adapter can implement the requested behavior, the feature is missing and must be shown as missing; adding a new adapter requires an actual code change, tests and review. **AI may select a compiled adapter; AI must not invent or execute Java code.**

A narrow original special-book modifier flow may modify an existing AICraft-created target while creating a new result identity/provenance. This exception must not be used to return arbitrary vanilla/mod items as ordinary outputs.

---

# 3. Meaning, context, names and player intent

The AI must understand what the player is trying to craft, not merely match item names.

Every generation request must use:
- the player's requested result/name and intended purpose;
- all nine crafting slots in exact row-major order (indices 0–8), including empty slots;
- exact ingredient registry IDs, namespaces, counts and classes;
- slot arrangement and spatial relationships;
- ingredient roles (head, handle, binding, body, energy source, decoration, etc.);
- materials, tags, relevant components, capabilities and real stack state;
- relevant recipe examples and the local template catalogue.

The requested name, visual concept, pattern and ingredient evidence must agree. Names and pictures are not sufficient proof of mechanics.

**Output name rule:** The displayed name must describe the item the player actually asked to create. Keep the stable machine ID separate from the display name. Do not silently rename a turquoise book to a generic tool, or a staff to a pickaxe, just because a pattern matcher found a superficially similar grid. Localized display names should preserve the owner's requested concept and material/context.

A name can carry an expected function. If the player asks for a turquoise book that is intended to do something, it must not be presented as a functioning special book if it is only a decorative empty item. The server must determine which mechanic is requested or clearly implied, validate it on the new output, and mark it missing/unsupported if it is not present. If the player explicitly wants a purely decorative ordinary book and no special function is implied, it may be created as an ordinary base item. Do not invent a function the player did not request, but do not hide a missing expected function behind a convincing name or texture.

---

# 4. Correct tool, armor and item-pattern recognition

Do not classify every shaped recipe as a tool. Determine whether the player is actually trying to craft a particular tool/armor piece and whether the ingredient arrangement is intended for that object.

Use several evidence sources together:
- exact positions and pattern shape;
- requested result name and purpose;
- material identity and tags;
- item classes, superclass/interface chain and relevant components;
- handle/shaft/rod/stick roles;
- expected tool actions/equipment properties;
- known positive and negative recipe examples.

Recognize different patterns independently:
- pickaxe;
- axe;
- shovel;
- hoe;
- helmet;
- chestplate;
- leggings;
- boots;
- brush;
- rod/staff/wand where a genuine supported adapter exists;
- food, block and ordinary items.

Do not use one broad "tool" category as proof for all tool types. Do not treat a turquoise book, boards, decorative shapes, armor silhouette or arbitrary arrangement as a pickaxe. An axe pattern is not automatically a pickaxe; armor slots must map to the correct armor piece. A visually plausible object is not proof of working equipment.

Example of a valid pickaxe detector: the top row may contain three different head materials in slots 0/1/2, while slots 4 and 7 contain compatible shaft/handle parts. Mixed materials are allowed when actual item identity/class/tag evidence supports them. The exact owner-approved pattern and future variants must be captured in regression fixtures, including negative examples.

Every matcher must produce an explanation: detected category, matched positions, roles, rejected positions, evidence, confidence and conflicting signals. When name/context contradicts the shape, do not silently override the player's intent.

---

# 5. Discover the FULL set of templates from the installed game

The owner does not want a tiny fixed template list or a manually maintained list of mod IDs.

At runtime, automatically index all registered vanilla and loaded-mod:
- Item registry entries;
- Block registry entries;
- implementation Java classes;
- superclass chains and implemented interfaces;
- registry namespace/mod ID;
- tags, relevant data components and default properties;
- durability, food/equipment/tool attributes and block states;
- available capabilities and the source of observed evidence;
- relevant interactions/hooks and other inspectable properties.

The catalogue should discover useful implementations such as:
- shovel/tool classes;
- staff/rod/wand-like classes;
- brush classes;
- armor/equippable implementations;
- batteries and energy-storage items;
- blocks with real properties/behaviors;
- modded items and blocks from every currently loaded mod.

A newly installed mod must appear without manually adding its mod ID to a hardcoded whitelist.

Keep a **complete local index**. Candidate prompts may contain a bounded relevant subset, but the AI must be able to search and request additional pages/cursors. Do not let an arbitrary top-N cut-off become the complete template universe. Unsupported/blocked/unknown entries should remain searchable and diagnosable with explicit status and reason.

Important technical honesty: scanning every registered item/block and its reachable superclass/interfaces is not the same as discovering every private helper class hidden in every third-party JAR. Private or undocumented mechanics may need an exposed registry API, mod integration or trusted adapter. Never claim universal inspection of inaccessible private classes.

The AI chooses a suitable template from actual evidence. The template's name or icon does not prove that the new output has the template's behavior.

---

# 6. Red / green / unknown status — strict user-facing meaning

This rule is binding and must be implemented consistently in idea suggestions, result names, tooltips/lore and server-side validation.

- **RED:** a mechanic the player requested or the intended item clearly implies is absent, unsupported, or only partially implemented on the new AICraft output. The result would be an empty/nonfunctional placeholder for its intended purpose, or would not have the full expected mechanic. The red marking warns the player before they trust the item.
- **GREEN:** every required mechanic for the intended purpose is implemented on the new AICraft output through a compatible trusted adapter and is verified by the server. It is not enough that the selected template once had the mechanic, that the AI says it does, or that the image looks convincing.
- **UNKNOWN / YELLOW (where the UI supports it):** evidence cannot be inspected or the runtime result cannot yet be verified. UNKNOWN is never green. It is different from confirmed missing: the mod must say that it could not verify the feature rather than inventing certainty.
- **ORDINARY / NEUTRAL:** a normal basic item with no special mechanic requested or semantically implied may be created as an ordinary base AICraft item. Do not turn every simple item into a red error merely because it has no special adapter.

For a requested functional turquoise book, flight item, energy item, tool, armor piece, storage item or similar object:
- if the required behavior is absent, the item must be red and its tooltip must say exactly what is missing;
- if the runtime evidence cannot be read, it must not be green;
- if the full behavior is implemented and server-verified on the new output, it may be green.

The server, not the AI, sets the final status. Requirements are cumulative (AND): all required mechanics must be present on the same resulting AICraft implementation. Never collect half the evidence from one template and half from another and pretend one output implements both.

A template selection alone never makes an item green. A custom class that has no working implementation is not green. The mechanic must actually work on the output stack in the game.

---

# 7. Preserve actual ingredient characteristics and live state

"Characteristics" means more than the ingredient's type or default class properties. It includes the real state of the exact ItemStack placed in the recipe.

Examples:
- A charged battery must create a NEW AICraft output that already has the compatible transferred charge/capacity semantics. It must not reset to zero simply because the output is new.
- A pre-enchanted pickaxe used as an ingredient must transfer compatible enchantments to the new AICraft item. Do not silently lose enchantments.
- Preserve compatible durability/damage, attributes, data components, CustomData/NBT, fluids/container state and trusted mod-specific state where the new implementation supports them.

For energy, distinguish:
- EMPTY — source capability was read successfully and charge is genuinely zero;
- CHARGED — source capability was read and contains charge;
- NO_CAPABILITY — no matching energy capability is exposed;
- UNKNOWN — capability exists but cannot be safely read or semantics are unsupported.

Missing capability is **not** zero. Unreadable state is **not** zero. Do not fabricate charge or capacity.

For every transferred field, persist:
- exact source slot and registry ID;
- source API/capability and observed values;
- destination adapter and values applied;
- transfer outcome: APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN;
- reason and any explicit conversion/clamping rule.

Configure a real capability/data implementation on the NEW AICraft output. A source battery's capability does not automatically transfer by copying a tooltip or storing a descriptive string. Verify output behavior: charge is actually available, capacity/receive/extract rules work, and state survives stack copies/movement, save/load, reconnect and server/client sync.

Do not sum multiple batteries or merge unrelated states unless an explicit recipe/adapter rule says so. If the output has lower capacity, do not silently discard energy; use a documented conversion or show that the state was not fully preserved.

The same actual-stack rule applies to compatible enchantments, durability, attributes, components, CustomData/NBT, fluid/container values and other trusted mod data. Do not use an empty/default probe instead of the real recipe ingredient.

---

# 8. Stage 1 creation is ONE craft-time design stage

During the crafting operation there is one item-development stage:

**Stage 1 = design and create the item's base functionality at craft time.**

It establishes:
- what the object is and its correct name/identity;
- which template/class is relevant;
- which trusted AICraft adapter implements the behavior;
- base mechanics and properties;
- compatible actual ingredient-state transfer;
- initial visual identity;
- provenance and server verification.

Stage 1 is not an item evolution/progression chain and must not add unrelated later-stage upgrades. It should produce a useful, coherent base item/block, similar to the basic functionality expected from Minecraft objects. It may use an existing compiled template adapter to reproduce non-basic mechanics where needed. A simple object can use the basic AICraft base implementation. A non-basic item is green only when its required template-backed mechanics work on the new AICraft output.

The owner's later product roadmap also defines **Stage 2 after the item has already been created**. This is post-creation refinement/balancing, not a second craft-time design stage. It can tune existing item properties/behavior, add settings intended for Stage 3, and may add new presentation/behavior possibilities such as particles or a 3D item model. It must wait until Stage 1 is complete and accepted.

Stage 3 is not specified. Do not invent its functionality. Stage 2 settings may prepare for it only after the owner-approved Stage 2 design.

Do not confuse development stages with AI analysis-quality settings:
- `Just` is the weakest/lowest analysis-quality option.
- Higher quality settings may perform deeper analysis/search/reviews.
- A quality setting never activates Stage 2/Stage 3 functions during Stage 1.
- Even Just must keep mandatory server validation, output identity, state safety and mechanic checks.

---

# 9. Strict Visual Architect and coherent Minecraft texture design

A separate strict **Visual Architect** is responsible for how the new item is drawn. It decides:
- silhouette and composition;
- material/palette harmony;
- how ingredient motifs influence the new design;
- how the output remains recognizable and coherent beside ordinary Minecraft inventory items;
- final texture resolution.

**16×16 is the default** because the item should fit the normal Minecraft inventory style and must not stand out as a foreign high-resolution image. This is a deliberate style/consistency choice, not an arbitrary technical restriction.

The Visual Architect may choose **24×24** (or another deliberately supported size) only when that resolution genuinely improves the item's readability/silhouette/detail. It must use the smallest resolution that keeps the whole item clear. It must justify non-default dimensions; do not upscale just because more pixels are available. A valid 24×24 choice must not then be forcibly downscaled to 16×16.

A final texture must:
- remain native Minecraft-like pixel art, not photorealism;
- have a transparent ARGB background;
- show the full, centered, recognizable silhouette;
- use crisp pixel clusters and a restrained coherent palette;
- preserve thin/tall proportions without forcing a square-looking object;
- visually fit alongside normal inventory icons;
- use exactly one deliberate pixel-art recovery/normalization at the selected size, not repeated resizing/pixelization.

The image model is the artwork generator, not the final authority. It follows the Visual Architect's selected resolution and visual plan. The chosen width/height must survive texture storage, dynamic registration, resource/model/atlas handling, packet sync, rendering, reload and persistence. Do not claim adaptive resolution is done until tested end-to-end.

The item's appearance must be inspired by the crafting context, not a pasted collage of ingredient pictures.

---

# 10. Learn visual and recipe meaning from crafting examples

The AI should understand what a player means when combining ingredients by learning/retrieving patterns from many crafts.

The long-term target is a dataset of **millions of crafting examples**, but never claim this dataset or training exists until the real data, jobs and model/evaluation are present.

An example should connect where available:
- all nine grid positions and exact ingredient IDs/counts;
- ingredient material families, namespaces, classes, tags and state;
- recipe shape and role of each ingredient;
- intended/output name, category and purpose;
- selected behavior template/adapter and verified mechanics;
- final visual plan: silhouette, palette, materials, motifs and selected resolution;
- provenance: vanilla/mod data, owner-approved example, opt-in player example or synthetic example;
- correctness/evaluation and whether the output was verified.

Owner's illustrative example: **gold + gold + rails** should teach reusable visual relationships. For a similar future craft, gold may contribute a harmonious golden/metallic palette and rail-like ingredients may contribute suitable structural/geometric motifs **when they fit the intended item**. It must not copy a rail sprite literally, paste ingredient icons together, or hardcode a special-case gold+rail rule.

Build an honest path:
1. collect and normalize vanilla and loaded-mod recipe data;
2. extract ingredient slots/materials/roles/patterns and output context;
3. add owner-reviewed and clearly labeled synthetic examples;
4. allow player-crafted examples only with appropriate opt-in/privacy controls;
5. store provenance/version/license and evaluation labels;
6. retrieve relevant examples for each new request;
7. measure accuracy, relevance and mechanic/visual consistency;
8. use actual training/fine-tuning only when a real training pipeline and model are available.

Retrieval from examples is not the same as model training. Do not say "trained on millions" because a prompt mentions many examples or a local index contains many registry entries.

---

# 11. Repeated same craft: offer same-concept variations

When the same or very similar recipe is used again, offer variations of the **same intended item/concept**, not unrelated random ideas.

Variations can change:
- silhouette details;
- palette emphasis/material arrangement;
- ornament/motif placement;
- base properties only where the recipe/context justifies it;
- visual composition and variation seed/ID.

Every variation must retain:
- the requested item's identity and intended function;
- all required base mechanics;
- compatibility with ingredient-state transfer;
- the correct output-name concept;
- a separate saved variation ID/seed and provenance.

Never let visual variety silently break functionality. Every proposed variant goes through the same server-side validation.

---

# 12. Save the complete crafting history and item provenance

Persist enough information to understand exactly how an item was created and to reproduce/audit it after save/load or on another server.

At minimum record:
- stable AICraft output ID and display name;
- all nine input slots, exact registry IDs, counts, roles and relevant actual stack snapshots;
- materials, classes, interfaces, tags and components used in reasoning;
- detected pattern, requested intent and name/context decision;
- selected template ID/class/mod namespace and evidence;
- selected trusted adapter ID/version and supported mechanics;
- requested mechanics and their VERIFIED/MISSING/UNKNOWN outcomes;
- each state-transfer source/value/destination/outcome/reason;
- AI provider/model/profile/protocol/quality trace where known (never store secrets);
- craft-example IDs/retrieval references and dataset version;
- Visual Architect's plan, rationale, chosen dimensions, final actual dimensions, texture ID and content hash;
- variation ID/seed;
- mod/generator/schema versions and timestamps.

Do not store API keys, auth headers, secrets or unnecessary personal information in logs/prompts/provenance. Data must survive save/load, restart, inventory moves, packet synchronization and client reconnect. If a data field is unavailable, state that it was not captured; do not invent it.

---

# 13. Full debug commands and diagnostics

The owner wants comprehensive debug commands, retaining existing commands and adding detailed inspection. Commands should be permission-gated (operator/permission level 2 or equivalent), useful in development and safe for multiplayer.

Required areas:
- status: mod/source/schema/provider/branch/build identity where available;
- grid: all nine slots, positions, exact registry IDs, counts, classes and state snapshot;
- pattern: detected category, shape, roles, positive/negative evidence and conflicting intent;
- catalogue: counts, all registered items/blocks, refresh, search, pagination/cursor and unsupported/unknown reasons;
- template: exact registry ID, Java class, superclass/interfaces, properties, tags, capabilities and evidence;
- adapter: registered implementations, supported mechanics, version and inspection;
- analyze: selected idea, quality profile, analysis trace, selected template and rejection reasons;
- quality: actual model/profile, number of passes/calls, search pages and budget (not merely configured label);
- output: held AICraft item/block ID/name/adapter/template provenance;
- state/energy: exact stored/capacity/permissions/source/destination/transfer outcome;
- enchantments/durability/attributes/components/CustomData/fluid state;
- texture: dimensions, pixel pipeline route, hash, texture ID, normalization count and sync status;
- variation: concept/seed/variation count and saved recipe relationship;
- persistence/network: saved provenance, reload and sync diagnostics;
- selftest/audit/parity: exact checks and PASS/FAIL/NOT TESTED results.

Never expose API keys/auth headers. Debug output should show the reason for red, yellow/unknown, or green instead of a vague label.

---

# 14. AICraft-AI provider and analysis quality

**AICraft-AI is the intended primary intelligence** for interpreting the player's goal, searching the whole template catalogue, choosing an adapter and designing the item and initial visual.

However, no confirmed AICraft-AI service URL, endpoint, protocol, model catalog or authentication contract has been verified in the repository. Do not invent them or claim that integration is complete. Preserve the original AICraftingTable 2.0.0 provider flow as an interim fallback where available. Regardless of provider, the server validates the output identity, adapter, mechanics and transferred state.

Quality profiles control depth, not development stage:
- Just — weakest;
- higher profiles may expand catalogue search, evaluate more candidates, critique name/pattern/mechanics/state/visual consistency and perform extra bounded review passes.

Every profile must keep mandatory server-side correctness checks. If a stronger model/profile is not actually available, show the fallback honestly.

---

# 15. Engineering implementation plan — preserve and extend

Recommended order on the primary branch:
1. Verify the original 2.0.0 binary and map original behavior/parity gaps.
2. Preserve/restore the original table/menu/ideas/result/generation/texture/recipe/persistence/network flow.
3. Ensure the actual nine-slot state/context snapshot is complete and immutable per request.
4. Complete runtime template catalogue and AI-facing search/pagination.
5. Improve semantic intent and per-category positive/negative pattern detection.
6. Build a trusted extensible AICraft adapter registry for real mechanics; implement new adapters only where there is a concrete mechanic contract.
7. Make every ordinary result a new AICraft identity; ensure exact output name and provenance.
8. Complete real state transfer on the new output, especially charged battery and pre-enchanted pickaxe.
9. Implement strict red/green/unknown/ordinary status from server evidence.
10. Implement Visual Architect resolution/composition and preserve dimensions end-to-end.
11. Build craft-example retrieval/data/evaluation path; do not fake training.
12. Add same-concept variations with provenance.
13. Complete full operator debug suite.
14. Test client, dedicated server, save/reload, reconnect, networking and representative third-party mods.
15. Pass Stage 1 acceptance gate before Stage 2 begins.

Do not try to make every feature green by loosening validation. Do not mark an unsupported feature as implemented just to show an attractive item. A missing adapter should remain missing/red until a real adapter is compiled and tested.

---

# 16. Current verified findings and implementation honesty (snapshot: 2026-12-24)

These notes are grounded in the primary restart branch and should be rechecked against the current exact commit before code changes.

### Original binary / source parity
- The original 2.0.0 JAR has recorded SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- The JAR was retained as the immutable reference.
- Editable source baseline is the imported upstream NeoForge 1.2.0 port; exact source/binary parity is not established.
- No full live Minecraft client/server/modpack parity test is claimed.

### Template catalogue
- A live runtime registry catalogue foundation exists for registered item/block entries and relevant descriptors.
- The prompt candidate list is bounded, and complete AI-facing cursor/pagination retrieval remains unfinished. Do not say the model already receives every template at once or can already page the full index unless code proves it.

### Output mechanics
- Fresh AICraft output path, dynamic base items, block outputs and trusted adapter foundation exist.
- Some standard tool/food/brush mechanics exist; unsupported categories must remain red/unknown.
- A full universal adapter set does not yet exist. Armor and other unsupported behaviors require proper adapters and tests.
- A selected template is never proof by itself.

### Energy and stack state
- A per-stack AICraft EnergyStorage implementation for standard NeoForge `EnergyStorage.ITEM` exists in the candidate source.
- Some actual source-stack state transfer logic and tests exist.
- Third-party mod energy APIs need trusted integrations.
- Full charged battery -> fresh AICraft output -> save/load/reconnect/client sync must be tested in game; do not claim end-to-end runtime completion without that test.
- Compatible enchantment transfer has some code/fixtures; do not assume every enchantment/component/mod state is supported.

### Visual Architect — confirmed static defect
**BUG-20261224-001:** on the primary branch at base SHA `711cdd520f78eb73798785e5f3c2e3151d6e7bff`, a generated item image that reaches `SSelectIdeaPacket.applyGeneratedResult` with non-null raw texture goes through `TextureManager.applyTexture` → `SpritePipeline.process` → `SpritePixelizer.fitNativeInventoryIcon`. The final fitter unconditionally allocates a 16×16 canvas; the image prompt also explicitly demands 16×16. Thus a 24×24 architect decision cannot survive this pipeline. The recovery path itself can return square 16–32 textures; the final fit discards that flexibility.
- Root cause is confirmed by source inspection, not by live client reproduction.
- The first fix must add a validated resolution/rationale field (legacy responses default to 16), use the selected size in image prompting and final normalization, persist final dimensions, and add 16/24/32 fixtures. The existing dynamic renderer uses the image's width for texture allocation, but client rendering/sync is not runtime-verified.
- At the time of this record, adaptive resolution is NOT implemented. Check the engineering notebook for subsequent fix records and exact SHAs.

### Craft-example learning
- The owner-approved goal is millions of crafting examples and meaningful relationship learning.
- A verified million-example dataset/training run/model/evaluation has NOT been established by the current documented state.
- Build retrieval/data/provenance/evaluation first; claim training only with evidence.

### AICraft-AI / quality
- Real AICraft-AI endpoint/protocol/model/auth is unconfirmed.
- `Just` is the weakest owner-defined analysis quality, but a full quality/budget UI/trace is not confirmed complete.
- Preserve old provider fallback where present.

### Debug
- Several debug commands and self-tests exist; a complete comprehensive command surface described in section 13 is not established as finished.
- Separate command compilation from actual execution in a Minecraft world.

### Current branch history reference
When the owner-memory contract was first mirrored, the repository had 15 branches. The dedicated `archive/project-memory` branch was added later; the current audited set has 16 refs including `main` and this archive. Branch purposes and PR tracking live in `BRANCH_INDEX.md`; each working branch has its own `BRANCH_STATUS.md`. Always fetch current refs before writing; never modify `main` unless the owner explicitly authorizes it.

---

# 17. Mandatory memory-writing rule for every AI and every branch

This is an explicit owner requirement.

Every AI session/agent must record each meaningful discovery, error, decision, fix, workaround and new idea in GitHub **in the branch where that work was performed**, inside that branch's `BRANCH_STATUS.md` append-only work log. Do not rely on chat history or model memory. The `archive/project-memory` branch holds the one full cross-project engineering journal; add a concise linked summary there as well for cross-branch issues.

For every bug, record a unique `BUG-YYYYMMDD-NNN`:
1. exact branch and starting/fixed commit SHA;
2. trigger conditions: action, grid/slots, actual ItemStack state, settings, mod/version, server/client context;
3. expected versus observed behavior;
4. exact class/method/file/log evidence;
5. confirmed root cause separately from hypotheses;
6. smallest compatible fix and why original mod behavior is preserved;
7. regression tests and their exact results;
8. CI workflow/run ID tied to exact SHA;
9. runtime tests not performed marked NOT TESTED;
10. compatibility, rollback and next action/owner.

For every design/solution decision, record a unique `DEC-YYYYMMDD-NNN`:
- original problem/question and evidence;
- chosen approach and rejected alternatives with reasons;
- invariants that must remain true;
- affected source files, APIs, saved data and packets;
- tests/evidence and exact SHA;
- implementation status, uncertainty and next task.

Rules:
- Keep engineering journals append-only. Correct an old note by adding a linked correction; do not silently erase the record.
- A requirement is not code. A plan is not a feature. A code patch is not a tested fix. A build pass is not an in-game result.
- Distinguish PASS / FAIL / NOT TESTED and name the exact commit.
- Before changing shared files, post `[CLAIM]` to Control Room Issue #5 with agent, role, branch, exact HEAD, files owned, objective and test plan.
- After work, post `[UPDATE]` or `[HANDOFF]` with commit SHA, files, preserved behavior, tests, CI and gaps.
- Update `AI_SWARM_RESTART_HANDOFF.md` in `archive/project-memory` whenever an implementation workstream changes. Keep coordination branch focused on agent ownership and assignments.
- Every non-main working branch must have its own `BRANCH_STATUS.md`; append branch-specific completed work, bugs, decisions, test results, and remaining tasks there. Link exact commits and the canonical notebook. Do not copy `OWNER_PROJECT_MEMORY.md` or the full engineering notebook into feature branches.
- Never edit a specialist agent's production files without checking ownership and posting a handoff. `main` is frozen and must not be used for documentation cleanup.

The goal is that after a chat reset, the next AI starts at `archive/project-memory`, reads this owner contract, the engineering notebook, the restart handoff, the master prompt and branch index, then opens the selected branch's `BRANCH_STATUS.md`. This recovers the full owner intent, architecture, bugs, decisions, tests, missing work and next step without asking the owner to repeat the project.

---

# 18. Final non-negotiable checklist for every change

Before coding:
- Am I extending the original AICraftingTable 2.0.0 idea instead of replacing it?
- Am I preserving all existing working behavior and APIs?
- Do I know the exact player intent, output name and nine-slot arrangement?
- Have I found all relevant templates from the complete runtime index, or requested more pages?
- Am I selecting a template as a reference, then creating a fresh AICraft output?
- Does the trusted adapter genuinely implement all requested mechanics on that new output?
- If behavior is missing/incomplete, will the result be red? If unknown, will it avoid green?
- Are actual charge/enchantments/durability/components preserved where compatible?
- Does the texture fit normal Minecraft pixel art, with 16×16 default and a justified adaptive size only when truly useful?
- Are crafting examples used as contextual guidance rather than copied sprite collage?
- Are same-recipe variations still the same intended concept?
- Is all recipe/state/template/adapter/texture provenance saved?
- Are debug commands/tests updated?
- Have I written the exact reasoning and evidence into this branch's notes?

If any answer is no, stop and fix the design or document the precise blocker. Do not silently simplify the owner's idea.

## Current verified implementation status — 2026-12-25

Current primary branch / PR #14 code HEAD: b8292d50dd99c26c1f4680abe9cc0732c6ade9ba. PR #14 remains open and draft. Canonical archive branch remains archive/project-memory. main is untouched.

Verified implementation slices:
- Package H: Visual Architect item texture resolution, 16x16 default with justified 24x24/32x32, preserved through pixelizer/pipeline/texture storage. Exact-head push+PR checks passed on 9bcbbe2a13b078d173fe9047c1244625009a573a.
- Package I: dedicated fresh AICraft armor output bases for helmet/chestplate/leggings/boots, template slot and pattern checks, armor attributes/durability, exact-stack state, template repair/enchantment behavior, worn texture first layer, base/enchant/dye/trim tags, packaging into JAR. Exact-head push+PR checks passed on 094ff0d9654fa873d5566a640090da46c92a7555. Multi-layer armor appearance remains partial.
- Package J: structured recipe snapshot v2 for all nine slots, ingredient IDs/classes/counts/damage/roles, structured active/stored enchantments, attribute summaries, bounded component and CustomData provenance, energy capability states, and /aicraft debug provenance. Exact-head push run 51756084181 and PR run 51756091214 passed on b8292d50dd99c26c1f4680abe9cc0732c6ade9ba.

Latest Package J artifact:
- Artifact 17836283966; ZIP SHA-256 959125977dec939a90faab0a508e8b97cdce486f18615741fb5f677f58db86a8.
- Built JAR SHA-256 46f20577db23c1f59d870d28a08693ad7c7f431f07903d1bb0c8ac2ed1abb037, size 706426 bytes, 384 entries.
- Untouched original reference JAR SHA-256 6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971.

These are code/build verification results only. Minecraft client/server runtime, armor equip/render, debug command execution, persistence, reconnect, networking, multiplayer and modpack checks remain NOT TESTED. The output is not yet the owner gameplay-test build and Stage 1 is not complete.

Next package: introduce a common per-field transfer outcome ledger with APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN, exact source slot and registry ID and reason. Continue after that with full AI-facing registry pagination, runtime battery persistence/sync, craft-example retrieval/evaluation, same-concept variation persistence, full debug coverage, remaining armor visual behavior, and final original-mod parity/runtime acceptance. Keep all work on the primary integration branch, do not touch main, and keep PR #14 draft until owner approval.

## Latest owner-list completeness audit — 2026-12-25 (AUDIT-20261225-001)

The owner list was rechecked against live source on primary integration branch. It is NOT fully implemented. Build-tested slices: adaptive 16/24/32 Visual Architect; dedicated armor adapter source/resources; recipe snapshot provenance v2. Current code-bearing SHA: b8292d50dd99c26c1f4680abe9cc0732c6ade9ba. Latest branch tip e17753e3baead1d55d702a5e2459e48f57882bd7 is documentation-only; its push and PR CI runs 51756522784 / 51756528895 succeeded. PR #14 open/draft, main unchanged.

Confirmed present: normal item/block paths create new AICraft outputs; exact 3x3 context and limited known tool/armor patterns; full local index of loaded registered Items/Blocks; real BrushItem-based output; generic functional mining/plowing item, food, armor and dynamic block adapters; red known-missing / yellow unknown mechanic status; per-stack NeoForge EnergyStorage and compatible enchantment transfer paths; nine-slot provenance v2; several permission-2 diagnostics.

Still partial/not implemented: no complete AI registry pagination (prompt only 80 item/48 block ranked candidates); no general staff/rod and broad modded mechanic output adapters; naming has no general semantic consistency validator; no comprehensive transfer result ledger or application of most generic attribute/CustomData state; non-NeoForge energy integrations unsupported; craft-example retrieval/database/million-example training/evaluation absent; same-concept variations absent; full debug surface incomplete; full provenance and runtime save/load/network/reconnect evidence absent; normal enchanted-pickaxe direct ingredient fixture not specifically complete; multi-layer armor visuals partial; full original parity and client/server/multiplayer/modpack runtime not tested.

See AUDIT-20261225-001 in docs/ENGINEERING_NOTEBOOK.md and the refreshed STAGE1_START_CHECKLIST.md. Do not present an artifact as the final Stage 1 user-test build until every acceptance gate and owner acceptance pass.


## Package K — field-level transfer outcome ledger (2026-12-25)

Implementation is on `chief/restart-2.0.0-from-original`, latest code/test commit `b4f4f1bdefedd046ef9db8cb774238e6524b4483`. Stage 1 remains incomplete; exact-head CI is pending at this note.

`GeneratedItem` now writes bounded `aicraft.transferOutcomes` entries with schema version, field, status (`APPLIED`, `PRESERVED_NOT_APPLIED`, `MISSING`, `UNKNOWN`), source slot, source registry ID, source/output summaries, reason and adapter ID. Ledger is capped at 128 entries and records truncation explicitly. It covers durability ratio mapping, CustomData provenance-only preservation, generic attribute-modifier provenance-only preservation, NeoForge energy, and per-enchantment transfer outcomes. `/aicraft debug provenance` prints the ledger with status colors and source/adapter/reason.

Important safety/correctness refinements:
- Removed the old "first stateful ingredient wins" fallback. If multiple stateful ingredients exist and no exact template stack identifies the source, source state is UNKNOWN rather than silently taken from the first stack.
- Split energy capacity setup from actual ingredient charge transfer. A template probe can define the output capability's capacity but cannot be reported as an applied ingredient charge; that case is explicitly `PRESERVED_NOT_APPLIED`.
- Kept energy self-tests out of the crafting path; tests must never execute on each craft.
- Provenance-only CustomData and generic attribute summaries are never labelled APPLIED.
- Added VerificationSuite source-contract assertions for ledger fields and debug visibility. These are build/source checks, not live Minecraft runtime proof.

Known limitations remain: generic source attribute modifiers and arbitrary mod CustomData are still provenance-only without a compatible trusted adapter; foreign energy APIs are not supported by this package; enchantment and charged-battery end-to-end behavior still require live fixtures and save/reload/sync testing. The ledger is not proof that every mechanic was transferred. Exact-head Build run IDs: push 51758240963 and PR 51758249318; both were IN_PROGRESS at note time. Do not claim PASS until both finish on this exact SHA. PR #14 stays draft; main untouched.

## Package L — catalogue-driven planning, strict mechanic validation and archaeology brush (2026-12-25)

Implementation branch `chief/restart-2.0.0-from-original`. Code was added across commits including `f26403a`, `f38619c`, `e1b2538`, `905b429`, `c842d71`, `6f1cfdb`, `5fad0f7`, `3757fe1`, and the current implementation status commit `2212c25f057f70c941c681af94ee241434731382`. Current exact-head Build has been queued; do not claim PASS until run 51761745115 finishes.

Implemented:
- Full loaded registry item/block catalogue can be searched in bounded pages; debug command `/aicraft debug catalogsearch <item|block> <offset> <query>` exposes it.
- AI planner has a bounded discovery protocol: at most three additional 20-entry pages, offsets 0/20/40, repeated page protection, no page discovery for forced implementation IDs or special book modifier.
- Query expansion includes Russian terms for staff/rod/wand/brush/pickaxe/shovel/armor/battery/food/book; classes and registry IDs contribute to search relevance.
- All nine prompt slots now include exact position, stack description, semantic role and role source, drawn from the actual matched recipe pattern.
- Native DiggerItem family is not green merely because it is a tool class; its matching exact Pickaxe/Axe/Shovel/Hoe shape and matching subtype are required.
- Special/turquoise book intent is not accepted by colour or name alone. It requires exact registration and a valid special-book + existing AICraft target recipe; otherwise it reports MISSING. Existing original-flow special-book target modification remains the explicit identity-preserving exception.
- Added archaeology Brush recipe recognition (feather/bristle slot, core-material slot, handle slot), AI payload requirements, BrushItem template ranking and a fresh AICraft MainBrushItem output path.
- Mechanic validator recognizes actual BrushItem inheritance as archaeology brushing behavior. A server selftest builds from the real brush template and checks the output is a BrushItem but not vanilla Items.BRUSH, and verifies the mechanic on that exact output.
- Debug adapter inventory separates trusted inspection adapters from AICraft output factories.

Verification added:
- VerificationSuite source checks cover AI catalogue paging, Russian search synonyms, specialized-template safety, special turquoise-book gating, brush selection/ranking, nine-slot semantic context, and adapter inventories.
- `/aicraft debug selftest` includes live Brush recipe and generated-output fixtures.

Limits / honest status:
- No millions-example dataset, retrieval index, model-training pipeline, or evaluation exists yet.
- No stored same-concept variation seed/ID or repeat-craft variation selector exists yet.
- Arbitrary modded staff/wands and proprietary subclasses can be indexed but are not automatically cloned. Without a trusted compiled output/mechanic adapter, unique behavior remains UNKNOWN/MISSING.
- Generic arbitrary mod CustomData/attributes and foreign energy APIs are not universally applied; several are retained as provenance only.
- AI catalogue paging is intentionally bounded to three extra page requests per normal craft; private helper classes in mod JARs are not discovered.
- Runtime client/dedicated-server brush interaction, battery persistence, enchantment transfer, sync/reconnect, multiplayer, modpack tests and original-binary full parity are still NOT TESTED.
- Exact-head CI pending at this update (push run 51761745115; inspect before claiming pass). Stage 1 remains NOT COMPLETE. PR #14 stays draft; main untouched.

## Package M — trusted generated-output identity and mod adapter integration (2026-12-25)

Implementation branch: `chief/restart-2.0.0-from-original`; status commit: `fd68a83af24664520970de430eacf60fd959f6cf`. Exact-head Build runs: push 51766087108 and PR 51766092873 were pending when this record was added.

- Added `TrustedItemTemplateOutputAdapter`: selects by exact registered source template Item, creates a separate output stack, and is explicitly selectable by AI via the exact `output_adapter_id` shown for that template.
- If any template output adapter supports the chosen source Item, the AI must explicitly choose an exact registered adapter ID; missing, invented, wrong-template, or block/legacy adapter IDs fail closed.
- Added `AICraftGeneratedOutput` contract. A trusted output adapter is rejected unless its fresh output Item implements this contract; merely returning a different vanilla/mod Item is not enough.
- The output contract initializes ID/name after recipe and state-transfer provenance have been written. Built-in MainItem, MainBrushItem and AICraftArmorItem implement it; MainFoodItem inherits it from MainItem.
- Fresh adapter outputs discard stale nested `aicraft` metadata before the new ID/name/recipe/provenance is written; non-AICraft mod CustomData is retained.
- MainBrushItem and AICraftArmorItem now use the same generated-name status helper as MainItem, so a required but unverified mechanic displays red on those types too.
- TrustedItemMechanicAdapter can validate exact final output stack independently of source template. Conflicting VERIFIED/MISSING evidence resolves to UNKNOWN.
- Late item/block mechanic adapter registration refreshes a previously built runtime catalogue snapshot automatically.
- Added `docs/TRUSTED_ITEM_ADAPTERS.md` with registration and staff-style integration contract. The template-output factory and mechanic inspector are intentionally separate.
- Server `/aicraft debug selftest` adapter fixture now passes through full `GeneratedItem.makeItem`, checks fresh AICraft type, generated ID/name and mechanic status, and rejects an unmarked ordinary Item and unknown adapter IDs.

CI status at archival moment: exact-head push Build 51766087108 and PR Build 51766092873 pending. Do not claim Package M passes until both are successful. Actual game runtime still NOT TESTED.

Remaining: real per-mod output/mechanic adapters (including modded staff/wands) must be supplied and validated by each integration; million-example corpus/retrieval/training/evaluation; persistent concept variations; broader component/energy/enchantment transfer; actual in-game brush/staff/battery/enchantment tests; sync/reconnect/dedicated-server/multiplayer/modpack; full original 2.0.0 parity. Stage 1 remains NOT COMPLETE; PR #14 draft; main untouched.


## Full Stage 1 owner-list audit — 2026-12-25

The complete requirement-by-requirement matrix is archived in DEC-20261225-007 at the end of docs/ENGINEERING_NOTEBOOK.md. Overall completion has been corrected to **~50% of the full owner list**, not 57%. Package M now has exact-head Push Build 51766864913 PASS and PR Build 51766869078 PASS after fixing the stale brush assertion (current PR head 079cbcb486dc53e52233e78f7785f685fb0be62c). This is automated CI only, not a live Minecraft gameplay test.

Explicit execution rule: every code audit must simultaneously compare to and execute the next safe missing Stage 1 checklist item, add regression tests, and record each change/fix/idea in BRANCH_STATUS, canonical archive and Control Room Issue #5. Do not only produce audits. PR #14 stays Draft; avoid further main changes.


## Package N — staff/wand patterns and owner test build (2026-12-25)

Implementation head tested: `1e029f5432d2318853328e085ffe468fa7da3fc8`; Push 51768360283 PASS and PR 51768367645 PASS.

- Added distinct 9-slot Staff and Wand recipe patterns: Staff focus slot 0 + shaft slots 4/8; Wand focus slot 1 + handle slot 4.
- Focus validation is strict (gem/crystal/ingot/metal and specific vanilla magical materials); ordinary planks, tools, foods and handles are rejected.
- Semantic roles STAFF_FOCUS/STAFF_SHAFT/WAND_FOCUS/WAND_HANDLE are forwarded to AI.
- Generated staff/wand intent requires exact-output mechanic inspector proof (`staff use` / `wand casting`). Without a real integration, output stays UNKNOWN/RED, never green.
- Live server selftest includes registered ItemStack fixtures for staff/wand; VerificationSuite covers patterns, roles, Russian naming and anti-confusion negatives.
- Fixed C-token matcher bug in both actual ItemStack and string fixture paths: valid focus must be recorded as a matched material.
- Owner gameplay-test build: artifact 17840889824; mod SHA-256 `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`; artifact ZIP SHA-256 `ca1582125f92cbe6c330757d9690ce526c433463e304da8df6c83b2b46190680`. Original JAR checksum matches baseline `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- Current estimate **~51%** of all owner requirements; Stage 1 NOT COMPLETE. No actual modded staff/wand mechanics are bundled. Build is for targeted owner testing of recipe pattern, fail-closed UNKNOWN and brush selftest.


## Package N latest-head verification and artifact refresh (2026-12-25)

After the Package N code head `1e029f5432d2318853328e085ffe468fa7da3fc8` and its Push/PR PASS, the implementation branch received a BRANCH_STATUS-only commit `a3e353b23d88c441752201c5242695b0104323b3`. Current PR head is now `a3e353b23d88c441752201c5242695b0104323b3`; exact-head Push Build 51768698071 PASS and PR Build 51768703824 PASS.

Refreshed exact-head artifact ID 17841028404. Mod JAR SHA stays `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`; artifact ZIP SHA `7160c813f09d697c55a018f9ec331ef4ecc9ae2a8cf2403fce96f201f35b016b`; original JAR remains exact baseline checksum. The direct mod JAR and package ZIP have been retrieved/materialized and verified in the active runtime.


## Package O — BlockItem and legacy provider selection correction (2026-12-25)

Owner-reported in-game errors exposed two defects. First, the ITEM catalogue could admit a `BlockItem` wrapper even though the actual template is a registered BLOCK entry. `isAllowedItemImplementation` now rejects BlockItem while keeping its corresponding Block in the independent BLOCK catalogue. Second, old 2.0.0 provider responses could be converted from an unknown `item_class` label into a strict invalid `implementation_id`. Legacy normalization now leaves the new ID blank when the provider omitted it, allowing the resolver's existing safe `standard` / `food` fallback; explicit unknown IDs still fail closed. The AI correction retry now includes the exact validation error and ITEM/BLOCK guidance.

Added runtime fixtures `selfTestItemBlockTemplateSeparation` and `selfTestLegacySelectionCompatibility`, exposed through `/aicraft debug selftest`, plus VerificationSuite coverage. Code commits are recorded in `BRANCH_STATUS.md` Package O and `docs/ENGINEERING_NOTEBOOK.md` DEC-20261225-009. At time of this note the exact-head Push Build 51770015594 and PR Build 51770020534 were still in progress on head `8832f2a3ae257ee3d3f679f9bf8f79f6f676546c`; refresh before claiming CI success. Owner runtime retest not yet performed. Overall remains ~51%; Stage 1 NOT COMPLETE; PR #14 Draft; main untouched.


## Package O verified result (2026-12-25)

The BlockItem and legacy-provider fixes passed exact-head CI on `1aea68f543d23d6b8d76686ed4959177b31debe2`: Push Build 51770387174 PASS and PR Build 51770393168 PASS. `:verifyModLogic` specifically reports `BlockItem catalogue separation and original legacy fallback: PASS`; all focused regression checks passed. The initial compile failure was a missing `MainItem` import in `AICraftDebugCommand`; added in `e8a244bfcb5208122bcaa9ca3b26b9a25e182f92` and reran both exact-head workflows successfully.

Artifact 17843135088: JAR SHA-256 `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; ZIP SHA-256 `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`; original reference JAR SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971` (unchanged). ZIP contains the new mod JAR and untouched original reference.

Runtime selftests are compiled and wired into `/aicraft debug selftest`, but no owner Minecraft retest has yet confirmed the screenshot errors are gone in a live session. In a backup/throwaway world, test a block craft routing via BLOCK to fresh AICraft block, run the full debug selftest, and exercise the legacy-shaped provider path when applicable. Keep latest.log if it recurs. Overall remains ~51%; Stage 1 NOT COMPLETE; PR #14 Draft; main untouched.

## Package P — persistent same-concept craft variations (2026-12-25)

Implementation code tree validated at SHA `1aea68f543d23d6b8d76686ed4959177b31debe2`; the later `BRANCH_STATUS.md`-only commit is `411364b0c81632a2c510d6839dea15fdd899d623`. Exact-head Push Build 51770387174 PASS and PR Build 51770393168 PASS.

- World SavedData `aicraft_variation_history` is keyed by player UUID + normalized idea concept + exact 9-slot positioned grid SHA-256 fingerprint. Limits: 512 global records, 8 accepted variants per player/concept/grid.
- Every accepted generated variant stores its ID, display name, exact source template registry ID, output registry ID, bounded visual summary, index, seed and timestamp.
- AI planner receives previous variant information plus a seed and is told to create a visually distinct version of the SAME concept while preserving function and mechanics. Prompt uses the base normalized concept, not the newly suffixed output ID.
- On a repeated normal craft, the table creates a new result ID `<base>-vN-<playerKey>` and a visible `(Вариант N)` label; player-specific suffix prevents global ID collisions. The first accepted craft is saved as #1, also when the original saved-item cache path is used.
- Result gets variation metadata before storing. Persistent history is committed only after `armGeneratedResult` accepts the output.
- Added `/aicraft debug variations` to inspect held item variation metadata plus the player's recent saved variants. Added fingerprint fixture to `/aicraft debug selftest` and source contract `verifyCraftVariationContinuity`.
- Special book modifier and explicit identity-preserving regeneration do not switch to a new variant ID.

Owner testing package:
- Artifact ID 17843135088, ZIP SHA `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`.
- Mod JAR SHA `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`.
- Original reference JAR checksum inside ZIP verified unchanged: `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- Push 51770387174 PASS and PR 51770393168 PASS on exact code SHA `1aea68f543d23d6b8d76686ed4959177b31debe2`.

Limitations: no simultaneous multi-choice variation selector yet; current behavior creates the next distinct variation on repeat crafting. Legacy remote proxy receives variant ID/name but not prior visual-summary prompt context, so distinct visual designs are not guaranteed in that provider mode. Minecraft live behavior/persistence/multi-player testing remains for owner. Overall owner-list estimate ~52%; Stage 1 is not complete.


## Owner clarification + Package R — exact block-template implementation and real NeoForge testing (2026-12-25)

**Owner's explicit requirements (must persist across all future handoffs):**
1. Preserve and restore ALL original AICraftingTable 2.0.0 behavior: original table/menu/UI, 3x3 recipe flow, three ideas, selection/result slot, vanilla/modded item/food/brush/block outputs, recipe/remainder behavior, generated textures/resources, saved data, networking, synchronization, persistence, commands, and provider compatibility. Do not call the restart complete while any original feature is missing or unverified. Do not replace the original design with a generic recipe picker.
2. For every selected BLOCK template, pass and preserve its exact namespaced `Block` registry ID, not the corresponding `BlockItem`. Resolve the exact selected Block from the complete loaded BLOCK catalogue. Do not guess an arbitrary first catalogue entry or silently switch to another template.
3. Generate a fresh AICraft block output (`AIBlockItem` backed by a registered AICraft `AIPlacedBlock`), never return/copy the original vanilla/mod BlockItem or a template stack.
4. The selected template must materially control every supported aspect of the generated block: structural family/shape (cube, plant/cross, slab, stairs, fence, wall), texture treatment, and source-evidenced supported native properties (mineable tool, hardness, light, sound, flammability and applicable transparency). Template class/property facts must override invented AI guesses where the adapter supports them.
5. Required base placement must be checked on the exact fresh output before GREEN. Candidate/idea inspection before generation must stay UNKNOWN, not green. GREEN only when all requested/supported mechanics are proven on the same fresh output. Unsupported BlockEntity, storage, machine, automation, interactive or other specialized behavior remains MISSING/UNKNOWN/RED; never fake it based on the template name.
6. Exact whole-word intent detection is required: `Блок высокой травы` is a block request; `Блокнот` is not. Explicit BLOCK requests must bypass stale cached ordinary-item results. Ordinary item requests must retain their original path.
7. Keep the original remote provider request/response contract intact. Do not invent an API endpoint. If its legacy result only contains one image, document that it cannot provide the richer three-face plan; use a constrained fallback without claiming local-planner parity.
8. The user explicitly asked to reach at least 60% of the full Stage 1 owner checklist, but do not inflate percentage: advance from ~52% only after verifiable source/test/runtime evidence and keep all unfinished gates visible.
9. The user requires an interactive full Stage 1 list showing EVERY owner requirement, each with `✓` (verified), `~` (partial/unverified), or `—` (not implemented), preferably in a grid/table with editable checkboxes and persistent user marks. The list must not treat CI as live acceptance.
10. User explicitly requested an isolated testing/archive branch named `start testing`. Git branch naming cannot contain a space, so the actual branch is `start-testing`. Keep PR #14 Draft and never merge or modify `main` without owner permission.
11. User requested a real stress/runtime test using Minecraft 1.21.1 + NeoForge. Do all feasible automated, dedicated-server, GameTest and integration/runtime execution. Explicitly report any client GUI/auth limitation; do not claim a full client stress test unless a client was actually launched and exercised.
12. Every clarification, observed error/screenshot, root cause, unsuccessful attempt, corrective edit, exact commit, CI result, artifact hash, test boundary and remaining limitation must be recorded in this project memory, the implementation status, and Control Room Issue #5. The owner explicitly corrected that updates must go into PROJECT MEMORY, not only assistant memory.

### Reported block-crafting failure history
- Earlier error: `A BlockItem is a block template, not an item output. Select its exact BLOCK registry entry.` Root cause: BlockItem wrappers were allowed into the ITEM candidates. Fix: reject BlockItem as ITEM candidate while retaining its paired Block in BLOCK catalogue.
- Earlier error: `AI selected an unregistered legacy implementation`. Root cause: old 2.0.0 provider's legacy `item_class` was copied into strict newer `implementation_id`, bypassing legacy standard/food normalization. Fix: preserve safe old fallback while rejecting explicitly unknown IDs.
- Owner then reported a block UI tooltip: `AICraft: MISSING ... UNKNOWN is not verified. Block placement: MISSING — The selected implementation does not expose the required behavior.` Root cause investigation: ideas used ITEM-only `ItemMechanicValidator.inspectIdea` for block candidates, so exact Block registry identity was not being selected/passed. Legacy remote provider routing was item-only and could create `MainItem`; explicit block requests need the distinct block generator.
- Additional discovered risks: old cached ordinary-item result could bypass block generation; `Блокнот` could match substring `блок`; weak plant-image grid detection could reject otherwise usable legacy image; block classes such as slab/stairs/fence/wall/bush must not be silently forced into cube; non-occlusion must not be equated with transparent pixels; a candidate's compatibility is not proof that the new output actually implements it.

### Package R — implementation state at current head
**Current code HEAD:** `414edc4973b874e7d3a3400ae47ab8c91d59d5ae`.
**Testing branch:** `start-testing`, currently points to the same HEAD. **Implementation source branch:** `chief/restart-2.0.0-from-original`.
**PR #14:** OPEN / DRAFT, base `main`. `main` untouched.
**CI/runtime status for Package R:** NOT YET VERIFIED at current HEAD. Prior Package Q CI PASS (`8d070efe77c5b27666798ffa61caf6d6be5df957`, Push `51775206865`, PR `51775214362`) does NOT validate the subsequent Package R code.

### Source changes currently present but not yet exact-HEAD verified
- `ItemIdeas` uses BLOCK-specific inspection for block concepts instead of the ITEM-only scanner and stores the candidate implementation ID.
- `BlockOutputIntent` resolves a selected exact BLOCK ID first, with controlled concept/recipe matching; preserves native supported shape families and can map actual source BlockState properties (tool, destroy speed, light, sound, flammability, selected transparency treatment) into a new GeneratedBlock.
- Structural-family enforcement maps a selected slab/stairs/fence/wall/bush template to supported AICraft slab/stairs/fence/wall/CROSS output families; specialized unsupported subclasses and BlockEntity templates remain MISSING/UNKNOWN.
- Local `GPTBlockGenerator` is instructed to use the selected template shape and the exact source native properties after the model texture plan, rather than letting AI override trusted facts.
- Legacy remote block route still uses the original `ItemRequest(craftingGrid,id,name)` and returned image; it must be checked that the common selected-template adapter is actually applied in that route.
- `AIBlockInstaller` checks the exact new AICraft `AIBlockItem`/`AIPlacedBlock`, records base placement, compares supported template properties against output, and does not let UNKNOWN hide a known MISSING property. Tooltips can show verified placement while other required mechanics remain missing.
- Added source/runtime VerificationSuite assertions for block idea routing, selected template identity, property mapping, placement gate and fail-red mismatch behavior. These tests still require exact-head execution.
- Transparency logic was corrected so non-occluding structural shapes do not automatically become transparent pixel textures.

### Immediate next actions (do not stop at the audit)
1. Run the full Gradle build and `verifyModLogic` on exact current HEAD, fix all compile/test failures before packaging.
2. Confirm block selection flows from idea -> candidateImplementationIds -> exact BLOCK descriptor -> GeneratedBlock.templateRegistryId -> generated BlockItem -> installer validation. Cover vanilla and arbitrary registered mod Block IDs.
3. Ensure both local and legacy provider routes apply the same trusted exact-template property adapter. If the legacy image path cannot realize the selected structural model, keep the affected mechanic red and explain the exact missing support instead of pretending parity.
4. Add/execute live fixtures for stone, tall grass, slab, stairs, fence, wall, glass, a representative BlockEntity chest and a modded Block. Assert native supported properties match; specialized mechanics stay red; actual output is fresh and placeable.
5. Strengthen installer selftest to prove both correct output -> VERIFIED and mismatched selected-template properties -> RED/MISSING on the exact output. Ensure the test's template metadata key and tooltip descriptions match current runtime code.
6. Compare original 2.0.0 classes/resources/recipes/UI/packets/runtime feature behavior against the immutable reference JAR, classify every regression and restore missing behavior surgically.
7. Create the complete interactive Stage 1 requirements matrix from the canonical owner checklist/spec; retain `✓ / ~ / —` semantics and a separate runtime evidence column.
8. Run exact-head Push and PR CI, download and inspect the artifact, verify both JAR checksums and unchanged original reference JAR.
9. Attempt NeoForge 1.21.1 server/GameTest runtime stress in the available Java 21 environment. Record environment, command, run logs, test counts, durations, crashes, tick/heap metrics if measurable. Do not claim a graphical client test if unavailable.
10. Update all canonical memory/status files and Issue #5 after every meaningful change. Target 60% only by closing evidence-backed Stage 1 items; overall progress stays ~52% until additional acceptance work is actually verified.

### Required status vocabulary
- `✓` = implementation plus relevant automated/source checks verified; use an additional separate `LIVE PASS` only when real Minecraft behavior has been executed.
- `~` = partial implementation, source-only, automated-only where runtime is required, or compatibility is not yet complete.
- `—` = no implementation/evidence yet.
- Keep CI PASS, source confirmed, server runtime, client runtime, save/reload, multiplayer and owner acceptance as distinct evidence levels.


## Owner clarification — persistent real NeoForge test environment (2026-12-25)

The owner requires a dedicated Git branch named exactly `start-testing` as the permanent test line. For every test cycle, port the exact candidate mod/JAR and relevant code from the implementation branch to `start-testing`; do not test a stale artifact. Build a complete Minecraft 1.21.1 + NeoForge 21.1.244+ + Java 21 environment and use real game/server commands to eliminate as many manual owner checks as possible. Prioritize actual table use, idea selection, block generation/placement, original item/food/brush/block behavior, persistence, networking and stress/regression checks. A successful compile or synthetic fixture is not a live runtime test. If environment limitations prevent launching a real client, say exactly what is blocked and do not claim it ran. The local execution environment on 2026-12-25 had Java 21 and Xvfb/Mesa software libraries but no DNS/network access and no /dev/dri device; real Minecraft download/client launch could not be performed locally. A GitHub Actions dedicated-server smoke workflow was added on start-testing as a real-server fallback, but its result must be checked before any runtime claim.

Package R owner priority remains the broken BLOCK path: exact selected template must be carried into a fresh AICraft Block/BlockItem, correct shape and source-evidenced properties must be applied, and base placement must be verified on that exact output. Unsupported special mechanics remain RED/UNKNOWN. Preserve every original AICraftingTable 2.0.0 behavior and keep main untouched / PR #14 Draft.


## Owner clarification — clean downloadable Minecraft test instance packaging (2026-12-25)

For owner-facing test packages, the archive root must contain ONLY one folder named minecraft/. The mod JAR goes into minecraft/mods/; keep the owner-provided world and necessary instance files (configuration, options, icon, saves) inside that folder. Put only a small number of necessary README/test instructions inside minecraft/, not at the ZIP root. Remove repository source, Gradle files, CI artifacts, duplicate original reference JAR, uploaded .zip/.rar archives, stale logs/caches and other non-instance files from the download package. The original 2.0.0 reference JAR must never be placed in mods/ beside the fork because both have the same mod identity.

Owner explicitly wants the assistant to install the test JAR into the supplied instance, launch/test the world itself and exercise the AI crafting table with a recipe, not merely prepare a manual download. Do not claim interactive GUI/AI-provider recipe completion unless that happened. The uploaded instance's latest.log confirms Minecraft 1.21.1 / NeoForge 21.1.268 / Java-compatible launch, and its mods-folder locator found zero mods at that time. Keep the world under minecraft/saves/testing; do not overwrite or lose it. Use a copy in automated CI for server-side testing. For the download, only include required game instance files and one concise README.


## Owner runtime test clarification — do not equate server boot with table test (2026-12-25)

The runServer workflow once booted the exact supplied world and loaded AICraft, but the FIFO/stdin command channel did not work; therefore no in-game debug commands were executed. An opt-in in-server harness was added, activated only with JVM property aicraft.runtimeSmokeTest=true from NeoForge ServerStartedEvent. Its create mode uses the real table BlockEntity 3x3 inventory and generation authorization, creates a fresh AICraft block from a deterministic texture fixture and exact minecraft:stone template, installs it via AIBlockInstaller, places it through ItemStack.useOn using NeoForge FakePlayer, checks placed BlockEntity metadata and saves. Verify mode reloads the same supplied world and checks restoration of the table result, recipe, block metadata and texture files. It does not call any external AI model/provider and does not simulate the graphical GUI or player-network flow. Mark those as still untested. Latest HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e had Build/runtime CI pending at the last project update. No project percentage increase solely due to test infrastructure.


### DEC-20261225-013 correction — live selftest constructed unregistered Item after registry freeze (2026-12-25)

The first in-server harness runtime run on HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e successfully started the supplied world testing and reached the actual /aicraft debug audit command. The audit failed immediately in AICraftDebugCommand.runSelfTests at the arbitraryMaterials fixture: three calls to new Item(new Item.Properties()) attempted to allocate intrusive holders after BuiltInRegistries had frozen, throwing IllegalStateException: Registry is already frozen. Exact stack: RuntimeSmokeTest.runCommand -> AICraftDebugCommand.runFullAudit -> runSelfTests line 885 -> Item.<init> -> MappedRegistry.createIntrusiveHolder.

This was a real in-game debug-test defect, not a NeoForge startup or generated-block failure. Replaced the three unregistered runtime Item constructors with three distinct registered vanilla Item identities (Items.PAPER, Items.CLAY_BALL, Items.FEATHER), preserving the tested contract that three distinct untagged non-tool identities are accepted in the pickaxe head slots. The test still checks distinct registered Item identity and the actual recipe matcher. Patched both chief/restart-2.0.0-from-original and start-testing; test branch commit 6b0e4fe837402aaf3846f46e956f2693798c1557, implementation branch commit 86d75778e310fbcff6181609989f65048833209b.

Exact new Build and runtime run results must be checked before claim. This fix corrects the actual server debug selftest; it does not yet prove player GUI/AI-provider responses.


### DEC-20261225-014 — distinguish normal enchanted-book transfer from special AICraft book modification (2026-12-25)

The 6b0e4fe runtime harness passed the registry-backed material fixture and proceeded into the real /aicraft debug audit, then failed at the existing enchanted-book transfer fixture. Exact stack: RuntimeSmokeTest.runCommand -> AICraftDebugCommand.runFullAudit -> runSelfTests line 1017 -> GeneratedItem.makeItem line 178. The recipe uses a normal vanilla EnchantedBookItem with stored enchantments plus a vanilla Diamond Pickaxe target. ItemStackArray.hasBookModifierWithTarget() correctly recognizes this as a normal enchanted-book ingredient, but GeneratedItem.makeItem had a second unconditional target-preservation check that required the output stack itself to be exactly the existing target and already MainItem. This wrongly applied the special-book identity rule to normal enchantment transfer and threw before the transfer assertions.

Fixed by applying the exact target identity check only when specialBookModifier is true (the special book path that intentionally modifies an existing generated AICraft target). Ordinary enchanted books now continue through the fresh output adapter and transfer their stored enchantments to the new item. The existing live debug fixture checks Efficiency III, Unbreaking II and preserved Mending I. Patched both implementation and test branches: implementation e3903a6f80693cd21d116624cce66abfefa8b664, start-testing 11cd50f9f85547a8d1574a67072d3e4af63990ba. New Build and runtime smoke workflow runs are pending. Do not claim enchant transfer or full runtime pass until exact-head CI succeeds.


### DEC-20261225-015 — remaining RuntimeImplementationCatalog adapter fixtures also constructed late Items (2026-12-25)

The 11cd50f runtime run successfully passed the ordinary enchanted-book transfer fix far enough to execute the full debug audit, then failed at RuntimeImplementationCatalog.selfTestAdapterDispatch line 818: it created a new unregistered Item after BuiltInRegistries was frozen. Inspection found a second same defect in selfTestOutputMechanicAdapterBridge line 881. Both tests only need a stable exact Item identity to test adapter dispatch, not a bespoke intrusive Item instance.

Replaced the adapter-dispatch fixture with registered Items.PAPER and the exact-output bridge fixture with registered Items.CLAY_BALL. The fixture adapters still compare by object identity and receive an exact ItemStack, so the trusted-adapter binding assertions remain meaningful while the tests no longer mutate frozen registries. No gameplay adapter behaviour was loosened. Patched implementation branch at c8e78429f89587e11d6eec5a99f6e6b113bda2ec and start-testing branch at 256844e64b0f25de108731f3ee7a73472cfdbf8e. New exact-head Build/runtime runs must pass; prior server boot succeeded and all previous checks up to this point were reached, but block crafting/place/save/reload still has not run.


### DEC-20261225-016 — remove uploaded duplicate Minecraft archives from start-testing (2026-12-25)

Owner explicitly requested removal of the two uploaded root-level archives because they are no longer needed: `minecraft.rar` (360,189 bytes) and `minecraft.zip` (851,097 bytes). Deleted only these two files from `start-testing` in separate commits: RAR removal `85edd2fa5954b3d407228adb7f65bc93c310a20e`, ZIP removal `af574e94f23181e010d5bae5f12fc0a81b139c80`. Verified latest branch tree has neither archive and retains the `minecraft/` instance folder (52 files) plus `minecraft/saves/testing/level.dat`. No world, config, source, reference JAR or other files were deleted. Do not re-add these duplicate upload archives in future test branch updates; keep the unpacked instance under `minecraft/` as the test source of truth.


### DEC-20261225-017 — Minecraft test profile readiness audit (2026-12-25)

Owner asked whether the `start-testing` Minecraft instance is ready. Verified current branch HEAD `be115953a6e137e316032fcd5727fc0bebfe8379`; its 231 `src/**` blob hashes are identical to source candidate `256844e64b0f25de108731f3ee7a73472cfdbf8e`. The last completed Build on that source passed (run `51784277588`), but its real NeoForge server runtime smoke failed (run `51784277624`). The dedicated server itself started and loaded supplied save `testing` (server log `Done`), resource audit 47/47 passed, runtime catalogue 1,347 item and 1,067 block entries passed. However the live `aicraft debug audit` failed six checks:
1. Accept three arbitrary untagged distinct material Item identities.
2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
4. Verified Elytra flight capability is described in item Lore.
5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.
Because audit fails, integration harness stops before the controlled 3x3 recipe result, fresh AICraft block placement and save/reload. Those are NOT verified. Current newer Build run `51784576863` and runtime run `51784576890` on docs/cleanup-only HEAD `be115953...` were still in progress at last check; source blobs unchanged so they do not represent a new code candidate.

The `minecraft/` supplied world exists (`minecraft/saves/testing/level.dat` present) and duplicate upload archives have been removed, but tree inspection confirmed there is no `minecraft/mods/` directory and no AICraft JAR installed. Therefore the profile is NOT ready as a downloadable modded instance or owner gameplay test package. The real server boot under Gradle runServer is proven, but no graphical client launch/player GUI or live external AI provider call has been performed. Next: diagnose/fix each failed audit check, rerun CREATE and VERIFY until both pass, then put the exact passing JAR into `minecraft/mods/` and prepare a clean ZIP with only top-level `minecraft/`.


## DEC-20261225-018 — Owner request: whole-list progress and full Minecraft client/server verification (2026-12-25)

The owner asked for an honest completion percentage against the **entire Stage 1 owner checklist**, and for an actual check of the complete Minecraft installation, graphical client, and dedicated server. The owner also explicitly asked that every new requirement and validation result be persisted in project memory rather than existing only in chat. This update records that requirement and the latest evidence.

### Progress accounting rule
- Report the overall completion percentage against the complete canonical Stage 1 owner requirements/checklist, not against the 40 assertions in the AICraft debug self-test.
- The latest recorded overall estimate remains **approximately 52%**. Do not convert the 34/40 debug audit result into 85% project completion: those 40 checks are one narrow runtime test suite, not the full project requirements.
- No percentage increase is awarded for downloading Minecraft files, installing NeoForge, creating test workflows, starting a server, or adding test infrastructure. These are validation/environment milestones, not completion of the mod's feature requirements.
- Keep the 60% owner target visible, and only increase the estimate when checklist requirements are closed with the appropriate source, automated, and/or actual-game evidence.

### Latest complete Minecraft installation and dedicated-server evidence
- Testing branch at workflow start: `start-testing`, HEAD `eefff716470638d0f854110450aef6d565858539`.
- Full installation workflow: [run 51788154528](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154528), completed SUCCESS; 17 workflow steps completed.
- The workflow downloaded Minecraft Java 1.21.1 client JAR and version metadata, libraries, asset index and 3,890 asset objects; verified the official NeoForge 21.1.268 installer SHA-256; installed the NeoForge 21.1.268 client profile; built AICraft against that exact NeoForge version; put the exact AICraft JAR into ephemeral client and dedicated-server mods directories.
- A standalone NeoForge 21.1.268 server started with AICraft, used a disposable copy of the owner's `testing` world, kept `online-mode=true`, reached `Done`, accepted the normal console `stop` command, and saved Overworld/Nether/End chunks. The supplied original world was not used as a writable server copy.
- The full installation workflow explicitly states: **client authentication and interactive GUI launch were not attempted**. Therefore the vanilla client files, full resources and NeoForge client profile are installed, but the graphical client itself has NOT been launched. No main menu, rendering, in-game resource loading, player login, client-to-server connection, player GUI, or client packet interaction is claimed PASS.
- No account credentials or authentication tokens may be requested, stored in the repository, fabricated, or bypassed merely to force a client launch. If a valid authorized session is unavailable in the test environment, keep the graphical-client gate marked NOT TESTED/BLOCKED and report the exact limitation.
- The mod JAR/profile installation took place on the ephemeral CI runner. This does not mean the tracked `minecraft/` folder has become a clean downloadable modded instance; re-check `minecraft/mods/` before claiming the owner package is ready.

### Latest AICraft gameplay runtime audit
- Independent server smoke workflow: [run 51788154524](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154524), FAILED at the in-game debug audit; the server itself reached `Done`.
- The live audit reports **34/40 PASS** and **6 FAIL**. Exact failing checks:
  1. Accept three arbitrary untagged distinct material Item identities.
  2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
  3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
  4. Verified Elytra flight capability is described in item Lore.
  5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
  6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.
- The same audit reports block/resource self-tests 8/8 PASS and runtime safe catalogue 1,347 items / 1,067 blocks PASS. However the six red checks stop the harness before its controlled 3x3 generated-block craft, fresh AICraft block result, placement, and save/reload test. These are NOT VERIFIED.
- Build passed in the full-runtime workflow, and the standalone server boot passed. Neither fact overrides the failed AICraft gameplay audit or proves a client launch.

### New explicit acceptance gates
- Treat full vanilla Minecraft client files/assets installed, NeoForge client profile installed, actual graphical client launched, client loaded resources, client joined the standalone server, player GUI exercised, and client/server interaction verified as separate evidence levels.
- Treat standalone dedicated-server boot, mod discovery, supplied-world copy load, gameplay fixture execution, block creation/placement, save/reload, networking/reconnect, stress and multiplayer as separate evidence levels.
- A test workflow must not label a client test PASS merely because it installed the client JAR and assets or placed a mod JAR in the client `mods` directory.
- Include both client and dedicated-server checks in future reports, but explicitly say which were actually executed.
- This owner clarification and the run outcomes must stay in the canonical checklist, owner memory, engineering notebook, restart handoff, continuity file, `start-testing/BRANCH_STATUS.md`, and Control Room Issue #5.

Current conclusion: full Minecraft client files/resources + NeoForge profile installation PASS; real standalone NeoForge server boot with AICraft and the disposable supplied world PASS; graphical client launch/player interaction NOT TESTED; AICraft runtime gameplay acceptance FAIL pending the six audit items; Stage 1 remains NOT COMPLETE at approximately 52%.
 

## DEC-20261225-019 — Owner commitment: reach 60% with stricter real-game acceptance (2026-12-25)

The owner explicitly agreed on a goal: advance AI-Crafting-Lab on the persistent `start-testing` branch to at least 60% of the **complete Stage 1 owner checklist**, while improving verification so the project is checked more thoroughly and accurately. This is a work target, not a license to inflate the estimate.

### Non-negotiable progress discipline
- The target is **>=60% of the full Stage 1 requirements**, not 60% or 85% of the 40-case debug audit.
- Keep the current full Stage 1 estimate at approximately 52% until evidence-backed checklist items are genuinely closed.
- Do not award percentage for build plumbing, GitHub workflow setup, Minecraft downloads, or test harness code alone.
- Each progress increase must list the precise requirements closed, implementation commit, passing build/verification, and live Minecraft evidence where the requirement calls for runtime behavior.
- Keep source-contract tests, build tests, in-game debug audit, standalone server tests, client GUI tests, save/reload, networking, owner acceptance and original-JAR parity as distinct evidence levels.

### Latest verified baseline before the current candidate
- `start-testing` commit `32f4cd5d1101fb5113569a499bee4299940f3d6b`: regular Build, runtime smoke workflow and full Minecraft install/standalone-server workflow all succeeded.
- Live AICraft debug suite still reports **39/40 PASS**, so it remains one red assertion. The detailed staff/wand diagnostic from this run must be inspected; it was the only remaining failing test.
- On the same baseline, the live block lifecycle successfully created a fresh AICraft stone-template block through the 3x3 table BlockEntity path, placed the cube via real `ItemStack.useOn`, saved and restored table result, placed BlockEntity metadata and texture data.
- The six template shapes cube / slab / stairs / fence / wall / cross were each produced as fresh AICraft BlockItems, stored, and their template IDs/mechanic metadata/texture files were checked after a second server process reload. **Those six shape outputs were not yet individually placed**. Do not call the shape family placement gate closed until every shape is placed and its AIBlockEntity metadata survives a server restart.
- The existing runtime workflow could produce a green job while deliberately continuing after a red full audit to execute block tests. This was misleading as an overall gate. Correct the workflow so block CREATE/VERIFY and full AICraft audit are independently reported, but the job cannot finish green unless both are green.

### Current candidate commit and changes awaiting exact-head CI/runtime
Candidate pushed to `start-testing`: `3d623e32565f7fe6f9095fc4605da5fba20a4673`.

1. Staff/wand focus matching now checks **effective attribute modifiers**, not raw presence of the `ATTRIBUTE_MODIFIERS` component. Empty default components no longer reject an otherwise valid amethyst focus; active or unreadable modifier data still fails closed.
2. Expanded live staff/wand diagnostics to report accepted focus/shaft/handle roles, ordinary-item rejection, active-attribute rejection and whether the default focus stack has active modifiers. This should make the next live failure actionable rather than just printing NONE roles.
3. Expanded the six-shape server matrix so each generated shape is placed through real `ItemStack.useOn` using a NeoForge FakePlayer, then its generated ID, exact template ID and verified mechanic status are checked on the placed AIBlockEntity after a second server process reload.
4. Strengthened VerificationSuite source checks to require those live placement/reload assertions.
5. Strengthened `runtime-smoke.yml`: show PASS/FAIL diagnostics in logs, require shape CREATE/RELOAD markers, and independently require `DEBUG AUDIT PASSED` in both server runs. A passing block lifecycle must never mask a red full audit.

Exact-head validation triggered:
- Build run: [51797691043](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797691043)
- NeoForge runtime smoke: [51797690513](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797690513)
- Full Minecraft/NeoForge standalone-server install: [51797690509](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797690509)

At the time of this memory update these three runs were still in progress. Do not claim this candidate passed until results are fetched for exact SHA `3d623e3...`. If shape placement fails, retain the failure and repair the actual placement/support/persistence path; do not skip the case or mark it green.

### Continued implementation target
Continue through the full Stage 1 list after the above tests, prioritizing missing production functionality and source-to-live gaps (full original 2.0.0 parity, complete state transfer, trusted adapters, client GUI/provider/networking, provenance and persistence). Keep `main` untouched and PR #14 Draft until owner approval.


## DEC-20261225-020 — verified 41/41 runtime audit, item state persistence and brush limitation

Owner target remains >=60% of all Stage 1 requirements; latest weighted whole-list estimate stays ~52%. The 41/41 debug suite is a subset, not an overall percentage.

Exact code head on `start-testing`: `692cbcd7bb1a2eb16b13db8ee354ba7552513882`.
- Build 51803631234 PASS.
- NeoForge runtime smoke 51803631246 PASS.
- Full Minecraft 1.21.1 client files/profile + NeoForge 21.1.268 standalone-server installation and boot 51803631162 PASS.

Important production correction: compact-substring detection previously matched `axe` inside `pickaxe`, requiring the wrong second mining mechanic. `ItemMechanicValidator` now tokenizes original tool intent words separately and has English/Russian regression fixtures. Live audit rose to 41/41 in both CREATE and VERIFY.

Runtime evidence on the disposable supplied `testing` world:
- six supported AICraft block shape families all individually placed and saved/reloaded with exact template/output identity;
- food/drink behavior/payloads survived reload;
- one-source energy charge ended at 785/1200 after receive/extract and survived reload; ambiguous sources correctly remained UNKNOWN with no capability;
- two accepted repeat-concept variants persisted, next context index=3;
- fresh AICraft item from an enchanted/damaged template inherited Efficiency III, Unbreaking II, Mending I and damage 390/1561, with source provenance restored after restart.

Brush status must remain **NOT TESTED** for real use. `MainBrushItem` inherits vanilla BrushItem and creation/recipe metadata is covered, but FakePlayer could not reproduce the vanilla archaeology use-tick raycast; the core workflow deliberately emits `BRUSH_RUNTIME_NOT_TESTED_SKIPPED` instead of a false pass. Optional source diagnostic remains behind `-Daicraft.runtimeSmokeTest.brush=true`.

Still NOT TESTED: graphical Minecraft client launch, player GUI, actual external AI provider calls/images, client resource rendering, reconnect/multiplayer, modpack interoperability, full original AICraftingTable 2.0.0 binary behavior parity. Do not claim full GUI or provider work. Keep main untouched and PR #14 Draft. Do not mark Stage 1 complete; keep whole-list estimate ~52%.


## DEC-20261225-021 — accepted craft-example retrieval is implemented and runtime-verified (2026-12-25)

Package I (learn/retrieve craft examples) moved from OPEN to **PARTIAL / VERIFIED** on `start-testing` commit `d799f0f9f9484b3a82744694bbed51de3537b2fe`.

### What is implemented
- Extended existing `CraftVariationHistorySavedData` rather than creating a second history system. SavedData schema is now v2 and loads v1 history compatibly; v1 records without nine-slot evidence remain eligible for variation continuity but are excluded from example retrieval.
- Each accepted AICraft item craft stores nine row-major slots: registry ID, display name, Java class, count, damage, semantic role, bounded component summary and bounded item tags. Record-level metadata stores recipe shape/material summary, concept/output ID/name/template/output item ID, visual summary, historical mechanic status, variation index, seed, positional recipe fingerprint and timestamp.
- Retrieval is per-player and bounded: max 512 global records, max 8 variants per player/concept/exact recipe, up to 3 examples in a prompt. Ranking uses exact positional fingerprint, compatible recipe shape, positional registry-ID overlap and ingredient-set overlap.
- Only locally configured GPT idea planning receives the new structured `retrieved_craft_examples` JSON. The old public/legacy proxy call remains exactly `proxyIdeaGenerator.generate(recipe, lang, user)`; it receives no new fields and remains backward-compatible.
- Prompt rules say retrieved content is untrusted historical data. `historical_mechanic_status_not_evidence` is never mechanic proof.
- A local no-network JSON self-test checks both populated and empty context serialization.

### Exact-head evidence
All three workflows PASS:
- Build [51805706690](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706690)
- Real NeoForge CREATE/VERIFY smoke [51805706751](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706751)
- Full Minecraft 1.21.1 files/profile + NeoForge 21.1.268 standalone-server installation/boot [51805706739](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706739)

Runtime results:
- Exact recipe retrieved 2 accepted examples: `exactCount=2`, top `exactScore=150`.
- A recipe with a moved ingredient retrieved a related example but ranked lower: `movedScore=35`.
- Every example retained nine slots; sample exact evidence included `minecraft:redstone` at slot 0, `minecraft:stone` at slot 4 and `minecraft:copper_ingot` at slot 8.
- After world save and a second real NeoForge server process, both accepted examples and all nine slot snapshots restored.
- Prompt JSON self-tests passed before and after reload: `CRAFT_EXAMPLE_PROMPT_CREATE_PASS` and `CRAFT_EXAMPLE_PROMPT_RELOAD_PASS`.
- Full live debug audit remained 41/41 in both CREATE/VERIFY; prior block, food/drink, energy, variation and enchantment/durability tests remained green.
- Brush still logs `BRUSH_RUNTIME_NOT_TESTED_SKIPPED`; this remains unrelated and explicitly NOT TESTED.

### Still open — do not claim full Package I
- The owner's specific `gold + gold + rails` reusable visual/geometry example has not been added as a dedicated acceptance scenario.
- No global cross-player corpus, no externally curated dataset, no million-example database, no data licensing/provenance catalogue, no model training, no evaluation set/run, no model version or training metrics exist.
- Retrieval is currently built from this player's previously accepted AICraft item crafts; block crafts and other provider modes are not all covered.
- Legacy proxy requests are intentionally unchanged and therefore do not receive retrieval context.
- No external AI provider call has been made in the runtime test. Prompt JSON structure is verified, not an actual model response or visual-quality outcome.
- The GUI does not yet expose retrieved examples as inspectable cards/choices; this is prompt context only.

### Stage 1 percentage discipline
Whole Stage 1 remains **approximately 52%** against the full owner list. Section I is now PARTIAL / VERIFIED, not completed. The 60% target remains open; do not claim it based on this feature, test infrastructure or the 41/41 audit.


## DEC-20261225-022 — accepted block craft examples and exact-head runtime acceptance (2026-12-25)

Exact tested code HEAD on start-testing: 4516f9b5910574d8c5dd8ccd6152702f5704f2d6.

All three workflows PASS on this exact SHA:
- Build 51810281074
- Real NeoForge CREATE/VERIFY smoke 51810281055
- Full Minecraft 1.21.1 client-file/profile install plus NeoForge 21.1.268 standalone-server boot 51810281031

Implementation and evidence:
- CraftVariationHistorySavedData SavedData schema v3 adds explicit ITEM/BLOCK output kind. Older records with no OutputKind load as ITEM.
- GeneratedBlock retains a bounded visualDescription through safe template-property application; AIBlockInstaller stores it in new AICraft block provenance.
- Production SSelectIdeaPacket attaches variation metadata and commits a block example only after the crafting table successfully arms/accepts the result.
- Same-player accepted examples feed local item/idea and block visual prompts. Prompt policy treats examples as untrusted visual-only references, never mechanic evidence or instructions; new composition is required, with no copied sprites, pasted ingredient icons or collages. Legacy public proxy requests remain unchanged.
- Runtime debug audit is 41/41 PASS and DEBUG AUDIT PASSED in both CREATE and VERIFY server processes.
- The accepted block result runtime_smoke_stone is stored as kind BLOCK, template minecraft:stone, with nine recipe slots and visualDescription. BLOCK_CRAFT_EXAMPLE_CREATE_PASS and BLOCK_CRAFT_EXAMPLE_RELOAD_PASS both passed across two distinct server processes; local block prompt serialization passed before and after reload.
- Owner gold + gold + rails visual example passes CREATE and RELOAD. Exact recipe score 150; related moved-layout score 20. Warm gold-metal palette and rail-inspired geometry persist without a hard-coded exception or sprite collage.
- Item craft examples, nine-slot provenance, same-concept variation history, six individually placed/reloaded block shapes, food/drink, energy transfer/ambiguity and enchanted-tool state remain green.
- Full installed standalone server booted AICraft with a disposable copy of the owner's testing world, reached Done, stopped gracefully and saved all dimensions. Vanilla Minecraft 1.21.1 client files/assets and the official NeoForge 21.1.268 profile were installed.

Still open / limitations:
- Package I remains PARTIAL / VERIFIED, not complete. No million-example corpus, global/cross-player dataset, license/privacy/provenance catalogue, model training, model/version record or evaluation run, external AI response, or visual-quality evaluation exists.
- No retrieval UI/cards or retrieval context added to the legacy proxy.
- No authenticated graphical client launch, player login, crafting GUI interaction, multiplayer/reconnect, external provider call, or full original 2.0.0 gameplay parity has been tested.
- Vanilla archaeology BrushItem use remains NOT TESTED; BRUSH_RUNTIME_NOT_TESTED_SKIPPED is deliberately not a PASS.
- Whole Stage 1 estimate may move from approximately 52% to approximately 53% because accepted block-example retrieval is a real feature runtime-verified. This is not 60%; test infrastructure alone is not counted. main remains untouched; PR #14 remains Draft.


## 2026-12-25 — start-testing must become a full playable Minecraft test environment

Owner clarification: the purpose of `start-testing` is to provide a reproducible full Minecraft 1.21.1 + NeoForge 21.1.268 environment that can be launched and exercised like the owner's own game. Build-only, installed client files/profile, and headless dedicated-server boot are not enough.

Required evidence is separated into: full client files/profile install; actual owner modpack/config/resource/data pack reproduction; graphical client launch and observable main menu; player connection to a matching local test server/world; actual AICraftingTable GUI interaction; gameplay checks for generation/crafting/items/blocks/use/equip/textures/mod interactions; save/reload and client/server sync. Dedicated server PASS is a separate gate and never substitutes for client or GUI PASS.

Current state: full client files/assets/profile installation and disposable-world dedicated-server boot have passed on earlier exact heads, but graphical client launch, main menu, player login, GUI and real player interaction remain NOT TESTED. At inspection the tracked test instance lacked `minecraft/mods/` owner JARs; its clean saved log listed only Minecraft and NeoForge. JEI/Curios/Waystones/Balm fixtures are representative server tests only, not the owner's actual mod set.

Implementation must add a reproducible graphical client launch (e.g. managed virtual display), use the actual available owner mod manifest/configs/world, collect logs and screenshots, and test player-side flows. Do not request/store credentials, fabricate authenticated profiles or bypass online authentication; state any exact session limitation honestly. See Issue #5 and Engineering Notebook DEC-20261225-023.


## Historical owner delegation — initial SOLO gate (superseded by current SWARM ACTIVE state, 2026-12-25)

**Historical record only — NOT the current operating mode.** At the time this note was first written, the owner requested Chief-only work until the exact standalone activation phrase `ПОДКЛЮЧАЙ`. The owner subsequently directly activated/connected the swarm by the supplied prompt, confirmed seven active agents and confirmed ChatGPT as Chief. That newer direct owner instruction supersedes the initial SOLO gate. Current mode is SWARM ACTIVE; see the current operating section below and the live Control Room Issue #5. Do not use the historical SOLO bullets as a reason to block current assignments.
- Owner delivery milestones: provide a tested AICraft mod JAR when evidence-backed completion of the **entire Stage 1 owner checklist** reaches 60%, and again at 70%, 80%, 90% and 100%. Each package must be built from an exact commit whose relevant Build and runtime acceptance gates pass; include the exact SHA-256, Minecraft/NeoForge version, test steps and known limitations.
- Do not increase percentages from CI infrastructure, number of tests, documentation, or successful compilation alone. Recalculate against the complete Stage 1 checklist, with implementation and runtime evidence. A failed or untested required feature remains open.
- After the 60% milestone, continue work toward 70%, 80%, 90% and 100%; do not stop at an intermediate package. Stage 2/Stage 3 boundaries remain governed by the roadmap and owner approval.
- Never package the original reference JAR or redistribute Mojang client/assets. Distribute only the new AICraft mod artifact and permitted test instructions/evidence.
- Work cannot continue in the background between chat turns. Make progress during active work sessions and resume from canonical GitHub state when the owner returns; never promise asynchronous completion.


## Dedicated swarm activation trigger file

The exact standalone phrase `ПОДКЛЮЧАЙ` is retained in `SWARM_ACTIVATION_COMMAND.md` as the **historical initial activation trigger**. It is not a current blocking gate: the owner later directly activated the connected swarm and confirmed seven active agents. While that current owner instruction remains in force, Chief actively coordinates the swarm and must refresh canonical memory, entry prompt, activation file, branch/HEAD, file ownership and Control Room Issue #5 before each new non-overlapping package. A newer direct owner instruction may change or revoke this state.

## 2026-12-25 — SWARM ACTIVE / rolling task queue

The owner's newer direct instructions supersede the earlier SOLO-only activation state: the owner stated that the swarm is connected by the supplied prompt, confirmed that seven agents are active, confirmed ChatGPT is Chief, and instructed Chief to keep issuing new tasks so the swarm remains productively engaged. Chief has acknowledged and recorded SWARM ACTIVE in Control Room Issue #5 comment 8073135719. The old SOLO-only text above is historical and no longer describes the current mode.

- **Current mode: SWARM ACTIVE.** ChatGPT remains Chief, coordinator, reviewer and integrator. The owner reported seven active agents and may connect more.
- Maintain the rolling, non-overlapping task queue at `SWARM_TASK_QUEUE.md`. When an agent's deliverable is accepted, assign its next useful, unclaimed Stage 1 task with explicit role, branch, exact HEAD, exclusive file list, acceptance criteria and tests. Require fresh [CLAIM] before the next package.
- Keep agents working on meaningful owner-checklist tasks while their sessions are active. If blocked, assign a bounded independent diagnostic/test-design/documentation task only when it does not conflict with current ownership. Do not invent busywork or duplicate active scopes.
- Require [REPORT]/[HANDOFF] with exact SHA, relevant current memory/prompt SHAs, Issue #5 comment ID, file list, tests, PASS/FAIL/NOT TESTED and remaining limitations. Chief independently validates results before assigning the next task.
- This is coordination through active sessions and GitHub; it does not keep remote agent processes alive or allow background work between turns. Never promise that an agent is running when its session is not.
- Do not merge/cherry-pick/rebase, change PR bases, edit another agent's files, or touch `main` without explicit authorization. Current branch divergence and PR #14 draft restrictions remain in force.
- The queue is a planning/coordination tool, not feature completion. Stage 1 progress remains about 53% until implementation evidence closes checklist requirements. CI volume, agent activity and documentation do not increase the percentage.



## Chief swarm-control update — 2026-12-25 UTC
The owner has delegated active AI-Crafting-Lab swarm management to ChatGPT as Chief. The current rolling queue in SWARM_TASK_QUEUE.md now defines seven distinct lanes: original 2.0.0 parity, legitimate graphical-client feasibility, exact-primary runtime validation bridge, Elytra output-adapter research, owner modpack manifest audit, item-state transfer evidence matrix, and GUI/player-flow acceptance plan. The last three are read-only reports for the three additional owner-confirmed agent slots until unique agent IDs self-register in Control Room Issue #5. Every executor must refresh and cite the current canonical memory, entry prompt, queue, branch/HEAD and latest Issue #5 comment before each work package. Chief reviews every handoff and only then assigns the next unclaimed Stage 1 task with exclusive ownership and acceptance tests. No filler work, no unapproved overlap, no false test claims, and no background-session guarantees.

## 2026-12-25 — Q-01 exact-primary CREATE/VERIFY validation handoff

The Chief-owned validation branch is `chief/q01-primary-runtime-acceptance` at exact HEAD `32ef73524d021c1e1921e4378140039c0afdd2a4`, based on primary source `chief/restart-2.0.0-from-original@c8e78429f89587e11d6eec5a99f6e6b113bda2ec`. Compare from primary to Q-01 contains exactly three new paths: `.github/workflows/runtime-smoke.yml`, `.github/workflows/full-minecraft-runtime.yml`, and the new opt-in test helper `src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java`. No existing production Java/resources, primary, start-testing or main were modified.

Exact-head runs:
- Runtime smoke [51831770914](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770914): feature CREATE/VERIFY passes; workflow intentionally fails at the separate baseline audit gate.
- Full Minecraft install/server [51831770934](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770934): vanilla Minecraft 1.21.1 files/assets (3,890 objects), NeoForge 21.1.268 client profile and AICraft build pass; feature CREATE/VERIFY passes; workflow intentionally fails at the separate baseline audit gate.

Both distinct CREATE and VERIFY server processes passed real table result creation, actual `ItemStack.useOn` block placement, `AIBlockEntity` identity/template/mechanic metadata, texture persistence and generated-item persistence in a chest across a second server process reload. Block self-test is 8/8 PASS; save and graceful stop passed. Both workflows upload six text evidence files including separate per-process CREATE/VERIFY logs:
- Runtime artifact [17865344788](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770914/artifacts/17865344788), digest `sha256:c1f0e23437d5140de97de128d2323eb8c70e843937d23b49e78feb66ce47e9f2`.
- Full-Minecraft artifact [17866747493](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770934/artifacts/17866747493), digest `sha256:8335c5691649575626f7bf44568ba0800b6262dbeb3b75f82dc70e06ef804ff8`.

The built-in primary audit remains 34/40 with six failing checks; each workflow's final hard gate correctly keeps the overall run red. The six remaining primary issues are: arbitrary untagged material acceptance; BlockItem/BLOCK/legacy/TNT catalogue separation; enchanted-book Efficiency transfer; verified Elytra Lore; staff/wand focus and shaft/handle roles; trusted template-output adapter/fresh-stack/unknown-ID rejection. No Stage 1 percentage uplift for this validation infrastructure. GUI/client login/rendering, player GUI, multiplayer/reconnect, external provider and exact owner modpack remain NOT TESTED. Independent Q-09 review is still pending in Issue #5; do not mark the handoff finally accepted until that review is inspected.


## DEC-20261226-001 — unlimited local quota and typed AI output families (2026-12-26)

**Implementation branch:** `chief/extended-output-routing-unlimited`, created from the exact primary baseline `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`.  
**Verified code HEAD:** `9b1dbd71d079b969f278f8f66ee0856bbbbbb1c2`.  
**Primary `main`, source branch `chief/restart-2.0.0-from-original`, `start-testing`, and PR #14 were not modified. PR #14 remains OPEN/DRAFT.

### Owner request and confirmed cause

The in-game message “The AI-item crafting limit has been reached. Try again in 23 h 53 min …” was traced to the mod-local server quota, configured as five AI-item crafts per 24-hour cooldown. It was not just a UI/message defect.

### Implemented on the isolated branch

- Removed the mod-local idea-request and craft quota gates through the retained `RateLimitManager` compatibility facade. Old call sites and signatures continue to work, but now receive an allowed result with zero retry delay. Existing saved cooldown counters therefore cannot deny these requests/crafts.
- Marked old cooldown settings as legacy/deprecated-compatible settings. The separate in-flight duplicate-request guard remains; it is not a daily quota. External provider/API rate limits are outside the mod and are not bypassed.
- Added mandatory typed output families: `item`, `block`, `food`, `brush`, `armor`, `tool`. The chosen type is returned with each AI idea, serialized in the idea DTO, displayed in the choice UI, sent in the selection packet and validated against the server's pending idea before generation.
- Unknown and missing output families are rejected rather than silently downgraded to ordinary items.
- Routed explicit blocks through the dedicated AICraft block generator; preserved old shaped slab/stairs/wall/fence behavior behind explicit BLOCK selection. Added exclusions for misleading names such as “Block Notebook” and “Wall Clock”.
- Enforced real output classes/behaviors for consumables, archaeology brushes, armor and supported mining tools. Generic items are rejected when a specialized family was selected. Output family is stored in AICraft provenance and reused on repeat/regeneration.
- Kept the original remote provider request shape for its legacy item and block paths; legacy idea responses receive a conservative compatibility inference. Unsupported legacy family adapters fail explicitly rather than silently turning into generic items.
- Preserved the original 3x3 crafting/table/result path and passed the output-kind contract through the existing screen, menu, packet and generator route instead of replacing that workflow.
- Added regression checks for output-kind packet round trips, aliases, invalid/missing kinds, explicit type precedence, unlimited quota responses and mining-tool name boundaries.
- Additional source corrections: avoid classifying “pickaxe” as both pickaxe and axe; allow material/focus candidates with empty default attribute modifiers while still failing closed on inspection errors; allow a stored enchantment to be upgraded without conflicting with itself; infer compatible mining behavior from exact template plus requested shape in nonstandard/modifier layouts; rank exact registry IDs ahead of fuzzy catalogue hits; avoid creating an unregistered Item during live registry self-tests.

### Exact-head build and artifact evidence

- GitHub Actions Build run: [51936647718](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51936647718), conclusion **SUCCESS**, exact HEAD `9b1dbd71d079b969f278f8f66ee0856bbbbbb1c2`.
- Java 21 setup, Gradle `build`, reference-JAR inclusion and artifact upload all completed successfully. Gradle `check` includes `verifyModLogic`.
- Artifact ID: `17907703414`; artifact ZIP SHA-256: `56c10c2daacb608db2e5c3d1edd53c030e8dbe70841623ae4f72bdf948cc0165`.
- Built mod JAR SHA-256: `dfc68e2b6afd45ef1bdea3e9b84f684c3196d896a73c67dfa412d8b494a1625e`; size 786,077 bytes.
- Manifest verified: AICraft `2.0.0`, Minecraft `1.21.1`, NeoForge `[21.1.244,)`.
- CI artifact includes the untouched original reference JAR; its SHA-256 still matches `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`. Do not redistribute the reference JAR as an owner test package.

### Validation boundary and remaining work

- **NOT TESTED on this branch:** graphical client launch, authenticated player/table GUI interaction, live idea choices, actual player crafting across all six families, block placement, food consumption, armor equip/render, brush use, save/reload, reconnect, multiplayer and the owner's complete modpack.
- Full original 2.0.0 binary/gameplay parity is still OPEN. Preserving the original flow and passing compilation/source verification is not proof that every original feature has been restored in a live world.
- Concrete modded staff/wand casting adapters are not included; their recipe patterns can be recognized, but absent trusted integration evidence their special use remains UNKNOWN rather than fabricated.
- Future custom output families require trusted registered AICraft adapters. The AI does not execute arbitrary model-generated Java code.
- AICraft Stage 1 remains NOT COMPLETE; do not increase the previously recorded approximately 53% estimate from build/test infrastructure alone. Keep PR #14 Draft and `main` untouched.

### Owner test artifact

The isolated test JAR is available in this conversation as `/mnt/data/aicraft-extended-output-routing/aicraft-2.0.0.jar` (SHA-256 above). It is an experimental test build, not a release or Stage 1 acceptance package. Test only in a backup/throwaway world. Retain the current primary/PR branch separately.


## DEC-20261226-002 — native AICraft Elytra adapter, server acceptance (2026-12-26)

**Status: ACCEPTED for the tested native-flight scope.** This is a real feature increment, not a CI-only progress claim.

- Implementation branch: `chief/extended-output-routing-unlimited`, exact verified HEAD `11f1c828b68a993129b4ce3d32bfa48f10c892a7`, based on primary c8 `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`.
- Added a registered fresh `AICraftElytraItem` that inherits vanilla `ElytraItem`, implements `AICraftGeneratedOutput`, and delegates both native `canElytraFly` and `elytraFlightTick` hooks. Exact vanilla `minecraft:elytra` template selection is required; modded subclasses are not silently generalized.
- Added explicit `elytra` output kind and aliases through the AI idea parser, DTO, pending-selection validation and generator. Final output class is checked so a generic item cannot spoof/downgrade Elytra.
- Flight is reported VERIFIED only when both activation and flight-tick hooks exist on the exact generated output. The debug test equips the AICraft output in FakePlayer CHEST and verifies native durability damage on the twentieth airborne tick.
- Build run [51940409214](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51940409214) PASS; same-HEAD two-process NeoForge 21.1.268 runtime [51940409249](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51940409249) PASS. Both server processes report debug audit **46/46 PASS** and block self-test **8/8 PASS**.
- CREATE log confirms new output `primary_runtime_smoke_elytra`, template `minecraft:elytra`, damage `1/432` after the native durability tick, chest slot 1 and world save. A distinct second server process restores the same identity/template/damage and verifies both hooks/Lore. Existing table/block creation, real block placement and chest persistence also pass.
- Runtime evidence artifact ID `17908089926`, digest `sha256:c8dc841f191d12238af2fb88dcf9ff66801284c1286d81738de81db034d8fff9`. Build artifact ID `17909181425`, digest `sha256:8148b087846ee7653dd19da4e9cc8a81393288416c71d4b66b18238b42a8f0a0`.
- Source ancestry and no-deletion proof PASS. `main`, primary c8, start-testing, Q-01/Q-02 and PR #14 metadata/base unchanged; PR #14 remains OPEN/DRAFT.

**Limitations:** custom per-output worn-wing texture/render-layer, authenticated graphical client, player GUI, multiplayer/reconnect, external AI provider and complete owner modpack remain NOT TESTED. The adapter uses the vanilla worn Elytra texture. This package closes native server-side Elytra behavior and its persistent AICraft identity, not all rendering/parity gates.

**Whole Stage 1 estimate: approximately 54%** against the full canonical owner checklist, updated from the previous accepted ~53% because one real feature requirement (native Elytra adapter + actual server CREATE/VERIFY) is now closed. This is not derived from 46/46; the debug ratio is only a focused subset. The >=60% target remains OPEN. Stage 1 remains NOT COMPLETE.

**Next coding priority (Q-05):** allow operational transfer only for an allow-listed set of non-combat utility attributes from the exact selected template ingredient; keep unknown, ambiguous, unmatched and unsupported attribute entries provenance-only/fail-closed. Add debug and second-process persistence tests. Do not copy arbitrary CustomData or combat modifiers.


## Q-05 — exact-template non-combat attribute transfer (Chief task claim, 2026-12-26)

**Owner:** ChatGPT Chief. **Branch:** `chief/extended-output-routing-unlimited`. **Starting HEAD:** `11f1c828b68a993129b4ce3d32bfa48f10c892a7`. **Mode:** exclusive, scoped implementation and exact-head test.

Objective: improve the existing field-level transfer ledger so active utility attribute modifiers can be applied to a fresh AICraft result only when the exact selected registered template is present as a unique, actual recipe ingredient. Keep combat/damage/armor/attack modifiers, arbitrary CustomData, unknown reads, ambiguous sources and non-template sources out of operational transfer; record these explicitly as `PRESERVED_NOT_APPLIED` or `UNKNOWN`.

Acceptance: exact source-template identity and unique source-slot proof; conservative active-modifier detection (empty component != active state); allowlist of movement/jump/fall/interaction/mining utility attributes only; merged modifiers survive on the new output stack; field ledger says APPLIED only after reading them back from the output; unsupported fields remain provenance-only; ambiguous unmatched sources stay UNKNOWN; debug self-test and VerificationSuite contract; dedicated-server CREATE/second-process VERIFY persistence of a movement-speed fixture. No overall percentage uplift until exact Build and runtime evidence passes.


## DEC-20261228-001 — easy installation + flexibility; independent capability review

Owner clarification (2026-12-28): the defining product differentiators are **ease of installation and flexibility**. This is a hard architecture constraint for Stage 1. Keep the existing crafting-table workflow and aim for a single required AICraft JAR plus already-required Minecraft/NeoForge/Java. No mandatory Linux/systemd/Python services, permanent server pools, external compiler, three-workstation workflow, or client-side downloaded code execution.

Reviewed public BORON project at main revision `4db8a7f8fad05221fe7fb8e24e6be1c07b156135`. Independently authored review and adaptation plan: implementation branch `docs/INDEPENDENT_METHODS_ADAPTATION.md`, commit `ba245d754256cf6361199dac21f1c1f66c3e9ab7`; Control Room decision comment #8151375861.

Adopt/adapt as independent capabilities: provider-neutral profiles; separate intent/template/mechanic/visual planning behind one table; validated structured pixel-art route; bounded declarative mechanic blueprints executed only by trusted compiled adapters; isolated deterministic tests plus NeoForge CREATE/second-process VERIFY; bounded asynchronous queue, concurrency/admission control, progress and safe cancellation; clear provider setup and provenance.

Do not adopt arbitrary AI-generated Java compilation/execution, remote client code execution, BORON source/prompts/assets/UI/tests/API text, mandatory multi-server infrastructure, mandatory multiple workstations, or daily crafting quotas. Owner's removal of mod-local daily quota remains in force.

Implementation order: (1) provider abstraction/profile setup; (2) typed mechanic blueprint contract; (3) structured text-to-pixel visual route; (4) queue/progress/backpressure; (5) real adapter expansion; (6) persistence/client sync; (7) single-JAR install acceptance and original 2.0.0 parity. These are backlog items, not completed features. No Stage 1 percentage uplift from this review. A clean-room implementation reduces copying risk but cannot guarantee that no legal claim will ever be made. Retain all original AICraftingTable, Mismotomos, and other contributor notices; the repository contains separately licensed contributions.


## DEC-20261228-002 — fully original clean-room AICraft rewrite

Owner instruction (2026-12-28): the mod must ultimately be fully original. This is stronger than merely not copying BORON. Do not copy BORON code and do not treat inherited AICraftingTable/NeoForge implementation as original just because it has been modified. The destination must use independently designed and authored classes, algorithms, DTOs, tests, prompts, UI/resources, while preserving required AICraftingTable 2.0.0 behavior as a **black-box acceptance specification**, not as source code to reproduce.

BORON remains a source of general engineering ideas only (material-aware recipe analysis, staged planning, search/ranking, recipe identity, controlled resource use and structured validation). No BORON source, prompts, tests, UI, assets, configuration, API/module wording, or lightly adapted implementations may be copied. No inherited AICraftingTable source may be copied, decompiled, reconstructed from bytecode, lightly adapted, or renamed as a substitute for clean-room authorship.

Clean-room rewrite branch: `chief/original-clean-room-rewrite`, created from preservation snapshot `f0626080995e333f6e19bccc7a090ed568406268`. Plan: `docs/CLEAN_ROOM_ORIGINAL_REWRITE.md` on that branch. Branch creation is transitional: inherited source/resources are still present and must be replaced before calling the mod fully original. The preservation branch remains a behavioral/reference stream; transfer requirements and black-box acceptance cases, not implementation code.

First independently authored core: `com.mismotomos.aicraft.composition.TemplateCompositionEngine`, code commit `6e623a91daf275103d57ab9b5b586d3002426b52`; verification wiring `3fd5bb656276695952ce48fdf70e7516d5d19509`; build-workflow wiring `36c3e803bdc4458d8cda144d096e95f6e4ee0f0d`. Exact current-head Build is pending at the time this note is appended. This is a domain-engine milestone only, not a complete runtime or a Stage 1 percentage uplift.

The new engine selects one exact existing template plus one trusted fresh-output adapter. Every required mechanic and transfer must be supported by that same candidate. Ingredient roles are selection hints, not mechanic evidence. UNKNOWN/MISSING remain explicit. It does not merge unrelated executable behavior or generate new mechanics/code.

Keep every applicable upstream/contributor license and attribution while inherited material remains in source or packaged artifacts. Only reconsider notices after provenance inventory and artifact scans prove the covered material has been fully replaced/removed. This is an engineering process, not a legal guarantee.

Clean-room acceptance sequence: complete provenance inventory; independent bootstrap; independent table/menu/three-choice/result workflow; independent recipe snapshots/roles/fingerprints; live registry + template adapter integration; fresh output families and transfer ledger; independent visual/provider/persistence/networking systems; full client/dedicated-server/multiplayer/reload/parity acceptance; then remove retired inherited implementation/resources. Do not raise the Stage 1 percentage for documentation, a domain-only package, or an unverified build. Preserve main, primary integration and start-testing branches.


## DEC-20261228-004 — verbatim owner requirements archive is the canonical source

The owner explicitly designated `Original owner pastes` on `archive/project-memory` as the authoritative source for requirements actually stated by the owner. Its content must remain a literal archive of the owner's own messages:
- Never paraphrase, summarize, correct spelling, normalize punctuation, translate, reorder, split, or rewrite existing owner messages.
- Only append complete owner-authored messages verbatim, in their original order.
- Never add assistant-generated interpretations, implementation plans, status summaries, or invented requirements to that file.
- The owner may continue adding to it directly.
- All implementation specs, branch handoffs, task assignments and acceptance tests must derive from this file and point back to it. When requirements conflict or are ambiguous, consult the exact original wording and ask the owner rather than inventing intent.

Canonical source: `archive/project-memory/Original owner pastes`  
Latest archive content commit: `29d9869802ebf845c399b93f85c0fb9ea3f16323`  
Latest archive blob SHA: `934edd4c5fbad01b21d76954365a752a156b1e43`

This archive already contains the long owner requirement message and the earlier block/anvil/`/degcrafting 10` request. Four additional actual owner messages from this conversation were appended verbatim in commit `29d9869802ebf845c399b93f85c0fb9ea3f16323`. No assistant-authored text was added to the archive.


## DEC-20261231-UNLIMITED-CRAFTING-AND-EXACT-HEAD-GUI-ACCEPTANCE

**Implementation branch:** `start-testing`  
**Exact tested code HEAD:** `c59aa60b685549bde157251827053c49121488b0`  
**Environment:** Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21

### Owner requirement: no artificial crafting limits

The owner explicitly reiterated that AI Crafting must work without crafting limits. Source inspection found two active rolling-window quotas in the old implementation: 50 idea requests per 24 hours and 5 AI-item crafts per 24 hours. Those gates were removed from the production paths:

- `SGenIdeaPacket` no longer calls `RateLimitManager.tryConsumeIdea`.
- `SSelectIdeaPacket` no longer calls `RateLimitManager.checkCraft`.
- The mod no longer registers `AICraftingTableServerConfigs` / `aicraft-server.toml`, so these obsolete quota/cooldown controls are no longer active.
- A single in-flight request guard (`ACTIVE_REQUESTS`) remains per player to prevent overlapping simultaneous writes while a request is executing. It does not impose a count, post-completion cooldown, daily limit or lifetime crafting cap.
- Old rate-limit helper/SavedData classes remain inert source/history; active crafting handlers do not call them.
- Permanent verification method `verifyNoArtificialCraftingLimits` is part of `VerificationSuite` and emits `[AICraft verification] No artificial idea/craft quotas or cooldowns: PASS`.

### Exact-head evidence — all four workflows PASS

| Gate | Workflow | Exact tested HEAD | Result |
|---|---:|---|---|
| Java 21 / NeoForge build | [53014602621](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602621) | `c59aa60...` | PASS |
| NeoForge server runtime smoke | [53014602619](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602619) | `c59aa60...` | PASS |
| Representative third-party compatibility | [53014602553](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602553) | `c59aa60...` | PASS |
| Full graphical client + dedicated server | [53014602608](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602608) | `c59aa60...` | PASS |

Server smoke evidence on the exact HEAD:
- Focused verification: `No artificial idea/craft quotas or cooldowns: PASS`; all focused regression checks passed.
- Real NeoForge CREATE and second-process VERIFY: live self-test `41/41 PASS` and `DEBUG AUDIT PASSED` in both processes.
- Block self-test `8/8 PASS`; six block shapes, food/drink, utility attribute transfer, energy state, variation history, craft examples/prompts, enchantment state, brush and save/reload fixture markers passed.
- Original 2.0.0 reference archive integrity was checked by SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971` and its inventory. This is archive integrity, not proof of full gameplay parity.

Representative compatibility evidence on the exact HEAD:
- Pinned JEI, Curios API, Waystones, Balm and mezz_config fixture set loaded together with AICraft.
- Both the CREATE and second-process RELOAD phases emitted `41/41 PASS` and block self-test `8/8 PASS`.
- This is not the owner's complete 172-mod pack.

Full graphical client/server evidence on the exact HEAD:
- Vanilla Minecraft 1.21.1 client + NeoForge 21.1.268 and dedicated server used the same AICraft JAR; exact client/server JAR SHA comparison passed.
- Client joined a localhost disposable server using a synthetic offline CI identity (not Microsoft authentication).
- The test helper found the visible X11 Minecraft window by title and sent unique chat marker `AICRAFT_INWORLD_PROBE_2d1c5eedf60b`; the dedicated-server log observed the player's chat message.
- An in-world screenshot was captured while the player was connected.
- Actual login texture sync passed for native 16x16, 24x24 and 32x32 client sprites.
- Q-05 attribute, energy, Visual Architect texture and Elytra CREATE/RELOAD markers all passed.
- Dedicated server saved the disposable world and stopped cleanly. The owner's source testing world remained preserved.
- Evidence artifact: Actions artifact `18350732292`, `full-minecraft-runtime-evidence`.

### Important limits remain OPEN

- Manual owner-driven AICraftingTable GUI interaction, selection among all three AI suggestions, and an actual owner/player-driven craft through the production AI provider were not exercised by the synthetic GUI smoke.
- Microsoft account authentication was not tested; CI uses an offline synthetic identity.
- Compatibility tested a representative pinned fixture, not the owner's complete 172-mod pack.
- Full original AICraftingTable 2.0.0 gameplay parity is still open; checking the original JAR's checksum/inventory is not a behavioral parity run.
- Actual external AI provider response/image quality, owner visual review, reconnect/multiplayer, the explicit multi-variation UI, remaining mechanic/state-transfer families and full owner retest corpus remain open.

**Whole Stage 1 estimate remains approximately 70%.** It remains an evidence-backed package-level estimate; no percentage uplift is claimed for removing quotas or improving the test harness. Stage 1 is **INCOMPLETE**; Stage 2 is not authorized. Keep `main`, PR #14, preservation branches and owner world/config/mod/archive data untouched.


### 2026-12-31 — Live cross-mod registry and persistence audit (test HEAD 9d78a2f)

The test-only branch HEAD is `9d78a2f3378e0c3be80add2fde53d48993a46adf`. Production mod source at this head is unchanged from `c59aa60b685549bde157251827053c49121488b0`; the new commit adds the live registry assertions to the compatibility workflow. Do not confuse this workflow-only head with a new gameplay implementation.

All four exact-head workflows passed:
- Build #53017558401.
- NeoForge runtime smoke #53017558407.
- Third-party compatibility #53017558426.
- Full MC 1.21.1 / NeoForge 21.1.268 graphical client + dedicated server #53017558404.

The compatibility fixture loads pinned JEI, Curios API, Waystones, Balm and mezz_config. Both CREATE and second-process RELOAD found `waystones:return_scroll` in the item catalogue and `waystones:waystone` in the block catalogue. Logs included mod namespace, class hierarchy and mechanic evidence. Unknown Waystones hooks/facts remained UNKNOWN. Search reported 408 generation-allowed ITEM entries and 1,109 generation-allowed BLOCK entries; those are safe searchable totals, not raw registry totals. Each pass also printed 41/41 general self-tests and 8/8 block self-tests and saved cleanly.

The source catalogue enumerates both BuiltInRegistries and uses bounded search/pagination. This now has live proof on one representative third-party registry. It does NOT prove the full owner 172-mod pack; pinned compatibility only. The full graphical client/server workflow logged `EXTRA_MOD_JAR_COUNT=0`, used a synthetic offline CI identity and tested client/server startup, in-world probe, screenshot and texture sync 16/24/32, not every owner mod or Microsoft login.

Real save/reload verification still passes for energy 785/1200, enchanted pickaxe damage and Efficiency III / Unbreaking II / Mending I, six block shapes, food/drink, brush, variation history, accepted item/block craft examples and gold+gold+rails example. The GUI's three suggestions are source-wired as three clickable buttons dispatching indices 0/1/2, but manual player GUI clicking and an actual production-provider craft remain untested.

New source-confirmed blocker: vanilla `minecraft:firework_rocket` is excluded by the current `rocket` ID-fragment and `FireworkRocketItem` class filter. No dedicated fresh AICraft FireworkRocketItem output adapter exists, so native in-game rocket behavior is not available from the current AI template catalogue. Keep this explicit OPEN task; do not mark fireworks as working.

Other OPEN Stage 1 gates: complete owner 172-mod test; manual AICraftingTable GUI/player selection/provider craft; full original 2.0.0 gameplay parity; authenticated Microsoft login; multiplayer/reconnect; external-provider image quality and owner visual approval; remaining item/block mechanic adapters and state-transfer families; explicit multi-variation selection UI.

Whole Stage 1 estimate updated conservatively from ~70% to **~72%** because registry discovery and paging now have live third-party evidence. Stage 1 remains **INCOMPLETE**, 80% is not accepted yet, and Stage 2 is not authorized. Preserve `main`, PR #14, original binaries, protected test world/mods/configs and archive text.


### 2026-12-31 — Stage 1 80% checkpoint: native outputs, pillar and client choices

**Exact tested source HEAD:** `ae10806a02063aa294212c1f5cecd84220d3bd75` on `start-testing`. A later documentation-only commit updated the branch status; the four runs below tested the exact source SHA above.

All four exact-head workflows passed:
- Build #53033536840 — PASS.
- NeoForge runtime CREATE + distinct-process RELOAD #53033536687 — PASS.
- Pinned five-mod compatibility CREATE/RELOAD #53033536749 — PASS.
- Full MC 1.21.1 / NeoForge 21.1.268 graphical client + dedicated server #53033536665 — PASS.

Newly completed native AICraft output packages:
- Fresh AICraft WrittenBookItem and WritableBookItem outputs. Written title/author/generation/pages and writable pages are copied only to matching native output classes; component read-back and persistence in a second server process pass.
- Fresh AICraft SpyglassItem output. Real server use begins; animation and 1,200-tick duration match vanilla; output remains usable after second-process reload.
- Fresh AICraft FishingRodItem output. Native FISHING_ROD_CAST action is verified; runtime FakePlayer casts an actual FishingHook and retrieves it on second use. Source damage 19/64 is preserved and verified after world reload; the restored rod also casts/retrieves its hook.
- New axis-aware AIPillarBlock extends RotatedPillarBlock. Real placement on top/side/end support faces produces axis Y/X/Z. Its AICraft BlockEntity, template evidence, generated identity and axis state survive a distinct server-process reload.
- The existing block-shape matrix now tests seven families including the pillar. General self-tests remain 41/41 and block checks 8/8.

Client GUI acceptance:
- A true graphical NeoForge client runs mouse-click events against all three suggestion button hitboxes. Callbacks return exact indices [0,1,2], with the client log gated on THREE_BUTTON_CLICK_PASS.
- The complete client/server test also confirms in-world chat probe, screenshot, client/server JAR identity, texture sync 16x16 / 24x24 / 32x32, and clean save/stop.
- This is not a manual owner-driven full AICraftingTable provider craft; production AI request/response and final output selection remain open.

Cross-mod registry proof continues:
- Five pinned third-party JARs: JEI, Curios API, Waystones, Balm and mezz_config.
- CREATE and RELOAD find `waystones:return_scroll` as ITEM and `waystones:waystone` as BLOCK; unknown mechanics remain UNKNOWN.
- Search totals after registering the pillar: 408 generation-allowed ITEM entries and 1,110 generation-allowed BLOCK entries.

Current whole Stage 1 estimate: **approximately 80%**. This is a conservative weighted checklist/feature-package estimate, not the percentage of tests passing or checkbox ratio. Stage 1 is still **INCOMPLETE**; Stage 2 is not authorized.

Remaining OPEN: complete owner 172-mod pack; manual full AICraftingTable/production provider craft; authenticated Microsoft login; original 2.0.0 observable behavior parity; owner visual/image-quality review; multiplayer/reconnect; explicit same-concept variation picker; remaining adapter and broader CustomData/NBT/fluid/arbitrary mod capability transfer; full owner retest corpus. Vanilla fireworks remain excluded and unsupported: no dedicated native AICraft FireworkRocketItem adapter. Preserve main, PR #14, original binaries, protected world/mods/configs and archive text.
