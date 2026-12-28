# Independent methodology review — BORON-inspired capability assessment

**Review date:** 2026-12-28  
**Reviewed public project:** https://github.com/boronkabal-collab/AICraftBORON2000  
**Reviewed public main revision:** `4db8a7f8fad05221fe7fb8e24e6be1c07b156135`  
**Target:** AI Crafting Lab, Minecraft 1.21.1 / NeoForge 21.1.244+ / Java 21  
**Scope:** Stage 1 only. This is an independently authored engineering assessment, not a code port.

## Product rule

AI Crafting Lab differentiates itself through **easy installation and high flexibility**. A feature that adds capability but requires every player to install server daemons, provision multiple Minecraft servers, or grant a remote host arbitrary Java execution is not automatically a good fit.

Stage 1 should continue to use the original AICraftingTable player workflow. New capabilities should fit behind the existing table/menu/result path, not require a replacement mod experience.

## Clean implementation boundary

This review used BORON's publicly available README and documentation to understand broad feature concepts. It did not copy BORON source files, Java/Python implementations, prompts, resource files, UI assets, module API text, configuration defaults, or tests. AI Craft implementations must be specified independently from our own owner requirements and source architecture. New code, schemas, tests, naming, and user experience must be authored for this repository.

This is an engineering provenance record, not a legal guarantee. No review can guarantee that a third party will never make a claim. Retain all existing AICraftingTable and NeoForge-port notices and follow the current repository licenses. The current AI Craft repository is itself based on AICraftingTable material and contains contributions under more than one license; do not describe the entire existing codebase as written from scratch by the current owner.

## Capability assessment

| BORON public capability/concept | Decision for AI Craft | Independent Stage 1 direction |
| --- | --- | --- |
| Multiple AI providers and selectable models | ADOPT THE CAPABILITY | Define our own provider interface and normalized request/response contract. Add profiles for compatible hosted APIs and optional local endpoints. Preserve our output schema and safety validation regardless of provider. |
| Separate idea planning and implementation planning | ADAPT | Keep one familiar crafting-table flow. Internally separate concept, template, output-family, mechanic, and visual planning so each step can be validated independently. Do not require another workstation. |
| Text-driven pixel-art construction | ADAPT | Add a deterministic structured-pixel route: validated palette + pixel grid -> our own PNG pipeline. Keep current image-generation route as an optional fallback. 16x16 stays default; justified 24x24/32x32 remains supported. |
| AI-produced Java mechanic modules | DO NOT ADOPT IN STAGE 1 | Do not compile or execute arbitrary model-generated Java. Use a typed, declarative mechanic blueprint interpreted only by a bounded set of trusted built-in actions and registered compiled adapters. Unknown actions stay UNKNOWN/RED. |
| Isolated virtual-player testing | ADOPT THE TEST PRINCIPLE | Require schema checks, focused deterministic tests, and real NeoForge server fixtures for each adapter. CREATE and separate-process VERIFY remain useful. CI may create disposable test worlds; do not require two permanent servers for ordinary players. |
| Signed dynamic module release and live code loading | DEFER / REJECT FOR BASE MOD | With no generated executable modules, a remote code-signing and hot-load system is unnecessary. Optional extension mods should use the normal NeoForge installation and restart lifecycle. |
| Work queue, concurrency limits, memory-aware admission | ADAPT | Keep generation asynchronous and add a bounded queue, per-player concurrency, progress states, safe cancellation of queued work, and JVM/server-memory backpressure. These are resource controls, not daily crafting quotas. |
| Per-player token accounting and hard usage quotas | OPTIONAL ONLY | Do not restore the removed five-per-24-hour mod quota. Usage/cost reporting may be transparent and opt-in; external provider limits remain outside the mod. |
| Admin provider profile menu | ADAPT | Offer simple provider setup in our own config/UI. Store credentials only on the process that makes requests; never send keys to ordinary clients or log them. Do not require a dedicated-server OP-only setup for local single-player use. |
| Three separate workstations | DO NOT ADOPT | Keep the original table as the primary user entry point. Put advanced settings/diagnostics in optional screens or commands rather than requiring three new blocks. |
| Post-craft mechanic editing without re-crafting | DEFER TO LATER STAGE | Stage 1 creates the base design and base mechanics at crafting time. Editing an already-created object's mechanics is a later-stage feature and must not silently expand Stage 1. |
| Trust-list-based client execution of downloaded Java modules | DO NOT ADOPT | Keep mechanics server-authoritative and client rendering/data synchronized through normal mod packets. Never ask players to trust a server to execute downloaded Java in their client. |
| Cost, queue, request history, and operator diagnostics | ADAPT | Provide concise, permission-aware diagnostics and bounded history without making administration a prerequisite for playing in single-player. |

## Proposed AI Craft architecture

### 1. One-mod installation

