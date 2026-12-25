# Branch status — `start-testing`

**Role:** persistent Minecraft test instance + runtime integration branch for AI-Crafting-Lab.
**Current branch HEAD:** `be115953a6e137e316032fcd5727fc0bebfe8379`.
**Source code candidate:** `256844e64b0f25de108731f3ee7a73472cfdbf8e` (current HEAD has the same 231 `src/**` file blobs; changes after it are archive cleanup/status documentation only).
**Target:** Minecraft 1.21.1 / NeoForge 21.1.268 supplied profile (CI dev runtime uses NeoForge 21.1.244) / Java 21.
**Rule:** `main` untouched; PR #14 remains Draft; never merge without explicit owner approval.

## Supplied Minecraft instance status
- The owner's unpacked instance and world remain under `minecraft/`; `minecraft/saves/testing/level.dat` exists.
- Removed the two uploaded duplicate root archives `minecraft.zip` and `minecraft.rar` as requested. Neither exists in the current branch tree.
- The profile is not yet a ready-to-download modded instance: `minecraft/mods/` does not exist and no AICraft JAR is installed there.
- The original attachment's latest.log proved Minecraft 1.21.1 / NeoForge 21.1.268 could start and its mods directory was empty. The CI runtime has separately launched the supplied save under the Gradle NeoForge runServer task and reached the server `Done` state, loading AICraft from the development project. This is a real dedicated-server boot, not a local graphical client launch.

## Current automated verification
- Build on source candidate `256844e64b0f25de108731f3ee7a73472cfdbf8e`: PASS, run `51784277588`.
- Runtime smoke on the same source candidate: FAIL, run `51784277624`, while the NeoForge server itself did start.
- During `aicraft debug audit`, the runtime reported six red checks:
  1. `Accept three arbitrary untagged distinct material Item identities`
  2. `Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT`
  3. `Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe`
  4. `Verified Elytra flight capability is described in item Lore`
  5. `Live staff/wand patterns require a real focus and preserve separate shaft/handle roles`
  6. `AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs`
- The same audit reported 47/47 resources found and runtime catalogue 1,347 items / 1,067 blocks PASS. Other unrelated fixture checks also passed.
- Because the audit failed, `RuntimeSmokeTest` aborts before the synthetic 3x3 recipe, fresh AICraft block result, FakePlayer placement and save/reload verification. No block craft/placement/persistence PASS has been recorded.
- Current exact HEAD CI runs: Build `51784576863` and runtime `51784576890` were still in progress at the last status check. They target HEAD `be115953...`; source files are byte-identical to the already-failed runtime candidate `256844...`, so do not treat them as new feature verification unless their final results prove otherwise.

## Readiness decision
**NOT READY for owner gameplay testing yet.** The server boot is proven; the mod's own full debug audit is not green; the block output/placement/reload test has not been reached; and the Minecraft instance lacks the AICraft JAR in `minecraft/mods/`. Do not package it as a tested release or tell the owner that block crafting works. Next work is to investigate and fix the six exact failed live checks, rerun the real server harness until CREATE and VERIFY both PASS, then install the same exact passing JAR into `minecraft/mods/` and create the clean profile ZIP with only `minecraft/` at its root.
