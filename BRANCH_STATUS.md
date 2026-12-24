# Branch status — `feat/ai-prompt-policy-isolated`

**Role:** isolated PROMPT-01 implementation for structured AI prompts and result validation.
**Status:** ACTIVE REVIEW CANDIDATE — stacked PR.
**PR:** [#9](https://github.com/mismotomos/AI-Crafting-Lab/pull/9), open draft, targets `feat/idea-mechanic-status-stack-state`.
**Audited HEAD before this status file:** `6f647387a199b0287ed833c50135ef0f622cb1a0`.

## Why this branch exists
It isolates prompt-policy files from the broader ITEM-01 work so reviewers can inspect the prompt changes separately and preserve clear ownership boundaries.

## Work recorded as done
- Stabilized system-level policy and treated recipe names, components, and CustomData/NBT as untrusted input.
- Restricted model selections to exact registered identities or supported factories and validates required structured fields.
- Required mechanics to be provided by the same selected implementation; model text cannot verify mechanics.
- Added live recipe stack shape handling for mixed-material pickaxe prompts.
- Added bounded retries for invalid structured idea JSON and invalid item/registry selection.
- Consolidated idea-name/translation response validation and handled the special enchanted-book modifier prompt conservatively.
- Kept prompt/image responsibilities separate; visual output is not mechanic proof.

## Open work / next actions
- Rebase/retarget only after its ITEM-01 base is integrated; verify the final PR diff remains limited to prompt-owned files.
- Consume the finalized CORE-02 descriptor/evidence contract when available; do not invent schema.
- Obtain the real turquoise special-book registry ID from the target modpack before enabling any ID-specific behavior.
- Run exact-HEAD CI and then real Minecraft client/server inference and recipe tests.
- Keep PR #9 draft until dependencies and review gates are closed.

## Validation boundary
PR #9 explicitly records descriptor and runtime dependencies plus client/server tests as pending at the time of its latest scope description. Do not equate prompt schema validation with mechanic verification.
## Memory
Canonical owner memory and engineering notebook: [archive/project-memory](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory).
