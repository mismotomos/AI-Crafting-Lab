# Independent methodology review — BORON-inspired capability assessment

**Review date:** 2026-12-28  
**Reviewed public project:** https://github.com/boronkabal-collab/AICraftBORON2000  
**Reviewed public main revision:** `4db8a7f8fad05221fe7fb8e24e6be1c07b156135`  
**Target:** AI Crafting Lab, Minecraft 1.21.1 / NeoForge 21.1.244+ / Java 21  
**Scope:** Stage 1 only. This is an independently authored engineering assessment, not a code port.

## Product rule

The defining product differentiators are **easy installation and flexibility**. Stage 1 keeps the original crafting-table experience and produces a new AICraft item by composing an existing registered template with supported properties from the real recipe ingredients.

Stage 1 does **not** invent mechanics, generate ability programs, write Java, compile scripts, or run model-authored code. Its intelligence is in recognizing the requested result, understanding the 3x3 ingredient roles and live stack facts, finding the most suitable existing implementation, and adapting the new AICraft result using only supported routes.

This is similar in spirit to selecting and composing existing building blocks in a visual modding tool: the AI chooses and configures existing capabilities, while the actual behavior comes from trusted implementations already present in Minecraft, loaded mods, or AICraft.

## Clean implementation boundary

This review used BORON's publicly available README, documentation, and source code to understand broad capability concepts. It did not copy BORON source files, Java/Python implementations, prompts, resource files, UI assets, module API text, configuration defaults, or tests. AI Craft's code, schemas, tests, naming and user experience are independently designed around this repository.

This is an engineering provenance record, not a legal guarantee. No review can guarantee that a third party will never make a claim. Retain all existing AICraftingTable, NeoForge-port and contributor notices. The current AI Craft repository itself contains material under multiple licenses; do not describe the entire existing codebase as newly authored from scratch by the current owner.

## BORON capability decisions

| Public capability/concept | Decision | AI Craft approach |
| --- | --- | --- |
| Multiple AI providers/models | ADAPT | Provider-neutral profiles and a normalized response contract. Remote providers still need credentials; local inference is optional. |
| Separate idea/concept and implementation planning | ADAPT | Separate result concept, output family, recipe role/fact analysis, template selection, state adaptation and visual design. Keep all of this behind one familiar crafting table. |
| Material-aware recipe analysis | ADOPT PRINCIPLE | Use actual nine ItemStacks, full registry IDs, positions, tags, classes, components, attributes, durability, enchantments and energy capability state where readable. |
| Recipe fingerprinting | ADOPT PRINCIPLE | Stable, versioned identity based on the exact 3x3 recipe and supported stack state, not just display names. |
| Template compatibility ranking | IMPLEMENT INDEPENDENTLY | Score existing registered ITEM/BLOCK templates using real family behavior and available trusted output routes; present score reasons as selection hints, never as proof. |
| Combining a base template with ingredient properties | CORE STAGE 1 | Choose one compatible base template for existing behavior. Other ingredients may contribute only supported material/state properties through existing AICraft transfer code. |
| Text-to-pixel visual construction | ADAPT | Optional structured palette/pixel-grid response converted by our existing PNG/SpritePipeline; retain image generation as an alternative. |
| AI-produced Java modules / ability programs | DO NOT ADOPT IN STAGE 1 | No generated mechanics, source code, Java compilation, arbitrary scripts, or executable AI-authored behavior. |
| Dynamic class loading / downloaded client code | DO NOT ADOPT | Normal NeoForge code and data synchronization only. No downloaded executable code on clients. |
| Isolated testing and virtual-player evidence | ADOPT TEST PRINCIPLE | Deterministic tests and disposable NeoForge fixtures in CI. These do not become mandatory services for end users. |
| Mandatory Linux services, permanent server pool, separate workstations | DO NOT ADOPT | One required AICraft mod JAR; no mandatory Ubuntu/systemd/Python/server-pool installation or three-workstation workflow. |
| Queue, concurrency, memory-aware admission | ADAPT | Optional resource protection and transparent progress; never reintroduce a daily crafting quota. |
| Post-craft mechanic editing | DEFER | Outside the Stage 1 create-at-craft-time scope. |

## Stage 1 composition architecture

### 1. Capture real recipe facts

Create an immutable view of all nine ingredient stacks. Keep exact positions and semantic roles. Collect facts from live Minecraft objects and their registries: namespaced IDs, implementation classes, tags, stack components, damage, enchantments, attributes, energy state and supported mod integrations.

Model-provided text, item names and images are not evidence of runtime behavior. Unknown stack reads remain UNKNOWN. Ingredients are data sources, not instructions.

### 2. Understand the intended output

Resolve the requested concept and output family: generic item, block, food, brush, armor, tool, Elytra, or a supported additional family. Use the actual recipe arrangement to recognize known patterns and ingredient roles. Do not force a tool/armor result merely because the ingredients resemble a recipe if the requested concept is different.

### 3. Search and rank the complete loaded template registry

