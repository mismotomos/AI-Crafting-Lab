# Branch status — `coordination/ai-chief-charter`

**Role:** shared AI-agent coordination contract, ownership boundaries, handoff protocol, and Control Room conventions.
**Status:** COORDINATION BRANCH — active as a process reference; not a code branch.
**PR:** [#3](https://github.com/mismotomos/AI-Crafting-Lab/pull/3), open, targets `main`.
**Audited HEAD before this status file:** `f87c217ccfed8326b7c4ef9ff2f3c35540d886e2`.

## Why this branch exists
It is the control-plane branch for coordinating parallel work. Its one primary artifact is `AI_COORDINATION_MASTER.txt`. It must not become a second copy of owner memory, engineering history, or implementation source.

## Work recorded as done
- Added `AI_COORDINATION_MASTER.txt` with owner-priority rules, agent role boundaries, evidence requirements, and coordination expectations.
- Recorded the Stage 1 / Stage 2 / Stage 3 distinction and the Just quality-profile rule.
- Added the shared CLAIM / UPDATE / HANDOFF / BLOCKER / REPORT process and Control Room usage.
- Added coordination-oriented README and prior continuity/reference documents.
- Mirrored earlier engineering journal material before the repository was reorganized; the canonical journal is now only on the primary restart branch.

## Open work / next actions
- Keep `AI_COORDINATION_MASTER.txt` focused on agent coordination, ownership, and communication; link to canonical technical specs instead of copying them.
- Use [Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5) for current claims, updates, blockers, and reports.
- Remove duplicated owner-memory / implementation-notebook copies from this branch as part of this cleanup; keep only the coordination contract and this branch's status page as branch-specific material.
- Check current owners and exact SHAs before allowing any agent to edit a specialist's files.

## Validation boundary
Coordination documentation only. It makes no claim that any production feature is implemented or runtime-tested.
## Memory
Canonical owner memory: [restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original). The Control Room is [Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5).