Required player installation remains one AICraft JAR plus the Minecraft/NeoForge/Java versions already required by the mod. No mandatory Linux services, systemd units, Python runtime, separate test servers, external compiler, or separate installer is introduced.

A remote AI provider still needs access to a model service and valid authorization. The project must not pretend remote inference is free or keyless. A compatible local model endpoint may be an optional provider profile, but it must not be a mandatory dependency.

### 2. Provider-neutral AI boundary

Create an internal provider contract with capabilities such as:
- text/structured JSON generation;
- optional image generation;
- provider/model identification;
- timeout, cancellation, and bounded retry policy;
- normalized error mapping;
- declared support for JSON Schema/JSON mode;
- secure credential resolution.

The mod owns all prompts/schema validation and all server-side decisions. A provider response is untrusted input. Provider adapters cannot register items, execute code, or set a mechanic to GREEN.

### 3. Craft-time design pipeline

Keep the existing grid and user flow, but internally make the pipeline explicit:

1. Snapshot all nine actual ingredient stacks and their positions.
2. Resolve player intent and recipe/pattern roles.
3. Search the loaded registry catalogue with pagination.
4. Select an exact template and trusted AICraft output adapter.
5. Produce a typed mechanic blueprint and a separate visual plan.
6. Validate the output family, mechanics, and supported state transfers.
7. Build a fresh AICraft object with a new stable identity.
8. Validate the exact output, persist provenance, and only then expose the result.

The selected vanilla/modded object remains a template, never the ordinary output.

### 4. Bounded mechanic blueprint

The AI may describe mechanics as structured data, not executable source code. The independent schema should include:
- requested mechanic IDs and version;
- trigger family from an explicit allowlist;
- required input/target categories;
- bounded conditions;
- actions supported by the runtime;
- cooldown/state requirements;
- resource and persistence declarations;
- visual feedback references.

The runtime rejects unknown fields/actions, excessive complexity, invalid values, unsupported targets, and missing adapters. The schema itself does not grant behavior. Only a built-in or separately installed trusted compiled adapter can implement a mechanic. The final RED/GREEN/UNKNOWN decision remains server-side and is based on the exact output.

### 5. Flexible visual route

Add an independently designed text-to-pixel option where a text model returns a compact, strictly validated palette and pixel grid. Convert that structured result to PNG locally using the existing AICraft texture pipeline. Keep external image generation optional. Every route must preserve the chosen dimensions and AICraft texture identity. No borrowed prompts or normalization code.

### 6. Work scheduling without quotas

Separate these concepts:
- **daily crafting quota:** disabled by the owner; do not reintroduce;
- **concurrency:** configurable protection against too many simultaneous requests;
- **queue admission:** prevent starting work when the server is overloaded;
- **provider throttling:** obey the external provider's actual limits;
- **cancellation:** discard queued/stale work safely; do not pretend an already-sent remote request can always be cancelled.

The generation status should be understandable from the existing table UI. Memory-aware admission must be conservative and must never block already-running work merely to hide pressure.

### 7. Evidence-first testing

For each adapter/output family require:
- deterministic schema and negative-input tests;
- source/catalogue and identity tests;
- a real NeoForge server CREATE fixture;
- a separate-process save/reload VERIFY fixture where state persists;
- a client test for visual/UI behavior when available;
- exact commit SHA, build result, runtime logs, and artifact hash.

A successful virtual-player/server test is not a graphical-client test. A built JAR is not proof of complete original-mod parity.

## Stage 1 implementation backlog

Priority order, chosen to preserve ease of installation:

1. **Provider abstraction and setup UX:** remove provider-specific coupling from planning/generation; add safe profiles without hardcoding credentials or requiring a Linux service.
2. **Mechanic blueprint foundation:** design and validate a small versioned structured schema; route it only to trusted built-in adapters.
3. **Visual structured-pixel route:** add deterministic text-to-pixel generation and keep current texture formats/backward compatibility.
4. **Queue and progress UX:** bounded asynchronous queue, concurrency, admission control, status, and safe cancellation with no daily quota.
5. **Adapter expansion:** add real, testable mechanics one family at a time; no empty placeholder adapters.
6. **Persistence/synchronization:** prove stack state, mechanic state, output identity, and provenance survive save/reload and client/server sync.
7. **Install acceptance:** prove the base JAR works in the supported client and dedicated-server configurations without mandatory external daemons.
8. **Original 2.0.0 parity:** close the remaining baseline checklist and owner acceptance gates.

These are priorities, not claims that the features have already been implemented.

## Explicit non-goals for Stage 1

- No copied BORON source, prompts, resource artwork, names, UI, or module API.
- No arbitrary model-generated Java compilation or execution.
- No mandatory Ubuntu/systemd/Python/server-pool installation.
- No forced three-workstation workflow.
- No restoration of a daily crafting cap.
- No client-side execution of remote downloaded modules.
- No post-craft editing system that expands Stage 1 into later-stage progression.
- No claims of universal mod introspection or universal mechanic support.

