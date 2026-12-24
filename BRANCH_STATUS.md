# Branch status — `feat/offline-ai-mod-compat-book`

**Role:** bundled offline AI provider, packaging, broader mod compatibility, and book/recipe hardening.
**Status:** ACTIVE FEATURE BRANCH — stacked PR.
**PR:** [#13](https://github.com/mismotomos/AI-Crafting-Lab/pull/13), open draft, targets `chief/generated-blocks-neoforge`.
**Audited HEAD before this status file:** `69d7603e598119834aeb4cd80ed5a7e442056105`.

## Why this branch exists
It adds an offline AI distribution path and carries mod-compatibility and recipe-shape hardening on top of generated-block support. It is not the canonical memory branch or the primary integration branch.

## Branch-specific task and engineering files
This branch intentionally retains its detailed local work records; they are not duplicates of the global owner memory:
- `AGENT_TASKS.md` — granular implementation checklist with completed and pending evidence.
- `AI_HANDOFF.md` — detailed branch implementation architecture, current behavior and release expectations.
- `PORTING_STATUS.md` — dated progress snapshot and exact historical CI/artifact notes; re-check the current branch HEAD before relying on old percentages or run results.
- `AGENT_PROMPT.md` is owner-locked; do not edit it or its hash guard.
The canonical owner contract in `archive/project-memory` has priority over any older wording in these branch-local files. Keep the local checklist aligned with it.

## Work recorded as done
- Added a bundled Qwen3-4B Q4_K_M model path through a local llama.cpp server and an OpenAI-compatible local chat endpoint.
- Added a Windows x64 one-click package path with CPU fallback when CUDA startup is unavailable.
- Kept text reasoning separate from the local pixel-art renderer; the model is pretrained, not custom fine-tuned for this mod.
- Expanded live registry/recipe context and hardened recipe-shape recognition for mixed materials and arbitrary registered rod/shaft implementations.
- Added/expanded mod compatibility and trusted adapter plumbing, energy/state support, special-book registration/tag flow, verification bootstrapping, and debug diagnostics.
- Recorded the bounded prompt candidate subset separately from the full local registry index in the PR scope.

## Open work / next actions
- Verify packaged client startup, bundled model launch, actual inference in Minecraft, CPU/CUDA fallback, and memory/performance.
- Test on a dedicated server and the owner's actual modpack; confirm licensing, model/runtime redistribution, and package completeness.
- Validate battery/capability state transfer and trusted mod adapters through save/reload, reconnect, stack movement, and multiplayer sync.
- Review PR #13 on its exact current SHA and reconcile it with the canonical restart integration path. Do not merge to main directly.
- Linux/macOS packaging is not produced in the documented PR scope.

## Validation boundary
The PR description reports packaging/CI work but explicitly leaves client startup, dedicated server, real in-game inference, and full target-modpack compatibility pending. No fine-tuning/training claim is made.
## Memory
Canonical owner memory: [restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory).
