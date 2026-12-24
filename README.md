# AI Crafting Lab — Project Memory Archive

This branch is the **read-only archive of the project's long-term AI memory**. It contains the owner contract, technical history, agent handoff, and branch map. Do not develop mod code here.

## Start here
1. [Owner project memory](OWNER_PROJECT_MEMORY.md) — the complete product rules and non-negotiable requirements.
2. [Engineering notebook](docs/ENGINEERING_NOTEBOOK.md) — append-only bugs, decisions, evidence, tests, and exact SHAs.
3. [Restart handoff](AI_SWARM_RESTART_HANDOFF.md) — current continuation state and next safe tasks.
4. [Agent master prompt](AI_SWARM_MASTER_PROMPT.txt) — instructions and restrictions for AI agents.
5. [Swarm continuity guide](docs/AI_SWARM_CONTINUITY.md) — how branches, ownership, and handoffs work.
6. [Stage 1 start checklist](STAGE1_START_CHECKLIST.md) — ordered implementation packages, first coding sequence and acceptance gate.
7. [Implementation blueprint](docs/IMPLEMENTATION_BLUEPRINT.md) — how the system is extended without replacing the original mod.
8. [Stage 1 owner specification](docs/PHASE1_OWNER_SPEC.md) — full craft-time design rules.
9. [Owner clarification](docs/OWNER_CLARIFICATION_2026-12-24.md) — batteries, Visual Architect and craft examples.
10. [Stage roadmap](docs/ROADMAP_PHASES.md) — Stage 1/2/3 and Just.
11. [Original JAR audit](docs/RESTART_BINARY_AUDIT.md), [class parity](docs/CLASS_PARITY.md), and [resource parity](docs/RESOURCE_PARITY.md).
12. [Original 2.0.0 parity baseline](AICRAFT_2_0_PARITY_BASELINE.txt) — detailed original-vs-port inventory.
13. [Agent assignments and coordination](https://github.com/mismotomos/AI-Crafting-Lab/blob/coordination/ai-chief-charter/AI_COORDINATION_MASTER.txt) and [live Control Room](https://github.com/mismotomos/AI-Crafting-Lab/issues/5).
11. [Branch index](BRANCH_INDEX.md) — what every branch is for and where to work.

## Where actual work happens
- **Implementation and integration:** [`chief/restart-2.0.0-from-original`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original), PR #14 (draft).
- **Generated blocks:** [`chief/generated-blocks-neoforge`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/generated-blocks-neoforge), PR #11.
- **Offline AI / mod compatibility:** [`feat/offline-ai-mod-compat-book`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/offline-ai-mod-compat-book), PR #13.
- Other branches have their own `BRANCH_STATUS.md`; always check it before editing.

## Memory update rule
For each meaningful change: update the changed branch's `BRANCH_STATUS.md`, append a full evidence-backed entry to [the engineering notebook](docs/ENGINEERING_NOTEBOOK.md), and update [the restart handoff](AI_SWARM_RESTART_HANDOFF.md). Do not duplicate the owner memory into feature branches. Keep `main` frozen.

## Archive boundary
This branch is documentation-only. Its tree is intentionally limited to the project-memory files. The source-code branches and their commit histories remain separate.
