# Branch status — start-testing

**Role:** persistent Minecraft test instance + runtime integration branch for AI-Crafting-Lab.  
**Current tested code/workflow HEAD:** `d132ab2d855de45d067b71b69d05f250de148c99` (latest exact-head Build, runtime smoke, full install/server, and representative compatibility workflows PASS).  
**Current test candidate:** `d132ab2d855de45d067b71b69d05f250de148c99`; the latest change is a test-contract correction for persistent BrushItem archaeology loot, not a production BrushItem implementation change.  
**Target:** Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21.  
**Rule:** main untouched; PR #14 remains Draft; never merge without explicit owner approval.

## Owner-supplied Minecraft instance

- The unpacked instance and original world remain under minecraft/; minecraft/saves/testing/level.dat exists.
- The duplicate root uploads minecraft.zip and minecraft.rar were removed as requested; neither is reintroduced.
- The original world is not used as a writable server save in automated tests. Workflows create a disposable copy named testing in their isolated server directory.
- The tracked branch contains the owner-supplied instance data/world, but does not contain a complete downloadable copy of Mojang assets, libraries, or the official client JAR. Those files are downloaded into the ephemeral GitHub Actions runner for actual verification; they are not committed or redistributed through public artifacts.
- No AICraft JAR is committed under minecraft/mods/. The exact candidate JAR is installed into the ephemeral client/server mods folders during the full-runtime workflow.

## Full Minecraft client files + standalone server — PASS

**Exact-head full-runtime workflow:** 51787530452  
**Exact-head regular Build:** 51787530449  
**Tested HEAD:** 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0

The full-runtime workflow completed SUCCESS. Verified evidence:

1. Vanilla Minecraft 1.21.1 client JAR and version metadata downloaded.
2. Libraries directory present; asset index present; 3,890 asset objects downloaded. All asset inventory checks PASS.
3. User testing world file preserved; automated server uses a disposable copy.
4. Official NeoForge 21.1.268 installer downloaded from Maven; its SHA-256 matched the official sidecar.
5. Official NeoForge client profile installed at minecraft/versions/neoforge-21.1.268.
6. AICraft built against exact NeoForge 21.1.268; Gradle reported BUILD SUCCESSFUL.
7. Official installer created standalone NeoForge 21.1.268 server files.
8. The same AICraft 2.0.0 JAR installed in the ephemeral test client's mods folder and standalone server mods folder.
9. Server properties use online-mode=true.
10. Installed standalone server loaded aicraft-2.0.0.jar; log identified AI Crafting Table 2.0.0 and NeoForge 21.1.268 for Minecraft 1.21.1.
11. Server reached Done (0.845s), accepted the normal console stop command, and saved chunks for Overworld, Nether and End. The workflow emitted SERVER_BOOT_AND_GRACEFUL_STOP_PASS.
12. All 17 full-runtime workflow steps completed successfully.

This proves a real installed NeoForge dedicated-server boot using the supplied world copy and AICraft mod. It is not a graphical client/player test. The complete vanilla client file/asset base and NeoForge profile were installed on the CI runner, but no authenticated graphical launcher session was available; no player login, connection, crafting GUI, or external provider response was tested. Do not request or store account credentials, fabricate a profile, or disable online-mode.

Official Minecraft assets, libraries, and client/server binaries must not be committed or redistributed through public artifacts. Only text evidence/logs/checksums are uploaded.

## Independent AICraft runtime gate — FAIL

**Exact-head runtime smoke:** 51787530435  
**Build:** 51787530449 PASS  
**Runtime result:** server itself reached Done (0.545s) with online-mode=true, but AICraft debug audit failed at 34/40.

Six remaining failed live checks:

1. Accept three arbitrary untagged distinct material Item identities.
2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
4. Verified Elytra flight capability is described in item Lore.
5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.

The audit still reports 47/47 resources found and runtime catalogue 1,347 items / 1,067 blocks PASS. The smoke harness aborts after the six red checks, before its controlled 3x3 recipe, fresh AICraft block result, FakePlayer placement, and save/reload verification. Block crafting/placement/persistence remain NOT VERIFIED.

## Readiness decision

**The full Minecraft file installation and standalone server boot path are READY and PASS. The AICraft gameplay/runtime acceptance gate is NOT READY.**

Do not package this as a tested release or tell the owner that generated block crafting works. Next work is to investigate/fix the six exact live audit failures, rerun the real-server CREATE/VERIFY harness until the audit passes, and then complete controlled block craft, placement and save/reload tests. Only after those pass should the exact tested JAR be installed into the tracked minecraft/mods/ folder and the clean owner test package be prepared.




## DEC-20261225-018 — full Minecraft client/server verification and project percentage (2026-12-25)

