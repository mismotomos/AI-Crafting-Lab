# Branch status — `archive/project-memory`

**Role:** sole canonical long-term AI memory, owner requirements, technical history, engineering journal, branch index and Stage 1 execution plan.
**Status:** ACTIVE — documentation-only archive.
**Code:** none. Do not develop or build the Minecraft mod from this branch.

## Why this branch exists
A single stable starting point for every future ChatGPT/AI session. It prevents project requirements and decisions from being scattered across unrelated code branches. Implementation remains in the feature branches listed in `BRANCH_INDEX.md`.

## Canonical documents
- `OWNER_PROJECT_MEMORY.md` — full owner intent and hard constraints.
- `docs/ENGINEERING_NOTEBOOK.md` — append-only bugs, decisions, evidence and tests.
- `AI_SWARM_RESTART_HANDOFF.md` — implementation history and next safe tasks.
- `AI_SWARM_MASTER_PROMPT.txt` — detailed instructions for the AI swarm.
- `docs/AI_SWARM_CONTINUITY.md` — start protocol and branch ownership.
- `BRANCH_INDEX.md` — complete repository branch map and PR pointers.
- `STAGE1_START_CHECKLIST.md` — implementation work packages, sequence and acceptance gate.
- `docs/IMPLEMENTATION_BLUEPRINT.md`, `docs/PHASE1_OWNER_SPEC.md`, `docs/OWNER_CLARIFICATION_2026-12-24.md`, `docs/ROADMAP_PHASES.md` — owner-approved system requirements.
- `docs/RESTART_BINARY_AUDIT.md`, `docs/CLASS_PARITY.md`, `docs/RESOURCE_PARITY.md` — source/binary audit evidence.

## Done in this archive
- Centralized the full owner memory and canonical engineering journal.
- Centralized the detailed Stage 1 spec, architecture, owner clarification, roadmap and original-JAR parity reports.
- Added a branch index covering every repository branch, including protected `main` and this archive.
- Added per-branch purpose/completed-work/open-task pages and README navigation in all 14 non-main working/coordination branches.
- Removed duplicate copies of the owner memory and canonical project-wide journal from feature/coordination branches.
- Updated PR #14 to point to this canonical archive.

## Maintenance rules
- Append project-wide bugs/decisions to the engineering notebook and handoff here.
- Append branch-specific work/tests to the respective branch's `BRANCH_STATUS.md`.
- Never copy the full owner memory into feature branches.
- Update the branch index when refs/owners/PRs change.
- Keep this branch documentation-only and keep `main` frozen.
- Requirements and plans are not code; a build is not runtime verification.


## 2026-12-25 — universal AI swarm entry prompt
- Added `AI_SWARM_ENTRY_PROMPT.md` as the mandatory short entry prompt for every AI agent.
- It points agents to the canonical owner memory, engineering history, current task ownership and Issue #5; it requires repeated synchronization at work checkpoints and records the exact prompt/memory/branch SHAs.
- Existing detailed technical requirements remain in the canonical documents; this entry prompt does not replace them.
- This is a coordination/documentation change only. It does not change code or Stage 1 completion.
