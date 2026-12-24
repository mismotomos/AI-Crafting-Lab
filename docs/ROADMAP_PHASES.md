# Owner roadmap — staged item development

**Owner-confirmed:** 2026-12-24. This document supersedes earlier statements that the entire project has only Phase 1 and no later stages. It does not change the order of work: Stage 1 must be completed before Stage 2 begins.

## Stage 1 — improve the original AICraftingTable 2.0.0 creation system

Stage 1 is an upgrade of the original 2.0.0 crafting experience, not a replacement system. Preserve the existing table/menu, idea flow, result selection, item/food/brush/block generation, texture pipeline, recipes, persistence, synchronization and other working behavior. Add better understanding, validation, state transfer and visual design through focused extensions. The player still crafts through the familiar original flow, but the result is a more capable new AICraft item/block. This stage establishes the item's identity and foundational implementation:
- interpret the request and all nine ingredient slots;
- discover and select compatible implementation templates/adapters;
- create a new AICraft output with its own stable ID;
- implement and verify its requested base mechanics;
- preserve compatible real ingredient state (including an actual battery's stored charge/capacity, durability, enchantments, attributes and data);
- create its base visual identity using the strict Visual Architect (16×16 default; 24×24 or another justified size is allowed);
- use relevant crafting examples to create a harmonious material-aware design;
- persist recipe, state-transfer, mechanics, texture and provenance.

Stage 1 is the foundation that must be completed and validated before the project moves to Stage 2. Stage 1 should not prematurely absorb Stage 2's refinement features.

## Stage 2 — refine and balance the created item

Stage 2 begins only after Stage 1 is complete. It works on an already-created AICraft item and refines it rather than repeating the initial craft-time creation process.

Owner-confirmed Stage 2 responsibilities:
- balance and tune the item's properties/mechanics so the result is appropriate and coherent;
- refine the item's existing behavior and settings;
- add/configure the settings that will be needed for Stage 3;
- introduce additional item presentation/behavior possibilities, including particles and a 3D item model where appropriate.

Particles and 3D models are examples of new refinement capabilities that belong to Stage 2, not required baseline features of Stage 1. Stage 2 must preserve the identity, base mechanics and state established in Stage 1 unless a documented, intentional refinement changes them. Any change must keep provenance and be testable/reversible.

The exact balancing dimensions, settings schema, and feature gates are to be designed during Stage 2 with the owner; do not invent a numeric balance formula or assume every item needs particles/3D.

## Stage 3 — future stage, configuration prepared during Stage 2

The owner has stated that Stage 2 prepares settings for Stage 3, but has not yet defined Stage 3's actual responsibilities. Do not invent its mechanics, features, progression, or UI. Keep Stage 3 as a planned future stage whose specification must be supplied/approved before implementation begins.

## Quality profile is separate from development stages

The quality profile controls how deeply the AI analyses a task; it is not the item's development stage and must never cause later-stage features to appear early.

- **Just** is the weakest/lowest analysis setting.
- Existing higher analysis profiles may remain above it (FAST, STANDARD, HIGH, MAXIMUM) unless the owner changes that ordering.
- Even Just must keep mandatory server-side schema, output-identity, mechanic, and state validation. Lower quality may reduce reasoning depth/search/retries, not safety or correctness checks.

## Stage gates and honest status

1. Finish and validate Stage 1 before opening Stage 2 implementation work.
2. Stage 2 changes must operate on an existing Stage 1 item and preserve its stable ID/provenance where practical.
3. Stage 2 must add tests for balancing, settings, particles, 3D rendering/model registration, persistence and client/server synchronization as those features are implemented.
4. Stage 3 remains blocked until its requirements are defined.
5. Requirements are not implementation evidence. Do not claim any stage or feature complete without code, tests, and runtime verification appropriate to that feature.