- Branch HEAD used by latest workflow: `eefff716470638d0f854110450aef6d565858539`. Source candidate remains `256844e64b0f25de108731f3ee7a73472cfdbf8e`; latest workflow commits are environment/verification and documentation changes, not gameplay-feature progress.
- **Full install + standalone server PASS:** run [51788154528](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154528). Minecraft 1.21.1 client JAR, version metadata, libraries, assets (3,890 objects), NeoForge 21.1.268 client profile and AICraft JAR staging passed. Official standalone server loaded AICraft with the disposable `testing` world and online-mode=true, reached Done, stopped normally, and saved world dimensions.
- **Graphical client NOT TESTED:** workflow explicitly says authentication and interactive GUI launch were not attempted. No main menu/player login/client resource-rendering/server join/GUI/AI provider is claimed. Installation is not client launch.
- **Gameplay audit FAIL:** run [51788154524](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154524); dedicated server reached Done but in-game audit returned 34/40 PASS. Failures: (1) three arbitrary untagged distinct materials, (2) BlockItem/BLOCK/legacy/TNT catalogue behavior, (3) enchanted-book Efficiency transfer, (4) Elytra Lore, (5) staff/wand focus + shaft/handle roles, (6) trusted output adapter fresh AICraft output + unknown ID rejection. Audit aborts before controlled block craft, placement and save/reload; those remain NOT VERIFIED.
- Full owner-list Stage 1 estimate remains **~52%**, not 34/40 = 85%. Environment and test harness setup do not increase feature completion.
- Keep original owner save intact; tests use disposable copies. Do not request/store/bypass account credentials. PR #14 remains Draft; `main` untouched.

### Owner's new explicit reporting requirements
1. Give the completion estimate against all canonical Stage 1 requirements, not only the debug suite.
2. Report full vanilla client files/assets, NeoForge profile install, actual client launch, player GUI, dedicated server boot and gameplay tests as separate statuses.
3. Include the standalone server test and its world-save result in each runtime readiness assessment.
4. Never state that the client ran unless the graphical Minecraft process actually launched and reached an observable client state.
5. Continue writing every new owner requirement, validation result, defect, failed attempt and limitation into canonical project memory and Issue #5.


## DEC-20261225-019 — owner target 60% / stricter exact-shape runtime checks (2026-12-25)

- Owner requested >=60% **of the full Stage 1 requirements**, not of the 40-case self-test. Last confirmed full-list estimate is ~52%; no percentage increase is claimed from adding tests alone.
- Baseline HEAD `32f4cd5d1101fb5113569a499bee4299940f3d6b`: Build, runtime smoke and full Minecraft + NeoForge standalone-server workflows passed. Live audit was 39/40, with staff/wand focus/role diagnostics the remaining red. Single cube output passed actual useOn placement and save/reload. Six shape outputs were created/stored and reloaded but had not each been placed.
- Candidate code commit: `3d623e32565f7fe6f9095fc4605da5fba20a4673`. Changes: effective-attribute staff/wand focus filter + richer diagnostics; each of six supported block shapes now goes through real useOn placement and placed BlockEntity save/reload checks; runtime workflow independently hard-gates the full debug audit and CREATE/VERIFY shape lifecycle.
- Exact-head runs: Build [51797691043](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797691043), runtime [51797690513](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797690513), full Minecraft/NeoForge server [51797690509](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797690509). All were in progress at this status update; update with final outcomes before any pass claim.
- Test evidence baseline: run [51797329717](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51797329717) had successful block create/reload and six shape inventory/template/texture checks, but full audit was 39/40. It is not proof of six independent placements or full audit pass.
- Never mark CI green if DEBUG AUDIT FAILED; the new workflow should fail unless DEBUG AUDIT PASSED in both create and verify runs.
- Original world remains protected by disposable test-world copies. main untouched; PR #14 remains Draft.


## DEC-20261225-020 — exact-head runtime acceptance and current limits

- HEAD: `692cbcd7bb1a2eb16b13db8ee354ba7552513882`.
- Build [51803631234](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631234) PASS; runtime smoke [51803631246](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631246) PASS; full Minecraft 1.21.1 files/profile + NeoForge 21.1.268 standalone server [51803631162](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631162) PASS.
- Live debug audit 41/41 and DEBUG AUDIT PASSED in both CREATE/VERIFY.
- Closed live checks include six generated block shapes individually placed and restored, food/drink outputs, energy transfer/ambiguity, repeat concept SavedData and enchantment/durability transfer/restore (Efficiency III, Unbreaking II, Mending I, 390/1561).
- Root fix: token-aware original-name parsing prevents `pickaxe` from accidentally requesting axe mining; English/Russian positive/negative checks are included.
- Brush runtime use remains **NOT TESTED**: explicit `BRUSH_RUNTIME_NOT_TESTED_SKIPPED` marker replaces a false green gate while the optional diagnostic remains in source.
- Graphical client launch, player GUI, external AI provider, multiplayer/reconnect and full original 2.0.0 parity remain NOT TESTED.
- Whole Stage 1 estimate remains ~52%; 60% target open. main untouched; PR #14 Draft.


## DEC-20261225-021 — accepted craft-example retrieval verified

- HEAD `d799f0f9f9484b3a82744694bbed51de3537b2fe`.
- Build [51805706690](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706690) PASS; real NeoForge runtime [51805706751](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706751) PASS; full Minecraft 1.21.1/NeoForge 21.1.268 install + standalone-server boot [51805706739](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706739) PASS.
- `CraftVariationHistorySavedData` extends existing history to schema v2 with backward-compatible v1 loading and per-player accepted item-craft examples; each example includes exact nine-slot identity/class/count/damage/role/component/tag evidence, plus recipe/output/design/variation metadata.
- Bounded retrieval supplies at most 3 examples and ranks exact positional fingerprint, shape, positional IDs and common ingredients.
- Runtime exact recipe: 2 examples, score 150; moved-slot recipe: score 35. After second server process reload both full nine-slot snapshots restored.
- Local GPT prompt JSON self-tests passed in CREATE and VERIFY. Prompt labels historical mechanic status as not evidence. Public legacy proxy request unchanged.
- Package I is PARTIAL / VERIFIED, not complete. Gold+gold+rails owner scenario, global dataset, millions corpus, licensing/privacy/provenance catalogue, model training/evaluation, block retrieval and legacy proxy context remain OPEN.
- Overall Stage 1 remains ~52%; 60% target open.


