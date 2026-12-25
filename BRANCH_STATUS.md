# Branch status — start-testing

**Role:** persistent Minecraft test instance + runtime integration branch for AI-Crafting-Lab.  
**Current tested code/workflow HEAD:** 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0.  
**Source candidate:** 256844e64b0f25de108731f3ee7a73472cfdbf8e (the subsequent changes on this branch are CI workflows, launcher metadata/test configuration, and documentation; no gameplay source fix is included in the full-runtime workflow commits).  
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
