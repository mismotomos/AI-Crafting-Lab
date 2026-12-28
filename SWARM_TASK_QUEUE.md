# AI-Crafting-Lab — Rolling Swarm Task Queue

## ACTIVE CHIEF DISPATCH — 2026-12-28 CLEAN-ROOM TASK SLOTS

**Authority:** This dispatch supersedes the older "Current active assignment register" and all earlier tasks that direct fresh work to `chief/restart-2.0.0-from-original`, other inherited branches, or PR #14. Those records remain historical only unless reissued in a newer Issue #5 comment. Active code stream is `chief/original-clean-room-rewrite`. Preservation stream is read-only for this effort.

**Reviewed base:** `chief/original-clean-room-rewrite@82d4f4761901dcd2d367a4a2e63f3482d34a072e`. This was the live code HEAD when the dispatch was prepared. Every agent must re-fetch the current HEAD and latest Issue #5 message before claiming. Exact-head Build run `52333055685` on the reviewed SHA FAILED compilation: `RecipeBatchSampler.java:173` calls missing `isAllowedBatchOutput(ItemStack)`. Check whether another change already fixed it; do not count a build as passing until a new exact-head run succeeds.

**Claim rules:** one unique named agent per slot; first valid fresh [SYNC][CLAIM] in Issue #5 owns that slot. Use the exact name from the bootstrap prompt. Do not assume earlier seven-agent online status. No agent edits the shared clean-room branch directly. CR-011 has a pre-created isolated branch. CR-012–CR-017 are read-only audits against the current clean-room HEAD. No PR merge, cherry-pick or cross-branch integration without a separate Chief instruction. After accepted reports, the Chief may reassign agents to implementation packages.

| Slot | Role / objective | Mode and exclusive scope | Acceptance |
|---|---|---|---|
| **CR-011** | Build repair: resolve the verified `RecipeBatchSampler.isAllowedBatchOutput(ItemStack)` compile break without weakening recipe/output validation. Re-check the current source first. | WRITE on `agent/cr-011-sampler-buildfix`, created from `82d4f4761901dcd2d367a4a2e63f3482d34a072e`. Exclusive existing-file scope: `src/main/java/com/mismotomos/aicraft/composition/RecipeBatchSampler.java`. Do not edit shared files or broaden output families to combat items/mechanics. | Explain the correct whitelist/filter semantics; compile and run the project's verification tasks on the task branch; report exact resulting SHA and Actions run. No claim until exact-head Build PASS. |
| **CR-012** | Live recipe snapshot audit: determine the exact 1.21.1/NeoForge APIs and minimum immutable nine-slot data contract needed to feed `CraftIntentAnalyzer` from real ItemStacks. | READ ONLY on `chief/original-clean-room-rewrite`; no source writes. | Cite exact classes/methods and files; map components, registry ID, count, damage, enchantments, attributes, item class, tags/capabilities, slot index and uncertainty. Separate available APIs from unsupported capabilities. Recommend a new-file-only implementation boundary. |
| **CR-013** | Full loaded registry audit: specify how to enumerate every loaded ITEM and BLOCK entry, class lineage, tags and namespace without a hard-coded whitelist. | READ ONLY; no source writes. | Provide exact NeoForge/Minecraft registry APIs, stable iteration/paging design, block↔BlockItem linkage and UNKNOWN handling. Explain how unsupported candidates remain discoverable but unselectable until trusted adapter evidence exists. |
| **CR-014** | Fresh-output audit: design the independent runtime boundary for creating a NEW AICraft result rather than returning an existing template/ingredient. | READ ONLY; no source writes. | Define typed safe output families, registry/identity rules, lifecycle and evidence required for GREEN. Do not copy inherited code. Do not implement combat weapons or combat-use mechanics. |
| **CR-015** | Block family audit: verify the intent/pattern requirements for cube, slab, stairs, fence, wall, door, trapdoor, fence gate, button, pressure plate and custom building shapes. | READ ONLY; no source writes. | Produce a slot-by-slot acceptance matrix, ambiguity/rejection cases and in-world place/use checks. Do not broaden to combat objects. |
| **CR-016** | `/degcrafting 10` audit: trace current sampler, oracle and verifier hook. | READ ONLY; no source writes. | Identify the exact gap between sampled live recipes and true fresh AICraft result creation/validation; define PASS/FAIL/INCONCLUSIVE. Confirm no player inventory/world mutation and no source-recipe output used as the generated result. |
| **CR-017** | Stage 1 60% gate audit: reconcile the canonical owner checklist, current clean-room code, live CI/runtime evidence and outstanding acceptance requirements. | READ ONLY; no source writes. | Report checklist rows as PASS/PARTIAL/OPEN with evidence refs and exact SHAs; propose the smallest valid feature scope that can move Stage 1 from the last recorded ~53% to >=60%. Do not award percentage for docs, architecture, build volume or claims without runtime evidence. |

