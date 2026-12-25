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


