# Branch status — `chief/restart-2.0.0-from-original`

**Role:** primary implementation and integration branch; shared long-term memory is stored separately.
**Status:** ACTIVE — primary workstream.
**PR:** [#14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14), open draft, targets `main`.
**Historical audit HEAD:** `2ace19428e5495a1e892a4df52d2d68f59a7ed62`. **This status page was later updated with documentation-only organization commits; read the current branch HEAD for code state.**

## Why this branch exists
This is the clean restart based on the original AICraftingTable 2.0.0 product foundation. Implementation source and code integration live here. Project-wide owner intent, detailed technical specifications, append-only engineering journal, and AI handoff live only in `archive/project-memory`. Start new AI sessions in the archive index, then open this branch for code work.

## Branch navigation and compatibility files
- The full AI master prompt and project-wide memory are centralized in `archive/project-memory`. The legacy root `AI_SWARM_MASTER_PROMPT.txt` in this branch is a short redirect, not a second prompt.
- `AICRAFT_2_0_PARITY_BASELINE.txt` is retained here as the original technical baseline path for compatibility with the PR base; the canonical archive also holds its reference copy.

## Work recorded as done
- Established the clean restart/integration line and retained the original 2.0.0 JAR as the behavioral reference; its SHA-256 is recorded in `OWNER_PROJECT_MEMORY.md`.
- Authored the implementation blueprint, staged roadmap, Stage 1 owner specification, owner clarification, binary audit, and class/resource parity reports; their canonical copies are centralized in `archive/project-memory`.
- Established the append-only engineering notebook and restart handoff; both are now centralized in `archive/project-memory`.
- Recorded `BUG-20261224-001`: source-confirmed 16×16 final texture fitter and 16×16 image prompt block adaptive item dimensions. It is a static source finding, not a live runtime reproduction and not yet a fix.
- Clarified that Stage 1 improves the original mod, Stage 2 starts only after Stage 1 acceptance, Stage 3 remains undefined, and Just is the lowest analysis-quality setting.
- Integrated the active restart implementation baseline; this branch includes generated-block foundations and descriptor/runtime work, but the original binary parity audit and release gates are not complete.

## Open work / next actions
- Implement adaptive item texture resolution surgically (16×16 default; preserve a justified 24×24/other supported selection end-to-end).
- Continue the original 2.0.0 parity audit and fix only evidence-backed gaps.
- Complete fresh AICraft output identity, trusted mechanics, actual ItemStack state transfer, provenance, and persistence/sync acceptance gates.
- Run exact-HEAD CI and then live client, dedicated-server, multiplayer, save/reload, and modpack checks. Do not mark runtime items complete without logs.
- Keep PR #14 draft until all owner release gates pass.

## Validation boundary
Documentation and source inspection are recorded; they do not prove full parity or runtime behavior. The adaptive texture root cause is confirmed by source, but the fix and live rendering/sync are NOT TESTED.

## Memory rule
The canonical AI memory and full engineering journal live only in [archive/project-memory](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory). This branch keeps source code and a branch-specific work checklist; the canonical implementation specifications are in the archive. Append branch-local work here and project-wide evidence to the archive.