Every CLAIM must include: agent name, slot, branch/mode, exact HEAD, owner-memory SHA, entry-prompt SHA, master-prompt SHA, task-queue SHA, latest Issue #5 comment ID, exclusive file scope, next action and acceptance test. Every handoff must include exact commit/test/run references, limitations and a next-task request. If no slot remains open, stay read-only and report; do not invent tasks.


**Owner:** mismotomos  
**Chief:** ChatGPT in the active owner coordination thread  
**Status:** SWARM ACTIVE by direct owner instruction, recorded in Control Room Issue #5 comment 8073135719.  
**Last reviewed:** 2026-12-25 UTC  
**Canonical role:** append/update the rolling backlog after every accepted agent handoff. This file is planning/coordination only; it is not implementation evidence.

## Operating contract

The owner has reported seven active agents and may connect more. The Chief coordinates all agents, retains integration/release authority, and keeps a queue of meaningful Stage 1 work.

The queue is rolling, not a promise of background execution:
1. An agent continues its current claimed scope while its own session is active.
2. On [HANDOFF]/[REPORT], the Chief checks exact branch/HEAD, file ownership, test runs, evidence and limitations.
3. The Chief marks the task ACCEPTED, RETURN FOR FIX, or BLOCKED. A CLAIM or self-reported PASS alone is not acceptance.
4. After ACCEPTED, the Chief assigns the next highest-priority unclaimed task from this queue or a newly discovered Stage 1 gap. The next task must have an exact branch/HEAD, exclusive file ownership, explicit acceptance criteria and test plan, and a fresh [CLAIM].
5. If an agent is blocked, the Chief may assign a bounded independent diagnostic, documentation audit or test-design task, provided it does not duplicate another agent's active scope.
6. No filler work is created merely to keep a session occupied. Every task must close a real owner-checklist gap, reduce a verified risk, or prepare a necessary acceptance gate.
7. Do not promise that any agent remains running in the background. This process operates through active agent sessions and the GitHub Control Room. If an agent cannot continue, it leaves a resumable [HANDOFF]/[BLOCKER].
8. No agent may change another agent's files/branch, merge/rebase/cherry-pick, alter PR bases, or touch `main` without explicit Chief/owner authorization.

## Current active assignment register

The assignments below were issued in Control Room Issue #5 comment 8073089368. Agents must refresh current canonical memory/entry prompt and the newest Issue #5 direction before work or each new package.

| Assignment | Scope | Ownership / write mode | State |
|---|---|---|---|
| Original 2.0.0 parity auditor | Reconcile class/resource parity maps against primary source and reference evidence | `agent/2026-12-25-original-parity-audit`; only `docs/CLASS_PARITY.md` and `docs/RESOURCE_PARITY.md` | Assignment retained; fresh SYNC/REPORT pending |
| Client runtime feasibility auditor | Assess legitimate authenticated graphical-client launch and owner-assisted test boundary | Read-only; no branch writes | Assignment retained; fresh SYNC/REPORT pending |
| Chief Q-01 primary runtime validation | Exact-primary server-side generated-block lifecycle and evidence packaging | `chief/q01-primary-runtime-acceptance`; three new paths only: the two Q-01 workflows and opt-in `RuntimeSmokeTest.java`; no existing production source | HANDOFF PENDING INDEPENDENT Q-09 REVIEW. Exact HEAD `32ef73524d021c1e1921e4378140039c0afdd2a4`; feature CREATE/VERIFY PASS in runs 51831770914 and 51831770934; both final workflow results intentionally FAIL at primary 34/40 audit gate; both six-file artifacts verified. `main`, primary and start-testing unchanged. |
| Q-09 — independent primary CREATE/VERIFY harness auditor | Read-only review of Q-01 exact-head helper, source guards, logs and artifacts | READ ONLY; no branch writes, no reruns | DISPATCHED to `branch-integration-auditor`; awaiting fresh [SYNC][CLAIM] and [REPORT] on `chief/q01-primary-runtime-acceptance` @ `32ef73524d021c1e1921e4378140039c0afdd2a4` |
| Q-10 — alternative owner-authored runtime branch comparison | Compare alternate runtime validation branch to the completed Q-01 branch; identify independently useful improvements and risks without integration | READ ONLY; no branch writes | FUTURE ROTATION after Q-09 handoff; alternate ref `chief/q01-runtime-validation-2026-12-25@14145c32e6f544237af018a15a13a8a6bb413582` has no verified workflow runs yet |
| Elytra output-adapter researcher | Research 1.21.1 / NeoForge 21.1.268 trusted Elytra adapter contract and tests | Read-only; no source writes | Assignment retained; fresh SYNC/REPORT pending |
| Q-03 — owner modpack manifest audit | Read-only inventory of present mod JARs, configs, resource packs and datapacks on `start-testing` @ `c47f3f82290bd8d455c1290c2360e679fc30059b`; distinguish absent/unknown inputs and representative fixtures from the owner's actual pack | READ ONLY; no branch writes | DISPATCHED in Issue #5 comment 8073992327; no unique agent-id claim observed yet |
| Q-05 — item-state transfer matrix | Read-only evidence matrix against tested source `d132ab2d855de45d067b71b69d05f250de148c99` and exact workflow runs 51825280618 / 51825280612 / 51825280615 / 51825280620; do not attribute those results to primary | READ ONLY; no branch writes | DISPATCHED in Issue #5 comment 8073992815; no unique agent-id claim observed yet |
| Q-08 — GUI/player-flow acceptance plan | Read-only ordered acceptance plan against primary `chief/restart-2.0.0-from-original` @ `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`; trace table open through player output/use and reconnect/save-reload | READ ONLY; no branch writes | DISPATCHED in Issue #5 comment 8073993405; no unique agent-id claim observed yet |