## DEC-20261225-022 — item + block craft-example retrieval and full exact-head runtime acceptance

Exact tested HEAD: `4516f9b5910574d8c5dd8ccd6152702f5704f2d6`.

All three exact-head workflows **PASS**:
- Build [51810281074](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51810281074)
- Real NeoForge CREATE/VERIFY smoke [51810281055](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51810281055)
- Full Minecraft 1.21.1 client-file/profile install + NeoForge 21.1.268 standalone-server install/boot [51810281031](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51810281031)

Runtime smoke evidence:
- Live AICraft debug audit **41/41 PASS** and `DEBUG AUDIT PASSED` in both CREATE and VERIFY server processes.
- Accepted block result `runtime_smoke_stone` is stored as `outputKind=BLOCK`, template `minecraft:stone`, nine recipe slots and visual description. `BLOCK_CRAFT_EXAMPLE_CREATE_PASS` and `BLOCK_CRAFT_EXAMPLE_RELOAD_PASS` both emitted after the second server process reload.
- The accepted block example is serialized through the block-jury visual-only prompt self-test after creation and reload. The prompt marks historical examples as untrusted visual context, never mechanic evidence, and requires original composition/no sprite-copy/collage.
- Previously verified item craft-example retrieval remains passing: exact vs moved recipe scoring, full slot evidence and prompt JSON before/after reload. Owner scenario `gold + gold + rails` passes with warm gold-metal palette and rail-inspired line-motif description; exact similarity 150, related moved-layout similarity 20.
- Same-concept variants indices 1/2 restore; next index 3 with both previous variants.
- All six generated block shapes individually place through `ItemStack.useOn` and retain template/mechanic metadata after restart.
- Food/drink state passes; energy transfer 735/1200 -> 785/1200 passes after restart; ambiguous two-source case remains UNKNOWN/no capability; enchanted tool state/durability passes.
- Full installed standalone server booted AICraft 2.0.0 against a **disposable copy** of the owner's `testing` world, reached `Done`, stopped gracefully and saved all dimensions. The full install workflow also verified Minecraft 1.21.1 client files/assets and the official NeoForge 21.1.268 profile.

Implementation changes included: SavedData v3 with backward-compatible item-kind fallback for older records; explicit ITEM/BLOCK output kind; generated-block visualDescription preservation into the block output's AICraft metadata; accepted block results recorded only after the crafting table arms/accepts them; per-player retrieval supplied to local item and block prompts; public proxy request/fallback remains unchanged.

Package I is now **PARTIAL / VERIFIED for accepted item and block examples**, not complete. Still OPEN: million-example corpus, global/cross-player dataset, dataset provenance/licensing/privacy, training, model/version/evaluation, visual-quality comparison against real AI results, retrieval cards/GUI and legacy-proxy retrieval extensions.

Limitations remain distinct: no authenticated graphical client launch, player login, crafting GUI interaction, external AI provider response/image, multiplayer/reconnect, or full original 2.0.0 gameplay parity. The actual vanilla archaeology use of the BrushItem remains explicitly NOT TESTED (the smoke workflow logs `BRUSH_RUNTIME_NOT_TESTED_SKIPPED`).

Whole Stage 1 estimate may move from ~52% to approximately **53%** because accepted block-example retrieval is a real feature now runtime verified. This is not 60%; the owner target remains >=60%. Build/test infrastructure alone is not counted. `main` untouched; PR #14 remains Draft.


## DEC-20261225-024 — repeat-concept candidate not yet accepted (2026-12-25)

Candidate HEAD: `b3bca4afcfcbc15e50e3aba74156347b9a803630` (`fix(variations): capture resolved repeat concept as final lambda value`).

Exact-head workflow results:
- Build [51812400464](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51812400464) FAIL.
- NeoForge runtime smoke [51812400418](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51812400418) FAIL.
- Third-party compatibility [51812400560](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51812400560) FAIL before its server compatibility stage.
- Full Minecraft install/server runtime [51812400428](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51812400428) FAIL before client/server installation stages.

All four workflows stop in the shared Gradle `:verifyModLogic` gate. The observed assertion is `Repeated-recipe ideas are not constrained to the last accepted concept and output kind.`, thrown by `VerificationSuite.verifyRuntimeSmokeVariationHistory` at line 569. The current evidence identifies the failing contract assertion; it does not yet isolate which expected prompt/source condition is missing. Do not label this an actual client/server runtime failure: the downstream workflows did not get that far.

The last accepted full Stage 1 estimate remains approximately **53%** (DEC-20261225-022). No percentage increase is credited to this candidate until the repeat-concept contract passes on an exact tested HEAD. The owner's >=60% target remains OPEN. Earlier passing baseline `4516f9b5910574d8c5dd8ccd6152702f5704f2d6` remains the last fully green exact-head baseline, not the current branch tip.

The graphical Minecraft client, authenticated player login, player GUI interaction, exact owner modpack and real gameplay acceptance gates remain NOT TESTED / OPEN. `main` remains untouched; PR #14 remains Draft.


