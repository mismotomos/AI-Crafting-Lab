# Branch index — AI Crafting Lab

**Purpose:** one directory of every Git branch and the correct place to continue work.
**Last audited:** 2026-12-24.
**Rule:** open the branch's `BRANCH_STATUS.md` before editing. A listed task marked pending is not an implemented feature.

## Active development
| Branch | Purpose | Current tracking |
|---|---|---|
| `chief/restart-2.0.0-from-original` | Main implementation and integration branch; original 2.0.0 restart | [PR #14 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/14) |
| `chief/generated-blocks-neoforge` | Generated blocks, block textures/models, trusted block adapters | [PR #11 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/11) |
| `chief/unowned-runtime-and-release-fixes` | Network, texture storage/sync, provider errors, release/runtime hardening | [PR #10 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/10) |
| `feat/offline-ai-mod-compat-book` | Bundled offline AI, packaging, mod compatibility, special-book hardening | [PR #13 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/13) |
| `feat/idea-mechanic-status-stack-state` | ITEM-01: mechanics, actual ItemStack context, red/unknown statuses, state transfer | [PR #2 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/2) |
| `feat/ai-prompt-policy-isolated` | PROMPT-01 isolated prompt/schema changes | [PR #9 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/9) |

## Coordination
| Branch | Purpose | Current tracking |
|---|---|---|
| `coordination/ai-chief-charter` | Global agent contract, ownership, communication protocol | [PR #3](https://github.com/mismotomos/AI-Crafting-Lab/pull/3) |
| `coordination/agent-task-assignments-2026-12-22` | Historical assignment and reassignment record | [PR #12 — draft](https://github.com/mismotomos/AI-Crafting-Lab/pull/12) |

## Historical / archive candidates
| Branch | Why it remains | Recommended handling |
|---|---|---|
| `chief/mechanics-and-debug-fixes` | Older stack/mechanic/debug fixes | Compare individual fixes with PR #2 and #14; do not merge wholesale |
| `feat/ai-prompt-policy` | Earlier prompt-policy experiment with overlapping files | Superseded for review by isolated PR #9 |
| `feat/registry-mechanic-descriptors` | Early shared implementation snapshot; no independent diff against main in the audit | Keep as reference until owner approves deletion |
| `feat/restore-2.0-generated-blocks` | Early generated-block snapshot from same early commit line | Keep as reference; current block work is PR #11 |
| `feat/stack-aware-mechanics` | First stack-state prototype | Archived; PR #1 closed unmerged and superseded by PR #2 |
| `qwen/core-02-runtime-mechanic-descriptors` | Original CORE-02 assignment and historical code lineage | Assignment superseded; use current generated-block/restart path |

## Protected
- `main` — frozen. Do not modify, merge into, rebase, or clean up without explicit owner approval.
- `archive/project-memory` — this branch; canonical long-term AI memory only.

## Standard workflow
1. Start with this index, then open the chosen branch's `BRANCH_STATUS.md`.
2. Read owner requirements and engineering history here.
3. Post a CLAIM in [Control Room Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5) before shared-file work.
4. Work only in the assigned branch.
5. Append branch-local work to `BRANCH_STATUS.md` and global evidence to the engineering notebook.
6. Never treat a build pass as runtime verification; record exact SHA and what was not tested.
