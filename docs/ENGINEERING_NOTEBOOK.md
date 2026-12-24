# Engineering Notebook — Coordination Mirror

**Purpose:** shared AI-swarm process rules and a concise index of critical findings.  
**Canonical detailed implementation journal:** [`docs/ENGINEERING_NOTEBOOK.md`](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/restart-2.0.0-from-original/docs/ENGINEERING_NOTEBOOK.md).  
**Implementation branch:** `chief/restart-2.0.0-from-original`; **Coordination branch:** `coordination/ai-chief-charter`.  
**Control Room:** [Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5).

This coordination copy prevents future agents from missing the owner requirement. The implementation branch is the authoritative place for detailed per-bug source evidence and the full append-only history. Mirror new cross-agent rules and a short summary of important findings here.

## Mandatory bug journal

For every meaningful error/discovery, record:
- Unique BUG ID, exact branch and base SHA.
- Exact trigger conditions: action, grid/recipe, ItemStack state, settings, versions/mods, and client/server context. If only statically inferred, label it a static source finding, not a reproduced bug.
- Expected and observed behavior.
- Exact source paths/classes/methods, logs, screenshots or reproducible fixture.
- Confirmed root cause versus hypothesis.
- Minimal additive fix and why original behavior remains intact.
- Regression tests, exact command/results and exact-SHA workflow run IDs.
- Runtime checks not performed, compatibility risks, rollback and next action/owner.

## Mandatory solution/decision journal

For every solution or architecture choice, record a unique DEC ID, the original question/problem, evidence, chosen approach, rejected alternatives and reasons, invariants, affected files/APIs/data, tests, implementation status and remaining uncertainty.

## Journal discipline

- Append, do not erase. Corrections link to the earlier BUG/DEC ID.
- Never invent reproduction conditions, root causes, passing tests or runtime verification.
- Requirements and plans are not implemented features.
- Every implementation change also updates the implementation handoff.
- Post CLAIM before editing and UPDATE/HANDOFF with exact commit SHA and evidence.
- Keep `main` untouched and preserve the original AICraftingTable 2.0.0 behavior.
- Read canonical detailed journal before beginning any work.

## Initial finding index

### BUG-20261224-001 — item texture pipeline forces 16×16
Static source finding at implementation HEAD `711cdd520f78eb73798785e5f3c2e3151d6e7bff`; not yet fixed and not live-runtime reproduced when this entry was created. `GPTImageGenerator` prompt requires exactly 16×16 and `TextureManager.applyTexture` unconditionally runs `SpritePixelizer.fitNativeInventoryIcon`, which allocates a 16×16 canvas even though the recovered sprite pipeline accepts square 16–32 textures. Expected behavior is Visual Architect-selected 16×16 default or justified 24×24/32×32. Next fix: validated resolution + rationale, backward-compatible 16 default, target-size final fitter, provenance and 16/24/32 regression tests. Full evidence/fix plan is in the canonical implementation journal.

### DEC-20261224-001 — owner requires durable context
All meaningful bugs, fixes and design decisions must be recorded so the next AI does not rediscover them or ask the owner to repeat information. The detailed journal and process mirrors are part of project continuity.

**Reminder:** the journal is documentation; it does not claim the adaptive texture feature is already implemented.