## DEC-20261225-025 — repeat-concept workflow failure isolated to stale source assertion (2026-12-25)

Follow-up source inspection on candidate HEAD `b3bca4afcfcbc15e50e3aba74156347b9a803630` resolved the immediate cause of the four workflow failures recorded in DEC-20261225-024.

The failing VerificationSuite assertion expects the exact source line:
`if (!previousConcept.isBlank()) variationConceptName = previousConcept;`

The current production source in `SSelectIdeaPacket.java` instead uses:
`if (!previousConcept.isBlank()) resolvedVariationConceptName = previousConcept;`

The new local name is part of the preceding fix that captures the resolved concept as a final lambda value. The remainder of the source contract checks in `VerificationSuite.java` are present in `GPTIdeaGenerator.java`: `buildRepeatVariationContext(exampleContext)`, `CONTINUE_LAST_ACCEPTED_CONCEPT`, `required_output_kind`, `same_concept_only`, and `latestExactExample`.

Therefore the observed `:verifyModLogic` failure is a **stale source-test literal** (test expects the old variable name), not evidence that the actual concept-continuity implementation is broken. The four workflows all stop at this shared gate, so they do not represent four independent runtime failures. Fix the assertion to verify the current resolved-variable flow (prefer structural/behavioral evidence over a fragile exact local-variable name), then rerun exact-head Build, runtime smoke, third-party compatibility and full Minecraft install/server workflows. Do not mark the candidate accepted until the reruns pass.

This diagnosis does not yet raise whole Stage 1 completion above the last accepted ~53%. It removes a false blocker only; repeat-idea runtime behavior, owner live test, full original 2.0.0 parity, remaining state-transfer work, brush use, graphical client/GUI and actual owner modpack remain separate acceptance items.


## DEC-20261225-026 — native BrushItem archaeology use and persistent-loot reload VERIFIED (2026-12-25)

**Claim:** CHIEF / SOLO (`chatgpt-chief-solo`)  
**Branch / exact tested HEAD:** `start-testing` / `d132ab2d855de45d067b71b69d05f250de148c99`  
**Canonical owner-memory blob at synchronization:** `cf82351ba1b862a668b3e0c881be4c6e76d050cc`  
**Entry-prompt blob at synchronization:** `d7511bc8690b997180ba8057991ed01f4074db73`  
**Latest Issue #5 synchronization comment:** `8073012488`

### Exact-head workflow results

All four workflows completed with conclusion **success** on the exact HEAD above:

- Build: [51825280618](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51825280618).
- NeoForge CREATE/VERIFY runtime smoke: [51825280612](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51825280612).
- Full Minecraft 1.21.1 install + NeoForge 21.1.268 standalone-server boot: [51825280615](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51825280615).
- Representative third-party mod compatibility: [51825280620](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51825280620).

### Native brush evidence

The opt-in test ran in a real NeoForge server against a disposable copy of the owner's supplied `testing` world. The generated output was a fresh `MainBrushItem`, not `Items.BRUSH`. The real inherited BrushItem use path was accepted; its native use tick targeted the expected suspicious-gravel block and produced archaeology loot `minecraft:oak_hanging_sign`. CREATE emitted `BRUSH_CREATE_PASS`.

A separate server process then reloaded the saved world. The chest still contained the generated AICraft brush with its identity, template, recipe and native brush properties, and the suspicious-gravel block entity still contained the generated archaeology loot. VERIFY intentionally checks the persistent loot, not transient `hitDirection` animation state. It emitted `BRUSH_RELOAD_PASS`; the workflow required both CREATE and VERIFY markers.

The live AICraft debug audit reported **41/41 PASS** and `DEBUG AUDIT PASSED` in both CREATE and VERIFY processes. The block self-test reported **8/8 PASS**.

### Other gates and limits

- Build/source regression verification: **PASS**.
- Representative mod-server CREATE + reload with pinned JEI, Curios API, Waystones, Balm and mezz_config fixtures: **PASS**. This is not the owner's complete modpack.
- Full Minecraft 1.21.1 client-file/assets and NeoForge 21.1.268 client-profile installation: **PASS** on the workflow runner.
- Standalone dedicated server with AICraft and a disposable supplied-world copy: **PASS**; it reached `Done`, stopped gracefully and saved the world.
- Graphical client launch, authenticated player login, GUI/table interaction, external AI provider response/image, actual owner modpack, multiplayer/reconnect, client rendering/sync and full original AICraftingTable 2.0.0 behavior parity: **NOT TESTED / OPEN**.

This closes the focused server-side native BrushItem CREATE/VERIFY test. It does not prove graphical-client or real-player GUI acceptance. This was a test-harness/verification correction, so the full Stage 1 estimate remains **approximately 53%** and the owner's 60% target remains open. `main` is untouched; PR #14 remains Draft.


## DEC-20261229-CLIENT-001 — canonical full client + server test lane

- Minecraft launch is restricted to this branch: `start-testing`. Feature/development branches may build, but must not boot a Minecraft client or server.
- The full-runtime workflow now includes the real graphical NeoForge 1.21.1 client, NeoForge 21.1.268 client profile, and standalone dedicated server. The same freshly built AICraft JAR is copied to both and compared byte-for-byte.
- The workflow launches the client under Xvfb/software OpenGL, Quick-Play connects to the dedicated server at `127.0.0.1:25565`, waits for the generated test username to appear in the server's `joined the game` log, captures screenshots, then flushes the world save and stops the server.
- The first server boot/reload tests keep `online-mode=true`. Only the final disposable local CI server pass switches to `online-mode=false` and binds to `127.0.0.1` for the synthetic launcher test identity; no Microsoft account token or password is used.
- Microsoft account authentication and manual AICraft table/recipe GUI interaction remain separate NOT_TESTED checks.
- Exact-head Build and full client/server runtime evidence for the commit containing this change must be checked before recording PASS.