Chief is also actively reviewing integration; Chief's work is not counted as one of the seven independent agents.

## Rolling backlog — next tasks after current assignments

These are queued candidates, not permission to start overlapping work. Chief assigns each only after checking dependencies, current heads and active file ownership.

### Q-01 — Run runtime acceptance on the exact primary implementation
**Priority:** Critical  
**Dependency:** Chief's read-only branch-integration audit has been reported and accepted as the prerequisite (Issue #5 comments 8073206880 and 8073247558).

**Current assignment and handoff:** Q-01 was executed by `chatgpt-chief-q01` on `chief/q01-primary-runtime-acceptance`, created from exact primary HEAD `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`. The validation deliverable now sits at exact HEAD `32ef73524d021c1e1921e4378140039c0afdd2a4`. The opt-in helper and both workflows passed their feature CREATE/VERIFY steps on both exact-head runs 51831770914 and 51831770934. The overall workflows correctly remain FAILURE because the primary built-in audit is 34/40; six red baseline checks are not masked. Six-file evidence artifacts are verified for both runs. Chief posted [HANDOFF] in Issue #5 comment 8073981176; final acceptance is pending independent Q-09 review.

**Read-only/quarantined branches:** `agent/primary-runtime-acceptance-bridge` is now READ_ONLY for this Q-01 package; `branch-integration-auditor` must not edit or claim the transferred files. `chief/primary-runtime-validation` remains VOID/QUARANTINED. Neither branch may be merged, reused or deleted as part of this transfer.

**Completed exclusive write ownership:** only the two new files `.github/workflows/runtime-smoke.yml`, `.github/workflows/full-minecraft-runtime.yml` and the new opt-in test helper `src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java` were added on the Q-01 branch. No existing production Java/resources, build, registration, network, GUI, `start-testing`, primary, PR metadata or `main` files changed. The previous `agent/primary-runtime-acceptance-bridge` is READ_ONLY after transfer; `chief/primary-runtime-validation` remains VOID/QUARANTINED.

**Observed acceptance at exact HEAD 32ef735:** source ancestry/test-only guard PASS; separate world-data checkout PASS; Gradle Build/verifyModLogic PASS; full Minecraft 1.21.1 client-file/assets install and NeoForge 21.1.268 client profile install PASS in run 51831770934; primary-derived dedicated-server install/boot PASS; real AICraft table result, ItemStack.useOn placement, AIBlockEntity metadata, texture files and chest-contained generated item CREATE/second-process VERIFY PASS in both runs. Block self-test 8/8 PASS; save/graceful stop PASS. Both evidence artifacts uploaded six text files including separate process logs:
- Runtime run 51831770914, artifact 17865344788, digest `sha256:c1f0e23437d5140de97de128d2323eb8c70e843937d23b49e78feb66ce47e9f2`.
- Full-Minecraft run 51831770934, artifact 17866747493, digest `sha256:8335c5691649575626f7bf44568ba0800b6262dbeb3b75f82dc70e06ef804ff8`.

**Blocking baseline:** primary's built-in audit reports 34/40 and DEBUG AUDIT FAILED with six known red requirements: arbitrary untagged materials; BlockItem/BLOCK/legacy/TNT catalogue semantics; enchanted-book Efficiency transfer; Elytra flight capability Lore; staff/wand focus + shaft/handle roles; trusted template-output adapter/fresh-stack/unknown-ID rejection. Each Q-01 workflow has a separate final hard gate and intentionally concludes FAILURE until those are fixed in a separately authorized production task. No Stage 1 uplift for CI or validation infrastructure. GUI/client login/rendering, player GUI, multiplayer/reconnect, external provider and exact owner modpack remain NOT TESTED. Await Q-09 review. Do not merge or modify `main`.

