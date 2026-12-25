# Branch status — `chief/restart-2.0.0-from-original`

**Role:** primary implementation and integration branch; shared long-term memory is stored separately.
**Status:** ACTIVE — primary workstream.
**PR:** [#14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14), open draft, targets `main`.
**Historical audit HEAD:** `2ace19428e5495a1e892a4df52d2d68f59a7ed62`. **This status page was later updated with documentation-only organization commits; read the current branch HEAD for code state.**

## Why this branch exists
This is the clean restart based on the original AICraftingTable 2.0.0 product foundation. Implementation source and code integration live here. Project-wide owner intent, detailed technical specifications, append-only engineering journal, and AI handoff live only in `archive/project-memory`. Start new AI sessions in the archive index, then open this branch for code work.

## Branch navigation and compatibility files
- The full AI master prompt and project-wide memory are centralized in `archive/project-memory`. The legacy root `AI_SWARM_MASTER_PROMPT.txt` in this branch is a short redirect, not a second prompt.
- `AICRAFT_2_0_PARITY_BASELINE.txt` is retained here as the original technical baseline path for compatibility with the PR base; the canonical archive also holds its reference copy.

## Work recorded as done
- Established the clean restart/integration line and retained the original 2.0.0 JAR as the behavioral reference; its SHA-256 is recorded in `OWNER_PROJECT_MEMORY.md`.
- Authored the implementation blueprint, staged roadmap, Stage 1 owner specification, owner clarification, binary audit, and class/resource parity reports; their canonical copies are centralized in `archive/project-memory`.
- Established the append-only engineering notebook and restart handoff; both are now centralized in `archive/project-memory`.
- Recorded `BUG-20261224-001`: source-confirmed 16×16 final texture fitter and 16×16 image prompt block adaptive item dimensions. It is a static source finding, not a live runtime reproduction and not yet a fix.
- Clarified that Stage 1 improves the original mod, Stage 2 starts only after Stage 1 acceptance, Stage 3 remains undefined, and Just is the lowest analysis-quality setting.
- Integrated the active restart implementation baseline; this branch includes generated-block foundations and descriptor/runtime work, but the original binary parity audit and release gates are not complete.

## Open work / next actions
- Implement adaptive item texture resolution surgically (16×16 default; preserve a justified 24×24/other supported selection end-to-end).
- Continue the original 2.0.0 parity audit and fix only evidence-backed gaps.
- Complete fresh AICraft output identity, trusted mechanics, actual ItemStack state transfer, provenance, and persistence/sync acceptance gates.
- Run exact-HEAD CI and then live client, dedicated-server, multiplayer, save/reload, and modpack checks. Do not mark runtime items complete without logs.
- Keep PR #14 draft until all owner release gates pass.

## Validation boundary
Documentation and source inspection are recorded; they do not prove full parity or runtime behavior. The adaptive texture root cause is confirmed by source, but the fix and live rendering/sync are NOT TESTED.

## Memory rule
The canonical AI memory and full engineering journal live only in [archive/project-memory](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory). This branch keeps source code and a branch-specific work checklist; the canonical implementation specifications are in the archive. Append branch-local work here and project-wide evidence to the archive.
 
## Owner requirements / documentation audit cross-reference — 2026-12-24

The full owner requirement audit was recorded in the canonical archive:
- [Owner contract](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/OWNER_PROJECT_MEMORY.md)
- [Engineering decision DEC-20261224-003](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/ENGINEERING_NOTEBOOK.md)
- [Latest restart handoff](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/AI_SWARM_RESTART_HANDOFF.md)
- [Stage 1 acceptance checklist](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/STAGE1_START_CHECKLIST.md)

The audit made no Java/source changes and does not mark Stage 1 complete. At implementation HEAD 9949f4ef616340afa999f47cd5e1303129d15b1f, PR #14 remains open/draft and no current commit-status checks were returned. Exact-HEAD CI and Minecraft runtime validation must be refreshed.

Confirmed still-open or unverified from the latest handoff: complete AI-facing template pagination; armor/equipment adapters; end-to-end charged-state persistence/sync; adaptive Visual Architect dimensions; craft-example retrieval/evaluation; same-concept variation persistence; full debug surface; client/dedicated-server/multiplayer/modpack tests. Do not mark GREEN or Stage 1 acceptance without exact server-side mechanic evidence on each fresh AICraft output and test results.

The full owner memory/project-wide notebook/handoff remain canonical only in archive/project-memory. This branch stores its source and this branch-specific work status; do not mirror the full memory here. Preserve main.

## Stage 1 implementation update — Visual Architect adaptive texture sizes (2026-12-25)

**Status:** IMPLEMENTED IN SOURCE; exact-HEAD CI/build PASS; Minecraft runtime NOT TESTED. This is one Stage 1 package, not Stage 1 completion.

### Defect and fix
- Confirmed defect: item image generation was hard-coded to 16x16, and the final SpritePixelizer fitter always allocated a 16x16 canvas even when an earlier recovery path produced a larger sprite.
- Added a backward-compatible Visual Architect decision: 16x16 remains default; 24x24 or 32x32 requires a concrete rationale. Unsupported or reasonless non-default sizes fall back to 16x16.
- Passed resolution and rationale from GPTItemGenerator to GPTImageGenerator.
- Preserved old generateItem/applyTexture/process/pixelizeGuaranteed/fitNativeInventoryIcon entry points as 16x16-default wrappers.
- Updated all recovered, legacy-encoder, direct and fallback sprite routes to return the selected dimensions. Final fitting is idempotent for a sprite already at the selected size with the transparent border.
- Saved selected size, selection rationale, applied width/height and resolution status to the generated AICraft item's CustomData.
- Added deterministic checks for 16/24/32, idempotent re-normalization, fallback sizing, and legacy provider responses without the new fields.

### Changed files
- src/main/java/com/watermelon0117/aicraft/gpt/opanai/ItemResult.java
- src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java
- src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTImageGenerator.java
- src/main/java/com/watermelon0117/aicraft/common/SpritePixelizer.java
- src/main/java/com/watermelon0117/aicraft/common/SpritePipeline.java
- src/main/java/com/watermelon0117/aicraft/common/TextureManager.java
- src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java
- src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java
- src/verification/java/com/watermelon0117/aicraft/common/VerificationSuite.java

### Important fix commits
- e08df0c182ee73b6156808e8721c2f6c8be22d51 — add backward-compatible Visual Architect decision.
- 92e0f4c39b1d7dd906e1176d91172785785d15d4 — preserve selected native sizes in pixelizer.
- af9ee04b5a1a7288b6fd7e90b9fcec4457bbea6f — preserve size in TextureManager.
- 94ecc2e159a6df84ebe749f7cb5b90f8185b39e3 — correct prompt newline escaping found in self-review.
- 740d449eb175085d36577e5d7a3b732f37322e23 — correct size/rationale normalization order.
- 45d6e8c9e5d471172e752aea0dbbfe33dbd0bf69 — apply selected size to every recovered sprite route.
- 9bcbbe2a13b078d173fe9047c1244625009a573a — add complete pipeline resolution fixture.

### CI evidence
Exact code-bearing HEAD: 9bcbbe2a13b078d173fe9047c1244625009a573a.
- Push workflow run 51747327698: SUCCESS. Build mod, parity reference inclusion, and artifact upload all completed.
- PR workflow run 51747330385: SUCCESS. Same exact HEAD; build and artifact upload completed.
- Artifact ID 17833281790; archive AI-Crafting-Lab-Minecraft-1.21.1; contains aicraft-2.0.0.jar and the original reference JAR.
- Built mod JAR SHA-256: 413ceef2007963955c1d383d7faa3f7dd7372fe6b8d649a025a0ed1a8558218b; size 684,804 bytes.
- Manifest verified: mod 2.0.0, Minecraft 1.21.1, NeoForge [21.1.244,).

### Not tested / remaining Stage 1
- Minecraft client rendering, dynamic texture sync, dedicated server, save/reload, reconnect, multiplayer and third-party modpack runtime remain NOT TESTED.
- Actual generated image quality at 24x24/32x32 needs owner gameplay review at the eventual Stage 1 test handoff.
- Other Stage 1 packages remain open: AI-facing complete registry pagination, armor/equipment adapters and behavior, real battery state across runtime persistence/sync, traceable craft-example retrieval/evaluation, same-concept variation persistence, comprehensive debug suite and full Stage 1 acceptance.
- Do not provide this development artifact as the Stage 1 user-test build. Continue the owner checklist and only request gameplay testing after all acceptance gates pass.

## Stage 1 Package I — AICraft armor equipment adapter (2026-12-25)

**Status:** source implemented; exact-head CI for latest packaging fix pending; live Minecraft runtime NOT TESTED. PR #14 remains draft.

Dedicated fresh AICraftArmorItem outputs now exist for helmet/chestplate/leggings/boots. GeneratedItemClassRegistry maps exact ArmorItem template slots to matching outputs. GeneratedItem verifies the exact recipe pattern/template/output slots, transfers effective armor attribute modifiers and max damage, copies damage/dye/trim only when the exact selected armor stack is a real ingredient, and records equipment provenance. Native Minecraft 1.21.1 Equipable is used for mechanic validation. AICraftArmorItem uses the original dynamic AICraft inventory-icon renderer and resolves the worn texture to the first template armor material layer. Multi-layer templates remain partial and are recorded as such.

Live runtime assertions for all four outputs and a slot mismatch are wired into /aicraft debug selftest; they have not been executed in a launched Minecraft world. Client equip/render, repair/enchant, save/reload, reconnect, resource reload and multiplayer are NOT TESTED.

Build history:
- SHA a08eee5c0025306037ae6df9aeebf399325b1139 failed both exact-head workflows because GeneratedItem.java lacked the AICraftArmorItem import.
- Commit a15e279589eedce0e3e5c7d7b8a5af9c7dc8d7e6 added that import; push run 51752649650 and PR run 51752656975 both succeeded.
- A JAR inspection found root data/minecraft/tags/item resources were not packaged. Added a processResources copy from data/ into JAR /data/. The latest code/status at the time of this note is b9b2ebf13325b5cdd584fcf3c01367f992af79d2; inspect its exact CI and JAR contents before claiming package pass.
- Full errors, fixes, files and verification boundaries are recorded in the canonical archive engineering notebook/handoff/checklist.

This is one Stage 1 work package, not Stage 1 completion. Keep main untouched.

## Stage 1 Package J — structured recipe provenance v2 (2026-12-25)

**Status:** source implemented; exact-head push and PR Build PASS. In-game runtime NOT TESTED.

Code-bearing SHA: b8292d50dd99c26c1f4680abe9cc0732c6ade9ba. Push run 51756084181 and PR run 51756091214 both succeeded. Artifact 17836283966. Built JAR: 706,426 bytes; 384 entries; SHA-256 46f20577db23c1f59d870d28a08693ad7c7f431f07903d1bb0c8ac2ed1abb037. Downloaded artifact ZIP SHA-256 959125977dec939a90faab0a508e8b97cdce486f18615741fb5f677f58db86a8. Original reference JAR is included unchanged and its SHA-256 matches the canonical binary.

The new recipe snapshot v2 records all nine positions, EMPTY/PRESENT states, exact item IDs/classes/counts/durability, semantic slot roles, structured active/stored enchantments, attribute summaries, bounded components and exact bounded CustomData provenance, plus each ingredient's energy capability state. Added /aicraft debug provenance. Armor server selftest checks the snapshot survives final mechanic metadata writes.

The first attempt SHA 2aad9cec failed both workflows because snapshotText(String,int) was accidentally removed in method replacement. Restored the helper at b8292d5. Exact-head push and PR checks then passed. This failure and fix are recorded in the canonical archive notebook.

Remaining: live game execution of debug provenance/armor selftests; runtime save/reload, reconnect, sync, multiplayer; common transfer-result ledger with APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN and exact source slot/ID/reason; full registry pagination; battery operational persistence/sync validation; craft-example retrieval/evaluation; same-concept variant persistence; complete visual/equipment functionality and remaining acceptance gates. Package J is not Stage 1 completion. Keep main untouched and PR #14 draft.

## AUDIT-20261225-001 — owner-list completeness result (2026-12-25)

The full owner list was checked against the actual source, not only the archive requirements. **Stage 1 is NOT complete.**

Code-bearing audited source SHA: b8292d50dd99c26c1f4680abe9cc0732c6ade9ba. Previous branch tip e17753e3baead1d55d702a5e2459e48f57882bd7 was documentation-only and its exact push/PR CI runs 51756522784 / 51756528895 passed. PR #14 open/draft; main untouched.

Implemented/build-tested slices: adaptive 16/24/32 item texture resolution; fresh AICraft item/block output path for ordinary crafts; basic patterns for pickaxe/axe/shovel/hoe and four armor slots; BrushItem-based adapter; armor adapter source/resources; recipe snapshot v2 for nine slots; initial red MISSING/yellow UNKNOWN mechanic display; per-stack NeoForge EnergyStorage and compatible enchantment transfer paths; several permission-2 debug commands.

Incomplete: AI-facing registry pagination (only 80 item/48 block ranked candidates per prompt); broad modded/staff/rod adapters; general name/intent validation and broader patterns; generic attribute/CustomData operational transfer and field-level transfer ledger; foreign energy APIs; million-example retrieval/training/evaluation; same-concept variations; complete provenance and full debug suite; runtime save/load/sync/reconnect/multiplayer, live client/dedicated-server/modpack and full original parity tests. Multi-layer armor appearance is partial. Full details and file evidence: archive/project-memory/docs/ENGINEERING_NOTEBOOK.md, AUDIT-20261225-001.

Next coding priority: build the common field-level transfer outcome ledger and harden adapter/status routing, then complete AI registry search/pagination, staff/modded adapters, example retrieval, variations, full debug, and runtime/parity acceptance. Keep PR #14 draft and do not send the partial artifact as the final Stage 1 test build.


## Stage 1 Package K — field-level transfer outcome ledger (2026-12-25)

**Latest code/test commit:** `b4f4f1bdefedd046ef9db8cb774238e6524b4483`. Exact-head push Build run 51758240963 and PR Build run 51758249318 were IN_PROGRESS when this entry was prepared; refresh both before claiming success. This package is not Stage 1 completion.

Implemented in source:
- Bounded `aicraft.transferOutcomes` schema v1 with field/status/source slot/source registry ID/source value/output value/reason/adapter ID; maximum 128 entries and truncation flag.
- Durability ratio transfer result.
- CustomData and generic attribute summaries explicitly marked PRESERVED_NOT_APPLIED (provenance only).
- Ambiguous stateful ingredients now result in UNKNOWN; the previous first-stateful-stack fallback was removed.
- Energy capacity and actual ingredient charge are separate outcomes; a non-ingredient template probe does not count as transferred charge.
- Per-enchantment outcomes and stored-enchantment provenance-only status.
- `/aicraft debug provenance` displays field outcomes with status colors and source details.
- VerificationSuite source-contract checks assert the ledger and debug output.

Self-review fixes: removed an energy self-test call from the crafting path; corrected ambiguous-source outcomes to UNKNOWN; split capacity from charge. Live Minecraft behavior is NOT TESTED, including charged battery, normal enchanted pickaxe ingredient, durability, save/reload, reconnect, capability sync, dedicated server and multiplayer.

Canonical archive records: DEC-20261225-004 in `archive/project-memory/docs/ENGINEERING_NOTEBOOK.md`; owner memory, checklist, handoff and AI swarm continuity also updated. Keep PR #14 draft and main untouched.


## Stage 1 Package L — complete-registry AI discovery, mechanic gates and brush pattern (2026-12-25)

**Code implementation before this status-only commit:** `3757fe1fa0d082a1b66c12e5e5d2cac94299e8ea`.  
**Scope:** continued Stage 1 work; this is not Stage 1 completion.

### Implemented in source
- Full loaded registered ITEM/BLOCK index exposes bounded deterministic `searchItems/searchBlocks` pages; the debug `catalogsearch` command accepts kind, offset and query.
- AI planner may request up to three additional pages for ordinary crafts, with repeated-page rejection, bounded offsets 0/20/40 and exact registered IDs only. Forced implementation selections and special-book operations cannot invoke page discovery.
- Russian item terms such as посох/жезл/кисточка/кирка/лопата are expanded to registry/class search vocabulary (staff/rod/wand/brush/pickaxe/shovel, etc.).
- Every one of the nine prompt slots now includes index, physical position, source-stack description, semantic role and role evidence. This supplements—not replaces—the persistent recipe snapshot v2.
- Specialized unadapted Item subclasses are not silently accepted as generic verified behavior. Native DiggerItem outputs require the matching Pickaxe/Axe/Shovel/Hoe subtype and corresponding recognized recipe pattern.
- Exact special/turquoise book concepts require a registered special-book ID and a validated special-book + existing AICraft target recipe; a name/colour alone is MISSING. The regular output path still creates fresh AICraft stacks; the existing special-book target modification remains the explicit original-flow exception.
- Added real archaeology Brush recipe recognition using feather/bristle, core material and handle slot roles. AI prompt describes these exact roles; catalogue ranking boosts BrushItem implementations; output is a fresh MainBrushItem (a genuine BrushItem subclass) and its archaeology behavior is checked on the resulting stack.
- `/aicraft debug adapters` separates mechanic-inspection adapters from fresh AICraft output factories. `/aicraft debug provenance` reports field-level transfer outcomes.

### Validation added
- VerificationSuite source contracts cover template pagination, AI page requests, Russian search synonyms, specialized template safety, special-book gating, brush role/prompt/adapter, and semantic role context.
- Server `/aicraft debug selftest` now includes a live brush pattern fixture and a fresh-output check that the resulting object is a BrushItem but not vanilla `Items.BRUSH`, and that archaeology brushing is verified on that exact output.
- The current head has not yet passed a non-cancelled exact-head Build after Package L. Previous completed exact-head push/PR builds at SHA `60d28d2262bf9317cc4c16a0e2c5734d1dd9da70` passed, but those checks predate the newest Package L changes. Do not count the newer additions as CI-verified until the next exact-head run succeeds.
- Live Minecraft execution of the debug selftest, brush brushing interaction, modded staff adapters, battery save/reload, enchantment transfer, client/server sync and multiplayer remain NOT TESTED.

### Remaining Stage 1 gaps
- No actual dataset of millions of craft examples, similarity retrieval, model training or evaluation pipeline exists yet.
- No persistent same-concept variation IDs/seeds or repeat-craft variation selector exists yet.
- No complete trusted output adapter catalogue for arbitrary modded staff/wands/rods or other unique classes exists. The registry can index their classes, but unsupported subclass mechanics must remain UNKNOWN/MISSING until a real compiled adapter exists.
- Generic arbitrary mod CustomData and attribute semantics are not universally applied; many remain provenance-only.
- Full AI-facing pagination is bounded to three extra page requests per craft; search remains targeted and loaded-registry-only, not private helper-class discovery inside mod JARs.
- Full debug coverage and original 2.0.0 live parity/client/dedicated-server/modpack tests remain open.

**Invariant:** keep the original AICraftingTable 2.0.0 flow as the foundation; do not rewrite the mod wholesale; generate fresh custom AICraft outputs from behavior templates; Stage 1 remains base-functionality design only; PR #14 remains draft; `main` untouched.


## Stage 1 Package M — trusted fresh-output contract and third-party adapter bridge (2026-12-25)

**Scope:** extend Stage 1 through trusted compiled mod integrations, without dynamic class loading or AI-generated Java code.

Implemented:
- Added `TrustedItemTemplateOutputAdapter`: maps an exact registered source Item template to a fresh generated output.
- AI catalogue now lists only output adapters whose `supports(Item)` accepts that exact template. If any adapter is available, AI must select its exact `output_adapter_id`; omitting it, inventing it, or using it for block/legacy selection is rejected.
- Output factory is deterministic/side-effect-free and cannot consume ingredients. It may be called multiple times during validation and texture routing.
- Added `AICraftGeneratedOutput` marker/initializer. Trusted output adapters must return a new Item implementing this contract, not merely an unrelated new vanilla/mod Item. Common generation initializes identity after recipe/transfer provenance and rejects missing ID/name.
- Fresh trusted outputs have stale nested AICraft metadata removed before generating new ID/name/provenance; unrelated mod CustomData remains.
- Built-in `MainItem`, `MainBrushItem` and `AICraftArmorItem` implement the new identity contract; `MainFoodItem` inherits it through MainItem.
- Brush and armor now use shared generated-name status logic, so required but unverified mechanics are visibly RED on those output classes as well.
- Trusted mechanic inspectors now explicitly inspect the exact generated output stack separately from source template evidence; conflicting VERIFIED/MISSING answers fail closed as UNKNOWN.
- Late `registerItemAdapter` / `registerBlockAdapter` calls refresh an existing catalogue snapshot automatically.
- Added `docs/TRUSTED_ITEM_ADAPTERS.md` explaining how mods register a compiled template-output adapter and a separate exact-output mechanic inspector (e.g. a modded staff).
- Extended server debug self-test: an adapter-selected brush output goes through full `GeneratedItem.makeItem`, checks generated identity/name/status, and rejects unmarked unrelated Item outputs plus unknown adapter IDs.
- VerificationSuite source contracts now cover the output marker, call order after provenance, stale AICraft metadata cleanup, consistent name status, exact adapter selection and late adapter registration.

Important limits:
- This is an integration API, not a built-in universal staff/wand mechanic implementation. Individual mod integrations still need to register and test their real output and mechanic adapters.
- Output factory registration does not itself prove mechanics; each requested ability is inspected on the exact final output.
- Game runtime selftests, actual brush interaction, modded staff behavior, custom renderer/name behavior for external integrations, battery/enchantment persistence/sync, reconnect, dedicated server and multiplayer remain NOT TESTED.
- Millions-example corpus/training/retrieval and persisted same-concept variations are still not implemented.
- Current exact-head Build is pending; inspect push and PR conclusions before claiming Package M passes. Stage 1 remains NOT COMPLETE; PR #14 stays draft; main untouched.


## Full owner requirements audit and execution rule (2026-12-25)

Full item-by-item audit is stored in `archive/project-memory/docs/ENGINEERING_NOTEBOOK.md`, section **FULL OWNER REQUIREMENTS AUDIT — STAGE 1**. Corrected overall estimate: **~50% of the full owner list**. Stage 1 is NOT COMPLETE.

Package M CI: initial runs 51766087108 / 51766092873 failed only due to stale brush source-contract expectation (fixed ID vs actual BrushItem output contract). Fixed in PR head `079cbcb486dc53e52233e78f7785f685fb0be62c`; exact Push Build 51766864913 PASS and PR Build 51766869078 PASS. CI does not prove live Minecraft acceptance.

Important main-branch correction: an audit file was briefly created on main by mistake and immediately deleted. Tree compare to baseline `d3a7ca200c6831ecb138d1611afe615dc2a61721` shows no changed files; two add/delete bookkeeping commits remain in main history. Do not make further main writes. Archive writes are targeting `archive/project-memory` explicitly.

**Standing execution rule from owner:** Every time the code is checked, simultaneously compare against and execute the next safe missing Stage 1 checklist item. Do not stop at reporting audit. Implement the next item where possible, add regression/source/live fixtures, then update BRANCH_STATUS, Owner Memory, Engineering Notebook, Stage 1 checklist, handoff, swarm continuity and Control Room Issue #5. Always show the overall %; only change it from verified progress. Preserve original mod architecture; Stage 1 only; PR #14 Draft; main untouched.

Highest remaining priority from audit: real in-game acceptance of debug selftests and actual transfer mechanics; next code work should add specific staff/wand pattern and exact trusted integration fixture only where the source class/API can be established. Million-example training and concept variations remain not implemented.


## Stage 1 Package N — staff/wand recipe patterns and exact-output mechanic gates (2026-12-25)

**Code head:** `1e029f5432d2318853328e085ffe468fa7da3fc8`  
**CI:** Push Build 51768360283 PASS; PR Build 51768367645 PASS. Both ran against the same exact head.  
**PR #14:** remains OPEN/DRAFT, base `main`.  
**Owner test checkpoint artifact:** workflow artifact 17840889824, `AI-Crafting-Lab-Minecraft-1.21.1`.  
**Mod JAR SHA-256:** `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`.  
**Artifact ZIP SHA-256:** `ca1582125f92cbe6c330757d9690ce526c433463e304da8df6c83b2b46190680`.  
**Untouched original reference JAR SHA-256:** `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971` (verified exact).

### Implemented
- Distinct name-constrained 3x3 Staff and Wand patterns; both are exactly nine slots:
  - Staff focus = slot 0; shaft pieces = slots 4 and 8 (diagonal).
  - Wand focus = slot 1; handle = slot 4.
- Focus slot is strict: accepts registered/tagged gems, crystals, ingots/metal and explicitly listed vanilla magical materials; rejects ordinary planks, stick/rod handles, tools, food, wearables, containers and arbitrary unclassified items.
- Slot roles: STAFF_FOCUS, STAFF_SHAFT, WAND_FOCUS, WAND_HANDLE.
- Request-aware matching searches the requested Staff/Wand family first, preventing structurally similar tools from winning solely due declaration order.
- AI planner receives exact focus/shaft/handle positions and is instructed that the shape/class alone proves only the base archetype, not a magic ability.
- Catalogue boosts actual StaffItem/StaveItem/WandItem/RodItem class matches and includes staff/rod/wand focus/shaft synonyms.
- GeneratedItem adds explicit `staff use` / `wand casting` mechanic intent when the matching recipe shape is selected. ItemMechanicValidator only returns VERIFIED when a trusted mechanic inspector proves the requested label on the exact generated output; absent evidence stays UNKNOWN (red).
- Added live registered-ItemStack fixture `selfTestStaffWandPatterns()`, exposed through `/aicraft debug selftest`.
- VerificationSuite covers string fixtures for separate staff/wand patterns, focus/handle roles, Russian names, rejection of ordinary planks and anti-confusion with shovel/each other.
- Found and fixed a real matcher bug: focus C validated the item but failed to record it as the first matched material, which made a correct staff/wand shape appear unmatched. Both ItemStack and string matcher paths now retain C as the matched material.

### Owner gameplay-test checkpoint
This exact-head CI-passing mod build is now suitable for targeted in-game testing of:
1. `/aicraft debug selftest` (all focused fixture checks, including staff/wand and brush).
2. Brush crafting/archaeology behavior.
3. Staff pattern: slot 0 amethyst shard, slot 4 stick, slot 8 stick; expected result is a generated AICraft item with RED/UNKNOWN staff use until a real integration adapter is installed.
4. Wand pattern: slot 1 amethyst shard, slot 4 stick; expected RED/UNKNOWN wand casting until a real integration adapter is installed.
5. Confirm a staff/wand arrangement is not auto-classified as a shovel or each other.

### Limits / remaining
- No concrete modded Staff/Wand implementation is bundled yet; this package deliberately does not fake spellcasting. It tests base pattern selection and fail-closed UNKNOWN status only.
- No runtime game acceptance has been performed by the developer; owner should test in a backup/throwaway world and send the exact selftest output and any crash/latest.log if something fails.
- Energy charge/enchantment transfer persistence, armor equip/render/repair, multiplayer/client sync, dedicated server, full original-binary parity, million-example corpus/training and repeat-concept variations remain open.
- Overall owner-list estimate: **~51%**. This is a small verified step, not Stage 1 completion.


## Package O — ITEM/BLOCK registry separation and legacy-provider fallback (2026-12-25)

**Code commits:** `c59bbb1e4a6795bae980ff27468e20da8387fd0b`, `8d8727064b0da748a37e0e3ca30c44cb9ebacc07`, `2c19233219c03d4a92e1a1c1f1667d825772346d`, `52dbe5c9be49de53ce28b5a5cade98750235afbc`.
**Current exact branch/PR head at recording:** `8832f2a3ae257ee3d3f679f9bf8f79f6f676546c` (also includes the parallel repeat-variation continuity correction).
**Exact-head Build:** Push run 51770015594 and PR Build run 51770020534 are IN_PROGRESS; refresh before claiming PASS.
**PR #14:** OPEN/DRAFT, base `main`. `main` untouched.

### Observed owner error
- The AI Workbench reported: `A BlockItem is a block template, not an item output. Select its exact BLOCK registry entry.`
- A second failure reported: `AI selected an unregistered legacy implementation:`.
- The errors exposed two independent compatibility/routing defects in selection handling.

### Source-confirmed causes and fixes
1. `GeneratedItemClassRegistry.isAllowedItemImplementation` did not reject `BlockItem`. Consequently its ITEM registry wrapper could be included as a generation-allowed item candidate even though the corresponding `Block` is the correct BLOCK template. Added an early `item instanceof BlockItem` rejection. The registered Block remains in the BLOCK catalogue and still generates a fresh AICraft block.
2. The original 2.0.0 provider may use the older `item_class` field and omit the newer `implementation_type` / `implementation_id`. Normalization previously copied arbitrary `item_class` text into `implementation_id`, converting a legacy descriptive class into a strict unregistered factory ID. It now preserves the legacy path and lets the legacy resolver normalize known old aliases or safely select `standard` / `food`; an explicitly supplied unknown `implementation_id` remains rejected.
3. AI correction prompts now include the actual server validation reason, explicitly remind the model that BlockItem is not an ITEM template, and explain the original legacy-ID omission rule.

### Regression coverage
- Added `selfTestItemBlockTemplateSeparation`: verifies stone's BlockItem is excluded from ITEM candidates, its Block is allowed in BLOCK candidates, and an ordinary item remains eligible.
- Added `selfTestLegacySelectionCompatibility`: checks an old empty basic response resolves to standard, an edible empty response resolves to food, and an explicitly unregistered legacy ID is still rejected.
- Added both fixtures to `/aicraft debug selftest`.
- Added VerificationSuite source-contract coverage for filtering, compatibility normalization, contextual retry messaging and debug wiring.

### Verification boundary / remaining
- Exact-head Push/PR Build was still running when this record was written. No PASS claim until both complete on the exact current head.
- No owner in-game retest of the two reported cases has yet been observed. Do not claim the screenshot issue fixed in a live session until it is retested.
- Overall owner-list estimate remains **~51%**; this bug fix does not close Stage 1. Stage 1 remains NOT COMPLETE. Keep PR #14 Draft and do not modify/merge `main`.

## Package O — exact-head verification and owner retest package (2026-12-25)

**Code-bearing verified head:** `1aea68f543d23d6b8d76686ed4959177b31debe2`. PR #14 HEAD matches this commit at verification time.
**Exact-head CI:** Push Build `51770387174` PASS; PR Build `51770393168` PASS.
**Focused verifier:** `:verifyModLogic` PASS. Logs specifically report `BlockItem catalogue separation and original legacy fallback: PASS`, followed by `All focused regression checks passed.`
**Owner retest artifact:** CI artifact `17843135088`, `AI-Crafting-Lab-Minecraft-1.21.1`.
- Built mod JAR SHA-256: `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9` (757,519 bytes).
- Full artifact ZIP SHA-256: `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4` (1,127,793 bytes).
- Untouched original reference JAR SHA-256: `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- ZIP contents verified: current mod JAR + original reference JAR. The compiled JAR contains both new runtime regression fixture methods and the debug command class.

Initial exact-head Build attempt `51770015594` exposed one unrelated compile error in `AICraftDebugCommand`: `MainItem` was used but not imported. Added the missing import in commit `e8a244bfcb5208122bcaa9ca3b26b9a25e182f92`; final Push/PR runs above then passed at the same code head. Deprecated NeoForge client-extension warnings remain existing warnings, not build failures.

**Owner gameplay retest NOT YET DONE.** CI/source tests prove filtering and legacy normalization contracts, not a live Minecraft generation session. Retest in a throwaway/backup world with the new artifact: (1) request a normal generated block and verify it routes through BLOCK and yields a fresh AICraft block; (2) request a basic generated item/food through the configured old provider path if it still emits legacy-shaped responses; (3) run `/aicraft debug selftest` and retain `latest.log` if the selection error recurs.

Overall owner-list estimate remains **~51%**; Stage 1 NOT COMPLETE. PR #14 OPEN/DRAFT, base `main`; do not merge. Main remains untouched.

## Package P — persistent same-concept craft variations (2026-12-25)

**Code/test SHA:** `1aea68f543d23d6b8d76686ed4959177b31debe2` (the current BRANCH_STATUS-only commit may be newer; code tree is unchanged).  
**CI:** exact-head Push Build 51770387174 PASS; exact-head PR Build 51770393168 PASS.  
**PR #14:** open, Draft, base `main`. `main` was not modified.

### Implemented
- Added world `SavedData` `aicraft_variation_history`, scoped by player UUID + normalized result concept + exact 9-slot positioned recipe SHA-256 fingerprint.
- Retains at most 512 global records and the latest 8 accepted variants per player/concept/recipe. Next variation index is derived from the maximum stored index, so trimming old records does not reset numbering.
- Stores accepted variant ID/name/template/output registry ID/visual summary/index/seed/time. Bounded visual summaries are saved on AICraft metadata; the actual selected template ID uses the correct `templateRegistryId` key.
- AI item planner receives previous design summaries, template IDs/output IDs, prior variant indexes/seeds and a variation seed. It receives the base normalized concept (not an ID suffixed with `-v2`) and is instructed to preserve the same functional role and all required mechanics while creating a distinct visual treatment.
- On repeated normal crafts of the same exact concept/grid, creates a separate generated ID `<base>-vN-<playerKey>` and display label `(Вариант N)`, bypasses the ordinary cached-item path, and generates a new output. Player key prevents two players from overwriting each other's variant IDs.
- First accepted craft also records variant #1, including when the old generated-item cache path is reused.
- Variation metadata is stamped on the result, but history is committed only after `armGeneratedResult` accepts the output. Failed/cancelled crafts are not stored as accepted history.
- Special-book modifier and explicit identity-preserving regeneration remain excluded from new-identity variation behavior.
- Added `/aicraft debug variations` to inspect held item's variation metadata and the current player's latest 32 accepted variants.
- Added live server fixture `CraftVariationHistorySavedData.selfTestRecipeFingerprint()` and wired it into `/aicraft debug selftest`; it checks stable copies, exact slot position and stack count changes, and index continuation after history retention.
- Added `VerificationSuite.verifyCraftVariationContinuity()` to check persistence schema/limits, exact template/visual fields, prompt history, base-concept continuity, delegate propagation, distinct ID routing, history commit ordering and debug visibility.
- Removed a duplicate VerificationSuite method before the passing exact-head build.

### Validation and owner test artifact
- Push 51770387174 PASS; PR 51770393168 PASS on SHA `1aea68f543d23d6b8d76686ed4959177b31debe2`.
- Artifact ID `17843135088`; artifact ZIP SHA-256 `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`.
- Mod JAR SHA-256 `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`.
- Original reference JAR inside the ZIP SHA-256 still matches `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- Owner gameplay test is now needed: run `/aicraft debug selftest`; craft same exact 3x3 grid and same idea at least three times; verify names/IDs are distinct and the history index rises (#1, #2, #3); hold each result and run `/aicraft debug variations`; restart server and confirm history persists; test two different players with same recipe; confirm special-book modifier and explicit regeneration retain prior identity behavior. Use a backup/throwaway world. Record exact chat output and `latest.log`.

### Honest limitations
- No menu presenting several alternative variations at once yet; current behavior generates the next distinct version on the next repeat craft.
- The local GPT planner receives prior visual summaries and variation instructions. The legacy remote proxy fallback does not yet receive the previous-variant context, so distinct visual design is not guaranteed in that provider mode (it still gets the variant ID/name and saved metadata).
- No live Minecraft execution has been performed by the developer; world persistence, UI result handling, visual difference and multi-player collision behavior need owner testing.
- This does not implement the million-example craft corpus, model training/evaluation, per-mod staff/wand mechanics, broad component transfer, or full parity/runtime acceptance.

**Overall owner-list estimate: ~52%. Stage 1 remains NOT COMPLETE.** Do not merge; PR #14 stays Draft; main untouched.

## Package Q — restore explicit BLOCK crafting through both providers (2026-12-25)

**Verified code head:** `8d070efe77c5b27666798ffa61caf6d6be5df957`. PR #14 head matched this SHA at verification time.
**Exact-head CI:** Push Build `51775206865` PASS; PR Build `51775214362` PASS.
**Focused verifier:** `:verifyModLogic` PASS. Logs explicitly report:
- `Explicit BLOCK output routing and legacy-provider image adapter: PASS`
- `Tall-grass block intent, CROSS image conversion and whole-word placeability: PASS`
- `All focused regression checks passed.`

**Owner retest artifact:** `17844835635`, `AI-Crafting-Lab-Minecraft-1.21.1`.
- Mod JAR: 765,645 bytes; SHA-256 `10cbb4eb056cc63dc307376a8915a505f9230d46cc367ecfa67d9cf419e9d508`.
- ZIP: 1,136,244 bytes; SHA-256 `0159fa7d0225f815a30b736ca2927cd51fd94cac30ae194a5de44e6e69e7426f`.
- ZIP contains `aicraft-2.0.0.jar` and `aicraft-2.0.0-original-reference.jar`.
- Original reference JAR SHA-256 remains `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.

### Source changes
1. Added `BlockOutputIntent`: whole-word Russian/English block detection; exact registered BLOCK ID routing; shape selection for CROSS plants and cube/slab/stairs/fence/wall. `Блокнот` is deliberately not a block request.
2. `ItemGenerator` now routes explicit block intent before the provider split. The local OpenAI mode uses the existing `GPTBlockGenerator`; the original remote-provider mode keeps its existing `ItemRequest(craftingGrid,id,name)` and reuses the returned image to create a fresh AICraft `GeneratedBlock`/`AIBlockItem`. No new remote endpoint was invented.
3. For the legacy provider, solid block faces are normalized to 16x16; high/tall grass uses `CROSS` plant bounds and an optional exact `minecraft:tall_grass` template for supported physical properties. Unsupported storage/machine/energy mechanics remain MISSING and are not fabricated.
4. `CrossTexture` now falls back to the existing bounded guaranteed pixelizer when a legacy image has a recognizable plant but weak grid edges.
5. `SSelectIdeaPacket` bypasses the cached ordinary-item result when the selected concept/registry ID explicitly requests a block. Once generated, the AICraft block is stored under its stable ID and the original recipe/result-slot path remains in use.
6. `ItemMechanicValidator` uses whole-word block tokens, so `Блокнот` no longer receives a false `Block placement` requirement.
7. Added runtime selftests and VerificationSuite fixtures for Russian/English block intent, tall-grass CROSS image conversion, false-positive rejection, both provider routes and cached-item bypass.

### Owner test required
**Live Minecraft test is NOT YET DONE.** In a backup/throwaway world, use the same provider mode that previously failed:
1. Craft/select `Блок высокой травы` and verify the result is an AICraft plant BlockItem, not a generic `MainItem`; place it and confirm it appears as a plant.
2. Repeat a normal block craft and confirm it also reaches the BLOCK path.
3. Craft an ordinary item and confirm it still uses the legacy item route.
4. Check `Блокнот` does not become a placeable-block mechanic request.
5. Run `/aicraft debug selftest`; keep exact chat output and `latest.log`.

### Limits / honesty
- The original remote proxy provides a single generated image, not the local block planner's three-face block plan. Its fallback reuses that image for the block texture and infers basic block shape/properties; the local OpenAI mode still uses the richer `GPTBlockGenerator`.
- No client placement, save/reload, multiplayer, dedicated-server or owner gameplay acceptance is claimed by CI.
- This closes a block-routing defect, not every original feature. Overall owner-list estimate remains **~52%**; Stage 1 NOT COMPLETE. PR #14 remains OPEN/DRAFT; `main` untouched.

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
