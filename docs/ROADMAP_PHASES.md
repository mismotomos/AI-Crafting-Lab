# Owner roadmap — staged item development

**Owner-confirmed:** 2026-12-24. This document supersedes earlier statements that the entire project has only Phase 1 and no later stages. Stage 1 must be completed before Stage 2 begins.

## Stage 1 — improve the original AICraftingTable 2.0.0 creation system

Stage 1 is an improvement of the original 2.0.0 crafting experience, not a replacement. Preserve the existing table/menu, idea flow, result selection, item/food/brush/block generation, texture pipeline, recipes, persistence and synchronization wherever they work. Add stronger ingredient understanding, live template discovery, trusted adapters, server validation, actual compatible ingredient-state transfer (including battery charge), an adaptive Visual Architect, craft-example reasoning, and provenance. The result is a new AICraft item/block with its own identity and verified base mechanics, created through the familiar original workflow. 16×16 is the default texture resolution; 24×24 or another justified size is allowed.

Stage 1 must be completed and validated before the project moves to Stage 2.

## Stage 2 — refine and balance the created item

Stage 2 begins only after Stage 1 is complete. It refines/balances an already-created Stage 1 item, tunes its properties and behavior, adds/configures settings needed for Stage 3, and may add new capabilities such as particles and a 3D item model. Those are Stage 2 refinements, not features to force into Stage 1. Preserve item identity, mechanics, state and provenance except for intentional, traceable changes.

The exact balancing dimensions and settings schema are to be designed with the owner during Stage 2. Do not invent balance formulas or assume every item needs particle effects or a 3D model.

## Stage 3 — not yet specified

Stage 2 prepares settings for Stage 3, but the owner has not yet defined Stage 3's responsibilities. Do not invent Stage 3 features or begin implementation until an owner-approved specification exists.

## Analysis quality is separate

**Just** is the weakest/lowest AI analysis profile. Quality profiles are independent of development-stage numbers: Just does not mean Stage 1, and a higher analysis quality does not unlock Stage 2/3 features. Preserve mandatory server-side validation at every quality level. Existing FAST/STANDARD/HIGH/MAXIMUM profiles may remain above Just unless the owner changes the ordering.

## Stage gates

- Stage 1 complete and validated before Stage 2 coding.
- Stage 2 must preserve the Stage 1 item's base identity/state/provenance where practical and add tests for balancing, settings, particles, 3D model registration/rendering, persistence and synchronization.
- Stage 3 stays blocked until specified.
- Requirements are not implementation evidence.