## DEC-20261229-MODS-001 — user mod upload folder

- User-uploaded additional Minecraft mod JARs belong in `minecraft/mods/` on `start-testing`.
- Full-runtime test stages each uploaded JAR into both the graphical client and disposable dedicated server; it compares bytes and fails on a conflicting same-name JAR instead of overwriting.
- User config files tracked under `minecraft/config/` are copied into the disposable server config before boot.
- User world datapacks may be tracked under `minecraft/saves/testing/datapacks/`; the runtime copies the testing world to a disposable server world.
- Do not delete these folders or any supplied archive/config/world/mod content during branch cleanup.

## ACCEPTANCE UPDATE — 60% Stage 1 checkpoint (2026-12-29)

**Exact tested HEAD:** `6857d9d2a65ba3dd39d172e2b6a447b4ca6edbeb`

| Gate | Workflow | Result |
|---|---:|---|
| Java 21 / NeoForge build | [52513688344](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688344) | PASS |
| Dedicated-server CREATE + second-process VERIFY, 41/41 debug audit, six block shapes | [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555) | PASS |
| Representative third-party compatibility set | [52513688258](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688258) | PASS |
| Full MC 1.21.1 / NeoForge 21.1.268 install + dedicated server + graphical client join | [52513688377](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688377) | PASS |

### Stage 1 features accepted at this checkpoint
- The six previously red runtime-audit areas now pass: arbitrary untagged distinct material acceptance; correct BlockItem/BLOCK/legacy/TNT handling; enchanted-book Efficiency transfer; correct UNKNOWN Lore for unsupported Elytra; staff/wand focus + shaft/handle roles; fresh trusted output adapter with unknown-template rejection.
- Live debug audit: **41/41 PASS** and `DEBUG AUDIT PASSED` in both CREATE and second-process VERIFY.
- All six generated block shapes (cube/slab/stairs/fence/wall/cross) use real `ItemStack.useOn`, create exact `AIBlockEntity` metadata and survive second-process reload.
- Q-05 independent utility-attribute adapter added: unique exact source slot, non-combat allowlist, APPLIED read-back, explicit field ledger, fail-closed ambiguity/unknown handling, and no generic CustomData copy. First process emitted `CREATE_PASS` with movement-speed modifier amount 0.05 from `minecraft:paper` slot 4; second process emitted `RELOAD_PASS` after saved-world reload.

### Honest boundaries
- The full graphical client launched and joined the localhost server using a synthetic offline test identity. Microsoft authentication and manual AICraft table/idea-selection/player crafting are still NOT TESTED.
- Mod compatibility used a representative pinned set, not the owner's full 172-mod pack.
- Real external provider response/image and visual review in a real player session remain NOT TESTED.
- Brush archaeology use through an actual graphical player remains NOT TESTED; the current brush runtime diagnostic uses FakePlayer.
- Full original 2.0.0 parity, remaining state-transfer fields/foreign capabilities, complete template-search UI, provider-neutral layer, large craft corpus/training/evaluation, and clean-room removal/provenance of inherited source/resources remain open.

**Whole Stage 1 estimate: approximately 60%.** This is an evidence-backed whole-list estimate after accepting the specific feature packages above; it is not the 41/41 test ratio. Stage 1 remains **INCOMPLETE**; Stage 2 is not authorized. Canonical checklist and engineering notebook are updated on `archive/project-memory`. `main`, PR #14 and preservation branches remain untouched.

## Q-05 NORMAL ITEM RESULT INTEGRATION — VERIFIED (2026-12-29)

**Exact tested code HEAD:** f318c610944d35df585ecc32a26cf3ca442637a7
**Exact tested environment:** Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21.

### Implementation
- SSelectIdeaPacket.applyGeneratedResult now calls Stage1UtilityAttributeTransfer.applyGeneratedOutput for newly generated ordinary item outputs after the generated stack has received its server-authored AICraft identity and before the output is registered/armed in the crafting table.
- The adapter reads the selected template registry ID from the generated stack's aicraft.templateRegistryId; it does not trust a client-supplied template ID. The selected ID must resolve to exactly one of the nine authoritative recipe slots.
- Generated block outputs and identity-preserving special-book operations are excluded. Armor outputs keep their dedicated armor adapter.
- The existing native GeneratedItem attribute-state path is preserved. When an exact allowlisted utility modifier is already present on the fresh output, Q-05 reads it back and records APPLIED without appending a duplicate. Missing allowlisted values can be added by Q-05. Non-allowlisted entries remain outside Q-05's own transfer allowlist; this does not remove existing legacy attribute behavior.
- Acceptance covers the normal AICraft result-stack identity contract, independent Stage 1 output, exact existing-modifier/no-duplicate, absent/ambiguous source and unsupported combat modifier cases. First server process saves both result forms; second server process reloads and verifies them.

