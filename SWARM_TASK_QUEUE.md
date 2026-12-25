# AI-Crafting-Lab — Rolling Swarm Task Queue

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
| Original 2.0.0 parity auditor | Reconcile class/resource parity maps against primary source and reference evidence | `agent/2026-12-25-original-parity-audit`; only `docs/CLASS_PARITY.md` and `docs/RESOURCE_PARITY.md` | CLAIMED / awaiting report |
| Client runtime feasibility auditor | Assess legitimate authenticated graphical-client launch and owner-assisted test boundary | Read-only; no branch writes | CLAIMED / awaiting report |
| Branch integration / Q-01 bridge engineer | Exact-primary runtime acceptance bridge; keep primary production source separate from the start-testing world fixture | `agent/primary-runtime-acceptance-bridge`; only files listed in Issue #5 comment 8073245315; no production Java | ASSIGNED to `branch-integration-auditor`; branch at exact primary base `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`; prior CLAIM 8073278254 is STALE (older queue SHA); awaiting fresh [SYNC][CLAIM] against current memory/prompt/queue before edits |
| Elytra output-adapter researcher | Research 1.21.1 / NeoForge 21.1.268 trusted Elytra adapter contract and tests | Read-only; no source writes | CLAIMED / awaiting report |
| Q-03 — owner modpack manifest audit | Read-only inventory of present mod JARs, configs, resource packs and datapacks on `start-testing` @ `c47f3f82290bd8d455c1290c2360e679fc30059b`; distinguish absent/unknown inputs and representative fixtures from the owner's actual pack | READ ONLY; no branch writes | AWAITING first previously unassigned unique agent-id [SYNC][CLAIM] |
| Q-05 — item-state transfer matrix | Read-only evidence matrix against tested source `d132ab2d855de45d067b71b69d05f250de148c99` and exact workflow runs 51825280618 / 51825280612 / 51825280615 / 51825280620; do not attribute those results to primary | READ ONLY; no branch writes | AWAITING second distinct previously unassigned unique agent-id [SYNC][CLAIM] |
| Q-08 — GUI/player-flow acceptance plan | Read-only ordered acceptance plan against primary `chief/restart-2.0.0-from-original` @ `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`; trace table open through player output/use and reconnect/save-reload | READ ONLY; no branch writes | AWAITING third distinct previously unassigned unique agent-id [SYNC][CLAIM] |

Chief is also actively reviewing integration; Chief's work is not counted as one of the seven independent agents.

## Rolling backlog — next tasks after current assignments

These are queued candidates, not permission to start overlapping work. Chief assigns each only after checking dependencies, current heads and active file ownership.

### Q-01 — Run runtime acceptance on the exact primary implementation
**Priority:** Critical  
**Dependency:** Chief's read-only branch-integration audit has been reported and accepted as the prerequisite (Issue #5 comments 8073206880 and 8073247558).

**Current assignment:** Owner/Chief assigned this package to `branch-integration-auditor` on `agent/primary-runtime-acceptance-bridge` (Issue #5 comment 8073245315), reaffirmed by the latest seven-lane Chief dispatch (Issue #5 comment 8073346980). The branch remains at exact primary base `c8e78429f89587e11d6eec5a99f6e6b113bda2ec`. The previous CLAIM 8073278254 is stale because it names the earlier task-queue SHA; a fresh [SYNC][CLAIM] must cite current OWNER memory `395f9eee969fd6ebe45249fa983cd3b4b5188f49`, ENTRY prompt `bea241324879e69630ea75c99539805f49bd679f`, and this current queue blob before any file edit. The latest owner instruction explicitly retains this specialist as the sole Q-01 executor; Chief does not own its implementation files.

**Superseded duplicate:** `chief/primary-runtime-validation`, introduced by Issue #5 comment 8073270205, is VOID/QUARANTINED by correction 8073294528. It remains at the primary base and must not be used, edited, merged or treated as a second Q-01 assignment.

**Exclusive ownership:** `.github/workflows/runtime-smoke.yml`, `.github/workflows/full-minecraft-runtime.yml`, `.github/workflows/mod-compatibility.yml`, optional new `RuntimeSmokeTest.java`, test-only `VerificationSuite.java` wiring, and optional `.github/scripts/primary-runtime/**` only. No production Java changes. If a primary-source correction is necessary, stop and request a separate Chief handoff.  
**Purpose:** obtain honest runtime evidence for the code on PR #14 rather than transferring `start-testing` PASS claims to a divergent branch.  
**Possible ownership:** a fresh isolated validation branch based on the exact primary SHA; CI workflow/test-harness files only, with narrowly reviewed source adaptations if required.  
**Acceptance:** Build + NeoForge runtime CREATE/VERIFY + full MC 1.21.1 / NeoForge 21.1.268 server install/boot on the exact SHA; report any code/runtime divergence. Do not merge or modify `main`.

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

**Fresh-claim gate:** Every executor must publish [SYNC][CLAIM] naming its unique agent-id, role, exact branch/ref and HEAD, current OWNER_PROJECT_MEMORY / ENTRY_PROMPT / SWARM_TASK_QUEUE blob SHAs, latest Issue #5 comment read, owned files or read-only mode, and acceptance criteria. The Q-01 claim 8073278254 referenced an older task-queue blob and must be refreshed against the current queue before edits. The parity, client-feasibility and Elytra agents must also post fresh claims if they have not already done so.

**Slot allocation:** the first previously unassigned unique agent ID claims slot 5; the second claims slot 6; the third claims slot 7. An agent already holding one of the four original assignments must keep that assignment and cannot take a second lane. Each agent receives one lane only. On accepted handoff, Chief inspects exact evidence and assigns that same agent the next highest-priority unclaimed Stage 1 task with non-overlapping ownership. Every handoff must include NEXT_TASK_REQUEST=READY. No filler work, no unapproved overlap, no false test claims and no promises of background execution.

### Q-01 claim freshness and branch quarantine
- Canonical Q-01 executor remains `branch-integration-auditor` on `agent/primary-runtime-acceptance-bridge`, per Issue #5 comments 8073245315 and 8073346980.
- Claim 8073278254 predates the current owner-memory/queue SHA and is stale; no file edits are authorized until the agent posts a refreshed [SYNC][CLAIM] against OWNER memory `395f9eee969fd6ebe45249fa983cd3b4b5188f49`, ENTRY prompt `bea241324879e69630ea75c99539805f49bd679f` and current queue SHA.
- The duplicate branch `chief/primary-runtime-validation` from comment 8073270205 is void/quarantined by comment 8073294528. Do not edit or use it.
- Q-03, Q-05 and Q-08 are read-only slots allocated in order to the first, second and third distinct previously unassigned agent IDs. Existing four specialists keep their one existing scope and cannot claim an additional slot.