# Clean-room original rewrite plan

**Status:** rewrite stream opened; implementation not yet complete.  
**Branch:** `chief/original-clean-room-rewrite`  
**Starting point:** `f0626080995e333f6e19bccc7a090ed568406268`  
**Target:** Minecraft 1.21.1, NeoForge 21.1.244+, Java 21.  
**Product requirements:** one-JAR installation, flexibility, Stage 1 template composition, and verified parity with the required AICraftingTable 2.0.0 behavior.

## Owner decision

The intended destination is a genuinely original AICraft implementation, not a BORON fork, not a copied AICraftingTable source port, and not a superficial rename of inherited classes.

The prior implementation branch remains a preservation/reference stream. This branch is the clean-room rewrite stream. It must not be merged as a purported original mod until inherited implementation and resource content have been replaced and the acceptance gates below pass.

## Originality boundary

### Allowed inputs

- Minecraft and NeoForge public APIs, official documentation, and their published compatibility contracts.
- The owner's feature requirements and observable expected behavior.
- The original AICraftingTable 2.0.0 JAR used as a **black-box behavioral reference**: test inputs, visible UI, outputs, saved state, networking outcomes, and other observable results may be recorded as requirements.
- BORON's publicly described engineering ideas as inspiration only: material-aware analysis, staged planning, search/ranking, recipe identity, controlled resource use, and structured validation.
- Publicly documented mod APIs and documented integration contracts from other loaded mods.

### Prohibited inputs

- BORON Java/Python source, prompts, tests, assets, configuration files, API/module text, or copied implementations.
- AICraftingTable/NeoForge-port implementation source, copied fragments, decompiled method bodies, reconstructed source from bytecode, or renamed/adapted classes.
- Copying or lightly paraphrasing another project's prompts, tests, UI, resources, or class design.
- Treating a class rename, package rename, formatting change, or superficial rewrite as clean-room authorship.

### What can be reused

Use external libraries and platform APIs according to their own licenses. Keep legal notices for any inherited source/assets while they remain in the repository or release artifact. Do not remove upstream notices or imply that inherited material is original. Once a component is independently replaced, record its old source/resource disposition and verify that the new release no longer packages it.

This is an engineering provenance discipline, not a legal opinion or a guarantee against third-party claims.

## Core product contract

1. **One mod JAR** is the normal installation unit. No mandatory Linux service, Python installation, external compiler, daemon, permanent AI server pool, or multiple-workstation setup.
2. Keep the familiar single crafting-table experience and restore required legacy functions.
3. Stage 1 does **not** invent mechanics, generate Java, compile scripts, or run model-authored code.
4. Understand the exact nine-slot recipe using live ItemStacks, full registry IDs, positions, tags, classes, components, attributes, durability, enchantments, and capabilities where available.
5. Pick one suitable existing behavior template. The selected template/output adapter supplies the base behavior. Other ingredients contribute only properties/state covered by real, trusted AICraft transfer code.
6. Create a **fresh AICraft result**, never return the source template stack/block as the ordinary crafted output.
7. Unknown or unsupported behavior stays UNKNOWN/MISSING or provenance-only. It must not be silently claimed as implemented.
8. Providers are replaceable; cloud credentials stay server-side; local inference is optional.
9. Keep visuals independent from mechanics. Generate new textures/assets through independently authored visual pipelines.
10. No daily crafting cap. Protect performance with bounded concurrency, backpressure, progress and cancellation, not an arbitrary number of crafts per day.

## Independent architecture target

Use a new owner-controlled namespace, `com.mismotomos.aicraft`, for the replacement implementation. Keep the existing mod ID `aicraft` for compatibility unless an explicit migration decision changes it.

| Domain | New independently authored responsibility |
|---|---|
| Bootstrap | Mod entrypoint, lifecycle, registrations, configuration and one-JAR packaging |
| Crafting experience | Table, menu, 3x3 inventory, idea choices, result slot, recipe book, selection and pickup flow |
| Recipe facts | Immutable nine-slot snapshot, normalized component facts, semantic roles and versioned recipe identity |
| Intent planner | Result concept, requested output family, pattern interpretation and constraints |
| Template discovery | Complete loaded ITEM/BLOCK catalogue, stable full IDs, ranked pages and real exhaustion |
| Composition | One base template plus supported ingredient material/state contributions |
| Output factories | Fresh AICraft item, block, food, brush, armor, tool and Elytra outputs, each through explicit trusted adapters |
| Transfer ledger | Per-property source slot/ID, target, status, reason and persistence outcome |
| Visual architect | New pixel-art/texture pipeline and optional image provider route |
| Provider boundary | Provider-neutral transport and validated structured DTOs |
| Persistence | Recipes, generated identity, textures, variations and world state |
| Networking | Versioned payloads, size bounds, authorization, synchronization and reconnect handling |
| Verification | Deterministic unit tests, source verification, isolated server tests, client tests and parity reports |

These are architecture responsibilities, not claims that the code has already been implemented.

## Migration plan

### R0 — Provenance and behavioral specification
- Inventory every source file, resource, prompt, test, binary dependency and license.
- Mark each component as inherited, independently authored, generated, third-party library, or unknown.
- Build a behavior matrix from owner requirements and observable baseline tests.
- Record all baseline UI, recipe, remainder, saved-data, networking, command, provider, item, block, food, brush, armor, tool, particle and texture behavior.
- No inherited implementation is copied into the new namespace.

### R1 — New runtime foundation
- Create the new entrypoint, registrations, config model, lifecycle, and a minimal mod JAR from independently written files.
- Prove it launches on the target NeoForge version in both client and dedicated-server modes.
- Add a clean provenance manifest for every new source/resource.