### Exact-head gates
| Gate | Run | Result |
|---|---:|---|
| Java 21 / NeoForge build | [52575763136](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763136) | PASS |
| Real dedicated-server runtime smoke, 41/41 debug audit, block shape CREATE/RELOAD | [52575763103](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763103) | PASS |
| Representative third-party mod server compatibility + reload | [52575763134](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763134) | PASS |
| Full Minecraft 1.21.1 / NeoForge 21.1.268 install, server CREATE/RELOAD, graphical client join/save/stop | [52575763119](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763119) | PASS |

Full-runtime logs require both NORMAL_FLOW_CREATE_PASS and NORMAL_FLOW_RELOAD_PASS before the run can pass. The graphical client joined the isolated localhost server using a synthetic offline CI identity. Microsoft authentication and manual AICraft table GUI / player-driven crafting remain NOT TESTED. Third-party compatibility is a pinned representative set, not the owner's complete modpack. The archaeology-brush server diagnostic still uses FakePlayer, not a real graphical player.

**Whole Stage 1 estimate remains approximately 60%.** This remains an evidence-backed whole-checklist estimate, not the 41/41 test ratio. The Q-05 normal result adapter is now wired and server-verified; this evidence does not close manual GUI acceptance, original 2.0.0 parity, remaining state-transfer work or clean-room provenance. Stage 1 remains INCOMPLETE; Stage 2 is not authorized. main, PR #14, preservation branches and the owner's source testing world/configs/mods/archives remain untouched.
## ACCEPTANCE UPDATE — Stage 1 approximately 70% (2026-12-31)

**Exact tested code HEAD:** `bcb1bdd392da6cd817e7d6dbe002fdfc3094728f`.

| Gate | Exact tested code HEAD | Run | Result |
|---|---|---:|---|
| Java 21 / NeoForge build | `bcb1bdd392da6cd817e7d6dbe002fdfc3094728f` | [52880775584](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775584) | PASS |
| NeoForge runtime smoke, 41/41 debug audit, brush + six block shapes CREATE/RELOAD | same | [52880775596](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775596) | PASS |
| Representative third-party mod server compatibility + reload | same | [52880775586](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775586) | PASS |
| Full Minecraft 1.21.1 / NeoForge 21.1.268 install, server CREATE/RELOAD, graphical client join/save/stop | same | [52880775580](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775580) | PASS |

Newly verified on this exact code HEAD:
- Real energy state transfer: CHARGED / EMPTY / NO_CAPABILITY / UNKNOWN, with fail-closed invalid reads, output EnergyStorage read-back and two-process SavedData verification (735/1200, 0/1200, no capability).
- Visual Architect: native 16×16 / 24×24 / 32×32 PNGs saved in the world with dimension/reason/hash metadata, second-process file/metadata reload and graphical client login texture sync for all three sizes.
- Native AICraft Elytra: explicit exact-template adapter, fresh `AICraftElytraItem` preserving vanilla Elytra class hooks, chest slot, 432 durability and single-stack semantics; partially damaged flight hooks verified, broken stack rejected; source template/damage provenance and second-process reload pass.
- Existing checks remain green: 41/41 runtime self-test, DEBUG AUDIT PASSED, block self-test 8/8, six block-shape CREATE/RELOAD and brush CREATE/RELOAD.

Full client/server was a synthetic offline CI login, not Microsoft authentication or owner GUI acceptance. Compatibility used a pinned representative mod fixture, not the owner's complete modpack. Brush is still a FakePlayer server diagnostic. Owner visual review/external AI provider, manual AICraftingTable UI/player craft, original 2.0.0 parity, remaining state/capability adapters, reconnect/multiplayer, and explicit multi-variation selection remain open.

**Whole Stage 1 estimate: approximately 70%.** Package-level whole-list estimate; not the 41/41 ratio. Stage 1 INCOMPLETE; Stage 2 not authorized. `main`, PR #14, preservation branches and user world/config/mod/archive data remain untouched.

## OWNER REQUIREMENT — UNLIMITED AI CRAFTING (2026-12-31)

- Removed the per-player AI idea-generation quota from the active generation request path.
- Removed the per-player AI-item craft quota from the active result-selection path.
- Stopped registering the obsolete `aicraft-server.toml` quota/cooldown config, so the former 50 requests / 24h and 5 crafts / 24h defaults are no longer active controls.
- Retained only the in-flight concurrency guard: one simultaneous generation request per player is allowed to avoid overlapping writes; once it completes/fails, the player may request another immediately. This is not a request-count limit or cooldown.
- Added `verifyNoArtificialCraftingLimits` to the permanent verification suite. Exact-head build/runtime workflows are required before marking this requirement fully verified.
- Existing rate-limit helper/data classes remain inert for compatibility with old source/save data; they are no longer called by the active crafting handlers or server config registration.
- Stage 1 percentage is not increased by removing a restriction; this is restoration of the owner's required unlimited crafting behavior.


## FINAL EXACT-HEAD ACCEPTANCE — 2026-12-31

**Exact tested code HEAD:** `c59aa60b685549bde157251827053c49121488b0`

| Gate | Exact-head workflow | Result |
|---|---:|---|
| Java 21 / NeoForge build | [53014602621](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602621) | PASS |
| NeoForge runtime smoke, 41/41 debug audit, CREATE/second-process VERIFY | [53014602619](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602619) | PASS |
| Representative third-party compatibility CREATE/RELOAD | [53014602553](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602553) | PASS |
| Full MC 1.21.1 / NeoForge 21.1.268 graphical client + dedicated server | [53014602608](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602608) | PASS |

