# AI Swarm Continuity Guide — AI Crafting Lab

**Owner:** mismotomos  
**Updated:** 2026-12-24  
**Primary implementation branch:** `chief/restart-2.0.0-from-original`  
**Implementation PR:** [#14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14) — draft  
**Coordination contract branch:** `coordination/ai-chief-charter`  
**Control Room / message bus:** [GitHub Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5)

This file is the handoff so another AI agent can resume the project without guessing, re-asking settled design questions, or rebuilding completed work.

## 1. Read in this order

1. **OWNER_PROJECT_MEMORY.md on archive/project-memory — mandatory first read.** This is the one canonical owner contract. Read it before relying on old chat summaries, embedded historical prompts, or branch-local notes.
2. **AI_SWARM_ENTRY_PROMPT.md on archive/project-memory — mandatory second read.** Apply its live synchronization checkpoints, authority order, branch ownership and evidence/reporting protocol. Record its exact SHA; re-read it and the owner memory whenever the archive HEAD changes or a new owner/Chief instruction appears.
3. Latest direct owner instructions in the current conversation, then the newest owner/Chief updates in Control Room Issue #5. Newer explicit owner instructions supersede older documentation.
4. BRANCH_INDEX.md and the active task branch's current root BRANCH_STATUS.md. Refresh the live branch HEAD, PR and current ownership; do not rely on embedded historical SHAs.
5. docs/ENGINEERING_NOTEBOOK.md — append-only project-wide bug/decision evidence.
6. AI_SWARM_RESTART_HANDOFF.md — current implementation history, verified changes and unresolved gaps.
7. STAGE1_START_CHECKLIST.md — implementation sequence and Stage 1 acceptance gate.
8. docs/ROADMAP_PHASES.md, docs/PHASE1_OWNER_SPEC.md and docs/OWNER_CLARIFICATION_2026-12-24.md — stage boundaries and binding craft-time requirements.
9. docs/IMPLEMENTATION_BLUEPRINT.md — intended technical architecture and gates.
10. docs/RESTART_BINARY_AUDIT.md, docs/CLASS_PARITY.md and docs/RESOURCE_PARITY.md — measured original 2.0.0 reference and parity limits.
11. AI_SWARM_MASTER_PROMPT.txt and AI_COORDINATION_MASTER.txt on coordination/ai-chief-charter — agent roles, ownership, security and message protocol.

The full owner memory and project-wide engineering notebook/handoff are canonical only on archive/project-memory. Working branches keep their own BRANCH_STATUS.md and task-specific work records; they must link to the archive instead of relying on stale duplicate copies. coordination/ai-chief-charter holds coordination rules, not a second owner memory. main contains an obsolete historical snapshot and remains protected.

## 2. Canonical project facts

- The original supplied AICraftingTable 2.0.0 JAR is the foundation and immutable behavioral reference. Do not modify the reference binary.
- The editable source baseline is not an exact source reconstruction of the 2.0.0 JAR; parity must be proved, not assumed.
- Stage 1 is an **improvement of the original 2.0.0 crafting system**, not a replacement system.
- Keep the original table/menu/recipe/idea/result/texture/output/persistence/network flow wherever it works. Extend it surgically.
- Stage 1 creates a new AICraft result and establishes its base mechanics/state/visual identity.
- Stage 2 begins only after Stage 1 is complete; it refines/balances the existing item, configures future Stage 3 settings, and may add particles and a 3D model.
- Stage 3 is undefined until the owner specifies it.
- `Just` is the weakest AI analysis setting. Quality settings are independent of development-stage numbers.
- A charged battery ingredient must produce a new AICraft result that starts with compatible transferred charge/capacity semantics.
- The Visual Architect picks composition and final dimensions. 16×16 is default; justified 24×24 or another resolution is permitted.
- Craft examples connect exact ingredients/slots/materials/recipe to the final visual. Gold + gold + rails is the owner's example for learning harmonious metallic and rail-like visual motifs, not copying sprites.
- Existing vanilla/mod items/blocks are templates and evidence only. Ordinary crafting creates a new AICraft identity using a trusted compiled adapter.
- Never invent the AICraft-AI service URL, endpoint, model, authentication, or training system. Preserve the original provider path as an interim fallback where available.
- Never claim million-example training, completed Stage 1/2/3, full original parity, or in-game support without actual evidence.

## 3. Branch policy

### Primary implementation branch
`chief/restart-2.0.0-from-original`
- The work branch for the clean restart from `main`.
- Integration PR #14 targets `main` and must remain draft until release gates pass.
- All implementation commits and the current restart handoff belong here.
- Keep `main` untouched.

### Coordination branch
`coordination/ai-chief-charter`
- Holds the shared agent contract, role assignments, Control Room protocol, roadmap references, and cross-agent requirements.
- Update this branch when a new owner directive changes the global agent instructions.

### Historical/other branches
- Branches from earlier experiments and PRs (#2, #11, #13 and others) are read-only references unless the owner explicitly reassigns them.
- Do not force-push, retarget, overwrite, merge, or rewrite another agent's branch without approval.
- Never assume that a branch is safe to modify because it appears inactive; check its current owner/PR/task first.

## 4. Mandatory start protocol

Before editing:
1. Read the [project memory archive](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory) and this task's `BRANCH_STATUS.md`.
2. Fetch the latest branch HEAD and ensure the working branch is the one assigned.
3. Read the required docs above and the latest Issue #5 messages.
4. Inspect the current code and tests for the exact task. Do not rely only on an older chat summary.
5. Check PRs/branch ownership and avoid editing files another agent owns.
6. Publish a `[CLAIM]` message in Issue #5 with agent ID, role, branch, exact HEAD SHA, files owned, objective, and test plan.
7. Wait for coordination only when another agent owns the same files or the task conflicts. Do not start overlapping writes.

If GitHub access or the message bus is unavailable, state that explicitly and provide a ready-to-post message. Never claim that a message was posted when it was not.

## 5. Message protocol for the AI swarm

Use the GitHub Control Room Issue #5 as the shared message bus. Do not claim direct communication with other AI chats unless an actual connector/channel provides it.

### [CLAIM]
```text
[CLAIM] agent-id=<id> role=<role>
branch=<branch> HEAD=<exact SHA>
scope=<single task>
files=<owned paths>
preserve=<original behavior that must remain>
plan=<implementation steps>
tests=<specific tests>
```

### [UPDATE]
```text
[UPDATE] agent-id=<id> branch=<branch> commit=<exact SHA>
changed=<files and reason>
preserved=<original behavior retained>
tests=<exact commands and PASS/FAIL/NOT TESTED>
CI=<workflow run ID and exact head SHA, or PENDING>
risks=<remaining gaps>
```

### [HANDOFF]
```text
[HANDOFF] from=<agent> to=<agent/Chief>
branch=<branch> HEAD=<exact SHA>
complete=<what is actually done>
not_done=<remaining work>
files=<changed paths>
tests=<evidence>
next=<exact next actions>
risks=<known limitations>
```

### [BLOCKER]
```text
[BLOCKER] agent-id=<id> branch=<branch> HEAD=<exact SHA>
problem=<specific blocker>
evidence=<logs/code/API/source>
impact=<what is blocked>
decision_needed=<owner/Chief question>
safe_partial=<what can continue without guessing>
```

### [REPORT]
```text
[REPORT] agent-id=<id> role=<role>
branch=<branch> HEAD=<exact SHA>
summary=<measurable result>
changed=<files and commit SHAs>
tests=<PASS/FAIL/NOT TESTED with commands>
CI=<run IDs and conclusions for exact SHA>
runtime=<client/server/modpack tests or NOT TESTED>
gaps=<remaining limitations>
next=<recommended next task>
```

## 6. Commit, test and documentation rules

Every meaningful implementation commit must record:
- exact problem and evidence;
- why a change is needed in the original flow;
- the smallest safe change considered;
- changed files and behavior;
- original behavior preserved;
- tests run and their exact result;
- CI run ID tied to the exact commit SHA;
- runtime tests not performed;
- remaining gaps and rollback/compatibility notes.

Update `AI_SWARM_RESTART_HANDOFF.md` in the same implementation workstream. Update the roadmap/spec only when owner requirements change or a deliberate technical decision is approved.

Do not say "done" because code was written or a build passed. Distinguish:
- compilation;
- unit/fixture tests;
- GameTests;
- client startup and GUI flow;
- dedicated server;
- save/reload and reconnect;
- multiplayer/client-server sync;
- third-party mod capability interoperability;
- original binary parity.

Use PASS / FAIL / NOT TESTED and include exact SHA. A CI pass on an earlier commit does not verify a newer head.

## 7. Technical preservation and safety rules

- Prefer additive adapters, validators, schema fields, bridges, and wrappers.
- Do not rewrite the original mod's entire system without a demonstrated blocker, parity plan, migration, tests, and rollback.
- Preserve existing original APIs, saved data, packet behavior, texture IDs, item/block identity and user workflow wherever possible.
- Do not return external template ItemStacks as ordinary generated outputs.
- Do not execute AI-generated code/bytecode or dynamically load untrusted implementation classes.
- The server is authoritative for mechanics, state transfer and output identity.
- Do not expose API keys, auth headers, secrets, or private player information in prompts, logs, provenance or comments.
- Do not force valid adaptive texture dimensions to 16×16.
- Keep Stage 2 work out of Stage 1 until Stage 1 sign-off. Keep Stage 3 undefined until specified.

## 8. Current next-task order

1. Verify and finish original 2.0.0 parity restoration/audit.
2. Prove the preserved original crafting workflow on the current source.
3. Complete Stage 1 slot snapshots and complete paginated registry catalogue.
4. Complete safe output adapters and new AICraft identity for required item families.
5. Complete and test actual state transfer, especially charged battery -> charged new AICraft output.
6. Implement Visual Architect adaptive dimensions and craft-example retrieval/data contracts.
7. Prove persistence/network/client rendering and pass Stage 1 acceptance.
8. Only after owner sign-off, begin Stage 2 balancing/settings/particles/3D item-model work.
9. Do not invent Stage 3.

This handoff is a memory/coordination artifact, not proof that the listed engineering work is complete.


## 9. Mandatory engineering notebook — owner requirement (2026-12-24)

Read [`docs/ENGINEERING_NOTEBOOK.md`](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/ENGINEERING_NOTEBOOK.md) before taking code ownership. This is a hard handoff requirement, not optional documentation.

Every meaningful bug/discovery must be recorded with a unique BUG ID, exact branch/base SHA, exact trigger conditions, expected versus observed behavior, evidence (file/method/log), confirmed root cause versus hypothesis, minimal fix, regression tests, exact CI SHA/run IDs, runtime NOT TESTED status, compatibility/rollback and next owner/action.

Every meaningful solution/architecture choice must be recorded with a unique DEC ID: original problem, evidence, chosen approach, rejected alternatives and reasons, preserved invariants, affected files/interfaces, tests, implementation status and unresolved risks.

Append corrections; do not erase history. Never invent reproduction conditions, root causes, passing tests or runtime verification. Requirements and proposed solutions are not completed functionality. Update `AI_SWARM_RESTART_HANDOFF.md` on `archive/project-memory` and the touched branch's `BRANCH_STATUS.md`. Mirror process-wide rules in `coordination/ai-chief-charter` and Control Room Issue #5. The owner explicitly wants the next AI to understand exactly what happened and why directly from the branches.


## 10. Package K — field-level transfer ledger (2026-12-25)

Latest implementation/test commit at handoff: `b4f4f1bdefedd046ef9db8cb774238e6524b4483` on `chief/restart-2.0.0-from-original`. Read `DEC-20261225-004` in the engineering notebook before modifying this area.

- New `aicraft.transferOutcomes` records APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN, exact source slot and registry ID, source/output summaries, reason and adapter ID. Maximum 128 records; truncation explicit.
- `/aicraft debug provenance` displays the ledger.
- Ambiguous multiple stateful inputs must remain UNKNOWN; never choose first stack.
- Energy capacity setup and actual ingredient charge are separate. Template probe does not imply transferred charge.
- Provenance-only CustomData/attributes must not be marked APPLIED.
- Exact-head Build runs 51758240963 (push) and 51758249318 (PR) were in progress when written; refresh both.
- Source-contract checks are not gameplay validation. Battery/enchantment/durability runtime, persistence, sync, reconnect, multiplayer and modpack tests remain NOT TESTED.
- Keep Stage 1 open, PR #14 draft, main untouched.

## 11. Package L — catalogue-aware AI planning and BrushItem chain (2026-12-25)

See DEC-20261225-005 in the engineering notebook. Implementation status commit: `2212c25f057f70c941c681af94ee241434731382`. Exact-head push Build run 51761745115 was queued at handoff.

- AI can request up to three extra 20-entry pages from complete loaded registered ITEM/BLOCK catalogue; bounded offsets 0/20/40, repeated pages rejected, exact IDs only.
- Russian item terms expand to staff/rod/wand/brush/pickaxe/shovel class vocabulary.
- Each prompt slot contains exact index, position, stack snapshot, semantic role and role source.
- Native DiggerItem selection requires matching pattern/subtype; unadapted specialized classes remain non-green.
- Turquoise special-book intent requires exact registry registration plus an existing AICraft target recipe; no colour/name-only verification.
- Real archaeology Brush recipe recognizes bristle/core/handle slots. AI receives roles; BrushItem candidates rank higher; output is a fresh MainBrushItem and its actual BrushItem behavior is checked.
- Debug `adapters` separates evidence adapters from output factories.
- Source tests and server debug fixtures added. Exact-head Build pending; old pre-Package L Build PASS is not evidence for new changes.
- Runtime Minecraft selftests/brush interaction, persistence, sync, multiplayer, modded staff adapters, millions-example training, variations and full parity remain open. Stage 1 is NOT complete. PR #14 draft; main untouched.

## 12. Package M — trusted AICraft output identity and custom adapter bridge (2026-12-25)

See DEC-20261225-006 and `docs/TRUSTED_ITEM_ADAPTERS.md`. Implementation status commit: `fd68a83af24664520970de430eacf60fd959f6cf`.

- AI explicitly selects the exact registered `output_adapter_id` for a template whenever matching adapters are listed; no silent default.
- A trusted output factory must return a fresh Item implementing `AICraftGeneratedOutput`. A newly allocated ordinary Item is rejected.
- Common generation clears stale nested AICraft metadata for trusted output prototypes, then initializes new generated ID/name, template and recipe/transfer provenance before calling `initializeAICraftOutput`.
- MainItem/Brush/Armor share red name status for required but unverified mechanics.
- TrustedItemMechanicAdapter can inspect the exact final output independently of source template assessment; conflicts VERIFIED/MISSING -> UNKNOWN.
- Late item/block inspector registration refreshes the runtime catalogue snapshot.
- Server selftest goes through `GeneratedItem.makeItem`, checks fresh output ID/name and brushing mechanic, and rejects unmarked Item / unknown adapter.
- Exact-head push Build 51766087108 and PR Build 51766092873 pending at time of record. Runtime Minecraft not tested.
- Real modded staff/wand integrations, large craft example data/training, repeated-item variations, energy/enchantment save sync, multiplayer and full original 2.0.0 parity remain open. Stage 1 NOT COMPLETE; PR #14 draft; main untouched.


## Full owner-list audit — 2026-12-25

See docs/ENGINEERING_NOTEBOOK.md, section FULL OWNER REQUIREMENTS AUDIT — STAGE 1 for the full table of DONE/PARTIAL/NOT IMPLEMENTED/NOT TESTED requirements and exact CI evidence.

Overall owner-list estimate corrected to ~50%. Package M exact head (PR #14 head 079cbcb486dc53e52233e78f7785f685fb0be62c) now has Push 51766864913 PASS and PR 51766869078 PASS after fixing stale Brush test. Runtime Minecraft acceptance remains NOT TESTED.

Standing rule: each code audit is paired with checklist execution. Identify next safe gap, implement it, add tests, and record every meaningful idea/change/fix in BRANCH_STATUS, archive and Issue #5. Stage 1 only. PR #14 Draft. main untouched.


## Package N — staff/wand recipe recognition + owner test checkpoint (2026-12-25)

- Exact-head CI: Push 51768360283 PASS / PR 51768367645 PASS on `1e029f5432d2318853328e085ffe468fa7da3fc8`.
- Staff pattern: 0 focus, 4/8 shaft; wand: 1 focus, 4 handle. Strict focus gate rejects ordinary planks/tools/food/sticks. Semantic roles reach AI.
- Exact generated output requires `staff use` / `wand casting` trusted mechanic evidence. Without adapters the result remains UNKNOWN/RED.
- Runtime fixture added to debug selftest and VerificationSuite. Focus C-token match result bug fixed in ItemStack + string paths.
- Package N owner test build artifact 17840889824; mod JAR SHA-256 `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`; artifact ZIP SHA-256 `ca1582125f92cbe6c330757d9690ce526c433463e304da8df6c83b2b46190680`; original JAR checksum verified.
- Overall owner list ~51%; actual in-game selftest/brush/staff/wand remains for owner to test in backup world. This is not final Stage 1.


Package N exact latest branch head `a3e353b23d88c441752201c5242695b0104323b3`: Push 51768698071 PASS; PR 51768703824 PASS. Refreshed CI artifact 17841028404. Mod JAR SHA `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`; ZIP SHA `7160c813f09d697c55a018f9ec331ef4ecc9ae2a8cf2403fce96f201f35b016b`.


## Package O — BlockItem and legacy selection errors (2026-12-25)

- Never allow a `BlockItem` wrapper in ITEM candidates; resolve the exact registered `Block` through the BLOCK catalogue. The source fix now applies the restriction in `isAllowedItemImplementation`, which feeds both initial and paginated ITEM lists.
- Preserve the original 2.0.0 legacy provider path: when the newer implementation ID is absent, resolve known legacy aliases or safe `standard` / `food` fallback from `item_class` and `is_edible`. Do not turn an arbitrary old class label into an explicit ID. Explicit unknown IDs still fail.
- AI correction retries include the exact server validation cause. Runtime fixtures and VerificationSuite assertions are wired.
- Code fix commits: `c59bbb1e4a6795bae980ff27468e20da8387fd0b`, `8d8727064b0da748a37e0e3ca30c44cb9ebacc07`, `2c19233219c03d4a92e1a1c1f1667d825772346d`, `52dbe5c9be49de53ce28b5a5cade98750235afbc`. Exact-head Push/PR runs 51770015594 / 51770020534 were pending at handoff head `8832f2a3ae257ee3d3f679f9bf8f79f6f676546c`; re-check. Owner runtime retest remains outstanding. Stage 1 remains incomplete; PR #14 Draft; main untouched.


## Package O final verification state

- Final code head `1aea68f543d23d6b8d76686ed4959177b31debe2`: exact Push Build 51770387174 PASS and PR Build 51770393168 PASS.
- `verifyModLogic` explicitly passes BlockItem catalogue separation + legacy fallback and reports all focused regression checks passed.
- The first compile attempt failed only due to missing `MainItem` import in `AICraftDebugCommand`; added in `e8a244bfcb5208122bcaa9ca3b26b9a25e182f92`, then exact-head CI passed.
- Artifact 17843135088: JAR SHA `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; ZIP SHA `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`; original reference JAR SHA `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971` unchanged.
- Owner live Minecraft test remains mandatory: block output must be routed through BLOCK, debug selftests should pass, and legacy-shaped original provider response must not produce an unregistered legacy error. No runtime acceptance claim until owner reports it.
- Overall ~51%; Stage 1 incomplete; PR #14 Draft; main untouched.

## Package P — persistent same-concept variation history (2026-12-25)

See DEC-20261225-010. Code SHA `1aea68f543d23d6b8d76686ed4959177b31debe2`; Push 51770387174 PASS; PR 51770393168 PASS.

- Per-player/concept/exact 9-slot recipe SHA-256 SavedData history, bounded 512 records / 8 variants per key.
- Monotonic variant index uses max retained index; saves templateRegistryId, output registry ID, display name, visual summary, seed and time.
- Local planner receives previous variants and must preserve original normalized concept/mechanics, creating a new visual variant.
- Repeated normal craft produces new `-vN-playerKey` AICraft result and `(Вариант N)` display name; first accepted craft is variant #1.
- Metadata attaches before output storage; accepted history is saved only after `armGeneratedResult` succeeds.
- `/aicraft debug variations` and debug selftest fingerprint fixture added; VerificationSuite has a single repeat variation continuity method.
- Exact owner test artifact 17843135088; mod SHA `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; zip SHA `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`.
- Live owner tests pending. No multiple-choice variation selector; next variant auto-generated on repeat. Proxy fallback does not receive visual history. Stage 1 incomplete; overall estimate ~52%.


## Owner clarification + Package R — exact block-template implementation and real NeoForge testing (2026-12-25)

**Owner's explicit requirements (must persist across all future handoffs):**
1. Preserve and restore ALL original AICraftingTable 2.0.0 behavior: original table/menu/UI, 3x3 recipe flow, three ideas, selection/result slot, vanilla/modded item/food/brush/block outputs, recipe/remainder behavior, generated textures/resources, saved data, networking, synchronization, persistence, commands, and provider compatibility. Do not call the restart complete while any original feature is missing or unverified. Do not replace the original design with a generic recipe picker.
2. For every selected BLOCK template, pass and preserve its exact namespaced `Block` registry ID, not the corresponding `BlockItem`. Resolve the exact selected Block from the complete loaded BLOCK catalogue. Do not guess an arbitrary first catalogue entry or silently switch to another template.
3. Generate a fresh AICraft block output (`AIBlockItem` backed by a registered AICraft `AIPlacedBlock`), never return/copy the original vanilla/mod BlockItem or a template stack.
4. The selected template must materially control every supported aspect of the generated block: structural family/shape (cube, plant/cross, slab, stairs, fence, wall), texture treatment, and source-evidenced supported native properties (mineable tool, hardness, light, sound, flammability and applicable transparency). Template class/property facts must override invented AI guesses where the adapter supports them.
5. Required base placement must be checked on the exact fresh output before GREEN. Candidate/idea inspection before generation must stay UNKNOWN, not green. GREEN only when all requested/supported mechanics are proven on the same fresh output. Unsupported BlockEntity, storage, machine, automation, interactive or other specialized behavior remains MISSING/UNKNOWN/RED; never fake it based on the template name.
6. Exact whole-word intent detection is required: `Блок высокой травы` is a block request; `Блокнот` is not. Explicit BLOCK requests must bypass stale cached ordinary-item results. Ordinary item requests must retain their original path.
7. Keep the original remote provider request/response contract intact. Do not invent an API endpoint. If its legacy result only contains one image, document that it cannot provide the richer three-face plan; use a constrained fallback without claiming local-planner parity.
8. The user explicitly asked to reach at least 60% of the full Stage 1 owner checklist, but do not inflate percentage: advance from ~52% only after verifiable source/test/runtime evidence and keep all unfinished gates visible.
9. The user requires an interactive full Stage 1 list showing EVERY owner requirement, each with `✓` (verified), `~` (partial/unverified), or `—` (not implemented), preferably in a grid/table with editable checkboxes and persistent user marks. The list must not treat CI as live acceptance.
10. User explicitly requested an isolated testing/archive branch named `start testing`. Git branch naming cannot contain a space, so the actual branch is `start-testing`. Keep PR #14 Draft and never merge or modify `main` without owner permission.
11. User requested a real stress/runtime test using Minecraft 1.21.1 + NeoForge. Do all feasible automated, dedicated-server, GameTest and integration/runtime execution. Explicitly report any client GUI/auth limitation; do not claim a full client stress test unless a client was actually launched and exercised.
12. Every clarification, observed error/screenshot, root cause, unsuccessful attempt, corrective edit, exact commit, CI result, artifact hash, test boundary and remaining limitation must be recorded in this project memory, the implementation status, and Control Room Issue #5. The owner explicitly corrected that updates must go into PROJECT MEMORY, not only assistant memory.

### Reported block-crafting failure history
- Earlier error: `A BlockItem is a block template, not an item output. Select its exact BLOCK registry entry.` Root cause: BlockItem wrappers were allowed into the ITEM candidates. Fix: reject BlockItem as ITEM candidate while retaining its paired Block in BLOCK catalogue.
- Earlier error: `AI selected an unregistered legacy implementation`. Root cause: old 2.0.0 provider's legacy `item_class` was copied into strict newer `implementation_id`, bypassing legacy standard/food normalization. Fix: preserve safe old fallback while rejecting explicitly unknown IDs.
- Owner then reported a block UI tooltip: `AICraft: MISSING ... UNKNOWN is not verified. Block placement: MISSING — The selected implementation does not expose the required behavior.` Root cause investigation: ideas used ITEM-only `ItemMechanicValidator.inspectIdea` for block candidates, so exact Block registry identity was not being selected/passed. Legacy remote provider routing was item-only and could create `MainItem`; explicit block requests need the distinct block generator.
- Additional discovered risks: old cached ordinary-item result could bypass block generation; `Блокнот` could match substring `блок`; weak plant-image grid detection could reject otherwise usable legacy image; block classes such as slab/stairs/fence/wall/bush must not be silently forced into cube; non-occlusion must not be equated with transparent pixels; a candidate's compatibility is not proof that the new output actually implements it.

### Package R — implementation state at current head
**Current code HEAD:** `414edc4973b874e7d3a3400ae47ab8c91d59d5ae`.
**Testing branch:** `start-testing`, currently points to the same HEAD. **Implementation source branch:** `chief/restart-2.0.0-from-original`.
**PR #14:** OPEN / DRAFT, base `main`. `main` untouched.
**CI/runtime status for Package R:** NOT YET VERIFIED at current HEAD. Prior Package Q CI PASS (`8d070efe77c5b27666798ffa61caf6d6be5df957`, Push `51775206865`, PR `51775214362`) does NOT validate the subsequent Package R code.

### Source changes currently present but not yet exact-HEAD verified
- `ItemIdeas` uses BLOCK-specific inspection for block concepts instead of the ITEM-only scanner and stores the candidate implementation ID.
- `BlockOutputIntent` resolves a selected exact BLOCK ID first, with controlled concept/recipe matching; preserves native supported shape families and can map actual source BlockState properties (tool, destroy speed, light, sound, flammability, selected transparency treatment) into a new GeneratedBlock.
- Structural-family enforcement maps a selected slab/stairs/fence/wall/bush template to supported AICraft slab/stairs/fence/wall/CROSS output families; specialized unsupported subclasses and BlockEntity templates remain MISSING/UNKNOWN.
- Local `GPTBlockGenerator` is instructed to use the selected template shape and the exact source native properties after the model texture plan, rather than letting AI override trusted facts.
- Legacy remote block route still uses the original `ItemRequest(craftingGrid,id,name)` and returned image; it must be checked that the common selected-template adapter is actually applied in that route.
- `AIBlockInstaller` checks the exact new AICraft `AIBlockItem`/`AIPlacedBlock`, records base placement, compares supported template properties against output, and does not let UNKNOWN hide a known MISSING property. Tooltips can show verified placement while other required mechanics remain missing.
- Added source/runtime VerificationSuite assertions for block idea routing, selected template identity, property mapping, placement gate and fail-red mismatch behavior. These tests still require exact-head execution.
- Transparency logic was corrected so non-occluding structural shapes do not automatically become transparent pixel textures.

### Immediate next actions (do not stop at the audit)
1. Run the full Gradle build and `verifyModLogic` on exact current HEAD, fix all compile/test failures before packaging.
2. Confirm block selection flows from idea -> candidateImplementationIds -> exact BLOCK descriptor -> GeneratedBlock.templateRegistryId -> generated BlockItem -> installer validation. Cover vanilla and arbitrary registered mod Block IDs.
3. Ensure both local and legacy provider routes apply the same trusted exact-template property adapter. If the legacy image path cannot realize the selected structural model, keep the affected mechanic red and explain the exact missing support instead of pretending parity.
4. Add/execute live fixtures for stone, tall grass, slab, stairs, fence, wall, glass, a representative BlockEntity chest and a modded Block. Assert native supported properties match; specialized mechanics stay red; actual output is fresh and placeable.
5. Strengthen installer selftest to prove both correct output -> VERIFIED and mismatched selected-template properties -> RED/MISSING on the exact output. Ensure the test's template metadata key and tooltip descriptions match current runtime code.
6. Compare original 2.0.0 classes/resources/recipes/UI/packets/runtime feature behavior against the immutable reference JAR, classify every regression and restore missing behavior surgically.
7. Create the complete interactive Stage 1 requirements matrix from the canonical owner checklist/spec; retain `✓ / ~ / —` semantics and a separate runtime evidence column.
8. Run exact-head Push and PR CI, download and inspect the artifact, verify both JAR checksums and unchanged original reference JAR.
9. Attempt NeoForge 1.21.1 server/GameTest runtime stress in the available Java 21 environment. Record environment, command, run logs, test counts, durations, crashes, tick/heap metrics if measurable. Do not claim a graphical client test if unavailable.
10. Update all canonical memory/status files and Issue #5 after every meaningful change. Target 60% only by closing evidence-backed Stage 1 items; overall progress stays ~52% until additional acceptance work is actually verified.

### Required status vocabulary
- `✓` = implementation plus relevant automated/source checks verified; use an additional separate `LIVE PASS` only when real Minecraft behavior has been executed.
- `~` = partial implementation, source-only, automated-only where runtime is required, or compatibility is not yet complete.
- `—` = no implementation/evidence yet.
- Keep CI PASS, source confirmed, server runtime, client runtime, save/reload, multiplayer and owner acceptance as distinct evidence levels.


## Owner clarification — persistent Minecraft runtime test branch (2026-12-25)

Use the existing branch `start-testing` as the permanent test line. Every candidate package must be ported to this branch and tested at its exact HEAD. The owner wants a real Minecraft 1.21.1 / NeoForge 21.1.244+ runtime, driven by commands/GameTests, to reduce manual owner testing and catch original-mod regressions. Local environment inspection found Java 21 + Xvfb/Mesa but no network DNS and no `/dev/dri`; do not claim local client launch. A CI workflow now launches the actual NeoForge dedicated server and preserves logs; check it before claiming server runtime. A server launch is not equivalent to a GUI client or interactive table/player test.

Record exact compile/runtime failures, root causes, attempted fixes and results in the canonical notebook, handoff, checklist, branch status and Control Room Issue #5. Do not inflate percentage based on setup alone. Block crafting remains critical until real fresh-output placement and exact-output mechanics pass.


## Owner clarification — test package layout and real supplied-world validation (2026-12-25)

Downloads for Minecraft testing must have one top-level minecraft/ directory only. Place the tested AICraft JAR inside minecraft/mods/; keep required config/options/icon/world files and one concise README inside. Exclude source/build/Gradle/repo files, uploaded ZIP/RAR duplicates, the original same-modId reference JAR, old logs and launcher caches. Owner expects the assistant to run tests against the provided world and try an actual 3x3 AI crafting recipe, not merely return an archive.

Both provided archives were hash-compared by file contents and match except ZIP's empty downloads/log.json. Supplied logs show MC 1.21.1, NeoForge 21.1.268, mods discovery found 0 mods. Candidate test JAR Build succeeded on start-testing run 51781337304; SHA and metadata are in Engineering Notebook DEC-20261225-012. A runtime workflow is now being updated to use a disposable copy of the exact supplied world and console commands for registry fixtures/table BlockEntity/save reload. Do not claim the client GUI/provider recipe path is tested unless a real client session and player interaction occur.


## Runtime smoke harness correction — 2026-12-25

The supplied-world server boot was successful but stdin/FIFO did not send commands to Gradle runServer, so no debug checks ran. Use the new opt-in in-server harness (aicraft.runtimeSmokeTest=true) dispatched on ServerStartedEvent. It exercises actual table block entity, nine-slot recipe, begin/arm result, fresh template-based AICraft block install, FakePlayer item placement, provenance and save/reload using a disposable copy of the supplied world. The texture is deterministic fixture data, not AI; external AI and client GUI/network flow are still not tested.

A compile error from treating performPrefixedCommand as returning int was fixed by Brigadier execute(parse(...)). Current HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e exact Build/runtime checks still pending; no progress percentage uplift due infrastructure alone.


### DEC-20261225-013 correction — live selftest constructed unregistered Item after registry freeze (2026-12-25)

The first in-server harness runtime run on HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e successfully started the supplied world testing and reached the actual /aicraft debug audit command. The audit failed immediately in AICraftDebugCommand.runSelfTests at the arbitraryMaterials fixture: three calls to new Item(new Item.Properties()) attempted to allocate intrusive holders after BuiltInRegistries had frozen, throwing IllegalStateException: Registry is already frozen. Exact stack: RuntimeSmokeTest.runCommand -> AICraftDebugCommand.runFullAudit -> runSelfTests line 885 -> Item.<init> -> MappedRegistry.createIntrusiveHolder.

This was a real in-game debug-test defect, not a NeoForge startup or generated-block failure. Replaced the three unregistered runtime Item constructors with three distinct registered vanilla Item identities (Items.PAPER, Items.CLAY_BALL, Items.FEATHER), preserving the tested contract that three distinct untagged non-tool identities are accepted in the pickaxe head slots. The test still checks distinct registered Item identity and the actual recipe matcher. Patched both chief/restart-2.0.0-from-original and start-testing; test branch commit 6b0e4fe837402aaf3846f46e956f2693798c1557, implementation branch commit 86d75778e310fbcff6181609989f65048833209b.

Exact new Build and runtime run results must be checked before claim. This fix corrects the actual server debug selftest; it does not yet prove player GUI/AI-provider responses.


### DEC-20261225-014 — distinguish normal enchanted-book transfer from special AICraft book modification (2026-12-25)

The 6b0e4fe runtime harness passed the registry-backed material fixture and proceeded into the real /aicraft debug audit, then failed at the existing enchanted-book transfer fixture. Exact stack: RuntimeSmokeTest.runCommand -> AICraftDebugCommand.runFullAudit -> runSelfTests line 1017 -> GeneratedItem.makeItem line 178. The recipe uses a normal vanilla EnchantedBookItem with stored enchantments plus a vanilla Diamond Pickaxe target. ItemStackArray.hasBookModifierWithTarget() correctly recognizes this as a normal enchanted-book ingredient, but GeneratedItem.makeItem had a second unconditional target-preservation check that required the output stack itself to be exactly the existing target and already MainItem. This wrongly applied the special-book identity rule to normal enchantment transfer and threw before the transfer assertions.

Fixed by applying the exact target identity check only when specialBookModifier is true (the special book path that intentionally modifies an existing generated AICraft target). Ordinary enchanted books now continue through the fresh output adapter and transfer their stored enchantments to the new item. The existing live debug fixture checks Efficiency III, Unbreaking II and preserved Mending I. Patched both implementation and test branches: implementation e3903a6f80693cd21d116624cce66abfefa8b664, start-testing 11cd50f9f85547a8d1574a67072d3e4af63990ba. New Build and runtime smoke workflow runs are pending. Do not claim enchant transfer or full runtime pass until exact-head CI succeeds.


### DEC-20261225-015 — remaining RuntimeImplementationCatalog adapter fixtures also constructed late Items (2026-12-25)

The 11cd50f runtime run successfully passed the ordinary enchanted-book transfer fix far enough to execute the full debug audit, then failed at RuntimeImplementationCatalog.selfTestAdapterDispatch line 818: it created a new unregistered Item after BuiltInRegistries was frozen. Inspection found a second same defect in selfTestOutputMechanicAdapterBridge line 881. Both tests only need a stable exact Item identity to test adapter dispatch, not a bespoke intrusive Item instance.

Replaced the adapter-dispatch fixture with registered Items.PAPER and the exact-output bridge fixture with registered Items.CLAY_BALL. The fixture adapters still compare by object identity and receive an exact ItemStack, so the trusted-adapter binding assertions remain meaningful while the tests no longer mutate frozen registries. No gameplay adapter behaviour was loosened. Patched implementation branch at c8e78429f89587e11d6eec5a99f6e6b113bda2ec and start-testing branch at 256844e64b0f25de108731f3ee7a73472cfdbf8e. New exact-head Build/runtime runs must pass; prior server boot succeeded and all previous checks up to this point were reached, but block crafting/place/save/reload still has not run.


### DEC-20261225-016 — remove uploaded duplicate Minecraft archives from start-testing (2026-12-25)

Owner explicitly requested removal of the two uploaded root-level archives because they are no longer needed: `minecraft.rar` (360,189 bytes) and `minecraft.zip` (851,097 bytes). Deleted only these two files from `start-testing` in separate commits: RAR removal `85edd2fa5954b3d407228adb7f65bc93c310a20e`, ZIP removal `af574e94f23181e010d5bae5f12fc0a81b139c80`. Verified latest branch tree has neither archive and retains the `minecraft/` instance folder (52 files) plus `minecraft/saves/testing/level.dat`. No world, config, source, reference JAR or other files were deleted. Do not re-add these duplicate upload archives in future test branch updates; keep the unpacked instance under `minecraft/` as the test source of truth.


### DEC-20261225-017 — Minecraft test profile readiness audit (2026-12-25)

Owner asked whether the `start-testing` Minecraft instance is ready. Verified current branch HEAD `be115953a6e137e316032fcd5727fc0bebfe8379`; its 231 `src/**` blob hashes are identical to source candidate `256844e64b0f25de108731f3ee7a73472cfdbf8e`. The last completed Build on that source passed (run `51784277588`), but its real NeoForge server runtime smoke failed (run `51784277624`). The dedicated server itself started and loaded supplied save `testing` (server log `Done`), resource audit 47/47 passed, runtime catalogue 1,347 item and 1,067 block entries passed. However the live `aicraft debug audit` failed six checks:
1. Accept three arbitrary untagged distinct material Item identities.
2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
4. Verified Elytra flight capability is described in item Lore.
5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.
Because audit fails, integration harness stops before the controlled 3x3 recipe result, fresh AICraft block placement and save/reload. Those are NOT verified. Current newer Build run `51784576863` and runtime run `51784576890` on docs/cleanup-only HEAD `be115953...` were still in progress at last check; source blobs unchanged so they do not represent a new code candidate.

The `minecraft/` supplied world exists (`minecraft/saves/testing/level.dat` present) and duplicate upload archives have been removed, but tree inspection confirmed there is no `minecraft/mods/` directory and no AICraft JAR installed. Therefore the profile is NOT ready as a downloadable modded instance or owner gameplay test package. The real server boot under Gradle runServer is proven, but no graphical client launch/player GUI or live external AI provider call has been performed. Next: diagnose/fix each failed audit check, rerun CREATE and VERIFY until both pass, then put the exact passing JAR into `minecraft/mods/` and prepare a clean ZIP with only top-level `minecraft/`.

## 2026-12-25 handoff — full install vs actual graphical client

Read DEC-20261225-018 in the canonical Engineering Notebook and section M in the Stage 1 checklist before continuing.
- Latest `start-testing` HEAD at run start: `eefff716470638d0f854110450aef6d565858539`.
- Full client files/assets (3,890 objects), libraries, vanilla 1.21.1 JAR and NeoForge 21.1.268 client profile installed; exact AICraft JAR staged in ephemeral client/server mods folders.
- Run 51788154528 PASS: standalone NeoForge 21.1.268 server + AICraft + disposable `testing` world booted with online-mode=true, reached Done, stopped cleanly, saved dimensions.
- The graphical client was NOT launched. Authentication, main menu, client resource loading/rendering, player connection, GUI, and external AI provider remain NOT TESTED. Do not imply client test passed from installation alone; don't store/bypass account credentials.
- Run 51788154524 FAIL: live audit 34/40, six failures detailed in DEC-20261225-018. It aborts before controlled block craft/placement/save-reload.
- Full Stage 1 estimate remains ~52%; never substitute 34/40 for the complete owner checklist percentage or add progress for test infrastructure.
- Continue with: diagnose six exact failures; re-run audit; only then execute block craft -> fresh AICraft output -> placement -> save/reload; arrange an authorized real graphical client runtime only if a legitimate session is available; keep client and server evidence separate. Update all canonical memory files and Issue #5 after every material change.


## 2026-12-25 handoff — 60% whole-project target and stronger runtime gates

Owner target: progress the whole Stage 1 checklist to >=60% on `start-testing`. The current whole-list estimate remains ~52%, not 39/40. The prior 39/40 was a separate in-game debug audit subset.

Last baseline source `32f4cd5d1101fb5113569a499bee4299940f3d6b`:
- Build/runtime/full Minecraft+NeoForge server workflows passed.
- Live debug audit 39/40; one staff/wand pattern assertion red.
- Main generated cube block passed real useOn placement and save/reload.
- Six block shape families were created and metadata/texture-reloaded, but not individually placed.

Candidate `3d623e32565f7fe6f9095fc4605da5fba20a4673` includes the empty-vs-active attribute guard fix, richer staff/wand diagnostics, real placement + restart checks for all six shapes, and a hard workflow gate requiring the full live audit and block lifecycle both pass.

Check exact-head runs: Build 51797691043; runtime 51797690513; full Minecraft/NeoForge standalone server 51797690509. They were in progress when this note was written. Preserve all known limitations and update this handoff with the final exact-head run results before claiming a pass.


## DEC-20261225-020 — exact tool-intent tokenization, 41/41 runtime audit and item-state persistence (2026-12-25)

### Owner target and progress discipline
The owner target remains **>=60% of the full Stage 1 checklist**. The defensible whole-project estimate remains **approximately 52%**. The 41/41 live debug audit is a focused runtime subset, not the Stage 1 percentage. Do not inflate the percentage from test harness work, environment setup, or CI infrastructure alone.

### Production defect fixed: pickaxe incorrectly requested axe mechanics
- Root cause: `ItemMechanicValidator.detectRequirements` searched the compact normalized concept with substring `contains("axe")`. Since `pickaxe` contains `axe`, an ordinary pickaxe name requested both pickaxe and axe behavior; this could force `mechanicStatus=missing` even though the generated output exposed the correct pickaxe behavior.
- Fix on `start-testing`: tool intent is tokenized from the original concept into independent words. English pickaxe/axe/shovel/hoe and Russian кирка/топор/лопата/мотыга are tested separately; a phrase explicitly naming two families can still request both.
- Added positive/negative regression fixtures to the validator, VerificationSuite and live debug audit.
- Exact live audit result on `692cbcd7bb1a2eb16b13db8ee354ba7552513882`: **41/41 PASS**, with `DEBUG AUDIT PASSED` in both CREATE and VERIFY server processes.

### Exact-head evidence — all three workflows PASS
- Build: [51803631234](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631234) — SUCCESS.
- NeoForge runtime smoke: [51803631246](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631246) — SUCCESS.
- Full Minecraft 1.21.1 client files/profile + NeoForge 21.1.268 dedicated-server install and boot: [51803631162](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631162) — SUCCESS.

### Confirmed real-server CREATE/VERIFY results
- 41/41 live AICraft debug audit in both server processes; workflow independently hard-gates `DEBUG AUDIT PASSED`.
- Six generated shape families (cube, slab, stairs, fence, wall, cross) each created as fresh AICraft outputs, placed through real `ItemStack.useOn`, and their exact block entity identity/template/mechanic state survived a second server process reload.
- Apple and honey-bottle food/drink output behavior/properties survived reload.
- Energy state: one unambiguous ingredient with 735/1200 produced a new AICraft output; simulation/receive/extract operations resulted in 785/1200; exact charge/capacity/state restored after reload. Two ambiguous energy sources remained `UNKNOWN` and produced no output EnergyStorage capability.
- Repeat-concept history: two accepted outputs for the same player/concept/exact 3x3 positional recipe restored after reload; next context index is 3 with both previous outputs. Moving ingredient positions starts a separate history.
- Enchantment/durability transfer: one exact diamond-pickaxe ingredient in slot 4 transferred Efficiency III, Unbreaking II, Mending I and damage 390/1561 into a fresh AICraft output; all values and source provenance survived world reload. This test now also confirms the selected mining mechanic is `verified` after the tokenization bug fix.

### Brush limitation — explicitly NOT TESTED, not passed
- The generated output is a fresh AICraft `MainBrushItem` that inherits vanilla `BrushItem`; recipe slot roles and mechanic metadata are covered by source/live debug checks.
- Attempts to simulate the vanilla brush use-tick with NeoForge FakePlayer did not update `BrushableBlockEntity.hitDirection`. The current core runtime therefore skips the FakePlayer archaeology use-tick diagnostic and logs `BRUSH_RUNTIME_NOT_TESTED_SKIPPED` in both processes.
- The optional diagnostic remains in source behind `-Daicraft.runtimeSmokeTest.brush=true`; do not claim vanilla brush use, archaeology brushing completion, or client animation passed until a real player/client interaction is tested.
- This explicit skip is not counted as a brush PASS and does not mask the other runtime acceptance gates.

### Environment and remaining limitations
- Full vanilla Minecraft 1.21.1 client files/assets and the NeoForge 21.1.268 client profile installed successfully. A standalone NeoForge 21.1.268 server with AICraft booted against a disposable copy of the owner's `testing` world and completed the test/save process.
- **NOT TESTED:** graphical Minecraft client launch/main menu, real player login, original crafting-table GUI interaction, client/server packets/reconnect, external AI provider response/image generation, multiplayer, modpack interoperability, and full original AICraftingTable 2.0.0 binary behavior parity.
- Do not claim the supplied downloadable instance is owner-ready until the exact tested JAR is present in `minecraft/mods/` and the clean archive/package requirement is satisfied.
- Original supplied world remains protected; runtime tests use disposable copies. `main` remains untouched. PR #14 remains Draft.

### Current Stage 1 status
- Overall whole-list estimate: **~52%**; goal: **60%**; Stage 1 remains NOT COMPLETE.
- Pattern classification remains PARTIAL overall: the exact English/Russian tool-name boundary regression is now closed, but other owner gameplay/GUI verification remains.
- Brush live interaction remains NOT TESTED.
- Full original-mod parity, client GUI, real provider requests, client/server synchronization/reconnect and multiplayer remain open.


## DEC-20261225-021 — Package I craft-example retrieval implementation and evidence

Exact current integration head: `d799f0f9f9484b3a82744694bbed51de3537b2fe`. All three exact-head workflows passed:
- Build [51805706690](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706690)
- Runtime smoke [51805706751](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706751)
- Full Minecraft 1.21.1/NeoForge 21.1.268 install and standalone server [51805706739](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706739)

Package I is **PARTIAL / VERIFIED**, not complete:
- SavedData v2 adds backward-compatible per-player accepted item craft examples with nine slot evidence snapshots (registry ID, class, display name, count, damage, role, components, tags) and concept/output/shape/material/visual/variation/provenance metadata.
- Bounded retrieval supplies up to 3 records to the local GPT idea prompt and ranks exact positional recipes over moved-slot recipes.
- Live CREATE observed exact score 150 vs moved score 35, both examples restored after reload with nine slots, and prompt JSON serialization passed in CREATE and VERIFY.
- Legacy public proxy method remains unchanged; only the local OpenAI planner gets retrieval JSON.
- Historical mechanic status is explicitly marked as not evidence.
- Still open: gold+gold+rails owner acceptance example; global/cross-player corpus; millions of examples; licence/privacy/data provenance catalogue; model training and evaluation; block retrieval; legacy proxy retrieval context; actual external model call/output visual assessment.
- No training is claimed. Overall Stage 1 estimate stays ~52% (60% goal still open).
Preserve brush/client/gui/provider NOT TESTED markers, main untouched and PR #14 Draft.


## DEC-20261225-022 — accepted block craft examples and exact-head runtime acceptance (2026-12-25)

Exact tested code HEAD on start-testing: 4516f9b5910574d8c5dd8ccd6152702f5704f2d6.

All three workflows PASS on this exact SHA:
- Build 51810281074
- Real NeoForge CREATE/VERIFY smoke 51810281055
- Full Minecraft 1.21.1 client-file/profile install plus NeoForge 21.1.268 standalone-server boot 51810281031

Implementation and evidence:
- CraftVariationHistorySavedData SavedData schema v3 adds explicit ITEM/BLOCK output kind. Older records with no OutputKind load as ITEM.
- GeneratedBlock retains a bounded visualDescription through safe template-property application; AIBlockInstaller stores it in new AICraft block provenance.
- Production SSelectIdeaPacket attaches variation metadata and commits a block example only after the crafting table successfully arms/accepts the result.
- Same-player accepted examples feed local item/idea and block visual prompts. Prompt policy treats examples as untrusted visual-only references, never mechanic evidence or instructions; new composition is required, with no copied sprites, pasted ingredient icons or collages. Legacy public proxy requests remain unchanged.
- Runtime debug audit is 41/41 PASS and DEBUG AUDIT PASSED in both CREATE and VERIFY server processes.
- The accepted block result runtime_smoke_stone is stored as kind BLOCK, template minecraft:stone, with nine recipe slots and visualDescription. BLOCK_CRAFT_EXAMPLE_CREATE_PASS and BLOCK_CRAFT_EXAMPLE_RELOAD_PASS both passed across two distinct server processes; local block prompt serialization passed before and after reload.
- Owner gold + gold + rails visual example passes CREATE and RELOAD. Exact recipe score 150; related moved-layout score 20. Warm gold-metal palette and rail-inspired geometry persist without a hard-coded exception or sprite collage.
- Item craft examples, nine-slot provenance, same-concept variation history, six individually placed/reloaded block shapes, food/drink, energy transfer/ambiguity and enchanted-tool state remain green.
- Full installed standalone server booted AICraft with a disposable copy of the owner's testing world, reached Done, stopped gracefully and saved all dimensions. Vanilla Minecraft 1.21.1 client files/assets and the official NeoForge 21.1.268 profile were installed.

Still open / limitations:
- Package I remains PARTIAL / VERIFIED, not complete. No million-example corpus, global/cross-player dataset, license/privacy/provenance catalogue, model training, model/version record or evaluation run, external AI response, or visual-quality evaluation exists.
- No retrieval UI/cards or retrieval context added to the legacy proxy.
- No authenticated graphical client launch, player login, crafting GUI interaction, multiplayer/reconnect, external provider call, or full original 2.0.0 gameplay parity has been tested.
- Vanilla archaeology BrushItem use remains NOT TESTED; BRUSH_RUNTIME_NOT_TESTED_SKIPPED is deliberately not a PASS.
- Whole Stage 1 estimate may move from approximately 52% to approximately 53% because accepted block-example retrieval is a real feature runtime-verified. This is not 60%; test infrastructure alone is not counted. main remains untouched; PR #14 remains Draft.

## 2026-12-25 — SWARM ACTIVE / rolling task queue

The previous SOLO-only instruction has been superseded by the owner's newer direct activation instruction in this conversation: the owner connected the swarm through the supplied prompt, confirmed seven active agents, and confirmed ChatGPT is Chief. Current mode is SWARM ACTIVE (Control Room Issue #5 comment 8073135719).

Use `SWARM_TASK_QUEUE.md` as the Chief-owned rolling backlog. After every accepted agent handoff, the Chief selects the next highest-priority unclaimed Stage 1 task and publishes a new assignment with exact branch/HEAD, exclusive file ownership, acceptance criteria and tests. The agent refreshes current instructions and posts a new CLAIM before continuing. If blocked, use bounded independent diagnostics/test-design/docs only when non-overlapping. Do not create filler tasks just to keep a process busy. This is not background execution: agents can continue only during their active sessions, and must leave resumable handoffs.



## 2026-12-25 — current swarm mode and Q-01 primary runtime evidence

**Operating mode:** SWARM ACTIVE under the owner's later direct instruction. The historical SOLO activation gate is superseded; see the top of `AI_SWARM_ENTRY_PROMPT.md`, the corrected `SWARM_ACTIVATION_COMMAND.md` and `OWNER_PROJECT_MEMORY.md`. ChatGPT is Chief and owns the rolling non-overlapping task queue. Each assigned agent must refresh exact SHAs, post a [CLAIM], continue to a concrete [REPORT]/[HANDOFF]/[BLOCKER], and receive a new task only after Chief reviews an accepted handoff. Independent agent sessions cannot be forced to run in the background after their operators close them; leave resumable records.

**Current Q-01:** `chief/q01-primary-runtime-acceptance@32ef73524d021c1e1921e4378140039c0afdd2a4`, based exactly on primary `chief/restart-2.0.0-from-original@c8e78429f89587e11d6eec5a99f6e6b113bda2ec`. Only three new paths are present relative to primary: the two Q-01 runtime workflows and opt-in `RuntimeSmokeTest.java`. Existing production Java/resources, primary, start-testing and main remain untouched.

Exact runs:
- Runtime smoke: [51831770914](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770914), final workflow FAILURE at separate baseline audit gate.
- Full Minecraft install/server: [51831770934](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770934), final workflow FAILURE at separate baseline audit gate.
- Both feature CREATE/VERIFY steps PASS on two distinct server processes: real table result, AIBlockItem ItemStack.useOn placement, AIBlockEntity metadata, texture files and generated item stored in a chest; all restored after second process restart. Block self-test 8/8, save and graceful stop pass.
- Full install also installed Minecraft 1.21.1 files/assets (3,890 objects) and NeoForge 21.1.268 client profile.
- Both artifacts contain six text files including separate CREATE/VERIFY server logs. Runtime artifact 17865344788 (sha256:c1f0e23437d5140de97de128d2323eb8c70e843937d23b49e78feb66ce47e9f2); full artifact 17866747493 (sha256:8335c5691649575626f7bf44568ba0800b6262dbeb3b75f82dc70e06ef804ff8).

**Why workflow is still red:** primary built-in audit is 34/40 with six failed requirements: arbitrary untagged material acceptance; BlockItem/BLOCK/legacy/TNT catalog handling; enchanted-book Efficiency transfer; Elytra capability Lore; staff/wand focus + shaft/handle roles; trusted template-output adapter/fresh-stack/unknown-ID rejection. Final hard gates correctly require DEBUG AUDIT PASSED in both modes. Q-01 feature PASS does not mask these baseline defects. Stage 1 stays approximately 53%; no uplift for CI or documentation.

**Not tested:** authenticated graphical client/main menu, player GUI/rendering, player login, multiplayer/reconnect, external AI provider response and owner's exact modpack.

**Handoff:** Q-01 implementation report and handoff are Issue #5 comments 8073980611 and 8073981176. Independent Q-09 read-only review is dispatched and pending. The active Q-03/Q-05/Q-08 read-only lanes are also dispatched but still require unique agent IDs to post their own CLAIMs. Do not record these agents as completed until their reports are independently checked.


## DEC-20261226-001 — unlimited local quota and typed AI output families (2026-12-26)

**Implementation branch:** `chief/extended-output-routing-unlimited`, created from the exact primary baseline `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`.  
**Verified code HEAD:** `9b1dbd71d079b969f278f8f66ee0856bbbbbb1c2`.  
**Primary `main`, source branch `chief/restart-2.0.0-from-original`, `start-testing`, and PR #14 were not modified. PR #14 remains OPEN/DRAFT.

### Owner request and confirmed cause

The in-game message “The AI-item crafting limit has been reached. Try again in 23 h 53 min …” was traced to the mod-local server quota, configured as five AI-item crafts per 24-hour cooldown. It was not just a UI/message defect.

### Implemented on the isolated branch

- Removed the mod-local idea-request and craft quota gates through the retained `RateLimitManager` compatibility facade. Old call sites and signatures continue to work, but now receive an allowed result with zero retry delay. Existing saved cooldown counters therefore cannot deny these requests/crafts.
- Marked old cooldown settings as legacy/deprecated-compatible settings. The separate in-flight duplicate-request guard remains; it is not a daily quota. External provider/API rate limits are outside the mod and are not bypassed.
- Added mandatory typed output families: `item`, `block`, `food`, `brush`, `armor`, `tool`. The chosen type is returned with each AI idea, serialized in the idea DTO, displayed in the choice UI, sent in the selection packet and validated against the server's pending idea before generation.
- Unknown and missing output families are rejected rather than silently downgraded to ordinary items.
- Routed explicit blocks through the dedicated AICraft block generator; preserved old shaped slab/stairs/wall/fence behavior behind explicit BLOCK selection. Added exclusions for misleading names such as “Block Notebook” and “Wall Clock”.
- Enforced real output classes/behaviors for consumables, archaeology brushes, armor and supported mining tools. Generic items are rejected when a specialized family was selected. Output family is stored in AICraft provenance and reused on repeat/regeneration.
- Kept the original remote provider request shape for its legacy item and block paths; legacy idea responses receive a conservative compatibility inference. Unsupported legacy family adapters fail explicitly rather than silently turning into generic items.
- Preserved the original 3x3 crafting/table/result path and passed the output-kind contract through the existing screen, menu, packet and generator route instead of replacing that workflow.
- Added regression checks for output-kind packet round trips, aliases, invalid/missing kinds, explicit type precedence, unlimited quota responses and mining-tool name boundaries.
- Additional source corrections: avoid classifying “pickaxe” as both pickaxe and axe; allow material/focus candidates with empty default attribute modifiers while still failing closed on inspection errors; allow a stored enchantment to be upgraded without conflicting with itself; infer compatible mining behavior from exact template plus requested shape in nonstandard/modifier layouts; rank exact registry IDs ahead of fuzzy catalogue hits; avoid creating an unregistered Item during live registry self-tests.

### Exact-head build and artifact evidence

- GitHub Actions Build run: [51936647718](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51936647718), conclusion **SUCCESS**, exact HEAD `9b1dbd71d079b969f278f8f66ee0856bbbbbb1c2`.
- Java 21 setup, Gradle `build`, reference-JAR inclusion and artifact upload all completed successfully. Gradle `check` includes `verifyModLogic`.
- Artifact ID: `17907703414`; artifact ZIP SHA-256: `56c10c2daacb608db2e5c3d1edd53c030e8dbe70841623ae4f72bdf948cc0165`.
- Built mod JAR SHA-256: `dfc68e2b6afd45ef1bdea3e9b84f684c3196d896a73c67dfa412d8b494a1625e`; size 786,077 bytes.
- Manifest verified: AICraft `2.0.0`, Minecraft `1.21.1`, NeoForge `[21.1.244,)`.
- CI artifact includes the untouched original reference JAR; its SHA-256 still matches `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`. Do not redistribute the reference JAR as an owner test package.

### Validation boundary and remaining work

- **NOT TESTED on this branch:** graphical client launch, authenticated player/table GUI interaction, live idea choices, actual player crafting across all six families, block placement, food consumption, armor equip/render, brush use, save/reload, reconnect, multiplayer and the owner's complete modpack.
- Full original 2.0.0 binary/gameplay parity is still OPEN. Preserving the original flow and passing compilation/source verification is not proof that every original feature has been restored in a live world.
- Concrete modded staff/wand casting adapters are not included; their recipe patterns can be recognized, but absent trusted integration evidence their special use remains UNKNOWN rather than fabricated.
- Future custom output families require trusted registered AICraft adapters. The AI does not execute arbitrary model-generated Java code.
- AICraft Stage 1 remains NOT COMPLETE; do not increase the previously recorded approximately 53% estimate from build/test infrastructure alone. Keep PR #14 Draft and `main` untouched.

### Owner test artifact

The isolated test JAR is available in this conversation as `/mnt/data/aicraft-extended-output-routing/aicraft-2.0.0.jar` (SHA-256 above). It is an experimental test build, not a release or Stage 1 acceptance package. Test only in a backup/throwaway world. Retain the current primary/PR branch separately.


## DEC-20261226-002 — native AICraft Elytra adapter, server acceptance (2026-12-26)

**Status: ACCEPTED for the tested native-flight scope.** This is a real feature increment, not a CI-only progress claim.

- Implementation branch: `chief/extended-output-routing-unlimited`, exact verified HEAD `11f1c828b68a993129b4ce3d32bfa48f10c892a7`, based on primary c8 `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`.
- Added a registered fresh `AICraftElytraItem` that inherits vanilla `ElytraItem`, implements `AICraftGeneratedOutput`, and delegates both native `canElytraFly` and `elytraFlightTick` hooks. Exact vanilla `minecraft:elytra` template selection is required; modded subclasses are not silently generalized.
- Added explicit `elytra` output kind and aliases through the AI idea parser, DTO, pending-selection validation and generator. Final output class is checked so a generic item cannot spoof/downgrade Elytra.
- Flight is reported VERIFIED only when both activation and flight-tick hooks exist on the exact generated output. The debug test equips the AICraft output in FakePlayer CHEST and verifies native durability damage on the twentieth airborne tick.
- Build run [51940409214](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51940409214) PASS; same-HEAD two-process NeoForge 21.1.268 runtime [51940409249](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51940409249) PASS. Both server processes report debug audit **46/46 PASS** and block self-test **8/8 PASS**.
- CREATE log confirms new output `primary_runtime_smoke_elytra`, template `minecraft:elytra`, damage `1/432` after the native durability tick, chest slot 1 and world save. A distinct second server process restores the same identity/template/damage and verifies both hooks/Lore. Existing table/block creation, real block placement and chest persistence also pass.
- Runtime evidence artifact ID `17908089926`, digest `sha256:c8dc841f191d12238af2fb88dcf9ff66801284c1286d81738de81db034d8fff9`. Build artifact ID `17909181425`, digest `sha256:8148b087846ee7653dd19da4e9cc8a81393288416c71d4b66b18238b42a8f0a0`.
- Source ancestry and no-deletion proof PASS. `main`, primary c8, start-testing, Q-01/Q-02 and PR #14 metadata/base unchanged; PR #14 remains OPEN/DRAFT.

**Limitations:** custom per-output worn-wing texture/render-layer, authenticated graphical client, player GUI, multiplayer/reconnect, external AI provider and complete owner modpack remain NOT TESTED. The adapter uses the vanilla worn Elytra texture. This package closes native server-side Elytra behavior and its persistent AICraft identity, not all rendering/parity gates.

**Whole Stage 1 estimate: approximately 54%** against the full canonical owner checklist, updated from the previous accepted ~53% because one real feature requirement (native Elytra adapter + actual server CREATE/VERIFY) is now closed. This is not derived from 46/46; the debug ratio is only a focused subset. The >=60% target remains OPEN. Stage 1 remains NOT COMPLETE.

**Next coding priority (Q-05):** allow operational transfer only for an allow-listed set of non-combat utility attributes from the exact selected template ingredient; keep unknown, ambiguous, unmatched and unsupported attribute entries provenance-only/fail-closed. Add debug and second-process persistence tests. Do not copy arbitrary CustomData or combat modifiers.


## Q-05 — exact-template non-combat attribute transfer (Chief task claim, 2026-12-26)

**Owner:** ChatGPT Chief. **Branch:** `chief/extended-output-routing-unlimited`. **Starting HEAD:** `11f1c828b68a993129b4ce3d32bfa48f10c892a7`. **Mode:** exclusive, scoped implementation and exact-head test.

Objective: improve the existing field-level transfer ledger so active utility attribute modifiers can be applied to a fresh AICraft result only when the exact selected registered template is present as a unique, actual recipe ingredient. Keep combat/damage/armor/attack modifiers, arbitrary CustomData, unknown reads, ambiguous sources and non-template sources out of operational transfer; record these explicitly as `PRESERVED_NOT_APPLIED` or `UNKNOWN`.

Acceptance: exact source-template identity and unique source-slot proof; conservative active-modifier detection (empty component != active state); allowlist of movement/jump/fall/interaction/mining utility attributes only; merged modifiers survive on the new output stack; field ledger says APPLIED only after reading them back from the output; unsupported fields remain provenance-only; ambiguous unmatched sources stay UNKNOWN; debug self-test and VerificationSuite contract; dedicated-server CREATE/second-process VERIFY persistence of a movement-speed fixture. No overall percentage uplift until exact Build and runtime evidence passes.


## DEC-20261228-004 — first-read requirement source for next Chief/agents

The canonical literal archive of owner-authored requirements is `archive/project-memory/Original owner pastes`. Every new agent/Chief must read it before editing scope or implementation. Never paraphrase or alter its contents; only append complete messages actually written by the owner, verbatim and in chronological order. Assistant-authored handoff, analysis and proposals remain in separate documents. Trace every task/acceptance criterion back to this file; ask the owner when wording is ambiguous rather than inventing requirements.

Latest archive commit: `29d9869802ebf845c399b93f85c0fb9ea3f16323`.