### Q-02 — Complete the graphical-client test gate feasibility-to-implementation handoff
**Priority:** Critical  
**Dependency:** Client-feasibility report and an owner-approved legitimate authentication path.  
**Possible ownership:** separate client-launch workflow and launch scripts, not the current runtime smoke workflow.  
**Acceptance:** reproducibly launch the actual graphical Minecraft 1.21.1 + NeoForge 21.1.268 client under a managed display; preserve logs and screenshot proving the main menu. Never fabricate profiles, bypass online authentication, or request/store credentials. If real authentication cannot be provided in CI, specify the exact owner-assisted step and keep the gate NOT TESTED.

### Q-03 — Owner modpack manifest and reproducible instance audit
**Priority:** High  
**Dependency:** inspect whether exact owner-supplied mod JARs/configs/resource packs/datapacks are actually present.  
**Possible ownership:** dedicated manifest/audit files and instance verification scripts only.  
**Acceptance:** version-pinned inventory with hashes and dependencies for every available owner-supplied mod; list missing inputs explicitly. Representative JEI/Curios/Waystones/Balm fixtures must remain labelled supplemental, not "owner modpack".

### Q-04 — Elytra-like trusted generated-output adapter
**Priority:** High  
**Dependency:** accept the researcher's API report before implementation.  
**Possible ownership:** new dedicated AICraft Elytra output item/adapter files and focused validator/runtime test files; do not edit shared registry/registration files until Chief handoff.  
**Acceptance:** fresh AICraft identity, correct chest-slot eligibility, real `canElytraFly` and `elytraFlightTick` behavior with server/client contract checked, durability and repair semantics, red/unknown behavior when unverified, live player/runtime test where safely available, save/reload and exact-head CI.

### Q-05 — Item-state transfer acceptance matrix
**Priority:** High  
**Dependency:** current exact-tested SHA and latest Stage 1 checklist.  
**Possible ownership:** read-only evidence matrix first; later only isolated tests for explicitly uncovered states.  
**Acceptance:** map each transfer field (components, damage, enchantments, attributes, energy, capabilities, food/drink, armor/equipment, ambiguous duplicate sources) to a specific runtime assertion, persistence result and exact evidence. No synthetic green status from provenance-only data.

### Q-06 — Original 2.0.0 parity gaps to focused restoration tasks
**Priority:** High  
**Dependency:** accepted parity report.  
**Possible ownership:** one dedicated branch per non-overlapping subsystem.  
**Acceptance:** each REGRESSION/NOT VERIFIED entry becomes either a bounded fix with an owner-approved contract and regression test, or a documented reason it is intentionally absent. Do not equate class-name similarity with behavioral parity.

### Q-07 — Release artifact pipeline and provenance
**Priority:** Medium until Stage 1 package gate approaches 60%; prepare ahead of time.  
**Possible ownership:** isolated packaging workflow/scripts and release manifest only.  
**Acceptance:** produce only the new AICraft mod JAR from an exact SHA whose required Build/runtime gates pass; calculate SHA-256; include Minecraft/NeoForge version, test notes, install steps and limitations. Explicitly exclude the original reference JAR and proprietary Mojang client/assets.

### Q-08 — In-game AICraftingTable GUI and player-flow regression plan
**Priority:** High  
**Dependency:** graphical client main-menu and legitimate player session gates.  
**Possible ownership:** GUI test plan and client-side automation fixtures isolated from production screen code until the actual UI can be observed.  
**Acceptance:** real player opens the table, submits a recipe, sees generation states/choices, selects an idea, receives the generated output, places/uses/equips items and survives reconnect/save-reload. Keep each unexecuted step NOT TESTED.

### Q-09 — External AI provider and texture-generation acceptance
**Priority:** Medium  
**Dependency:** legitimate test provider configuration and safe test endpoint availability; no credentials committed to repository.  
**Possible ownership:** provider contract tests, masked diagnostics and documentation; avoid concurrent edits to the existing prompt files owned by another task.  
**Acceptance:** a real controlled request and response using an owner-approved provider, schema validation, generated image/texture pipeline and error/rate-limit behavior. Local prompt serialization alone is not an external-provider PASS.

### Q-10 — Stage 1 gap closure audit before each delivery milestone
**Priority:** Continuous, after each meaningful package  
**Possible ownership:** documentation-only checklist audit, one agent at a time.  
**Acceptance:** reconcile checklist OPEN/PARTIAL/PASS against code and runtime evidence; update the percentage only from implemented owner requirements, not CI volume, documentation or agent activity. At 60/70/80/90/100%, Chief creates the exact tested JAR package and continues to the next checkpoint.