Unlimited AI crafting is active: no idea-request quota, no AI-craft count quota, no post-completion cooldown; the only retained guard prevents two overlapping in-flight requests from one player. Permanent VerificationSuite emits `No artificial idea/craft quotas or cooldowns: PASS`.

The full graphical run confirmed:
- Same AICraft JAR on client and server.
- Client joined a localhost dedicated server with a synthetic offline identity.
- Visible Minecraft X11 window was found and a unique in-world chat probe was received by the server.
- In-world screenshot captured while connected.
- Texture login sync 16x16, 24x24 and 32x32 all PASS.
- Q05 attributes, energy transfer, Visual Architect texture persistence and native Elytra CREATE/RELOAD all PASS.
- Server saved and stopped cleanly; source testing world remained preserved (disposable copy used).

Compatibility passed with the pinned representative JEI, Curios API, Waystones, Balm and mezz_config set; this is not the owner's full 172-mod pack. The full runtime uses a synthetic offline CI identity, not Microsoft account authentication.

Still OPEN: manual owner GUI interaction/three-choice selection and an actual external AI-provider craft; Microsoft's authenticated login; full owner modpack; full original 2.0.0 gameplay parity; external AI response/art quality and owner visual review; reconnect/multiplayer, explicit multi-variation UI, remaining mechanic/state-transfer families and full owner retest corpus.

Whole Stage 1 estimate remains approximately 70%; Stage 1 INCOMPLETE; Stage 2 not authorized. No percentage uplift is claimed for removing quotas or correcting the test harness.



## REGISTRY DISCOVERY + PERSISTENCE AUDIT — 2026-12-31

**Test-only branch HEAD:** `9d78a2f3378e0c3be80add2fde53d48993a46adf`.
**Production source baseline for this exact test:** `c59aa60b685549bde157251827053c49121488b0`; the intervening `f67f235` and `9d78a2f` commits changed documentation/workflow only, not mod runtime source.

| Exact-head gate | Run | Result |
|---|---:|---|
| Java 21 / NeoForge build | [53017558401](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558401) | PASS |
| Real dedicated-server CREATE + second-process VERIFY | [53017558407](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558407) | PASS |
| Third-party registry discovery + CREATE/RELOAD | [53017558426](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558426) | PASS |
| Full MC 1.21.1 / NeoForge 21.1.268 graphical client + dedicated server | [53017558404](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558404) | PASS |

### Live template catalogue evidence

- The catalogue source walks both `BuiltInRegistries.ITEM` and `BuiltInRegistries.BLOCK`; it does not depend on a manually maintained mod-ID list.
- The combined compatibility server loaded a pinned set of five third-party JARs: JEI, Curios API, Waystones, Balm and mezz_config.
- In both CREATE and second-process RELOAD, the live AICraft search found `waystones:return_scroll` in the ITEM catalogue and `waystones:waystone` in the separate BLOCK catalogue. The log showed namespace, Java class hierarchy and mechanic evidence. Unknown Waystones hooks remained explicitly `UNKNOWN`, not falsely VERIFIED.
- That runtime's searchable, generation-allowed catalog totals were 408 item entries and 1,109 block entries. These are allowed search counts, not counts of every raw registered entry.
- Each pass also emitted `Self-test result: 41/41 PASS` and `Block self-test: 8/8 PASS`, then saved the world cleanly.

### Save/reload and UI audit

- The real server CREATE → `save-all` → second-process VERIFY run passed for energy transfer, enchanted pickaxe state, six block shapes, food/drink, brush, craft examples, gold+gold+rails example, variation history, recipe/template metadata and block output.
- Energy output read-back survived reload at 785/1200; Efficiency III, Unbreaking II and Mending I plus source damage survived; variation history preserved both variants and next index 3.
- The GUI source path is wired for exactly three suggestions: parser requires three names and translations; each button dispatches index 0/1/2; the server checks the selected name/ID/implementation ID against the pending server-side choices. This is SOURCE CONFIRMED, not a manual player click test.
- The graphical client joined a localhost server, sent an in-world marker observed by the server, captured an in-world screenshot, synchronized 16x16 / 24x24 / 32x32 textures, and saved/stopped cleanly.
- That full graphical run logged `EXTRA_MOD_JAR_COUNT=0`: it verified the client and base mod, not the owner's 172-mod pack. The five-mod compatibility fixture is representative, not the complete owner pack.

### Confirmed remaining defect / limitations

- **FIREWORK ROCKET — OPEN, SOURCE CONFIRMED:** `minecraft:firework_rocket` is excluded by the current broad `rocket` ID fragment and the `FireworkRocketItem` class blocklist. No fresh AICraft-native FireworkRocketItem output adapter is registered. Thus the current catalogue cannot select the vanilla rocket template, and a generic MainItem would not preserve its native launch behavior. Do not mark the fireworks use case as working until a dedicated fresh-output adapter and runtime test exist.
- The owner's complete 172-mod pack, manual AICraftingTable GUI clicks/player-driven production-provider craft, Microsoft authentication, multiplayer/reconnect, external-provider output and image quality, full original 2.0.0 behavior parity, and remaining state-transfer/adapters remain NOT TESTED or OPEN.

