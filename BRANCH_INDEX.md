# Branch index — AI Crafting Lab

**Purpose:** one directory of every Git branch and the correct place to continue work.
**Last audited:** 2026-12-25. Links below open each branch and its own checklist.
**Rule:** open the branch's `BRANCH_STATUS.md` before editing. A listed task marked pending is not an implemented feature.

## Active development
| Branch | Purpose | Current tracking |
|---|---|---|
| [`chief/restart-2.0.0-from-original`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/restart-2.0.0-from-original/BRANCH_STATUS.md) | Main implementation and integration branch; original 2.0.0 restart | PR #14 — draft |
| [`chief/q01-primary-runtime-acceptance`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/q01-primary-runtime-acceptance) | Validation-only branch based on primary c8e7842; opt-in CREATE/VERIFY harness and CI evidence, no existing production source edits | HEAD 32ef7352; feature CREATE/VERIFY PASS, final primary audit 34/40 remains blocking; Q-09 review pending |
| [`chief/q01-runtime-validation-2026-12-25`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/q01-runtime-validation-2026-12-25) | Owner-authored alternate validation candidate; includes separate source guard script, runtime/full-Minecraft/compatibility workflows and opt-in helper | HEAD 14145c32; no exact-HEAD workflow run evidence verified; preserve read-only until Q-10 comparison |
| [`chief/generated-blocks-neoforge`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/generated-blocks-neoforge) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/generated-blocks-neoforge/BRANCH_STATUS.md) | Generated blocks, block textures/models, trusted block adapters | PR #11 — draft |
| [`chief/unowned-runtime-and-release-fixes`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/unowned-runtime-and-release-fixes) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/unowned-runtime-and-release-fixes/BRANCH_STATUS.md) | Network, texture storage/sync, provider errors, release/runtime hardening | PR #10 — draft |
| [`feat/offline-ai-mod-compat-book`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/offline-ai-mod-compat-book) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/offline-ai-mod-compat-book/BRANCH_STATUS.md) | Bundled offline AI, packaging, mod compatibility, special-book hardening | PR #13 — draft |
| [`feat/idea-mechanic-status-stack-state`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/idea-mechanic-status-stack-state) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/idea-mechanic-status-stack-state/BRANCH_STATUS.md) | ITEM-01: mechanics, actual ItemStack context, red/unknown statuses, state transfer | PR #2 — open, unmerged |
| [`feat/ai-prompt-policy-isolated`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/ai-prompt-policy-isolated) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/ai-prompt-policy-isolated/BRANCH_STATUS.md) | PROMPT-01 isolated prompt/schema changes | PR #9 — draft |

## Coordination
| [`coordination/ai-chief-charter`](https://github.com/mismotomos/AI-Crafting-Lab/tree/coordination/ai-chief-charter) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/coordination/ai-chief-charter/BRANCH_STATUS.md) | Global agent contract, ownership, communication protocol | PR #3 |
| [`coordination/agent-task-assignments-2026-12-22`](https://github.com/mismotomos/AI-Crafting-Lab/tree/coordination/agent-task-assignments-2026-12-22) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/coordination/agent-task-assignments-2026-12-22/BRANCH_STATUS.md) | Historical assignment and reassignment record | PR #12 — draft |

## Historical / archive candidates
| [`chief/mechanics-and-debug-fixes`](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/mechanics-and-debug-fixes) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/mechanics-and-debug-fixes/BRANCH_STATUS.md) | Older stack/mechanic/debug fixes | historical |
| [`feat/ai-prompt-policy`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/ai-prompt-policy) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/ai-prompt-policy/BRANCH_STATUS.md) | Earlier prompt-policy experiment with overlapping files | superseded by isolated PR #9 |
| [`feat/registry-mechanic-descriptors`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/registry-mechanic-descriptors) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/registry-mechanic-descriptors/BRANCH_STATUS.md) | Early shared implementation snapshot | archive candidate |
| [`feat/restore-2.0-generated-blocks`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/restore-2.0-generated-blocks) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/restore-2.0-generated-blocks/BRANCH_STATUS.md) | Early generated-block snapshot from same early commit line | archive candidate |
| [`feat/stack-aware-mechanics`](https://github.com/mismotomos/AI-Crafting-Lab/tree/feat/stack-aware-mechanics) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/stack-aware-mechanics/BRANCH_STATUS.md) | First stack-state prototype | archived; PR #1 closed, superseded by PR #2 |
| [`qwen/core-02-runtime-mechanic-descriptors`](https://github.com/mismotomos/AI-Crafting-Lab/tree/qwen/core-02-runtime-mechanic-descriptors) · [status](https://github.com/mismotomos/AI-Crafting-Lab/blob/qwen/core-02-runtime-mechanic-descriptors/BRANCH_STATUS.md) | Original CORE-02 assignment and historical code lineage | handoff history |

## Protected
- `main` — frozen. Do not modify, merge into, rebase, or clean up without explicit owner approval. It retains an older memory snapshot from the previous sync; it is not the active source of truth.
- `archive/project-memory` — this branch; canonical long-term AI memory only.

## Canonical owner specifications and Stage 1 plan
- [Stage 1 start checklist](STAGE1_START_CHECKLIST.md) — implementation sequence, partial/open status and Stage 1 acceptance gate.

## Canonical AI swarm entry protocol
- [AI_SWARM_ENTRY_PROMPT.md](AI_SWARM_ENTRY_PROMPT.md) — mandatory short prompt for every agent; live policy synchronization and reporting rules.
- [SWARM_TASK_QUEUE.md](SWARM_TASK_QUEUE.md) — Chief-owned rolling queue of non-overlapping tasks; assign the next package after each accepted handoff.

## Canonical owner specifications and audit records
These documents live only in this archive branch:
- [Implementation blueprint](docs/IMPLEMENTATION_BLUEPRINT.md)
- [Stage 1 owner specification](docs/PHASE1_OWNER_SPEC.md)
- [Owner clarification: battery state and Visual Architect](docs/OWNER_CLARIFICATION_2026-12-24.md)
- [Development-stage roadmap](docs/ROADMAP_PHASES.md)
- [Original 2.0.0 binary audit](docs/RESTART_BINARY_AUDIT.md)
- [Class parity inventory](docs/CLASS_PARITY.md)
- [Resource parity inventory](docs/RESOURCE_PARITY.md)

## Standard workflow
1. Start with this index, then open the chosen branch's `BRANCH_STATUS.md`.
2. Read owner requirements and engineering history here.
3. Post a CLAIM in [Control Room Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5) before shared-file work.
4. Work only in the assigned branch.
5. Append branch-local work to `BRANCH_STATUS.md` and global evidence to the engineering notebook.
6. Never treat a build pass as runtime verification; record exact SHA and what was not tested.