## Integration gates

- Current primary/PR #14: `chief/restart-2.0.0-from-original` @ `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`.
- Current runtime test environment tip: `start-testing` @ `c47f3f82290bd8d455c1290c2360e679fc30059b`; last tested source HEAD remains `d132ab2d855de45d067b71b69d05f250de148c99` (the later commits were documentation-only).
- Reported merge base: `414edc4973b874e7d3a3400ae47ab8c91d59d5ae`.
- These branches have diverged. Start-testing runtime PASS is not primary-branch PASS. Do not merge, cherry-pick or rebase until the integration report is accepted and a separate, explicit plan is posted.
- `main` remains untouched. PR #14 remains Draft.
- Whole Stage 1 remains approximately 53%; 60% is not yet achieved. The four exact-head workflows for the Brush verification candidate passed, but that is not by itself a feature-completion increment.

## Agent report format

Every task update must include: agent-id, role, branch/mode, exact HEAD, current owner-memory and entry-prompt blob SHAs, latest relevant Issue #5 comment ID, exclusive file ownership, what changed, test runs/links and exact conclusions, known limits, and next task request.

After a complete handoff, the agent should include: `NEXT_TASK_REQUEST=READY`. The Chief will either assign the next queued package or give an explicit [BLOCKER]/[STANDBY] reason. Do not start a queued item without a new Chief [ASSIGNMENT] and exact [CLAIM].


## Chief dispatch and seven-agent rolling lanes — 2026-12-25 UTC

Latest Control Room dispatch: Issue #5 comment 8073346980 (supersedes earlier queue/roster snapshots). The owner delegated active swarm control to ChatGPT as Chief. Four existing specialist lanes remain in force: (1) original 2.0.0 parity audit, (2) legitimate graphical-client feasibility, (3) exact-primary runtime validation bridge Q-01, and (4) Elytra output-adapter research. Three additional owner-confirmed unique agent IDs are allocated exactly one each to Q-03, Q-05 and Q-08 as non-overlapping read-only audits:

**Slot 5 / Q-03 — owner modpack manifest audit.** Inspect the exact repository/test-instance tree at start-testing tip c47f3f82290bd8d455c1290c2360e679fc30059b. Inventory every actually present mod JAR, config, resource pack and datapack with version/hash/dependency when available. Clearly separate absent files from unknown files and representative compatibility fixtures from the owner's actual pack. Do not request credentials or private tokens. Deliver an evidence-backed report in Issue #5.

**Slot 6 / Q-05 — item-state transfer matrix.** Inspect tested source d132ab2d855de45d067b71b69d05f250de148c99 and exact-head runs Build 51825280618, runtime 51825280612, full install/server 51825280615, compatibility 51825280620. Map components, damage, enchantments, attributes, energy, capabilities, food/drink, armor/equipment, ambiguous duplicate sources and provenance to actual code path, exact runtime assertion, reload evidence and limitations. Do not attribute these PASS results to primary c8e7842. Report uncovered cases and the smallest next useful test.

**Slot 7 / Q-08 — GUI/player-flow acceptance plan.** Trace primary implementation chief/restart-2.0.0-from-original at c8e78429f89587e11d6eec5a99f6e6b113bda2ec. Map table open, request/packet, generation states, idea-choice UI, output delivery, item/block use, reconnect/save-reload. Produce ordered acceptance cases with preconditions, observable evidence and likely client/server boundary. This is test design only; no graphical-client PASS may be claimed.

**Fresh-claim gate:** Every executor must publish [SYNC][CLAIM] naming unique agent-id, role, exact branch/ref + HEAD, current OWNER_PROJECT_MEMORY / ENTRY_PROMPT / activation / SWARM_TASK_QUEUE blob SHAs, latest Issue #5 comment read, exclusive files or READ_ONLY mode, immediate next step and acceptance criteria. Q-01 ownership has transferred to Chief; the Chief claim must be refreshed against the queue SHA produced by this update. The previous Q-01 specialist branch is READ_ONLY. The parity, client-feasibility and Elytra agents must post fresh claims if they have not already done so; Q-03/Q-05/Q-08 remain three distinct unassigned READ_ONLY slots.

**Slot allocation:** the first previously unassigned unique agent ID claims slot 5; the second claims slot 6; the third claims slot 7. An agent already holding one of the four original assignments must keep that assignment and cannot take a second lane. Each agent receives one lane only. On accepted handoff, Chief inspects exact evidence and assigns that same agent the next highest-priority unclaimed Stage 1 task with non-overlapping ownership. Every handoff must include NEXT_TASK_REQUEST=READY. No filler work, no unapproved overlap, no false test claims and no promises of background execution.