**Whole Stage 1 estimate: approximately 72%** after live confirmation of cross-mod registry indexing and bounded item/block retrieval. This is not a test pass ratio. Stage 1 is **INCOMPLETE**; the requested 80% checkpoint is not claimed while the gaps above remain. Stage 2 is not authorized. Owner world/config/mod/archive data, `main`, PR #14 and preservation branches remain untouched.



## STAGE 1 — 80% CHECKPOINT / NATIVE MECHANICS ACCEPTANCE — 2026-12-31

**Exact tested code HEAD:** `ae10806a02063aa294212c1f5cecd84220d3bd75`
**Branch:** `start-testing` (this section is a documentation-only append after the tested code head).

All four workflows passed on the exact code HEAD:

| Acceptance gate | Run | Result |
|---|---:|---|
| Java 21 / NeoForge 21.1.268 build | [53033536840](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536840) | PASS |
| Dedicated-server runtime CREATE + distinct-process RELOAD | [53033536687](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536687) | PASS |
| Five-mod third-party compatibility CREATE + RELOAD | [53033536749](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536749) | PASS |
| Full Minecraft 1.21.1 / NeoForge 21.1.268 graphical client + dedicated server | [53033536665](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536665) | PASS |

### Newly implemented and live-verified Stage 1 packages

- **Native written and writable books:** fresh AICraft outputs inherit `WrittenBookItem` / `WritableBookItem`; native written-book title, author, generation and pages and writable-book pages are transferred only to matching outputs. CREATE and second-process RELOAD verified component equality and AICraft identity.
- **Native spyglass:** fresh AICraft output inherits `SpyglassItem`; real use started on a server FakePlayer. Native animation and 1,200-tick use duration matched vanilla, and the saved item retained its identity/mechanics after reload.
- **Native axis-aware pillar block:** fresh AICraft output uses `AIPillarBlock extends RotatedPillarBlock`; actual placement on top/side/end faces produced axis Y/X/Z. Its AICraft BlockEntity, template ID, mechanic status and axis state survived second-process reload. The block entity type, registry item, blockstate/model and planner recognition are registered.
- **Native fishing rod:** fresh AICraft output inherits `FishingRodItem`; the actual server test cast a live `FishingHook`, then retrieved it with the second use. Native `FISHING_ROD_CAST` evidence and source damage 19/64 were preserved; after world save and a second server process, the rod again cast/retrieved a live hook and retained 19/64 durability.
- **Three-option GUI hitboxes:** the actual graphical client instantiated the suggestion component and sent real mouse clicks to all three hitboxes; callback indices were exactly `[0, 1, 2]`. This verifies the three clickable choice regions and index routing, not a complete player-driven AI craft through the production provider.
- The expanded block matrix now covers seven supported forms, including the new pillar. The pillar's X/Y/Z axes are independently checked in CREATE and RELOAD.
- Existing runtime coverage remains green: 41/41 general self-tests, 8/8 block self-tests, full debug audit, energy, enchantments/durability, food/drink, brush, examples, variations and texture persistence.

### Cross-mod discovery / persistence remains verified

- The pinned compatibility fixture loaded JEI, Curios API, Waystones, Balm and mezz_config.
- CREATE and RELOAD found `waystones:return_scroll` as ITEM and `waystones:waystone` as BLOCK, including namespace/class hierarchy and explicit UNKNOWN mechanics.
- Bounded search showed 408 generation-allowed ITEM entries and 1,110 generation-allowed BLOCK entries after adding the pillar. These are allowed candidate totals, not raw registry counts.
- Both compatibility passes saved cleanly and returned 41/41 + 8/8.

### Graphical-client scope and limits

- Client joined its localhost dedicated server, sent an in-world marker observed by the server, captured an in-world screenshot, saved/stopped cleanly and synchronized 16x16 / 24x24 / 32x32 textures.
- The three suggestion hitboxes were click-tested in that graphical client.
- The workflow logged `EXTRA_MOD_JAR_COUNT=0`: this does **not** test the owner's complete ~172-mod pack. The five-mod fixture is representative only.
- CI uses a synthetic offline identity; Microsoft authentication was not tested.

### Remaining Stage 1 work — still OPEN

- Full owner-provided 172-mod pack compatibility and owner-world retest.
- A complete player-driven AICraftingTable craft from the UI through the configured production AI provider. The three click regions are verified; the actual idea response/selection/result flow still needs owner/provider acceptance.
- Original AICraftingTable 2.0.0 observable behavior parity (reference JAR checksum/inventory is not behavioral parity).
- Provider response/image quality and owner visual review.
- Authenticated Microsoft login, multiplayer and reconnect.
- Explicit same-concept multi-variation selection UI.
- Remaining native item/block mechanic adapters and state-transfer families, including broader CustomData/NBT, fluids and arbitrary mod capabilities.
- Vanilla firework rocket remains intentionally OPEN: the allow filter excludes `minecraft:firework_rocket` / `FireworkRocketItem` and there is no dedicated AICraft native FireworkRocketItem adapter. Do not mark this as supported.

**Whole Stage 1 estimate: approximately 80%.** This is a conservative weighted estimate of accepted feature packages, not the percentage of tests passing or a ratio of checklist checkboxes. Five further functional acceptance packages (book data, spyglass lifecycle, fishing rod lifecycle, axis-aware pillar and actual three-hitbox GUI clicks) were implemented and verified on a real NeoForge server/client. Stage 1 is **INCOMPLETE**; Stage 2 is not authorized. Keep `main`, PR #14, preservation branches, original reference binary and owner test data untouched.