## References reviewed

- BORON project overview: https://github.com/boronkabal-collab/AICraftBORON2000
- BORON provider profiles: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/PROVIDERS.md
- BORON settings and usage reporting: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/SETTINGS.md
- BORON server deployment model: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/INSTALL-SERVER.md
- BORON dynamic module contract: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/aicraft-functional/src/main/resources/data/aicraft/dynamic/DYNAMIC_MODULES.md
- BORON development/test overview: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/DEVELOPMENT.md
- AI Craft owner requirements: https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/OWNER_PROJECT_MEMORY.md
- AI Craft Stage 1 checklist: https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/STAGE1_START_CHECKLIST.md

---
**Status:** REVIEW COMPLETE; IMPLEMENTATION NOT YET CLAIMED. The next code change must be a separately scoped, independently authored implementation package with tests and exact-head evidence.

## Source-code-level method inventory (reviewed after the initial documentation)

The following observations are based on reading BORON's public Java implementation at the reviewed main revision, not copying its source. They refine the capability assessment:

1. **Material-aware recipe analysis:** the project derives a material/capability profile from actual ItemStacks, including roles (tool/weapon/shield), durability/tier, food properties, enchantments, potion effects, inherited generated-item data, and thematic affordances. It distinguishes a thematic clue from proof that an executable mechanic exists.
   - AI Craft direction: build a typed IngredientFacts/RecipeContext from our own 3x3 stack snapshots and live registries. Keep facts separate from model interpretation; preserve exact slot and component provenance. Avoid hard-coded lists as the only way to discover capabilities; use safe registered interfaces plus conservative vanilla facts.

2. **Recipe identity isolation:** BORON fingerprints normalized recipe state so a shared display name cannot reuse another recipe's generated powers. It normalizes nested structured data before hashing and excludes presentation-only values.
   - AI Craft direction: create our own versioned canonical recipe fingerprint using Minecraft registry IDs + normalized data components + all nine positions. Include a schema/version salt. Exclude only fields explicitly designated as presentation metadata. Add collision/changed-component regression tests. This is especially important for energy, enchantments, and generated-item inheritance.

3. **Two-stage concept and mechanic planning:** the implementation first asks for concept/premise and ingredient roles, then asks for a bounded ability program against a JSON schema. The program is capped and validated; invalid entries are rejected and a small retry path is used.
   - AI Craft direction: split concept, output family, visual plan, and mechanic plan into independent typed DTOs. Validate each DTO locally; one malformed mechanic must not invalidate an otherwise safe item concept or silently downgrade its output family. Use strict schema versions, enums, numeric bounds, size limits and explicit validation results.

4. **Mechanic inheritance:** generated designs can carry bounded programs forward through later crafting. The material profile reads previously generated mechanics and merges inherited behavior with newly proposed behavior under limits.
   - AI Craft direction: Stage 1 may preserve inherited supported mechanics through explicit adapter contracts, but must never copy arbitrary script/command payloads. Track mechanic origin, version, adapter ID and transfer outcome; reject duplicates and ambiguous ancestry. Full post-craft editing remains out of scope.

5. **Local model option:** the public implementation can use a local Ollama endpoint for structured planning in addition to a hosted provider.
   - AI Craft direction: treat local inference as an optional provider profile, not a required dependency. It should use the same normalized schema and validation path as hosted providers. If the endpoint is absent, the mod remains installable and clearly explains which provider configuration is missing.

6. **Bounded runtime and feedback:** generated behavior runs through a bounded interpreter with finite rule counts, known operations, cooldowns, clamped values, limited target selection, and visible feedback. The project also has a separate dynamic-module/plugin route.
   - AI Craft direction: adopt the boundedness and transparent feedback principles, not the dynamic class-loading design. Use an allowlisted action registry with typed parameters, server-thread execution, per-tick budgets, cooldown/state validation, target/radius caps and explicit user feedback. Unknown operations remain non-executable and UNKNOWN.

7. **Virtual-player and candidate validation:** the wider project contains virtual-player fixtures, isolated test infrastructure, candidate health and release validation.
   - AI Craft direction: adopt evidence-based test layers (schema, deterministic logic, disposable NeoForge server, CREATE/VERIFY persistence, then graphical client). Do not require a permanent test-server cluster for normal mod installation.

8. **Text-to-pixel and visual wiring:** the project contains dedicated visual generation/wiring and icon normalization components.
   - AI Craft direction: independently design a compact palette-plus-grid DTO, validate exact dimensions, palette size, transparency and bounds, then convert it with our existing SpritePipeline. Keep external image generation as a selectable alternative.

These are method-level capability descriptions, not permission to copy implementation details. Our implementation must use different source code, class/API names, schemas, tests, prompts, UI and resource assets, designed around the current AI Craft repository and owner constraints.