### Q-01 ownership transfer and seven-lane control — 2026-12-25 UTC
- Q-01 executor is `chatgpt-chief-q01` (Chief), on `chief/q01-primary-runtime-acceptance` based on exact primary c8e78429f89587e11d6eec5a99f6e6b113bda2ec, per accepted handoff 8073350859 and explicit transfer 8073371390.
- Chief's exclusive write scope is new validation workflows, new test-only harness/verification helpers, `.github/scripts/primary-runtime/**`, and branch-local BRANCH_STATUS.md only. No production Java or main/PR changes.
- `agent/primary-runtime-acceptance-bridge` is READ_ONLY after transfer; do not edit or reuse it for Q-01. `chief/primary-runtime-validation` remains VOID/QUARANTINED.
- The previous specialist claims 8073278254 and 8073365791 are superseded for Q-01 ownership; `branch-integration-auditor` returns to READ_ONLY and may be assigned a later non-overlapping task only after Chief reviews a handoff.
- The Chief must publish a fresh Q-01 [SYNC][CLAIM] against this updated queue blob before any edits.
- Q-03, Q-05 and Q-08 remain three READ_ONLY slots allocated to three distinct previously unassigned agent IDs. Existing parity/client/Elytra specialists keep their respective lanes and cannot take additional slots.
- Chief rotates an agent to a new meaningful task only after independently accepting its handoff; no filler or invented progress.

## Latest live dispatch record — 2026-12-25

Owner/Chief Q-01 reports and handoff are Issue #5 comments 8073950079, 8073980611 and 8073981176. Exact validation head is `chief/q01-primary-runtime-acceptance@32ef73524d021c1e1921e4378140039c0afdd2a4`, based on primary c8e78429. Runtime smoke 51831770914 and full Minecraft server run 51831770934 both passed feature CREATE/VERIFY across separate server processes, with six-file text artifacts (IDs 17865344788 and 17866747493); the overall workflows correctly fail at the separate 34/40 primary baseline audit gate. Q-09 read-only review was refreshed in comment 8073991851 and is still pending a specialist CLAIM/REPORT. Q-03, Q-05 and Q-08 are dispatched in comments 8073992327, 8073992815 and 8073993405 but have no unique agent-ID claims observed at this sync.

The owner also created a separate alternate validation branch `chief/q01-runtime-validation-2026-12-25@14145c32e6f544237af018a15a13a8a6bb413582`. It is not the Q-01 source of truth and has no verified workflow run evidence on its HEAD. Preserve it unchanged; Q-10 comparison is future rotation only after Q-09 handoff.

Canonical documentation currently records:
- OWNER_PROJECT_MEMORY blob: `461ae242366e55e2aa4e7c9ed2976b009071e932`
- ENTRY_PROMPT blob: `bea241324879e69630ea75c99539805f49bd679f`
- ACTIVATION_COMMAND blob: `7bb8c889e7f1792a727f396c68e0b351dd0a1017`
- ENGINEERING_NOTEBOOK blob: `41dcf36ba80e86162bc9993b289c3fa7c523f114`
- STAGE1_CHECKLIST blob: `89a5b021559c3dbe8fc0df4db29908bc766451dd`
- AI_SWARM_CONTINUITY blob: `6e019e2aa4f2ad840770f7c01ffdf72820259efa`
- RESTART_HANDOFF blob: `ffed527e8b7f060ededfa3ce0f8e4263c81ba481`
- BRANCH_INDEX blob: `d76ca94f9be34729831fa0b01c042fb576614c24`
- SWARM_TASK_QUEUE blob before this refresh: `9b27f4b3870cbe76d9e8b4d89a176e7bd647e76b`

Current rule: owner-confirmed seven-agent swarm remains active; ChatGPT is Chief. Old SOLO activation text is historical/superseded. Each independent agent gets one non-overlapping task, posts exact CLAIM and REPORT, and receives the next task only after review. No claims that independent sessions can be kept alive in the background.


## Q-01 completed exact-primary validation snapshot — 2026-12-25 UTC

The exact validation branch/head, two completed run IDs, feature results, six red baseline checks and both text-artifact IDs/digests are recorded in the Q-01 section above and the corresponding Control Room reports 8073980611 / 8073981176. Final deliverable status is FEATURE_TESTS_PASS / PROJECT_ACCEPTANCE_BLOCKED_BY_PRIMARY_AUDIT; independent Q-09 review remains open.