### R2 — Crafting-table user experience
- Reimplement the 3x3 table/menu/screen and three-idea flow.
- Reimplement recipe selection, ghost placement, shift-click, remainder handling, result authorization, pickup consumption, synchronization and recovery.
- Compare observable behavior with the baseline without copying source code or assets.

### R3 — Template-composition engine
- Implement independent recipe snapshots and exact versioned fingerprints.
- Infer semantic roles from actual arrangement and supported pattern rules.
- Search all loaded registries by exact namespaced identity, with sequential paging until real exhaustion.
- Rank templates using inspectable behavior, requested output family, exact output adapters and supported state transfers.
- Ensure one selected base template supplies behavior; never merge unrelated mechanics.

### R4 — Fresh output adapters
- Reimplement typed fresh outputs and their trusted behavior bridges.
- Cover item, block (cube/CROSS/slab/stairs/fence/wall), food, brush, armor, tool and Elytra paths.
- Add explicit validation and a transfer ledger. Unsupported capabilities remain unknown/preserved-not-applied.
- Never execute generated Java, scripts or downloaded modules.

### R5 — Visual and provider systems
- Build new textures/resources and a new palette/pixel-grid route; keep 16x16 as default and support validated adaptive sizes where appropriate.
- Preserve optional image generation through a provider-neutral interface.
- Keep provider-specific payloads and credentials out of synchronized client state.

### R6 — Persistence, networking and safety
- Reimplement serialization, stable IDs, variation history, synchronization, payload limits, permission checks, async result staleness and world reload.
- Verify save/reload, second-process restart, multiplayer reconnect and server/client consistency.

### R7 — Parity and cutover
- Run a behavior-by-behavior matrix against the original 2.0.0 observable contract.
- Verify a clean build contains no retired inherited AICraftingTable classes/resources except third-party/platform components explicitly permitted and documented.
- Remove old implementation sources only after each replacement passes its acceptance tests.
- Keep mandatory license/attribution notices until all material covered by them is gone from source and packaged outputs; verify scope before changing legal files.
- Only then call the replacement implementation fully original and consider closing the legacy reference branch.

## Acceptance gates

A rewrite package is complete only when all apply:

- Source is independently authored; no copied or lightly adapted external implementation.
- Provenance is documented for each new source/resource.
- Build passes on the exact commit.
- Deterministic tests pass.
- Relevant dedicated-server and graphical-client tests pass.
- Save/reload and network cases pass where relevant.
- Required baseline behavior is preserved.
- Unsupported mechanics are not marked as verified.
- Generated artifact inspection confirms the intended classes/resources are packaged and retired ones are absent.

A successful build alone is never sufficient. Documentation-only commits do not increase Stage 1 completion.

## First independently authored code package — template composition core

**Source:** `src/main/java/com/mismotomos/aicraft/composition/TemplateCompositionEngine.java`  
**Code commit:** `6e623a91daf275103d57ab9b5b586d3002426b52`  
**Verification wiring:** `3fd5bb656276695952ce48fdf70e7516d5d19509`  
**CI workflow wiring:** `36c3e803bdc4458d8cda144d096e95f6e4ee0f0d`

The new domain engine is independently authored in the `com.mismotomos.aicraft` namespace and uses only Java standard-library types. It is not a port or wrapper around BORON or the inherited implementation.

It currently:
- Describes a request, exact registry candidate, mechanic evidence, transfer support and fresh-output route as immutable records.
- Evaluates each candidate independently. All requested mechanics and required transfers must be present on the same candidate.
- Requires an exact namespaced registry ID, a matching ITEM/BLOCK family, an allowed candidate and an explicit trusted fresh-output adapter.
- Treats ingredient roles as ranking preferences only; they cannot prove mechanics.
- Keeps UNKNOWN distinct from MISSING and REJECTED.
- Selects exactly one compatible template, with deterministic tie-breaking; it never merges behavior across candidates.
- Includes deterministic fixtures for real brush selection, rejecting a name-only/family mismatch, refusing split flight/energy features across candidates, preserving UNKNOWN, rejecting non-placeable block templates and deterministic ordering.

The independent verification suite now runs this core's self-test. A dedicated build workflow has been enabled for the rewrite branch. **Do not mark this package verified until the exact-head CI run passes.** It is a domain-core milestone, not a complete crafting pipeline and not a Stage 1 percentage increase.

## First implementation queue

1. Finish a complete source/resource provenance inventory.
2. Establish new namespace and package skeleton with an independently authored entrypoint and bootstrap.
3. Create a runnable minimal clean-room JAR on the target platform.
4. Reimplement the table/menu/3-choice cycle as a complete vertical slice.
5. Build the first original composition slice: actual 3x3 facts -> template rank -> fresh AICraft output -> validated provenance.
6. Expand output families and baseline behavior in verified packages.
7. Retire inherited implementation incrementally, with artifact scans at each cutover.

## Honest current status

The starting commit still contains inherited AICraftingTable/NeoForge-port implementation and associated assets. It is **not** a fully original mod at branch creation. Existing CI success on the preservation branch proves only the tested behavior described in its report; it does not prove clean-room originality.

The current working branch can continue to serve as a behavioral reference and integration safety net. Do not merge it into this rewrite branch as source. Transfer requirements and black-box acceptance cases, not implementation code.


## Canonical owner requirement provenance

The literal, authoritative owner requirement archive is `archive/project-memory/Original owner pastes` on the project-memory branch. Read it before every scope/architecture/code change. The archive is immutable except for appending new complete owner-authored messages verbatim, in chronological order. Do not edit or summarize existing owner text. All design documents in this branch are assistant-authored engineering proposals or implementation records; they must not be presented as direct owner wording unless traceable to that archive.
