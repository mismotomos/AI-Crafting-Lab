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
- Added coordination-oriented README and prior continuity/reference documents. The duplicated implementation notebook, continuity guide, blueprint, roadmap, and owner-clarification copies are now being removed; their canonical locations are the memory archive and implementation branch.
- Mirrored earlier engineering journal material before the repository was reorganized; the canonical journal is now only on the primary restart branch.

## Open work / next actions
- Keep `AI_COORDINATION_MASTER.txt` focused on agent coordination, ownership, and communication; link to canonical technical specs instead of copying them.
- Use [Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5) for current claims, updates, blockers, and reports.
- Keep only the coordination contract and branch-specific coordination status here. Canonical project memory is [archive/project-memory](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory); technical specs live on [the implementation branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory).
- Check current owners and exact SHAs before allowing any agent to edit a specialist's files.

## Validation boundary
Coordination documentation only. It makes no claim that any production feature is implemented or runtime-tested.
## Memory
Canonical owner memory and engineering journal: [archive/project-memory](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory). The Control Room is [Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5).
 
## Owner-memory consistency update — 2026-12-24

Updated AI_COORDINATION_MASTER.txt at coordination branch commit ffca0480584dbeec94c9e50b99ad5c37f959eedf to require OWNER_PROJECT_MEMORY.md on archive/project-memory as the first read for every new AI session. Added explicit distinctions for RED versus UNKNOWN/YELLOW versus GREEN versus NEUTRAL, same-concept repeat variations, the single craft-time Stage 1 boundary, fresh AICraft outputs and original-mod preservation.

The full owner contract and project-wide engineering history remain centralized in archive/project-memory. This coordination branch keeps only agent roles, ownership and communication protocol. The complete owner audit and project-wide DEC-20261224-003 are linked from the archive engineering notebook. No production Java code was changed or tested by this documentation update.
