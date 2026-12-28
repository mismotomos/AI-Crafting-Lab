# Branch status — `chief/original-clean-room-rewrite`

**Role:** clean-room rewrite stream for an independently authored AICraft implementation.  
**Status:** ACTIVE — foundation/provenance phase.  
**Base snapshot:** preservation branch commit `f0626080995e333f6e19bccc7a090ed568406268`.  
**Current code:** first independent composition-domain core added; exact-head CI pending.  
**Stage 1 percentage:** unchanged. This branch is not yet a complete runtime or a completed Stage 1.

## Purpose

This branch is the long-term destination for a genuinely original mod implementation. It must not be presented as original while it still contains inherited AICraftingTable/NeoForge implementation code or assets.

The previous implementation branch remains the preservation and behavioral-reference stream. Transfer requirements and black-box acceptance cases here, not old implementation code.

## Mandatory originality rules

- Do not copy BORON source, prompts, tests, resources, UI, configuration, API/module text, or implementations. Use only general engineering concepts.
- Do not copy, decompile, reconstruct, lightly adapt, or rename inherited AICraftingTable implementation code.
- Use the original 2.0.0 JAR only as a black-box behavioral reference: observable inputs, outputs, UI, persistence and networking become acceptance requirements.
- New first-party implementation belongs under `com.mismotomos.aicraft`.
- Use Minecraft/NeoForge public APIs and documented third-party integration contracts.
- Keep upstream/license notices for inherited material until it has been replaced and removed from source and packaged outputs. Never claim inherited files as original.
- Stage 1 combines one existing behavior template with supported ingredient properties. It does not invent mechanics, generate Java, compile scripts or run AI-authored code.
- Keep the normal installation to one mod JAR; no mandatory external AI services or server infrastructure.

## Work completed on this branch

1. Added `docs/CLEAN_ROOM_ORIGINAL_REWRITE.md` defining the originality boundary, intended architecture, rewrite stages, acceptance gates and the first implementation queue. Commit: `44f28ea5b64d2c54c6cc7497c7211bc29be0bc84`.
2. Added an independently authored Java-domain `TemplateCompositionEngine` under `com.mismotomos.aicraft.composition`. It evaluates one candidate at a time, requires one compatible fresh-output route, separates VERIFIED/MISSING/UNKNOWN, treats ingredient roles as preferences rather than proof, and forbids cross-template mechanic fusion. Commit: `6e623a91daf275103d57ab9b5b586d3002426b52`.
3. Wired deterministic tests for real brush selection, rejecting family mismatch, split mechanics across different templates, UNKNOWN evidence, non-placeable block templates and deterministic tie-breaking into `verifyModLogic`. Commit: `3fd5bb656276695952ce48fdf70e7516d5d19509`.
4. Enabled the build workflow for this branch and ensured its uploaded mod artifact does not include the legacy reference JAR. Commit: `36c3e803bdc4458d8cda144d096e95f6e4ee0f0d`.
5. Recorded the implementation package in the clean-room plan. Commit: `bf5844611dc05722e0e5bd442c3a4a5134549d19`.

## Current verification

- Clean-room domain core source: committed.
- Deterministic verification: wired into the existing verification entry point.
- Exact-head GitHub Actions build for current HEAD: pending; do not mark PASS until completed.
- Minecraft client/server runtime: not yet performed for this branch.
- Full clean-room source/resource audit: not yet complete.
- Legacy AICraftingTable and NeoForge-port source/assets are still present in the starting snapshot and have not yet been replaced.
- Original 2.0.0 behavioral parity: not yet complete.

## Next implementation queue

1. Finish a source/resource/license provenance inventory and identify every inherited component to replace.
2. Build an independently authored runtime bootstrap in the new namespace.
3. Reimplement the crafting table, menu, 3-choice UI, result slot, recipe placement, remainder and consumption flow.
4. Implement independent live recipe-stack snapshots, semantic ingredient roles and versioned recipe fingerprints.
5. Bridge the clean-room composition engine to the live ITEM/BLOCK registry using new adapter contracts.
6. Implement fresh output adapters, transfer ledger, persistence, synchronization and visual generation.
7. Rebuild and compare every required observable behavior with the original 2.0.0 baseline.
8. Remove inherited implementation/assets only after replacements pass their behavior and runtime gates.

## Acceptance rule

Do not call the mod fully original or close the rewrite until inherited implementation/assets are replaced, attribution/licensing scope is correctly resolved, the packaged JAR contains the intended new code/resources, and full client/server/parity acceptance passes. Documentation and successful compilation alone are insufficient.
