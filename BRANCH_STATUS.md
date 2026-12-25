# Branch status — `start-testing`

**Role:** isolated integration and runtime-test branch for AI-Crafting-Lab.
**Base:** `chief/restart-2.0.0-from-original` (implementation line).
**Target:** Minecraft 1.21.1 / NeoForge 21.1.244+ / Java 21.
**Rule:** `main` untouched. PR #14 remains Draft; never merge without owner approval.

## Test environment
- Local execution container has Java 21, Xvfb and Mesa software libraries, but no network DNS and no `/dev/dri` GPU device.
- Downloading Minecraft/NeoForge into this container and launching a real client is blocked by unavailable network access and lack of a GPU device. No graphical-client test is claimed.
- Added `.github/workflows/runtime-smoke.yml` to build the actual project and launch the real NeoForge dedicated-server run task in GitHub Actions, waiting for the server's `Done` line and retaining logs. If it passes, this is server runtime evidence, not graphical client/interactive player-command evidence.

## Current candidate and failure record
- Candidate parent before import fixes: `414edc4973b874e7d3a3400ae47ab8c91d59d5ae`.
- Package R introduced exact selected BLOCK template propagation, template-driven shape/property mapping and exact-output placement checks. It was not runtime-tested.
- Exact-head Build run `51778411190` failed compilation. Logs confirmed:
  1. `GPTBlockGenerator` used `BlockOutputIntent` without importing it.
  2. `BlockOutputIntent` used `BlockJudge.Plan` without importing `BlockJudge`.
- Both import-only corrections were ported to this branch and to `chief/restart-2.0.0-from-original`. The fixes are not yet evidence that the remainder of Package R compiles or that block crafting works.
- Next gates: exact-head Build PASS; dedicated-server smoke PASS; then command/GameTest scenarios for cube, plant, slab, stairs, fence, wall, glass, BlockEntity and modded templates.
- Block crafting is not complete until a fresh AICraft block is created, placed in a real server world, and supported properties are inspected on that exact output. Unsupported BlockEntity/storage/machine/automation behavior stays RED/UNKNOWN.

## Owner requirements
- Preserve original AICraftingTable 2.0.0 table/menu, 3x3 grid, idea/result flow, item, food, brush and block outputs, textures, recipes, remainders, persistence, networking, provider fallback, commands and compatibility.
- Selected vanilla/mod BLOCK templates are evidence only. Ordinary output must be a fresh AICraft Block/BlockItem with its own identity.
- Exact selected namespaced template ID must survive idea -> generation -> GeneratedBlock -> installer -> output provenance.
- Template class determines compatible output shape (cube/plant/slab/stairs/fence/wall etc.); apply only source-evidenced supported properties. Verify base placement on the exact fresh output.
- Whole-word block intent only; "Блокнот" must not trigger block generation. Local and legacy provider paths must both route explicit block intent without breaking ordinary item fallback.
- Keep the complete Stage 1 checklist using `✓` done, `~` partial, `—` not done. Aim for >=60% only when supported by evidence.
- Every meaningful owner clarification, failure, root cause, fix and test result must be recorded in canonical archive memory and Control Room Issue #5.
- Never equate a successful build with runtime verification.


## Runtime workflow first-run correction (2026-12-25)
- First runtime workflow attempt `51779546280` failed before Gradle because the checked-out `gradlew` file is not executable in this GitHub checkout (exit 126, `Permission denied`). No Minecraft server launch occurred.
- Corrected `.github/workflows/runtime-smoke.yml` by adding `chmod +x ./gradlew` before Gradle commands. The corrected workflow was pushed in commit `41a7e882e4ad0171be158e1f5c53bee14b306180`; verify its new run before claiming progress.
- The normal Build workflow on test HEAD `2fee4c970164a9b1ea94219db84e81d9920de65a` was still running at last check. Do not claim PASS until completed.


## Current opt-in runtime harness — 2026-12-25

- Current candidate HEAD: a3d32d2d266aed18f953cae4f5f708eaa3cabc2e.
- Previous real-world runtime attempt on HEAD d470e2ddafd4f448fc1b86fbf11b47cb98bb6f0b successfully booted the supplied world testing and loaded AICraft, but the Gradle runServer console did not consume stdin/FIFO commands. Therefore no debug command or player recipe was executed. Workflow run 51781971630 failed at that control step, not at NeoForge startup.
- Added RuntimeSmokeTest, gated behind -Daicraft.runtimeSmokeTest=true and dispatched from NeoForge ServerStartedEvent. Normal gameplay is unaffected when the flag is absent.
- Harness create mode invokes aicraft debug audit and block selftest through the live command dispatcher, fills all nine AICraft table slots with vanilla stone-family ingredients, calls the table's own begin-generation/arm-result checks, obtains a fresh AICraft block via deterministic test PNG + exact minecraft:stone BLOCK template, saves its texture/provenance through AIBlockInstaller, and calls the real ItemStack.useOn placement path with a NeoForge FakePlayer. It validates placed AIBlockEntity metadata and saves the supplied test-world copy.
- Harness verify mode runs after a second server start and checks the table result, 3x3 recipe, placed block entity, exact template ID/mechanic status and texture faces survived save/reload.
- This is an actual dedicated-server table/result/block/placement/persistence integration fixture. It deliberately does NOT claim an external AI provider response or graphical player GUI interaction; the texture is a deterministic fixture, and no user API key is used.
- A first test-harness compile attempt failed because Commands.performPrefixedCommand returns void, not int. Corrected to execute the parsed command through Brigadier dispatcher. Exact-head Build and runtime smoke run 51783210220 / 51783210287 are pending at last check. Do not claim PASS until they finish.
- No Stage 1 feature percentage increase from test infrastructure alone. Original main remains untouched; PR #14 remains Draft.


### DEC-20261225-016 — remove uploaded duplicate Minecraft archives from start-testing (2026-12-25)

Owner explicitly requested removal of the two uploaded root-level archives because they are no longer needed: `minecraft.rar` (360,189 bytes) and `minecraft.zip` (851,097 bytes). Deleted only these two files from `start-testing` in separate commits: RAR removal `85edd2fa5954b3d407228adb7f65bc93c310a20e`, ZIP removal `af574e94f23181e010d5bae5f12fc0a81b139c80`. Verified latest branch tree has neither archive and retains the `minecraft/` instance folder (52 files) plus `minecraft/saves/testing/level.dat`. No world, config, source, reference JAR or other files were deleted. Do not re-add these duplicate upload archives in future test branch updates; keep the unpacked instance under `minecraft/` as the test source of truth.