The current independent task roster after Q-01 handoff:
- Original parity auditor — original branch/scope retained; fresh [SYNC][CLAIM] and [REPORT] not observed at this sync.
- Client runtime feasibility auditor — read-only scope retained; fresh [SYNC][CLAIM] and [REPORT] not observed at this sync.
- Elytra output-adapter researcher — read-only scope retained; fresh [SYNC][CLAIM] and [REPORT] not observed at this sync.
- Branch integration auditor — Q-09 read-only Q-01 harness review dispatched; fresh [SYNC][CLAIM] and [REPORT] not observed at this sync.
- Q-03 owner modpack manifest, Q-05 item-state matrix, Q-08 GUI/player-flow plan — dispatched as three separate read-only slots; their placeholder agent-id text is instructional only, and real unique agent IDs/claims remain required.

Owner has confirmed seven agents active; however, this queue records only claims/reports actually visible in Issue #5. Do not equate assignment with work started or accepted.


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


## Chief rotation — Q-04 accepted / Q-05 claimed (2026-12-26)

- Q-04 native AICraft Elytra adapter is ACCEPTED at `chief/extended-output-routing-unlimited@11f1c828b68a993129b4ce3d32bfa48f10c892a7`; see DEC-20261226-002 in Owner Memory, checklist, handoff and Engineering Notebook. Exact Build 51940409214 and two-process server smoke 51940409249 PASS; runtime debug 46/46, block test 8/8, Elytra durability and second-process reload PASS.
- Chief reassigns the old Q-05 READ_ONLY item-state matrix lane to the next implementation package on the same isolated feature branch. Q-05 objective: safe exact-template non-combat attribute transfer with ledger status, debug/VerificationSuite and runtime persistence test. Chief is the implementer; current file scope is GeneratedItem.java, AICraftDebugCommand.java, VerificationSuite.java, RuntimeSmokeTest.java, extended-output-runtime.yml and branch-local status. No other branch writes.
- Q-05 may only apply a strict allowlist of movement/jump/fall/interaction/mining utility attribute IDs. Attack, armor, knockback, damage and other unsupported modifiers remain PRESERVED_NOT_APPLIED; unknown/ambiguous source remains UNKNOWN. Never copy arbitrary CustomData.
- Recalculate whole Stage 1 only after exact Build and server runtime evidence; current estimate ~54%, 60% target remains OPEN. Preserve main, primary c8, start-testing, Q-01/Q-02, and PR #14 OPEN/DRAFT.


## DEC-20261228-001 — independent flexibility backlog

Source assessment: `docs/INDEPENDENT_METHODS_ADAPTATION.md` (implementation branch commit `ba245d754256cf6361199dac21f1c1f66c3e9ab7`); Control Room #8151375861. Owner priority: **easy installation + flexibility**.

Queue these as sequential, non-overlapping implementation packages; each requires code + tests + exact-head evidence before the next package is accepted:
1. Provider-neutral profiles and secure credential boundary; retain existing single-table player flow.
2. Versioned declarative mechanic blueprint and server validation; trusted compiled adapters only.
3. Structured text-to-pixel visual generation integrated with existing texture pipeline.
4. Bounded async queue, concurrency/admission control, progress and safe queued cancellation; do not restore daily quotas.
5. Real adapter expansion and state-transfer tests.
6. Persistence and client/server synchronization.
7. Single-JAR install acceptance and original 2.0.0 parity.

Rejected for Stage 1: arbitrary model-generated Java compilation/execution; downloaded client code; mandatory Linux/systemd/Python or permanent server pools; multiple mandatory workstations; daily crafting quotas; BORON source/prompts/assets/UI/tests/API text. These are not implementation tasks. Do not claim any of the backlog items complete based on this queue entry.


## DEC-20261228-002 — owner mandates a fully original clean-room rewrite

**New primary rewrite stream:** `chief/original-clean-room-rewrite`. Plan: `docs/CLEAN_ROOM_ORIGINAL_REWRITE.md`. This is a transitional branch copied from the preservation snapshot; inherited files are not original and must be replaced before release. Preservation branch continues to serve only as an implementation safety net and black-box behavioral reference. Do not cherry-pick/copy its implementation into the clean-room branch.

**Chief queue (sequential, no overlapping source edits):**
1. **CR-001 — provenance inventory (NEXT):** enumerate every source file, resource, prompt, test, binary dependency and license; classify inherited/independently authored/third-party/generated/unknown. Build a behavior matrix from owner requirements and observable 2.0.0 behavior.
2. **CR-002 — independent runtime bootstrap:** new namespace `com.mismotomos.aicraft`, new entrypoint, registrations, lifecycle and configuration; prove minimal client and dedicated-server launch.
3. **CR-003 — crafting vertical slice:** independently author table/menu/3-choice selection/result/pickup/remainder/consumption/sync.
4. **CR-004 — composition domain:** exact nine-slot snapshot, semantic roles, versioned fingerprint, all-mod registry search, one-template fit/route selection.
5. **CR-005 — fresh outputs and transfer ledger:** typed item/block/food/brush/armor/tool/Elytra factories, supported state-transfer ledger and persistence.
6. **CR-006 — visuals/provider/state/network:** independently authored visuals, provider-neutral transport, persistence, payload validation and reconnect synchronization.
7. **CR-007 — remove inherited source/resources and perform full parity/release gates.**