Use exact full registry IDs, class hierarchy, registered properties, tags, and evidence-backed features from all loaded mods. Search pages remain available beyond the initial prompt slice.

Rank candidates by:
- match between requested output family and native implementation class/behavior;
- exact recipe shape and semantic ingredient roles;
- actual properties exposed by the template;
- compatibility with trusted AICraft fresh-output adapters;
- availability of supported ingredient state transfer.

Family-fit scores and textual explanations are only ranking hints. They can never turn UNKNOWN or MISSING behavior into VERIFIED.

### 4. Select one base template and a fresh AICraft output route

One selected template/output route supplies the result's base behavior. The template ItemStack or Block is never returned directly. The server creates a new AICraft result with its own stable identity and provenance.

Do not combine unrelated behavior from several candidates into a made-up implementation. For example, a flight template and an unrelated energy-storage template cannot be fused into a "powered Elytra" unless one trusted existing AICraft implementation actually supports both on the same fresh output.

### 5. Adapt supported ingredient properties

Other ingredients can influence the output only through existing, tested adaptation paths: visual/material design, compatible enchantments, durability, allow-listed attributes, energy storage/charge and other explicitly supported state transfers.

Each transfer must identify the exact source slot/template, target output, status and reason. Unsupported fields remain preserved as provenance only or UNKNOWN; never copy arbitrary NBT/capabilities as a shortcut.

### 6. Generate visuals independently

Visual planning receives the result concept, material hints and recipe positions. Visuals do not prove mechanics. Keep 16x16 as default and retain reasoned 24x24/32x32 choices. A structured palette/pixel-grid text route can be added as an independent visual option using the existing sprite pipeline; image generation remains a separate optional route.

### 7. Validate and persist

Check that the exact selected template, output family, fresh AICraft identity, adapter route and supported state transfers match the plan. Save provenance and state only when the craft is accepted. Unknown or unsupported behavior is not silently downgraded or marked as working.

## Code package started

A first independently authored template-compatibility package has been added on `chief/extended-output-routing-unlimited`:

- `TemplateCompatibilityScorer` ranks ITEM and BLOCK templates by requested family and real inspectable implementation facts.
- `RuntimeImplementationCatalog` uses that fit to rank both the initial candidate slice and additional catalogue pages; it emits score reasons for the planner.
- `GeneratedItemClassRegistry` forwards the requested output family into catalogue ranking.
- `GPTItemGenerator` now explicitly describes Stage 1 as existing-template composition, not new mechanic generation; it passes the family and recipe shape into template discovery.
- `/aicraft debug selftest` includes deterministic compatibility fixtures for brush, armor, tool, Elytra, food, block and adapter routing.

The score is only a selection hint. Server-side validation remains authoritative. This package does not create new item behavior.

## Stage 1 backlog

1. **Template compatibility and composition:** finish exact family-fit ranking for initial and paged catalogue search; add more real fixtures for unusual registered classes and trusted adapters.
2. **Ingredient facts and semantic roles:** complete robust component/capability snapshots, exact recipe fingerprints, and non-ambiguous role assignment across all supported patterns.
3. **Supported property adaptation:** close battery/energy, enchantment, durability, attributes and other state-transfer gaps with provenance and persistence tests.
4. **Visual flexibility:** add structured text-to-pixel generation through our existing pipeline, preserving image generation as an optional route.
5. **Provider flexibility:** separate provider transport/profile setup from planning and output validation; keep remote keys server-side and local providers optional.
6. **Queue and progress UX:** bounded asynchronous queue, concurrency/admission control and safe cancellation, without daily crafting limits.
7. **Install acceptance and parity:** prove the one-JAR player install path and restore/verify original AICraftingTable 2.0.0 functionality.

These are priorities, not claims that the features have already been implemented.

## Explicit non-goals for Stage 1

- No new mechanics or ability generation.
- No AI-authored Java, scripts, dynamic code compilation or code execution.
- No arbitrary merging of executable behavior from multiple unrelated templates.
- No copied BORON source, prompts, resources, UI, tests, or module API wording.
- No mandatory Ubuntu/systemd/Python services, permanent test-server pool, or multiple workstations.
- No daily crafting cap.
- No downloaded executable client modules.
- No post-craft editing system that expands Stage 1 scope.
- No claims of universal mod introspection or universal support for every mod's private capabilities.

## References reviewed

- BORON project overview: https://github.com/boronkabal-collab/AICraftBORON2000
- BORON provider profiles: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/PROVIDERS.md
- BORON settings and usage reporting: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/SETTINGS.md
- BORON server deployment model: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/INSTALL-SERVER.md
- BORON development/test overview: https://github.com/boronkabal-collab/AICraftBORON2000/blob/main/docs/DEVELOPMENT.md
- AI Craft owner requirements: https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/OWNER_PROJECT_MEMORY.md
- AI Craft Stage 1 checklist: https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/STAGE1_START_CHECKLIST.md

---
**Status:** review complete. The initial template-composition implementation package is committed, with CI build and dedicated-server verification pending. No new runtime behavior or Stage 1 completion percentage is claimed by this document.
