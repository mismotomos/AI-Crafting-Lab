# Branch status — `chief/stage1-integration-2026-12-29`

**Role:** isolated integration lane for the first clean-room Stage 1 vertical slice and its evidence gates.  
**Base:** `chief/stage1-generic-output-foundation@215918dab3f42f4cee883dda9cd0c2c7d71a30fe`.  
**Protected:** `main`, `start-testing`, PR #14, PR #15, and every agent-owned branch are not modified by this integration lane.  
**Target:** Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21.  
**Current integration HEAD:** see the live branch reference; this document is updated alongside code commits.  
**Stage 1 percentage:** no uplift is claimed from integration, source compilation, tests or environment bootstrap alone. Last accepted feature estimate remains approximately 53% until a complete new output passes the owner acceptance gate.

## What has been integrated

1. **Compile repair:** removed the empty zero-argument constructor from `ExtensibleTemplateCatalog`. The real constructor must receive the template and adapter collections, so Java no longer sees uninitialised final fields.
2. **Recipe intent:** adopted the reviewed safe block-shape analysis from CR-023. It distinguishes building forms and rejects ambiguous disconnected layouts. The source remains a design analyzer, not a live crafting-table input adapter.
3. **Block custom planner policy:** adopted CR-022's dedicated `BLOCK_CUSTOM` → fresh placeable AICraft block plan, with negative self-tests for absent adapters and mismatched layouts.
4. **Live BLOCK registry evidence:** adopted the immutable CR-024 scanner. It enumerates the registered BLOCK registry, captures class lineage, tags, state properties and optional exact linked BlockItem ID. It does not yet enumerate the ITEM registry.
5. **Scanner contract suite:** adopted CR-028's pure-value verification suite and wired it into `Stage1ExtensionSuite`.
6. **Fresh-output proof contract:** adopted CR-021's immutable `FreshOutputProof` evidence model and its self-test. This is a proof record, not a live item/block creator or inspector.
7. **Block template bridge:** added `LiveBlockTemplateBridge` to translate a completed live BLOCK snapshot into searchable catalogue templates while retaining full source descriptors. UNKNOWN tag lookup stays UNKNOWN in the retained evidence. No runtime adapter is invented by the bridge.
8. **Existing ordinary-item output foundation:** base branch already contains `Stage1GeneratedItemFactory` and permission-gated `/aicraft_stage1_output create|verify`. It registers and constructs a fresh AICraft ordinary item with a unique per-craft ID and recipe/template provenance, then reads its identity and provenance back. This slice does not yet implement special item mechanics and is not connected to the crafting-table result path.
9. **CI:** Build workflow has been configured to run on this branch and includes `./gradlew build`, which runs the existing logic checks and the Stage 1 extension suite through `check`.

## Evidence and validation state

- Previous exact-head Build on the six-commit foundation branch failed at `ExtensibleTemplateCatalog.java:35` because of the empty constructor. This integration branch contains the direct fix.
- One first Build run on integration head `781349d6fd47edcbae45ce8a80d15cc13239110d` was cancelled after the branch received another commit. It did not establish PASS or FAIL for compilation.
- The latest integration branch currently includes bridge commit and its suite wiring. Exact-head Java 21 Build/check result is pending; no PASS is claimed until the run matches the live HEAD SHA.
- Separate environment branch `chief/neoforge-client-runtime@bafada169f28cfa00caeb25e5c9b265427afaf50` has a confirmed successful full runtime run: [52444763729](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52444763729). The test client's log reached `CLIENT_LOGIN_PASS` and `CLIENT_AND_SERVER_LOGIN_PASS`; a local offline test player joined the local NeoForge 21.1.268 server; dedicated-server create/reload boot checks and save/stop checks passed. This is environment evidence only, not a feature test of the Stage1 factory, because that runtime branch has its own source HEAD.
- The runtime environment used one supplied AICraft JAR and no third-party mod JARs. This does not validate the claimed full 172-mod pack.
- The supplied world/config were staged to a disposable copy; logs report the source world unchanged and the staged copy matching it.

## What is not yet complete

- Run exact-current-HEAD Build/check and fix any new compile or verification defects.
- Add a live immutable nine-slot `ItemStack` snapshot adapter (row-major order, exact registry IDs, state/components/tags/classes and explicit UNKNOWN).
- Add an ITEM registry scanner and combine ITEM + BLOCK descriptors into the full searchable template catalogue.
- Invoke the block scanner and template bridge after all mod registrations, then feed the actual snapshot into a catalogue with reviewed adapters.
- Connect the live recipe/3×3 intent analysis and selected adapter to the real crafting-table flow.
- Expand output creation beyond the neutral ordinary-item smoke slice; add an independently implemented placeable AICraft block output and other safe families one at a time.
- Connect the real output creator and read-back inspector to `FreshOutputProof`; the proof must describe the exact output instance, not a synthetic claim.
- Implement supported state transfers and post-transfer read-back (damage, enchantments, energy/capacity and other safe components) with persistence/reconnect tests.
- Create an opt-in runtime acceptance test that issues fresh output creation on the server, verifies output identity, saves/loads the same output, and reports exact PASS/FAIL/UNKNOWN.
- Install that same production service into ordinary crafting and `/degcrafting`; until then the sampler remains diagnostic and cannot report generated crafts as PASS.
- Complete client GUI craft interaction, multiplayer/network synchronization, visual pipeline tests, adaptive texture resolution, clean-room source/resource provenance audit and original behavior parity.
- The full user modpack has not been tested; third-party mod compatibility is UNKNOWN.

## Architecture decision — templates are a library, adapters are the executable boundary

The integration is intentionally not using generated Java or runtime class loading. The registry scanner describes what is registered. The intent analyzer interprets the player's nine-slot pattern. The template catalogue ranks source candidates. A trusted, versioned AICraft adapter is the only path that may create an output. The creator assigns a new AICraft registry identity and per-craft identity. The server then inspects that exact output and records evidence. Missing requirements are RED/FAIL; unreadable facts remain UNKNOWN; GREEN/PASS requires all required capabilities on the same output.

This separates discoverability from support and avoids both a short hard-coded candidate list and false claims that an arbitrary mod item can be recreated automatically.

## Branch policy

Do not merge this integration branch into `main`, `start-testing`, or PR #14/#15 automatically. Keep it isolated until the owner reviews the exact-head source diff, CI, runtime output test, originality scan and behavior coverage.