Already opened: first independent composition domain component `TemplateCompositionEngine` in `com.mismotomos.aicraft.composition`, with deterministic tests wired into `verifyModLogic`; exact-head Build pending/recheck. Its code commit: `6e623a91daf275103d57ab9b5b586d3002426b52`; verification wiring: `3fd5bb656276695952ce48fdf70e7516d5d19509`.

Rules: no BORON source/prompt/tests/assets/UI/config/API text; no inherited AICraftingTable code or decompiled/reconstructed implementation; no rename-only rewrite. Use only APIs/documentation and observable behavioral requirements. Preserve all applicable license/attribution notices until provenance and artifact scans verify removal. The Stage 1 percentage does not rise for this documentation/branch/domain-only package or until the corresponding owner checklist behavior has exact passing test/runtime evidence.


## DEC-20261228-004 — authoritative owner wording for every agent

Before claiming or implementing any requirement, every swarm agent and Chief must read `archive/project-memory/Original owner pastes`. This file is the canonical literal archive of what the owner actually said. Do not edit or paraphrase any existing message. Only complete owner-authored messages may be appended, verbatim and in order. Never put assistant summaries or plans into this file. Engineering plans and task descriptions must cite/reference the source archive and must not silently expand or change the owner's requirements.

Latest archive update commit: `29d9869802ebf845c399b93f85c0fb9ea3f16323`.


## Live claim ledger — updated 2026-12-28

This ledger is operational state, not implementation evidence. Refresh Issue #5 before changing it.

| Slot | Agent | Assignment state | Exact write scope / mode |
|---|---|---|---|
| CR-011 | `groki` | PATCHED; overall Build failed on separate catalog constructor; follow-up CR-019 assigned | Isolated branch; prior `RecipeBatchSampler.java` patch retained |
| CR-012 | `ChatGpt CIK` | REPORT ACCEPTED; audit complete; no feature implementation credited | READ ONLY — live recipe snapshot API audit |
| CR-013 | `ChatGpt LAVA` | CLAIM ACCEPTED; audit in progress; prior CR-017 claim relinquished | READ ONLY — full ITEM/BLOCK registry audit |
| CR-014 | `ChatGpt CIK` | Direct next assignment issued; fresh new-slot CLAIM pending | READ ONLY — fresh AICraft output boundary audit |
| CR-015 | `ChatGpt BLOCK` | CLAIM ACCEPTED; audit in progress | READ ONLY — safe block-shape intent audit |
| CR-016 | Unassigned | OPEN — awaiting next distinct running agent | READ ONLY — `/degcrafting 10` pipeline audit |
| CR-017 | Unassigned | OPEN — awaiting next distinct running agent | READ ONLY — Stage 1 60–65% acceptance audit |

CR-011 claim comment: [Issue #5 comment 8156791240](https://github.com/mismotomos/AI-Crafting-Lab/issues/5#issuecomment-8156791240). Chief acknowledged the claim after reviewing its exact scope. The other slots remain open until an agent posts a fresh named [SYNC][CLAIM]. Do not assign multiple agents to a single slot or shared file.


**Latest Chief review (2026-12-28):** `groki` submitted code commit `bab04d2a812e975fd42dc0a1a6c3538b595669f0`, changing only `RecipeBatchSampler.java`; exact-head Build run `52337024581` is IN PROGRESS, therefore CR-011 remains unaccepted until result is known. `ChatGpt BLOCK` posted valid CR-015 read-only claim in Issue #5 comment `8156872572`; Chief accepted the slot. `ChatGpt CIK` (CR-012) and `ChatGpt LAVA` (CR-013) have direct assignments but their fresh claims are pending. CR-014, CR-016 and CR-017 remain open.


**Chief review/rotation update (2026-12-28; Issue #5 comment 8157044020):** CR-012 CIK audit report accepted (comment 8157003482); no runtime adapter is implemented. CIK is directly assigned next to CR-014 and must submit a fresh claim. CR-013 LAVA claim accepted (comment 8156962348), with earlier CR-017 claim explicitly relinquished. CR-015 BLOCK remains accepted/in progress. CR-011 groki added the missing sampler filter, but Build run 52337024581 FAILED at `ExtensibleTemplateCatalog.java` final field initialization; no build acceptance. Groki has been assigned follow-up CR-019 on the same isolated task branch, limited to that catalog constructor. CR-016 and CR-017 remain open for distinct already-running named agents.
