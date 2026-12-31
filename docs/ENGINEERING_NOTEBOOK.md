# Engineering Notebook — AI Crafting Lab

**Owner:** mismotomos  
**Maintainer / integration lead:** Chief (ChatGPT coordination chat)  
**Last updated:** 2026-12-24  
**Canonical memory archive:** `archive/project-memory`  
**Implementation branch:** `chief/restart-2.0.0-from-original`  
**Integration PR:** [#14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14) — draft  
**Coordination branch:** `coordination/ai-chief-charter`  
**Control Room:** [GitHub Issue #5](https://github.com/mismotomos/AI-Crafting-Lab/issues/5)

This is the project's single, append-only durable engineering memory. It is stored only on `archive/project-memory`; code is developed in the named working branches. It is intentionally append-oriented: future agents must record discoveries and decisions here rather than leaving them only in chat. Requirements, hypotheses, source-confirmed facts, test results and completed fixes must always be clearly distinguished.

## Mandatory rule: record every meaningful discovery

Whenever any AI/agent discovers an error, regression, limitation, root cause, workaround, or solution, it MUST append a note to this file on `archive/project-memory`, update `AI_SWARM_RESTART_HANDOFF.md` in this archive branch, and update the code branch's `BRANCH_STATUS.md`. When the discovery changes shared agent behavior or ownership, update the coordination branch's `AI_COORDINATION_MASTER.txt` and Control Room Issue #5. Do not copy this notebook into coordination or feature branches.

### Bug record template

Use a unique ID: `BUG-YYYYMMDD-NNN`. Every bug record must contain:

1. **Status:** OBSERVED / REPRODUCED / ROOT_CAUSE_CONFIRMED / FIXED / REGRESSION_TESTED / RUNTIME_VERIFIED.
2. **Exact base and fixed commit SHAs:** never write "latest" without the SHA.
3. **Trigger conditions:** the exact player action, recipe/grid shape, item state, config, mod list, world/client/server condition, or input data under which it occurs. If not reproduced, say STATIC_SOURCE_FINDING and do not invent runtime conditions.
4. **Expected behavior vs observed behavior:** explain the difference concretely.
5. **Evidence:** exact classes, methods, line ranges if known, logs, screenshots, workflow IDs, or reproducible fixtures. Keep secrets and API keys out.
6. **Root cause:** separate proven causes from hypotheses. Do not call a plausible theory confirmed without evidence.
7. **Minimal safe fix:** explain why it preserves the original 2.0.0 flow and why a small patch/adapter is enough.
8. **Regression coverage:** tests added, exact command/result, exact-SHA CI. Explicitly say NOT TESTED for client/server/modpack checks not performed.
9. **Compatibility and rollback:** affected APIs/data/packets/texture IDs, migrations, risks and rollback path.
10. **Next action and owner:** what the next AI should inspect or implement, without reopening settled questions.

### Decision record template

Use a unique ID: `DEC-YYYYMMDD-NNN`. Each decision must record: question/problem; evidence and constraints; chosen option; rejected alternatives and why; invariants that must remain true; exact files and interfaces affected; tests/evidence; implementation status; remaining uncertainty; and next safe action. A design proposal is not an implemented feature.

### Update / correction rules

- Append corrections instead of erasing the original history. Reference the old ID and explain what new evidence changed the conclusion.
- If an issue is disproven, mark it DISMISSED with evidence; do not silently delete it.
- Do not claim a bug is fixed because a patch was written. Use the status ladder above.
- Every implementation commit must also update the handoff with changed files, behavior preserved, exact tests/CI SHA, runtime gaps, and rollback.
- Before editing shared files, post `[CLAIM]` in Issue #5 with exact HEAD, files owned, scope, and test plan. Afterward post `[UPDATE]` or `[HANDOFF]` with commit SHA and evidence.
- The owner has specifically requested that the next AI can understand the project directly from GitHub without requiring the user to repeat earlier reasoning.

---

## Current project facts that must not be rediscovered or contradicted

### Baseline and preservation
- The original `AICraftingTable-1.21.1-2.0.0 (1).jar` in `reference/` is the immutable behavioral reference. Recorded SHA-256: `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- Editable source is an imported NeoForge 1.2.0 baseline and is NOT an exact source reconstruction of the separate 2.0.0 JAR. Binary parity must be proven, not assumed.
- `main` is frozen for this restart. Do implementation work on `chief/restart-2.0.0-from-original` through draft PR #14. Keep this archive branch documentation-only. Do not merge or alter `main`.
- Preserve the original table/menu, idea flow, generation/selection, dynamic item/food/brush/block outputs, texture pipeline, recipe book/ghost recipes, recipes, save/load, networking, data and user experience wherever they work.
- Prefer small adapters, validators, data fields and wrappers. Rewrite an existing subsystem only for a demonstrated architectural defect, with parity tests, migration and rollback.
- Ordinary crafting returns a fresh AICraft item/block with its own stable ID. A vanilla/mod registry Item or Block is a template/evidence source only, never the ordinary output. Existing AICraft special-book modification is a narrow compatibility exception.

### Development stages and AI quality
- **Stage 1:** improve the original 2.0.0 creation system. At craft time, create the new AICraft identity, establish base mechanics, transfer compatible actual ingredient state, create the initial visual identity, and save provenance. Stage 1 must pass its acceptance gate before Stage 2.
- **Stage 2:** acts on an already-created Stage 1 item; balance/refine properties and behavior, prepare settings for Stage 3, and may add particles or a 3D item model.
- **Stage 3:** not specified. Do not invent its functionality.
- `Just` is the weakest AI analysis-quality setting. Analysis quality is independent of development-stage number; Just does not mean Stage 1, and MAXIMUM does not mean Stage 3. Mandatory server validation stays active at every quality setting.

### Core Stage 1 invariants
- Read all 9 grid slots in row-major order, with actual ItemStack state. Name, exact shape, slot roles, registry IDs, tags/classes and requested mechanics cross-check each other.
- Discover all registered Item and Block entries from vanilla and all loaded mods. Keep a complete local index and expose pagination/search; an LLM prompt may be bounded but the full catalogue must be queryable.
- Separate template descriptor, trusted compiled adapter and fresh AICraft output. Never execute model-generated code or bytecode.
- Transfer compatible real source state. A charged battery must produce a new AICraft output with compatible stored charge/capacity semantics, not zero. EMPTY, CHARGED, NO_CAPABILITY and UNKNOWN are different; missing/unreadable is never zero.
- Strict Visual Architect chooses composition and final resolution. 16×16 is default; 24×24 and other justified dimensions are allowed where the pipeline supports them. Never force a valid chosen dimension back to 16×16.
- Visual decisions use ingredient identities, exact positions, materials, recipe role and relevant craft examples. Owner illustration: gold + gold + rails can teach a reusable harmonious metallic palette and rail-like motifs for similar recipes, not a literal pasted sprite collage.
- Example retrieval/training is not complete merely because the requirement is documented. Never claim training without an actual dataset, run, model and evaluation.
- Red means the requested mechanic is missing/unsupported/unknown on the new output. Green requires server-verified functionality. UNKNOWN is never green.
- AICraft-AI's real endpoint/model/auth contract remains unconfirmed. Do not invent one. Preserve the original provider path as an interim fallback where available.

---

## BUG-20261224-001 — adaptive texture resolution is blocked by a hard 16×16 normalization

**Status:** ROOT_CAUSE_CONFIRMED by static source inspection; NOT YET FIXED; NOT RUNTIME_REPRODUCED.  
**Observed on branch HEAD:** `711cdd520f78eb73798785e5f3c2e3151d6e7bff`.  
**Scope:** Stage 1 item texture creation; ordinary generated items that return a raw generated PNG.

### Trigger conditions
- A generated item returns non-null `GeneratedItem.rawTexture()`.
- `SSelectIdeaPacket.applyGeneratedResult(...)` handles that result and calls `TextureManager.applyTexture(rawTexture, id)`.
- The source image passes through `SpritePipeline.process` and returns a usable square sprite.
- Even if pixel recovery produces a 24×24 (or another supported non-16) sprite, final normalization still forces 16×16.

This is a static path analysis. It has not yet been reproduced in a live Minecraft client with an AI-generated 24×24 icon.

### Expected vs observed source behavior
- **Expected:** strict Visual Architect selects 16×16 by default, but may select 24×24 (or another justified supported size). That exact decision must survive image recovery, disk storage, packet sync and live rendering.
- **Observed:** final item normalization always creates a 16×16 canvas; the image prompt also explicitly demands a 16×16 native bitmap. Therefore 24×24 cannot currently survive as the chosen final size.

### Confirmed evidence and root cause
1. `src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java`, method `applyGeneratedResult`: a non-null `generatedItem.rawTexture()` is passed to `TextureManager.applyTexture`.
2. `src/main/java/com/watermelon0117/aicraft/common/TextureManager.java`, method `applyTexture`: after `SpritePipeline.process`, it unconditionally calls `SpritePixelizer.fitNativeInventoryIcon(output.sprite())` and logs `native 16x16 inventory canvas`.
3. `src/main/java/com/watermelon0117/aicraft/common/SpritePixelizer.java`, method `fitNativeInventoryIcon`: it hardcodes a 16×16 output canvas and a 14×14 content area.
4. The upstream recovery path already allows square sprites from 16 through `SpritePixelizer.MAX_SIDE=32`; `SpritePipeline.Output.usable()` accepts that bounded range. The 16×16 final fit discards that flexibility.
5. `src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTImageGenerator.java` currently instructs image generation to produce exactly a 16×16 native bitmap enlarged by nearest-neighbor. There is no separate Visual Architect resolution field/reason in `ItemResult` yet.
6. `MyBlockEntityWithoutLevelRenderer.DynamicItemInstance` already allocates a square `NativeImage` from the actual image width and renders using that size; this is a promising existing path, but client rendering still needs runtime verification.

**Proven root cause:** the fixed-resolution constraint appears in both the visual-generation prompt and the final `TextureManager → fitNativeInventoryIcon` processing step. The final normalizer alone is sufficient to force every output to 16×16 even if an earlier stage recovers 24×24.

### Minimal additive fix plan
- Extend the validated visual response contract with an architect-selected resolution and short rationale. Preserve backward compatibility: if the old provider omits this field, default to 16.
- Keep the Visual Architect separate in responsibility: it owns composition and dimensions; the image generator follows its decision and does not silently choose another resolution.
- Add a target-size overload for the final pixel-art fitter. Preserve the existing no-argument/legacy method behavior as 16×16 for old call sites. First support/test 16×16, 24×24 and 32×32 because the current recovered sprite pipeline is bounded to 32; expand the bounded supported set deliberately if a larger size is later approved.
- Replace the prompt's fixed 16×16 requirement with the validated chosen dimension; still require square ARGB pixel art, transparency, nearest-neighbor sampling, complete centered silhouette and one normalization pass.
- Persist the architect decision, rationale, and actual final width/height in the new AICraft stack's provenance/CustomData; store the final PNG at the selected dimensions.
- Keep the existing dynamic texture packet and renderer flow unless client tests show a specific blocker. Do not globally resize sprites or alter block textures as part of this item-only patch.
- Retain 16×16 as the default so existing generated items and old saved textures are unchanged.

### Required regression tests and gates
- Pure image fixtures verify exact 16×16 default, exact 24×24 and 32×32 output, centered silhouette, transparency and preserved aspect ratio.
- A 24×24 recovered sprite must remain 24×24 at the bytes returned by `TextureManager.applyTexture`; it must not be silently reduced to 16×16.
- Old provider response without an architect field must still create a 16×16 texture.
- Validate missing, null, malformed and out-of-range resolution responses safely; a non-default size needs a non-empty reason. Model output never bypasses server validation.
- Run `compileJava`, `compileVerificationJava`, `verifyModLogic`, `check`, `build`; report exact-head GitHub Actions IDs.
- Live client icon render, packet sync, restart/reload, saved output persistence and legacy 16×16 compatibility are NOT TESTED until explicitly executed.

### Next safe task
Implement only the adaptive item-texture path in a focused additive patch on `chief/restart-2.0.0-from-original`. Keep Stage 2 features out. Re-read current HEAD and CLAIM shared files in Issue #5 before editing. Update this BUG record through append/correction with the fixed commit SHA and test evidence.

---

## DEC-20261224-001 — append-only engineering memory is mandatory

**Status:** OWNER CONFIRMED; PROCESS RULE NOW RECORDED.  
**Question:** how can later AI sessions continue project work without asking the owner to repeat the reasoning or losing the conditions behind a bug/solution?

**Decision:** each meaningful bug, discovery, fix, workaround and architecture decision gets a durable, evidence-based record in this notebook and a summary in the restart handoff. Cross-agent process rules are mirrored to the coordination branch. Chat memory is helpful but is never the sole source of truth.

**Reason:** another AI needs the exact trigger, expected/observed behavior, proof, root cause, chosen solution, compatibility constraints, test status and next action—not merely a statement that "there was a texture problem."

**Invariants:**
- Record exact branch and SHA; never rely on a floating "latest" label.
- Distinguish source-confirmed fact, hypothesis, owner requirement, planned change and implemented/tested behavior.
- Do not erase history; append a correction referencing the earlier note.
- Never claim build/runtime verification without exact evidence.
- Update this archive notebook and handoff, then update the relevant working branch's `BRANCH_STATUS.md`; coordinate shared agent rules through the coordination branch.
- Preserve the original AICraftingTable 2.0.0 base and keep `main` untouched.

**Implementation status:** this notebook and the process-rule mirrors are being committed now. Adaptive texture code is still unimplemented.

---

## Open work ledger (status at this notebook creation)

| Area | Confirmed current state | Not yet proven / next gate |
|---|---|---|
| Original JAR baseline | Immutable reference stored; SHA recorded | Full original behavior and asset/data parity |
| Original crafting experience | Existing table/menu/generation path present in candidate source | Full 2.0.0 in-game parity |
| Template catalogue | Runtime registry index foundation exists | Model-facing pagination and complete hierarchy/behavior evidence |
| Fresh AICraft output | Template/output separation and dynamic base items exist | Every requested mechanic family needs trusted adapters and tests |
| Energy | AICraft per-stack EnergyStorage implementation and source-state transfer code exist | End-to-end charged source → new output → save/load/reconnect/client sync in real modpack |
| Enchantments/durability/components | Some transfer paths and fixtures exist | Compatibility matrix and live third-party state adapters |
| Visual Architect | Requirement specified; current pipeline still forces 16×16 | Resolution field, model prompt decision, 24×24 persistence/render tests |
| Craft-example visual learning | Requirement specified, including gold + gold + rails example | Real example dataset, retrieval, model use, evaluation and provenance |
| AI quality `Just` | Owner ordering recorded | User-facing config/model budgets and actual profile implementation |
| AICraft-AI | Intended primary AI | Real endpoint/protocol/model/auth contract not supplied/confirmed |
| Stage 2 | Roadmap only | Wait for Stage 1 acceptance |
| Stage 3 | Unspecified | Do not invent features |
| Full runtime verification | Not claimed | Client, dedicated server, multiplayer, persistence, modpack tests |

**Last note:** 2026-12-24. This document is the authoritative engineering journal; update it whenever a new bug, fix or decision is discovered.


---

## DEC-20261224-002 — separate canonical AI memory from code and coordination branches

**Status:** DOCUMENTATION REORGANIZATION COMMITTED; REF VERIFICATION PASSED FOR THE CHECKED BRANCH SET.  
**Date:** 2026-12-24.  
**Owner request:** make the repository easy to navigate, keep long-term project memory in one dedicated branch, and give every other branch its own purpose/completed-work/open-task list. Keep `main` frozen.

### Problem
The same large `OWNER_PROJECT_MEMORY.md` had been mirrored into every branch. Some branches also carried duplicated copies of engineering notebooks, roadmaps and coordination documents. This made it unclear which copy was authoritative and caused stale links and conflicting branch roles.

### Decision
- Create `archive/project-memory` as the sole documentation-only canonical memory branch.
- Store owner memory, engineering notebook, restart handoff, AI master prompt, swarm continuity guide, complete branch index, Stage 1 checklist, owner specifications, roadmap, parity baseline and audit evidence there.
- Keep production code in implementation/feature branches; keep agent assignment/coordination rules in `coordination/ai-chief-charter`.
- Give every non-main working/coordination branch a root `BRANCH_STATUS.md` recording its purpose, recorded work, open tasks, PR status and verification boundaries. Add README links back to the archive and branch index.
- Remove duplicate owner-memory copies and duplicate full project-wide journals/specifications from feature/coordination branches. Do not remove source code, task-specific technical references, or historical commit history.
- Keep `main` frozen; this cleanup did not move its ref or change its content.

### Preserved owner invariants
The memory/archive move does not change the product contract:
- Improve the original AICraftingTable 2.0.0 idea, not replace it.
- Crafting creates a fresh custom AICraft output; existing vanilla/mod Items/Blocks are templates/evidence only.
- RED means a requested mechanic is absent/unsupported/incomplete and the output would be a hollow placeholder; GREEN requires server-verified mechanics on the same fresh output; UNKNOWN is never green; basic objects may remain neutral.
- Understand intent, exact nine-slot layout, naming, materials, classes, tags, ItemStack state, and separate patterns for tools/armor/brushes/staffs/food/blocks/ordinary items.
- Discover all registered vanilla and loaded-mod templates through a complete local index with search/pagination; do not claim access to private unavailable classes.
- Transfer actual compatible charge/capacity semantics, enchantments, durability, attributes and components into the new output; missing capability is not zero.
- Stage 1 is the only craft-time item-design stage. It creates base functionality/initial visual/provenance; Stage 2 is post-creation refinement after Stage 1 acceptance; Stage 3 remains undefined. `Just` is lowest AI analysis quality, separate from stage number.
- 16×16 stays default; justified 24×24 or another supported size is allowed if the Visual Architect chooses it and the entire pipeline preserves it.
- Craft examples (including `gold + gold + rails`) inform reusable visual associations; a millions-example dataset/training run must not be claimed without evidence.
- Repeating a similar recipe offers same-concept variations.
- Persist recipe/state/template/adapter/visual/variation provenance and provide comprehensive operator debug commands.
- Preserve the original mod's existing working flow; do not rewrite whole subsystems without proven necessity.

### Branches and files
- New branch: `archive/project-memory`; canonical docs-only source of truth.
- Implementation branch: `chief/restart-2.0.0-from-original`; code integration and Stage 1 implementation.
- Coordination branch: `coordination/ai-chief-charter`; AI roles, ownership and coordination contract.
- All other non-main working/coordination branches retain their source/task history and now have branch-specific status pages.
- A `BRANCH_INDEX.md` lists all 16 refs present at this reorganization snapshot, including the protected `main` and archive branch.

### Evidence and validation
- GitHub branch listing showed 16 refs including `archive/project-memory` and `main`.
- Owner-memory and full engineering-notebook copies were removed from working/coordination branches; the primary code branch no longer carries the full project-wide journal.
- All 14 non-main code/coordination branches were checked for `BRANCH_STATUS.md`; each has a purpose and done/open-work sections. Branch README navigation was checked on the branch sets.
- The archive tree is documentation-only; no mod source/build code is present.
- The `main` ref remained `d3a7ca200c6831ecb138d1611afe615dc2a61721` during this cleanup.
- No source code was changed by this reorganization. No build/CI or Minecraft runtime test was run or claimed.

### Risks / remaining housekeeping
- Historical branches and their open/closed PRs are intentionally retained. The branch index labels superseded/archival candidates; do not delete them without owner approval.
- The coordination assignment record and live Control Room remain in their own locations and are linked from the archive; they are not duplicated as a second canonical source.
- Branch heads can change after this record. Refresh refs and update the index/status files after future work.

### Next action
Use `STAGE1_START_CHECKLIST.md` to prepare implementation. Begin only in the assigned code branch after reading the owner memory and posting a CLAIM in Issue #5. The first recommended contained coding task remains the source-confirmed adaptive item-texture issue `BUG-20261224-001`, preceded by re-reading the exact current baseline and checking parity implications.

## DEC-20261224-003 — final owner-requirements and AI-memory consistency audit (2026-12-24)

**Scope:** cross-check of the owner's latest restatement against the canonical archive, active branch records, coordination contract, master prompt, live Git refs and Control Room Issue #5. This is a documentation/consistency decision, not a code-completion claim.

### Owner requirement coverage

The canonical contract and Stage 1 checklist cover all of the owner's requirements:
- preserve and extend the supplied AICraftingTable 2.0.0 foundation; use surgical changes and require evidence/parity/rollback before any subsystem rewrite;
- create a fresh AICraft item/block with its own identity, name, data, mechanics, texture and provenance; registered vanilla/mod items/blocks are template/evidence only;
- keep requested name, player intent, exact nine-slot layout, ingredient roles, material and state consistent;
- classify tools, each armor piece, brush, staff/rod/wand, food, blocks and ordinary items separately; do not infer tool intent from any shaped recipe;
- index all registered vanilla and currently loaded-mod Items/Blocks and inspect reachable classes/interfaces/properties/components/capabilities; preserve full local search/pagination and explicitly state the private-helper introspection limit;
- enforce RED = confirmed missing/unsupported/incomplete mechanic; UNKNOWN/YELLOW = not verifiable; GREEN = all required mechanics working on the same fresh AICraft output and server-verified; NEUTRAL = ordinary item with no special mechanic requested;
- transfer actual compatible stack charge/capacity semantics, enchants, durability, attributes, components and trusted mod data, distinguishing CHARGED/EMPTY/NO_CAPABILITY/UNKNOWN and recording APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN;
- complete the one craft-time Stage 1 base-functionality design; keep post-creation Stage 2 gated on Stage 1 acceptance and Stage 3 unspecified; Just remains AI analysis quality, not a development stage;
- have a strict Visual Architect choose 16x16 by default and a justified 24x24/other size when needed, with end-to-end dimension preservation and coherent Minecraft pixel art;
- build traceable craft-example retrieval/data/evaluation toward a millions-example target without claiming training before real evidence;
- offer same-concept variants for repeated crafts, persist full provenance, and provide permission-gated comprehensive debug commands.

### Corrections made during this audit

1. Corrected the owner-memory navigation sentence that incorrectly pointed missing project-wide docs to the implementation branch. The canonical location is archive/project-memory.
2. Made OWNER_PROJECT_MEMORY.md the mandatory first read in the swarm continuity guide and canonical master prompt.
3. Corrected stale master-prompt wording that conflated RED with UNKNOWN and asked for unrelated multiple ideas on repeated recipes. RED, UNKNOWN/YELLOW, GREEN and same-concept variations now match the canonical owner contract.
4. Added an explicit current-state note so older pre-restart statements about the provider fallback and source status are treated as historical. The latest handoff remains the evidence source for implementation status.
5. Clarified the branch-memory model: the full owner contract and project-wide notebook/handoff live only in archive/project-memory; each work branch keeps its own BRANCH_STATUS.md and task-specific history; coordination/ai-chief-charter keeps coordination rules. Do not re-mirror a full owner-memory copy into every branch.

### Live Git verification

At this audit:
- repository branch listing contained 16 refs, including archive/project-memory and main;
- archive/project-memory HEAD: 2555e901c70b8e478cef50e4285edf3ba650a5e5 before this documentation commit;
- primary implementation HEAD: 9949f4ef616340afa999f47cd5e1303129d15b1f; PR #14 open/draft;
- coordination branch HEAD before its follow-up: 24c2e0a1933776418bafd2c15b9aaca766a6a064;
- current check found OWNER_PROJECT_MEMORY.md only on archive/project-memory plus the older historical copy on main; the other 14 non-archive work/coordination refs do not carry it. This matches the post-reorganization single-source policy. A prior Issue #5 mirror report predates that reorganization and must not be used as current branch topology.
- the exact current primary HEAD had no reported commit-status checks at the time of this audit. Earlier CI on a different SHA does not verify this HEAD.

### Validation boundary / remaining implementation work

This audit found complete documentation coverage for the owner requirements; it did not implement or prove those features. Current source work and open items are detailed in the latest AI_SWARM_RESTART_HANDOFF.md and primary branch BRANCH_STATUS.md. In particular, armor adapters, adaptive texture resolution, craft-example retrieval/evaluation, same-concept variation persistence, the complete debug suite, fresh exact-HEAD CI and end-to-end client/server/modpack persistence/network tests remain open or unverified. Do not call Stage 1 complete from this audit.

### Mandatory continuation

Every future agent must read OWNER_PROJECT_MEMORY.md first, refresh all live refs/PR/Issue #5 status, claim an assigned branch, append branch-specific findings to that branch's BRANCH_STATUS.md, append project-wide findings here and in the handoff, and publish the update to Issue #5. Keep main untouched.

### Addendum — primary branch HEAD after this audit's status update

After DEC-20261224-003 was recorded, the audit added a 14-line documentation-only entry to the primary branch BRANCH_STATUS.md:
- new branch/PR #14 tip: 4219d8eaa0a67fa86010673bec11f3f9a4d69f2c;
- parent and unchanged code-bearing HEAD: 9949f4ef616340afa999f47cd5e1303129d15b1f;
- GitHub commit detail confirms BRANCH_STATUS.md was the only changed file (14 additions, 0 deletions);
- commit-status query for the new tip returned zero statuses (pending/no checks).

Therefore, when starting a new session, use 4219d8e as the branch/PR tip and 9949f4 as the last code-bearing parent until a later code commit appears. Do not call either commit CI-passing based on earlier workflows.

## BUG-20261224-001 implementation slice — Visual Architect adaptive item texture sizes (2026-12-25)

**Implementation branch:** chief/restart-2.0.0-from-original  
**Starting code base:** 9949f4ef616340afa999f47cd5e1303129d15b1f (branch tip 4219d8eaa0a67fa86010673bec11f3f9a4d69f2c included only a documentation/status update after that code base).  
**Current code HEAD:** 9bcbbe2a13b078d173fe9047c1244625009a573a  
**PR:** #14, draft.

### Confirmed defect revisited

The original source defect remains exactly the owner-reported behavior: GPTItemGenerator/GPTImageGenerator only requested 16x16, and TextureManager's final SpritePixelizer.fitNativeInventoryIcon(source) call always allocated a 16x16 canvas even though SpritePixelizer's recovery path could already return a bounded 16–32px sprite. A justified 24x24 decision therefore could not survive the final texture pipeline.

### Changes committed

- Added backward-compatible Visual Architect response fields to ItemResult: texture_resolution and texture_resolution_reason. Missing legacy provider fields default to 16x16. Only 16, 24 or 32 are accepted; 24/32 require a non-empty rationale, otherwise the safe default is 16.
- Added a strict Visual Architect policy and explicit decision context to GPTItemGenerator. It defaults to 16x16, chooses 24x24/32x32 only when silhouette/readability genuinely requires more pixels, selects the smallest suitable size, and cannot use visual choice as evidence of mechanics.
- Passed the selected size/rationale into GPTImageGenerator. Existing callers still use the old overload and therefore retain 16x16. The generated-image prompt now describes the exact requested native grid, transparent one-pixel border, Minecraft pixel-art style, and recipe-context visual inspiration.
- Added normalizeInventoryResolution and an overloaded pixelizeGuaranteed/fitNativeInventoryIcon in SpritePixelizer. Existing single-argument methods remain compatible and default to 16. The selected size is constrained to 16/24/32, all use a one-pixel transparent margin, and an already-normalized sprite is returned unchanged (idempotent).
- Added a resolution-aware SpritePipeline.process overload. All three successful routes (legacy encoder reconstruction, direct recovered sprite, deterministic fallback) now return the Visual Architect's selected native dimensions.
- Added a resolution-aware TextureManager.applyTexture overload. The legacy method remains and defaults to 16; the selected size now survives the final fit and saved PNG.
- Persisted selected and applied resolution, rationale, actual width/height and status in the generated AICraft item's CustomData.
- Added focused regression checks for 16/24/32 fitter output, fallback output, idempotent final normalization, and old provider response defaults/rationale requirements. Added a complete SpritePipeline resolution fixture as well.

### Self-review corrections recorded

- Initial image prompt patch accidentally emitted literal backslash-n text instead of newline separators. Corrected the Java string escapes in commit 94ecc2e159a6df84ebe749f7cb5b90f8185b39e3.
- Initial normalization order could overwrite the original rationale before capturing it. Corrected by resolving the size and rationale into local variables before writing normalized fields in 740d449eb175085d36577e5d7a3b732f37322e23.
- Initial self-test only tested the final fitter; expanded it to exercise the guaranteed fallback and repeated normalization in d0ec3215983f7ba2e89673a0a7a0b38461832309.
- A later review noticed the recovered/legacy SpritePipeline routes did not use the requested size internally (only TextureManager's later call did). Fixed all recovered routes in 45d6e8c9e5d471172e752aea0dbbfe33dbd0bf69 and added an end-to-end pure pipeline fixture in 9bcbbe2a13b078d173fe9047c1244625009a573a.
- A first verification-edit attempt used the wrong import anchor; it made no repository change. The subsequent test edit used the correct same-package/explicit ItemResult imports and committed successfully.

### Changed source/test files

- src/main/java/com/watermelon0117/aicraft/gpt/opanai/ItemResult.java
- src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java
- src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTImageGenerator.java
- src/main/java/com/watermelon0117/aicraft/common/SpritePixelizer.java
- src/main/java/com/watermelon0117/aicraft/common/SpritePipeline.java
- src/main/java/com/watermelon0117/aicraft/common/TextureManager.java
- src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java
- src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java
- src/verification/java/com/watermelon0117/aicraft/common/VerificationSuite.java

### Tests and verification boundary

- PASS (source-level inspection): Visual Architect size and rationale flow is wired from planner response through image prompting and selected-size texture storage; previous public method signatures are retained as 16x16 defaults.
- PENDING: exact-HEAD GitHub Actions build and focused verification suite for 9bcbbe2a13b078d173fe9047c1244625009a573a. Run IDs 51747327698 (push) and 51747330385 (pull_request) were queued/in progress when this entry was prepared. Do not copy PASS from an earlier SHA.
- NOT TESTED: live Minecraft client dynamic renderer, dedicated server, save/reload, reconnect, networking, client sync, resource reload, actual generated artwork quality and representative modpack runtime.
- NOT COMPLETE: this is only the first Stage 1 package. It does not complete craft-example retrieval/training, complete template search pagination, armor/equipment adapters, same-concept variation persistence, the full debug suite, or the full Stage 1 acceptance gate.

### Addendum — exact-HEAD CI and artifact verification (2026-12-25)

The two workflows for the code-bearing commit completed successfully:
- SHA: 9bcbbe2a13b078d173fe9047c1244625009a573a
- Push Build run 51747327698: SUCCESS.
- Pull-request Build run 51747330385: SUCCESS.
- Both build jobs completed Java 21 setup, Gradle Build mod, inclusion of the untouched original 2.0.0 JAR, and upload of the artifact.

Artifact evidence:
- Artifact ID 17833281790, name AI-Crafting-Lab-Minecraft-1.21.1.
- ZIP contains aicraft-2.0.0.jar (684,804 bytes) and aicraft-2.0.0-original-reference.jar (465,010 bytes).
- Built mod JAR SHA-256: 413ceef2007963955c1d383d7faa3f7dd7372fe6b8d649a025a0ed1a8558218b.
- JAR metadata: mod 2.0.0; Minecraft 1.21.1; NeoForge minimum [21.1.244,).

This establishes compilation and the repository's configured automated verification at that exact SHA. It does NOT establish client rendering, dedicated-server operation, texture reload/sync, save/reload, reconnect, multiplayer or modpack runtime correctness. Do not send this partial development artifact as the Stage 1 user-test build.

After the successful code-bearing SHA, the branch received a documentation-only BRANCH_STATUS.md commit:
- new branch/PR tip: 9193dfce8246020cc3edd4a61e1e8ef4f4a39511;
- parent/code-bearing SHA: 9bcbbe2a13b078d173fe9047c1244625009a573a;
- sole changed file: BRANCH_STATUS.md.
Refresh CI for the new tip before making any claim that the current PR head itself has checks; source code remains the code-bearing parent above.

## Stage 1 armor adapter — implementation and correction log (2026-12-25)

**Implementation branch:** chief/restart-2.0.0-from-original  
**Latest code HEAD at log time:** b9b2ebf13325b5cdd584fcf3c01367f992af79d2  
**PR:** #14 draft.  
**Package status:** SOURCE IMPLEMENTED; latest exact-head CI still running when this note was written. Do not mark package PASS until both exact-head workflows finish and the output JAR is inspected.

### Scope and implementation
- Added a dedicated `AICraftArmorItem extends ArmorItem` base, retaining native 1.21.1 `ArmorItem`/equipment-slot behavior and the existing dynamic AICraft inventory icon renderer.
- Registered dedicated fresh AICraft output items for HEAD, CHEST, LEGS and FEET.
- `GeneratedItemClassRegistry` now maps exact registered `ArmorItem` templates to the corresponding fresh AICraft output base; unsupported slots are rejected.
- `GeneratedItem.applyArmorTemplate` validates the exact selected template, actual recipe shape and output slot on one output; copies effective attribute modifiers, max durability, exact actual-stack damage when the selected template stack is present, and compatible DYED_COLOR/TRIM. When no actual armor stack is in the recipe (normal armor-material crafting), only default template mechanics are used and provenance says TEMPLATE_DEFAULT_STACK.
- Worn texture selection uses the registered armor template's first material texture layer. Multiple visual layers are explicitly reported as partial; they are not falsely claimed transferred.
- Added provenance: equipment adapter ID/status/slot/template/source, copied attribute count, durability, visual layer count/status and failure reason.
- Mechanic validation uses 1.21.1 `Equipable` plus actual attribute modifiers, not a later `DataComponents.EQUIPPABLE` assumption.
- AICraft armor bases are excluded from external template search to prevent recursive self-selection. Existing `MainItem.isMainItem` and generated texture routing also recognize them.
- Added four inventory models, four language entries, armor slot tags, durability enchantment tag entries, and a live server self-test wired into `/aicraft debug selftest`.

### Errors and fixes recorded
1. First adapter class used an incorrect assumption for ArmorMaterial construction. Fixed to the native 1.21.1 `Holder<ArmorMaterial>` constructor.
2. First compile attempt at SHA `a08eee5c0025306037ae6df9aeebf399325b1139` failed at `GeneratedItem.java:436`: missing import `AICraftArmorItem`. Exact CI runs 51752441809 (push) and 51752447428 (PR) both failed. Added the import in commit `a15e279589eedce0e3e5c7d7b8a5af9c7dc8d7e6`; both subsequent exact-SHA runs 51752649650 (push) and 51752656975 (PR) passed.
3. Review found root `data/minecraft/tags/item/**` resources were in the repository but not declared by the ordinary source resource roots. Previous successful JAR listing contained `data/minecraft/tags/block/**` but none of the root item tags. Added a narrow `processResources` source copy from root `data/` into JAR path `data/` in `build.gradle`; added a source-contract check to preserve this packaging rule. Latest exact-head CI for SHA `b9b2ebf13325b5cdd584fcf3c01367f992af79d2` was in progress when recorded.
4. An early verification-test edit tried to instantiate DeferredHolder outputs in the dependency-free Gradle VerificationSuite. This would require fully bootstrapped Minecraft/mod registries and would misrepresent a source-only test as a runtime test. Replaced that approach with a source/resource contract test in VerificationSuite and moved real ItemStack/registry assertions into `GeneratedItem.selfTestArmorAdapters()`, wired to the permission-level-2 server debug selftest after registry startup.
5. Review found the common finalizer could overwrite adapter provenance by writing an earlier cached CustomData snapshot. Fixed by re-reading the live ItemStack CustomData after transfer helpers, before final mechanic status is written. This fix is part of the armor implementation and protects other state adapters too.
6. Review found armor's first transfer copied max durability but not damage from an exact matching armor ingredient stack. Added exact Damage copying when the selected template stack is genuinely present; default template probes start at zero and are not represented as player state.

### Changed/added files (armor package)
- src/main/java/com/watermelon0117/aicraft/items/AICraftArmorItem.java
- src/main/java/com/watermelon0117/aicraft/init/ItemInit.java
- src/main/java/com/watermelon0117/aicraft/items/MainItem.java
- src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java
- src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java
- src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java
- src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java
- src/verification/java/com/watermelon0117/aicraft/common/VerificationSuite.java
- build.gradle
- src/main/resources/assets/aicraft/models/item/meta_{helmet,chestplate,leggings,boots}_item.json
- src/main/resources/assets/aicraft/lang/en_us.json
- data/minecraft/tags/item/{head_armor,chest_armor,leg_armor,foot_armor}.json
- data/minecraft/tags/item/enchantable/durability.json

### Verification boundary
- Build/VerificationSuite at intermediate SHA a15e279589eedce0e3e5c7d7b8a5af9c7dc8d7e6: PASS on push run 51752649650 and PR run 51752656975. This is before the root-data packaging fix.
- Latest SHA b9b2ebf13325b5cdd584fcf3c01367f992af79d2: CI pending at record time. Must wait for exact result and inspect the JAR for root /data/minecraft/tags/item paths.
- Live runtime armor fixture is present in /aicraft debug selftest but has NOT BEEN EXECUTED in a launched Minecraft server.
- Player equipping, armor layer rendering, enchanting, repair, damage, resource reload, save/reload, reconnect and multiplayer remain NOT TESTED.
- Multi-layer custom armor visuals are PARTIAL; only the first source layer is currently selected, and provenance records extra layers as not transferred. Do not call all armor visual assets complete until this is addressed.
- This package does not complete Stage 1; registry AI pagination, battery persistence/sync, craft-example retrieval/evaluation, same-concept variation persistence, full provenance, full debug and all original parity gates remain open.

### Addendum — Package I armor tags, packaged JAR and exact CI evidence (2026-12-25)

**Code-bearing SHA:** 094ff0d9654fa873d5566a640090da46c92a7555.

#### Exact-head automation
- Push Build run 51753899833: SUCCESS on 094ff0d9654fa873d5566a640090da46c92a7555. All steps passed, including Build mod, inclusion of untouched original JAR, and upload.
- PR Build run 51753902677: still IN_PROGRESS at the time this note was prepared. Do not mark the PR check complete until it is observed.
- Artifact ID 17836226103, name AI-Crafting-Lab-Minecraft-1.21.1, size 1,072,950 bytes.

#### Exact artifact inspection (performed on downloaded artifact)
- ZIP SHA-256: 30987e224c42b6111d3ab63befab4abb2226f3d4db66b79b4bea582e87d6d45d.
- Built mod JAR: aicraft-2.0.0.jar; size 700,681 bytes; SHA-256 e5bdb090eb2229f971c254cb133d16181b65f6e480e6c43ed9653d39aef0fe59.
- Original reference JAR: 465,010 bytes; SHA-256 6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971 (matches canonical original reference).
- JAR contains 384 entries. Metadata: modId aicraft, version 2.0.0, Minecraft [1.21.1], NeoForge [21.1.244,).
- Manual ZIP/JAR listing confirmed all required resources inside the built mod JAR:
  - assets/aicraft/models/item/meta_helmet_item.json
  - assets/aicraft/models/item/meta_chestplate_item.json
  - assets/aicraft/models/item/meta_leggings_item.json
  - assets/aicraft/models/item/meta_boots_item.json
  - data/minecraft/tags/item/head_armor.json, chest_armor.json, leg_armor.json, foot_armor.json
  - data/minecraft/tags/item/enchantable/head_armor.json, chest_armor.json, leg_armor.json, foot_armor.json, durability.json
  - data/minecraft/tags/item/dyeable.json and trimmable_armor.json
  - the prior mining/mining_loot resource tags remain present.
- This verifies the root data/ → JAR /data/ processResources correction, not just repository file presence.

#### Runtime boundary remains
- The live server /aicraft debug selftest for all four equipment slots and the mismatched-template negative case is wired but not run in a launched Minecraft server.
- Player equipping, worn rendering, repair interactions, enchantment behavior, trims/dye, resource reload, save/reload, reconnect and multiplayer remain NOT TESTED.
- Multi-layer custom armor visual templates still expose only the first source layer on the current AICraft item; provenance explicitly records extra layers as partial/not transferred. Do not describe multi-layer armor visuals as fully complete.
- Package I remains an implementation/build-tested slice, not Stage 1 acceptance.

#### Additional vanilla integration discovered and fixed
- Inspection of 1.21.1 item tags showed armor uses four separate enchantable tags in addition to the base slot tags. Added all four AICraft outputs to their slot-specific enchantable tags, plus dyeable and trimmable_armor. The source/resource verifier and in-game resourceaudit now require these assets.

## Package J — structured nine-slot recipe provenance v2 (2026-12-25)

Code SHA: b8292d50dd99c26c1f4680abe9cc0732c6ade9ba
PR: #14 draft
Status: source + exact-head push/PR Build PASS; launched-game runtime NOT TESTED.

### Implementation
- Ordinary generated crafts with a recipe grid store recipeSnapshotVersion=2 and schema aicraft:recipe_snapshot_v2.
- Snapshot contains all nine 0–8 slots, with explicit EMPTY/PRESENT states.
- Present slots store namespaced item ID, Java class, count, damage/max damage, durability state and semantic role.
- Role labels distinguish armor material, mixed-pickaxe head material, handle, tool material, ingredient, empty and unclassified.
- Active and stored enchantments are stored as structured namespaced IDs/levels and as human-readable summaries.
- Raw attribute component and effective attribute summary are stored.
- Component summary is bounded; exact source CustomData is nested as provenance only if under the size limit. Oversized values are marked PARTIAL, not silently treated as complete.
- Each source stack records EnergyStorage as NO_CAPABILITY / CHARGED / EMPTY / UNKNOWN, with stored/capacity/receive/extract data where readable.
- Added /aicraft debug provenance, which reads the immutable snapshot from the held output's CustomData and displays template, adapter, mechanic status and slot-level source data.
- Armor live selftest now also asserts that the finalized output still contains exactly 9 snapshot entries and correct occupied/empty slot data after mechanic-status finalization.

### Failed attempt and fix
- SHA 2aad9cec3c5ea2877b20ddd373c22f1072dd1a6f failed both Build jobs 51755861352 / 51755867855 because replacing the snapshot method accidentally removed the pre-existing snapshotText(String,int) helper.
- Restored the bounded formatter in b8292d50dd99c26c1f4680abe9cc0732c6ade9ba; no other behavior was changed for that compile fix.
- Exact SHA runs 51756084181 (push) and 51756091214 (pull_request): both SUCCESS.

### Artifact evidence
- Artifact ID 17836283966, size 1,078,290 bytes.
- ZIP SHA-256: 959125977dec939a90faab0a508e8b97cdce486f18615741fb5f677f58db86a8.
- Built mod JAR: 706,426 bytes; 384 entries; SHA-256 46f20577db23c1f59d870d28a08693ad7c7f431f07903d1bb0c8ac2ed1abb037.
- Confirmed compiled entries: GeneratedItem.class, RecipeShapeMatcher.class, AICraftDebugCommand.class.
- Original reference JAR: 465,010 bytes; SHA-256 6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971 (matches original).

### Boundaries / remaining work
- /aicraft debug provenance and the live armor snapshot selftest have NOT BEEN EXECUTED in a launched Minecraft server.
- Snapshot is evidence/provenance, not proof that every source component is operational on the output.
- The next package is a unified per-field transfer-result ledger with APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN, exact source slot + registry ID + reason. Provenance-only values must never be mislabeled APPLIED.
- Save/reload, reconnect, network sync and multiplayer persistence remain NOT TESTED.
- Package J does not complete Stage 1.

## AUDIT-20261225-001 — point-by-point owner-list implementation audit (2026-12-25)

**Audited branch:** chief/restart-2.0.0-from-original  
**Audited branch tip:** e17753e3baead1d55d702a5e2459e48f57882bd7  
**Code-bearing implementation SHA documented by Package J:** b8292d50dd99c26c1f4680abe9cc0732c6ade9ba  
**Current PR:** #14 OPEN / DRAFT → main.  
**main:** d3a7ca200c6831ecb138d1611afe615dc2a61721, untouched.  
**Latest CI for audited branch tip:** push run 51756522784 SUCCESS; PR run 51756528895 SUCCESS. These are build checks, not launched Minecraft runtime tests.

### Owner requirements — audit result

1. **RED when requested mechanics are absent/incomplete:** PARTIAL. GeneratedItem sets the displayed name red and adds a red MISSING lore line when a required mechanic is known to be missing. UNKNOWN gets yellow and is not green. This is directionally correct, but mechanic-intent vocabulary and trusted adapter coverage are finite; unrecognized concepts such as arbitrary staff behavior are not comprehensively detected. Generic MainItem fallback must be hardened so a modded template with untransferred behavior cannot silently become ordinary/neutral.
2. **Never return an existing vanilla/mod item as an ordinary craft result:** IMPLEMENTED for ordinary item/block generation paths. Item templates resolve to fresh MainItem/MainFoodItem/MainBrushItem/AICraftArmorItem stacks; block templates route through GeneratedBlock/AIBlockInstaller to a fresh AICraft block. Explicit special-book modifier behavior is a deliberate exception that modifies an existing AICraft-generated target, never an external vanilla/mod template.
3. **One craft-time Stage 1, template → new AICraft output:** ARCHITECTURE PRESENT / ADAPTER COVERAGE PARTIAL. The planner is instructed to select registered template IDs and server output factories. Current output families are generic dynamic item/tools, food, brush, four armor slots, and dynamic blocks. Not every modded class's special mechanics has a matching AICraft output adapter.
4. **Name must match the intended object:** PARTIAL. Requested concept and name are sent to the planner; output name is supplied through the generation path, and known tool/armor pattern matches are name-gated. There is no general semantic name-vs-output/adapter validator for arbitrary object concepts.
5. **Pattern detection, not everything a tool:** PARTIAL. Exact 3x3 patterns exist for pickaxe, axe, shovel, hoe, helmet, chestplate, leggings and boots; mixed-material pickaxe and positive/negative fixtures exist. Brush is discovered through BrushItem class; no general brush recipe pattern, staff/rod pattern, or broad learned pattern system is present.
6. **Use full crafting context:** PARTIAL / FOUNDATION PRESENT. The normal table packet passes a server-copied ItemStackArray; planner gets row-major 0–8 positions, registry IDs, display names, classes, counts, durability, energy, attributes, enchantments and components. RecipeShapeMatcher checks recognized structure against the requested name. Generic CLI overloads may lack actual ItemStack data; full intent handling for arbitrary concepts remains unproven.
7. **Preserve battery/other actual state:** PARTIAL. A per-stack NeoForge EnergyStorage implementation exists; exact selected/unique source-stack charge, capacity and receive/extract booleans are copied to a fresh AICraft output. Active compatible enchantments are merged; unsupported enchantments are provenance-only; damage ratio and armor-specific attributes/damage are handled. However ordinary attribute modifiers and most mod-specific CustomData are recorded as provenance rather than made operational on output. Only NeoForge EnergyStorage is directly supported; other energy APIs need trusted integrations. Save/load/reconnect/network runtime behavior has not been tested.
8. **Millions of crafting examples / training:** NOT IMPLEMENTED. Recipe snapshots now create useful source data, but there is no example database, retrieval/ranking subsystem, training pipeline/run, model version, or evaluation corpus. Snapshot capture is not training.
9. **Minecraft-like texture, 16x16 default, justified larger size:** SOURCE + CI IMPLEMENTED. Visual Architect chooses 16/24/32 with reason for non-default values; dimensions pass through pixelizer, sprite recovery, TextureManager and output metadata. Actual client render/reload/scale and visual quality remain NOT TESTED. No example-retrieval influence is implemented.
10. **Repeat same concept → same-concept variations:** NOT IMPLEMENTED. No variation ID/seed, variant storage, similarity relationship or same-concept option generation was found in the current source tree.
11. **Save data used in craft:** PARTIAL. Recipe snapshot v2 stores all nine positions, EMPTY/PRESENT, registry IDs/classes/counts/damage, roles, active/stored enchantments, attributes, component summaries, bounded CustomData and energy state. Still missing the unified per-field transfer outcome ledger (APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN + exact source slot/ID/reason), full item tag evidence, provider/model/quality metadata, example/dataset references, variation lineage, full visual plan/hash, and runtime persistence/sync proof.
12. **Complete debug suite:** PARTIAL. Permission-2 commands include held, provenance, special-book, grid, registry counts, implementation inspect, descriptors, catalogue refresh, stack mechanic, selftest, energytest, audit, resourceaudit, block inspection/selftests/textures and concept inspection. Missing AI-facing search/pagination, template result pages/cursors, adapter-specific list/inspection, quality/model/pages/budget traces, transfer outcome inspection, variations and persistence/network diagnostics.
13. **Preserve original mod idea and foundation:** FOUNDATION PRESERVED / FULL PARITY NOT COMPLETE. Work remains on restart branch derived from original 2.0.0; original reference JAR is kept in build artifacts and hash-verified; main untouched. Full class/resource/behavior parity and live regression against original are not complete.
14. **Index every loaded vanilla/mod template class:** LOCAL INDEX IMPLEMENTED / AI ACCESS PARTIAL. RuntimeImplementationCatalog iterates every registered Item and Block after mod registration, retains full IDs/class hierarchy/components/tags/attributes/evidence. Prompt sends only a ranked subset (max 80 items + 48 blocks); there is no AI search endpoint or offset/cursor/page workflow. It indexes registered runtime objects, not hidden private helper classes inside arbitrary mod JARs.
15. **Brush template:** BASE ADAPTER IMPLEMENTED. MainBrushItem extends actual BrushItem and registry resolves BrushItem templates to fresh AICraft brush output. A dedicated brush recipe pattern and broad modded-brush runtime validation remain open.
16. **New compiled classes for unique mechanics:** PARTIAL / INSUFFICIENT. TrustedItemMechanicAdapter/TrustedBlockMechanicAdapter are extension interfaces and legacy output registration supports trusted factories, but current built-in set is small and no large family of real staff/mod-specific behavior adapters is registered. Do not tell the owner arbitrary modded special behavior transfers automatically.
17. **One basic craft-time Stage 1 only:** DOCUMENTED / ARCHITECTURALLY FOLLOWED. Stage 2 remains post-acceptance; Stage 3 is unspecified. Stage 1 is still incomplete.
18. **Ingredient order and exact state:** FOUNDATION IMPLEMENTED. The 3x3 positions and state feed the planner and provenance; recognized patterns use exact slot arrangement. Complete role taxonomy beyond current patterns is open.
19. **Enchanted pickaxe ingredient keeps enchantments:** TRANSFER PATH IMPLEMENTED / TEST COVERAGE PARTIAL. GeneratedItem merges compatible active enchantments from ingredient stacks; incompatible enchantments are saved as PRESERVED_NOT_APPLIED. The existing live selftest primarily tests enchanted-book modifier + target flow, not a full normal craft using a pre-enchanted pickaxe as the direct ingredient. Game runtime not executed.
20. **No wholesale rewrite:** FOLLOWED. Changes have been surgical, additions are on the restart implementation branch, and main remains untouched.

### Highest-priority remaining work

A. Add exact per-field transfer records and prevent provenance-only values from being mistaken for applied mechanics.  
B. Harden generic adapter selection/status so every requested/untransferred mod-specific mechanic becomes MISSING or UNKNOWN rather than neutral/green. Add staff/rod and brush intent/pattern handling where supported; build real trusted adapters for verified unique behaviors.  
C. Provide full registry search/pagination (bounded pages/cursors) so AI can query beyond 80/48 prompt candidates.  
D. Build traceable craft-example retrieval, then measured dataset/training/evaluation; do not claim millions until evidence exists.  
E. Implement same-concept variation generation and persistence.  
F. Complete missing provenance fields and runtime save/load/packet sync/reconnect.  
G. Complete debug surface and execute the live server/client/armor/battery/enchantment/brush tests, modpack tests and full original 2.0.0 parity matrix.  
H. Only then run the complete Stage 1 acceptance gate and request owner gameplay testing.

**Conclusion:** The owner's list is NOT all done. Packages H (adaptive texture), I (armor adapter source/resources), and J (recipe provenance v2) have build-tested implementation slices. Several central owner requirements are still partial or not implemented. This audit is source-based, not a runtime certification.


## DEC-20261225-004 — field-level transfer outcomes and conservative source selection

**Date:** 2026-12-25  
**Implementation branch:** `chief/restart-2.0.0-from-original`  
**Latest implementation/test commit:** `b4f4f1bdefedd046ef9db8cb774238e6524b4483`  
**Status:** implemented in source; exact-head CI pending at note time; Minecraft runtime NOT TESTED.

### Problem / source evidence

Before this decision, `GeneratedItem.transferCompatibleIngredientState` could select the first stateful ingredient when the chosen template was absent. In a recipe containing multiple stateful ingredients this could silently attribute damage, CustomData or attributes to the wrong source. Existing provenance also stored source CustomData and attribute summaries without a single field-level record distinguishing operational application from historical retention. Energy transfer combined capability setup and ingredient charge into one status, which could make a template's default empty capability appear to be a transferred charge.

### Chosen implementation

- Added bounded `aicraft.transferOutcomes` schema v1. Each entry records field, status, source slot, source registry ID, source value, output value, reason and adapter ID.
- Status vocabulary: `APPLIED`, `PRESERVED_NOT_APPLIED`, `MISSING`, `UNKNOWN`. The ledger has a 128-entry cap and an explicit truncation flag.
- Durability outcome records ratio mapping to the actual generated output's durability range.
- Arbitrary source CustomData and generic attribute modifier summaries are recorded as `PRESERVED_NOT_APPLIED`; provenance is not treated as live behavior.
- Exact template stack remains preferred. Fallback is allowed only when exactly one stateful ingredient exists. Multiple possible sources produce UNKNOWN; never pick the first candidate.
- Energy capacity and ingredient charge are distinct outcomes. A template probe may configure output capacity, but if it is not an actual recipe ingredient its default charge is not labelled as transferred.
- Compatible active enchantments receive per-enchantment outcomes; unsupported stored enchantments remain explicitly provenance-only.
- `/aicraft debug provenance` now displays transfer outcomes, status colors, source slot/registry ID, adapter, values and reason.
- VerificationSuite checks source contract and debug visibility. It does not substitute for runtime ItemStack tests.

### Changes and review corrections

1. Initial implementation added ledger helper and outcomes for state, energy and enchantments.
2. Self-review found an accidental call to `AICraftEnergyStorage.selfTest()` in the crafting path; removed immediately. Self-tests must never run per craft.
3. Self-review found ambiguous state selection was separately logged UNKNOWN while individual fields could still say MISSING. Corrected field outcomes to UNKNOWN when source ambiguity is the cause.
4. Split energy capacity from energy charge so a non-ingredient template probe cannot be mistaken for charge transfer.
5. Added provenance debug output and source-contract assertions.

### Preserved invariants

- Original AICraftingTable 2.0.0 flow remains the foundation; no wholesale rewrite.
- Ordinary generated crafting still returns fresh AICraft outputs, not external vanilla/mod template stacks.
- The special-book modifier remains its explicit existing-AICraft-target exception.
- Stage 1 remains the only active development stage; no Stage 2 work was introduced.
- Main is untouched; PR #14 remains draft.

### Validation

- Exact implementation/test commit: `b4f4f1bdefedd046ef9db8cb774238e6524b4483`.
- Push Build run `51758240963` and PR Build run `51758249318` were IN_PROGRESS when this record was written. Refresh exact-head results before claiming pass.
- Live durability transfer, pre-enchanted pickaxe ingredient, charged battery transfer, debug provenance command, save/reload, reconnect, capability sync, multiplayer, dedicated server and modpack tests: NOT TESTED.

### Remaining risks / next actions

- Add a real server-side fixture for normal enchanted tool ingredient transfer (not only special-book flow).
- Validate charged energy ingredient transfer including exact source slot, stored amount, capacity, canReceive/canExtract and stack copies after save/reload/reconnect.
- Implement trusted adapters for compatible mod-specific CustomData/attributes and foreign energy APIs; do not generically copy foreign state into unrelated item classes.
- Review enchantment outcomes against pre-existing output enchantments to avoid overstating newly applied state.
- Extend debug to pagination, adapter inventory, model/quality/budget trace, variations, sync and persistence.
- Keep APPLIED reserved for actual output state. Never mark the Stage 1 checklist green based on provenance-only values or source text contracts.

## DEC-20261225-005 — Stage 1 Package L: complete-registry discovery and strict brush/mechanic gates

**Date:** 2026-12-25  
**Implementation branch:** `chief/restart-2.0.0-from-original`  
**Status:** source changes committed; exact-head Build pending (push 51761745115). Runtime Minecraft tests NOT RUN.

### Why this package
The owner requires the AI to choose from a broad catalogue of registered vanilla/modded classes, interpret ingredient order and context, return a fresh AICraft item/block, and never label a visually convincing but functionally empty result green. The prior planner sent only a ranked subset and recipe positions but did not explicitly pass each slot's semantic role. The brush example also needed a real class/recipe path rather than a generic item.

### Implementation
1. `RuntimeImplementationCatalog` has deterministic bounded item/block searches over the full loaded, generation-allowed registry index. The debug `catalogsearch` command lists paged results including registry ID, mod ID, Java class hierarchy and mechanic evidence.
2. `GPTItemGenerator` accepts discovery-only `catalogue_search` responses on ordinary crafts. It requests a page of 20, returns exact registry IDs and class/evidence details, and requires a final selection. The process is limited to three extra pages (offsets 0, 20, 40), rejects duplicate page requests, and is disabled when an implementation ID is explicitly enforced or while processing special-book modifiers.
3. Search terms expand common Russian concepts (e.g. посох/жезл/кисточка/кирка/лопата) into class and registry vocabulary (staff/rod/wand/brush/pickaxe/shovel). Ranking can use class hierarchy and static mechanic evidence; a recognized Brush shape gives a priority boost to real BrushItem classes.
4. Every prompt crafting slot now gets `slot_index`, physical `position`, `stack_snapshot`, `semantic_role`, and `role_source`. This preserves the distinction among head material, handle, armor material, brush bristle, brush core, and empty/unclassified slots.
5. Specialized native DiggerItem classes remain UNKNOWN until the requested pattern matches their exact native subtype. A specialized Item subclass not represented by a trusted output adapter is never marked as a verified generic item.
6. Turquoise/special book concepts require exact registry-backed special-book identity and a valid recipe pair with an existing AICraft target. The color/name itself is not evidence. The original special-book target-modification exception is preserved.
7. Brush support:
   - Match the vanilla-like 3x3 brush arrangement: feather/bristle in slot 1, core material in slot 4, handle in slot 7.
   - Slot-role output is explicit.
   - The planner is told the brush shape, role positions and required archaeology mechanic.
   - Candidate ranking boosts BrushItem implementations.
   - Resolver emits a new `MainBrushItem` AICraft output for a BrushItem template; the output inherits the real Minecraft BrushItem implementation.
   - `ItemMechanicValidator` requires a concrete BrushItem and reports archaeology brushing evidence.
   - `/aicraft debug selftest` creates an output from the exact minecraft:brush template and checks it is not the vanilla template object while its archaeology behavior is verified.
8. `/aicraft debug adapters` displays the inspection adapter inventory separately from compiled fresh-output factories.

### Validation
- Added source-contract tests for all the above paths.
- Added a live registry fixture for brush pattern and a live generated-output fixture to server debug selftest.
- A previous exact-head build at `60d28d2262bf9317cc4c16a0e2c5734d1dd9da70` passed push and PR Build, but it predates all Package L changes and cannot validate them.
- Later workflows were cancelled while branch updates were arriving rapidly. A single exact-head run for the current Package L status commit is queued: push run 51761745115. Wait for its conclusion before recording pass/fail. No claim of runtime success is made.

### Remaining
Million-example data, retrieval/training/evaluation, persisted concept variations, adapters for arbitrary modded staff/wands/unique mechanics, universal component transfer, foreign energy APIs, and live tests remain open. Stage 1 is not complete. Keep the original AICraftingTable 2.0.0 flow; do not rewrite unrelated systems. PR #14 remains draft and main is untouched.

## DEC-20261225-006 — Trusted generated-output contract and exact-output mod adapter bridge

**Date:** 2026-12-25  
**Implementation branch:** `chief/restart-2.0.0-from-original`  
**Status:** source and VerificationSuite changes committed; exact-head push 51766087108 / PR 51766092873 pending at record time.

### Problem
A trusted template-output factory that returned a non-empty ItemStack different from the template could still return an unrelated ordinary vanilla/mod Item. That did not prove the result was a new AICraft-generated item or that its dynamic identity/name were initialized. In addition, brush/armor subclasses did not use the shared red status-name behavior.

### Changes
1. Added `AICraftGeneratedOutput` in the items API. Implementations must initialize generated identity after common recipe/state provenance is written and must not erase the nested `aicraft` data. Built-in MainItem, MainBrushItem and AICraftArmorItem implement it; MainFoodItem inherits through MainItem.
2. `GeneratedItemClassRegistry.resolve` now refuses trusted template-output adapter results unless output is non-empty, differs from the source template, and its Item implements `AICraftGeneratedOutput`.
3. AI must explicitly specify an exact `output_adapter_id` whenever matching registered adapters are offered for a template. No silent auto-selection when an adapter is available. Unknown or incompatible IDs fail closed.
4. `GeneratedItem.makeItem` clears only the stale nested AICraft block from trusted output prototype data, keeps other mod CustomData, writes the fresh ID/name/template/provenance/state, then invokes the output identity initializer. Recipe and transfer provenance therefore precede the callback.
5. MainItem now provides a shared dynamic display-name helper. MainBrushItem and AICraftArmorItem use it so required but unverified mechanics are visibly red.
6. Trusted mechanic inspectors can inspect the exact final generated ItemStack. This is not interchangeable with inspecting the template. Contradictory VERIFIED and MISSING adapter results fail closed as UNKNOWN.
7. Registering a late TrustedItemMechanicAdapter / TrustedBlockMechanicAdapter refreshes a pre-existing runtime catalogue snapshot.
8. Added the integration guide `docs/TRUSTED_ITEM_ADAPTERS.md`, including the separate output-factory/mechanic-inspector contracts and the rule that no AI-supplied bytecode/classloading is permitted.

### Self-test
The template output adapter fixture now performs a full `GeneratedItem.makeItem()`, checks the created result implements the AICraft output contract and has the expected generated ID/name plus verified brush mechanics, and rejects an unrelated newly allocated Item and an unknown adapter ID. VerificationSuite checks marker usage, call order after provenance, stale metadata reset, red-name behavior, explicit output-adapter selection and auto-refresh of late mechanic adapters.

### Boundaries
The API does not mean every modded staff/wand already has a functioning integration. A specific integration must register both a supported source-template output adapter and a mechanic inspector for the fresh output; until then the requested ability stays UNKNOWN/MISSING. No million-example training dataset or concept-variation memory is introduced by this work. No live Minecraft test has yet been run. CI runs 51766087108 / 51766092873 were pending at time of writing. Stage 1 not complete; PR #14 draft; main untouched.

# FULL OWNER REQUIREMENTS AUDIT — STAGE 1 (2026-12-25)

**Overall completion estimate: ~50%. Stage 1 is NOT COMPLETE.** This is a weighted estimate of the owner's requirements, not a count of code lines or files.

## Current branch and CI evidence

Implementation branch: chief/restart-2.0.0-from-original. PR #14 remains OPEN/DRAFT, base main; do not merge. Latest PR head at audit time: 079cbcb486dc53e52233e78f7785f685fb0be62c.

- Package H: Push 51747327698 PASS; PR 51747330385 PASS.
- Package I: Push 51753899833 PASS; PR 51753902677 PASS.
- Package J: Push 51756084181 PASS; PR 51756091214 PASS.
- Package K exact-head runs on interim code were CANCELLED; later builds include the source, but runtime transfer semantics remain unverified.
- Package L: Push 51761745115 PASS; PR 51761749600 PASS.
- Package M first Push 51766087108 / PR 51766092873 FAILED on an outdated brush source-contract assertion: code correctly changed to verify BrushItem inheritance on the new output, but test still expected fixed adapter ID aicraft:brush.
- Corrected the assertion in 079cbcb486dc53e52233e78f7785f685fb0be62c. Then Push 51766864913 PASS and PR 51766869078 PASS.
- CI proves compilation and automated VerificationSuite at that head, not actual Minecraft gameplay acceptance.
- An audit file was accidentally committed to main and deleted immediately. Tree comparison against baseline d3a7ca200c6831ecb138d1611afe615dc2a61721 shows no changed files and the tree is restored; two add/delete bookkeeping commits remain in main history. No mod code/feature change remains on main.

## Complete requirement status matrix

| Owner requirement | Status | What exists / what remains |
|---|---|---|
| Preserve original AICraftingTable 2.0.0; avoid unnecessary rewrite | PARTIAL | Restart is based on original 2.0.0 and keeps core table/crafting flow. Original JAR is an immutable reference. Full parity matrix for 183 classes, 63 assets and 28 data resources remains open. |
| Craft a new item, not output the template | MOSTLY IMPLEMENTED | Ordinary craft creates a fresh AICraft output; template is only a behavior/state reference. Explicit original-flow exception: special book modifier changes an existing AICraft target preserving identity. |
| Collect all vanilla and loaded-mod templates | FOUNDATION IMPLEMENTED | Runtime index covers registered Items/Blocks in loaded registries with IDs, mod IDs, class hierarchy and available tags/components/attributes/block properties/evidence. It cannot discover private/unregistered helper classes inside arbitrary mod JARs without a mod API. |
| AI searches the whole catalogue | PARTIAL | Full local index, bounded search and pagination; AI can ask for up to three more pages of 20 entries (offset 0/20/40). Initial prompt is ranked and bounded, not the entire registry in one request. |
| Pickaxe/axe/shovel/hoe/armor/brush/food/block/basic and modded staffs/wands | PARTIAL | Built-in patterns and output adapters cover mining tools, 4 armor slots, brush, food/basic item and block foundation. Staff/rod/wand terms participate in search, but complete patterns and real per-mod mechanics/output adapters are not implemented. |
| Use existing classes as templates but create custom AICraft outputs | PARTIAL / STRONG FOUNDATION | MainItem, MainFoodItem, MainBrushItem, four AICraftArmorItem outputs and block foundation. TrustedItemTemplateOutputAdapter and AICraftGeneratedOutput contracts exist; every mod still needs an actual integration. |
| Many unique compiled mechanic classes | PARTIAL | Safe compiled output/mechanic adapter APIs exist, not a library of many completed unique abilities. Teleport/heal/invisibility/etc. remain UNKNOWN/MISSING until genuinely implemented and checked on the exact output. No green placeholder classes. |
| Distinguish tool/armor patterns from ordinary shaped recipes | PARTIAL | Separate Pickaxe, 2 Axe layouts, Shovel, 2 Hoe layouts, Helmet/Chestplate/Leggings/Boots and Brush. Real stack pattern plus concept intent are considered. Need broader negative/positive fixtures, staff/wand patterns and modded materials. |
| Brush must be a real functional brush | SOURCE + CI IMPLEMENTED; GAME NOT TESTED | MainBrushItem extends Minecraft BrushItem. Brush recipe roles: bristle slot 1, core slot 4, handle slot 7. Output is fresh AICraft, not vanilla Items.BRUSH. Mechanics checked on exact output. Latest Push/PR PASS; actual archaeology-block interaction untested in game. |
| Understand the full 9-slot crafting context/order | PARTIAL / STRONG FOUNDATION | AI gets row-major slot positions, IDs/classes/counts, durability, charge, enchantments, attributes, CustomData and recognized semantic roles. Snapshot v2 persists these. Not every possible recipe pattern/semantic role is implemented. |
| Name matches intended item | PARTIAL | Generated name saved to AICraft metadata/CUSTOM_NAME; MainItem/Brush/Armor share red mechanic status logic. No universal semantic arbiter proves arbitrary names match actual capability. |
| Red when missing mechanics; green only when it works | PARTIAL | VERIFIED/MISSING/UNKNOWN, explanations/Lore, cumulative AND and red names for MainItem/food inheritance/brush/armor. UNKNOWN is not green. Exact-output trusted inspectors exist. Generic mechanic coverage for all items/blocks is not complete. |
| Turquoise/special book is not a useless item | STRICT GATE IMPLEMENTED | Requires exact registered special-book ID/tag and valid special-book + existing AICraft target pair. Name/color alone cannot prove behavior. Runtime book operation/save/load tests remain. |
| Battery charge/capacity preserved | PARTIAL | Per-stack NeoForge EnergyStorage with charge/capacity/receive/extract. Exact template ingredient or unique energy input selected; ambiguity becomes UNKNOWN. Template probe capacity is distinguished from actual transferred charge. Foreign APIs and live persistence/sync tests remain. |
| Enchanted pickaxe preserves enchantments | PARTIAL | Compatible active enchantments merged into fresh output; per-enchantment outcomes recorded. Incompatible enchantments provenance-only; stored enchantments have separate rules. No dedicated live enchanted-pickaxe/save/sync test. |
| Transfer durability/attributes/CustomData/components/other state | PARTIAL | Durability ratio, armor properties/durability/dye/trim, compatible enchants. Generic CustomData and attributes often provenance-only, not applied to a different class. Not all container/fluid/mod-specific components are operationally transferred. |
| Record exactly what transferred | PARTIAL | Ledger APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN, field, source slot/registry ID, input/output summaries, reason, adapter ID, 128-entry cap and truncation flag. Runtime verification per field remains. |
| Preserve all crafting input data | PARTIAL | Snapshot v2 covers 9 slots, empty/present, IDs/classes/count/durability, roles, enchantments, attribute/component summaries and bounded CustomData. Missing full provider/model/profile/quality trace, dataset refs, variation IDs/seeds, texture hash, runtime persistence/sync evidence. |
| Default texture 16x16; 24/32 only when justified | IMPLEMENTED IN CODE + CI | Default 16; 24/32 need rationale; dimensions preserved through pixelizer/texture fallback. H Push/PR PASS. Live renderer/reload/sync tests remain. |
| Texture harmonizes with ingredients and Minecraft pixel-art | PARTIAL | Visual prompt guides material/palette/shape harmony and pixel-art. This is not learned from a verified large craft dataset; no in-game visual acceptance yet. |
| Train AI on millions of crafts | NOT IMPLEMENTED | No confirmed million-example dataset, retrieval index, training run/model version or evaluation pipeline. Registry search/prompt examples do not equal training. |
| Same concept repeated -> suggest variants of same item | NOT IMPLEMENTED | No persistent concept ID, variation ID/seed, similarity grouping, repeat-craft selector or linked variation history. |
| Full debug commands | PARTIAL | Permission level 2; held/provenance/specialbook/grid/registry/implementation/descriptors/adapters/catalogrefresh/catalogsearch/stackmechanic/selftest/energytest/audit/resourceaudit/placedblock/blockselftest/blocktextures/blockheld/concept exist. Missing full model/profile/quality/budget trace, variations, texture hash/network/sync/persistence/reconnect and complete parity diagnostics. |
| Only one development stage: base functionality during craft | SCOPE PRESERVED | Current work is Stage 1: create base item/block, initial mechanics, compatible ingredient state, initial visual and provenance. No later design stage is claimed complete. |
| Record every idea/change for AI swarm continuity | MOSTLY PRESERVED | Owner memory, engineering notebook, checklist, handoff, continuity, BRANCH_STATUS and Issue #5 are updated per package. This audit must be propagated to all. |

## Package summary

- H: adaptive visual resolution — source and exact Push/PR PASS.
- I: armor output adapter — source and exact Push/PR PASS; live equip/render/repair tests not run.
- J: recipe provenance v2 — source and exact Push/PR PASS.
- K: field transfer outcome ledger — source implemented; dedicated interim exact-head runs cancelled; live field semantics not proven.
- L: full registry index/search pagination, nine-slot semantic context, stricter tool patterns, special-book gate and brush — source and exact Push/PR PASS.
- M: trusted compiled template-output adapter, AICraftGeneratedOutput identity contract, exact-output mechanic inspector and shared red name status — source; stale brush test fixed; latest Push/PR PASS.

## Evidence boundaries

1. CI/source tests do not mean /aicraft debug selftest has been run in Minecraft.
2. A complete local registry does not mean every entry is sent to one AI prompt.
3. Finding a staff class does not mean its special ability works on the generated output.
4. Provenance retention does not equal active transfer.
5. EnergyStorage code does not prove save/reload/reconnect/client sync.
6. Build PASS does not mean original 2.0.0 parity or owner acceptance.
7. Adapter interfaces do not mean every mod is integrated.

## Remaining Stage 1 blockers

1. Run /aicraft debug selftest in an actual 1.21.1 NeoForge world and retain per-check logs.
2. Test brush on archaeology blocks; armor equip/render/repair/dye/trim; tool patterns; enchanted pickaxe; charged battery.
3. Verify state through save/reload, reconnect, client/server sync, dedicated server, multiplayer and modpack.
4. Implement actual adapters for specific modded staffs/wands after inspecting each mod's real API; no placeholders.
5. Add staff/wand patterns; improve semantic name/intent gates and positive/negative fixtures.
6. Extend operational transfer for compatible components/attributes/CustomData/fluids/containers/foreign energy. Do not label provenance-only as APPLIED.
7. Build traceable craft-example corpus/retrieval, then training/evaluation. Million-example target is open.
8. Implement persistent same-concept IDs, variation IDs/seeds and repeat-craft choices.
9. Complete model/profile/quality/budget/texture/variation/network/persistence debug.
10. Complete original 2.0.0 parity and client/dedicated-server/modpack matrix.
11. Obtain owner acceptance. Until then Stage 1 remains incomplete; do not issue final gameplay-test release.

## Overall estimate and execution rule

**~50% of the entire owner list.** The earlier 57% estimate was too high because it underweighted the absent million-example corpus/training, variations, per-mod mechanics, broad operational transfer, original parity and live runtime acceptance.

Going forward, code audit must happen together with checklist execution: compare the actual code to the owner list, implement the next safe missing requirement, add regression tests, and record each idea/change/fix in BRANCH_STATUS, canonical archive and Control Room Issue #5. Keep PR #14 Draft. No intended feature/code changes on main.


## DEC-20261225-008 — Package N: strict staff/wand recipe families and owner gameplay checkpoint

**Implementation SHA:** `1e029f5432d2318853328e085ffe468fa7da3fc8`  
**Exact-head CI:** Push 51768360283 PASS; PR 51768367645 PASS.  
**Owner test artifact:** 17840889824. Mod JAR SHA-256 `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`.  
**Original reference:** SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.

### Implementation
1. Added separate strict 3x3 Staff and Wand recipe families. Staff uses a focus at slot 0 and shaft pieces at slots 4/8. Wand uses focus slot 1 and handle slot 4. Both pattern strings are exactly 9 characters, checked against all current pattern entries.
2. Focus candidates are not generic material candidates. They require a registered gem/crystal/metal tag or an explicit supported vanilla/material identity. Durability-bearing tools, foods, containers, bundles, attribute-wearables, dig-action items and stick/rod handles are rejected. Ordinary oak planks are explicitly rejected in regression fixtures.
3. Added semantic roles STAFF_FOCUS, STAFF_SHAFT, WAND_FOCUS, WAND_HANDLE on both string and real ItemStack matcher paths.
4. Request-aware matching tries the result family first so a structurally similar shovel cannot win on declaration order. Negative fixtures prevent staff/wand/shovel cross-classification.
5. AI prompt includes actual focus/shaft/handle positions. Full-catalogue search and relevance rank classes such as StaffItem/StaveItem/WandItem/RodItem and associated focus terms.
6. GeneratedItem appends `staff use` / `wand casting` intent to mechanic validation when corresponding recipe shape is used. Validator treats both as unsupported custom capabilities until a TrustedItemMechanicAdapter proves them on the exact final output. No adapter -> UNKNOWN/red, not green.
7. Added `RecipeShapeMatcher.selfTestStaffWandPatterns()` using real registered ItemStacks and exposed it in `/aicraft debug selftest`.
8. VerificationSuite string fixtures cover positive staff/wand recipes, exact roles, Russian result names, negative regular plank focus, and non-confusion with shovel/each other.
9. Found a genuine C-token matcher bug while reviewing the new paths: focus was validated but not returned as a successful matched material. Fixed both ItemStack and string branches to record the focus's item/id as the matched pattern material.

### Build and owner test boundary
- Push 51768360283 PASS and PR 51768367645 PASS at the exact same code SHA.
- Built mod artifact includes the modified mod and the untouched original reference JAR. Original checksum matches the canonical baseline.
- This is a targeted owner gameplay-test checkpoint. In a backup/throwaway world run `/aicraft debug selftest`, test brush on archaeology blocks, staff layout slots 0/4/8 and wand layout slots 1/4. Staff/wand are expected to remain RED/UNKNOWN until actual mod integrations supply output and mechanic adapters; this package intentionally does not pretend to ship spellcasting.
- Runtime test has NOT YET been performed by the owner or developer. Exact gameplay, renderer, save/reload, network, battery/enchantment persistence and multiplayer remain open.
- Overall estimate adjusted modestly from ~50% to **~51%**. Stage 1 NOT COMPLETE. PR #14 remains Draft.


## DEC-20261225-009 — BlockItem selection leak and legacy response fallback (2026-12-25)

### Trigger / observed behaviour
Owner supplied an in-game screenshot showing two sequential AI-workbench failures:
- `java.lang.IllegalArgumentException: A BlockItem is a block template, not an item output. Select its exact BLOCK registry entry.`
- `java.lang.IllegalArgumentException: AI selected an unregistered legacy implementation:`

### Source-confirmed root causes
1. The runtime catalogue indexes both registered Items and Blocks. For a placeable block, the ITEM registry also contains its `BlockItem` wrapper. `isAllowedItemImplementation` excluded combat/explosive candidates and AICraft output bases but did not exclude `BlockItem`. The prompt/search path then marked that wrapper as ITEM-eligible. The resolver correctly rejected it only after selection. Thus the late exception was valid but the candidate catalogue was inconsistent with resolver rules.
2. Legacy response resolution intentionally supports original 2.0.0 provider responses that predate `implementation_type` and `implementation_id`. The code path converted a blank type to `legacy`, but then used a raw `item_class` as `implementation_id`. That bypassed the existing `normalize(requestedClass, edible)` compatibility method. Older provider class labels or missing class labels therefore became strict unregistered factory IDs instead of safely mapping to the registered `standard` / `food` output factories.

### Minimal repair
- Reject every `BlockItem` from `isAllowedItemImplementation`. Do not remove its corresponding `Block` from the independent BLOCK registry. The initial prompt and paged item search both filter on `generationAllowed`, so the excluded wrapper no longer appears as an ITEM candidate.
- For legacy answers, do not copy `item_class` into the newer `implementation_id` field when the latter is absent. Let the resolver normalize the old class label and apply the original safe default: `standard` for non-food or `food` for edible output. An explicitly supplied `implementation_id` remains strict and unknown IDs still fail closed.
- Include the actual server-side validation reason in the single correction retry prompt, with explicit ITEM/BLOCK and legacy compatibility guidance.

### Regression tests
- `GeneratedItemClassRegistry.selfTestItemBlockTemplateSeparation()` checks `Items.STONE` is a BlockItem but is not a generation-allowed ITEM candidate, `Blocks.STONE` remains a valid BLOCK candidate, and `Items.STICK` remains allowed.
- `GeneratedItemClassRegistry.selfTestLegacySelectionCompatibility()` checks an empty old basic response selects `MAIN_ITEM`, an empty edible response selects `MAIN_FOOD_ITEM`, and a deliberately unknown explicit legacy ID is rejected.
- Both runtime fixtures are called by the existing permission-2 `/aicraft debug selftest`.
- `VerificationSuite.verifyItemBlockAndLegacySelectionSafety()` asserts the source contract, retry diagnostic, resolver fallback and debug-test wiring.

### Build / release boundary
Implementation commits: `c59bbb1e4a6795bae980ff27468e20da8387fd0b`, `8d8727064b0da748a37e0e3ca30c44cb9ebacc07`, `2c19233219c03d4a92e1a1c1f1667d825772346d`, `52dbe5c9be49de53ce28b5a5cade98750235afbc`. Exact branch head at time of record: `8832f2a3ae257ee3d3f679f9bf8f79f6f676546c`. Push 51770015594 and PR 51770020534 were still in progress. Refresh exact-head results; do not infer a build pass from source review.
No live owner retest is claimed. After the exact-head artifact is available, retest the two reported failures using the existing table/flow; preserve the original mod UI and all generated-block functionality.
Stage 1 remains incomplete; overall estimate stays ~51%; PR #14 remains Draft; `main` untouched.


### DEC-20261225-009 — final exact-head verification addendum

- Added the missing `MainItem` import to `AICraftDebugCommand.java` after exact-head Push Build 51770015594 identified it as the sole compile error. Fix commit: `e8a244bfcb5208122bcaa9ca3b26b9a25e182f92`.
- Final verified code head: `1aea68f543d23d6b8d76686ed4959177b31debe2`.
- Exact-head Push Build `51770387174` PASS; exact-head PR Build `51770393168` PASS.
- `:verifyModLogic` explicitly passed `BlockItem catalogue separation and original legacy fallback: PASS`, followed by `All focused regression checks passed.`
- Owner test artifact: `17843135088`. Full ZIP SHA-256 `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`; generated mod JAR SHA-256 `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; original reference JAR SHA-256 remains `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.
- Downloaded ZIP inspection confirmed it contains the generated mod JAR and the untouched original reference JAR. The compiled mod JAR contains both runtime selftest methods and the debug command.
- Automated tests and JAR inspection are not a live Minecraft gameplay retest. Owner must verify a real block craft routes to BLOCK/fresh AICraft block, run `/aicraft debug selftest`, and test legacy-shaped provider results when the provider uses the original response format. Keep latest.log for any recurrence.
- Overall owner-list estimate stays ~51%. Stage 1 NOT COMPLETE; PR #14 OPEN/DRAFT; main untouched.

## DEC-20261225-010 — Persistent repeat-concept variation history and AI design continuity

**Date:** 2026-12-25  
**Implementation code SHA:** `1aea68f543d23d6b8d76686ed4959177b31debe2`  
**Archive/status commit:** `411364b0c81632a2c510d6839dea15fdd899d623`  
**CI:** Push 51770387174 PASS; PR 51770393168 PASS.  
**Owner-test artifact:** 17843135088; mod JAR SHA `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; ZIP SHA `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`.

### Behavior and data model
- New `CraftVariationHistorySavedData` stores accepted craft variations in world SavedData.
- Key: player UUID + normalized selected concept + SHA-256 fingerprint of all nine exact grid slots, including slot positions, registry item IDs, count, damage and component patch.
- Storage bounds: 512 global records; retain at most 8 variants for each exact player/concept/grid key.
- Variation index is `max(saved variationIndex)+1`, not `record count+1`, so trimming old records does not reset sequence numbers.
- Saved fields: player, concept, exact recipe fingerprint, generated output ID, visible name, selected template registry ID, output registry ID, bounded visual summary, variation index, seed and creation time.
- Result CustomData fields: `variationConcept`, `variationRecipeFingerprint`, `variationIndex`, `variationSeed`, `previousVariationCount`.

### Crafting and AI flow
1. When a normal non-book craft is selected, server builds VariationContext for the exact player/concept/grid.
2. First accepted generation is stored as variant #1, including the old cache path if a concept ID already exists.
3. A repeat creates a unique output ID `<base>-vN-<8-char-player-key>`, with visible `(Вариант N)` suffix. It bypasses the cached-item reuse path and goes through generation to create a separate AICraft output.
4. Planner prompt receives previous names, generated IDs, template/output IDs, visual summaries, previous seeds and new variation seed. It is explicitly told to preserve functional intent and all required mechanics; only create a distinct design within the same concept.
5. Prompt's `requested_result_concept` uses the original normalized concept, not the output ID with `-vN` suffix.
6. Metadata is attached before result persistence. SavedData history is committed only after `armGeneratedResult` returns true. Failed/cancelled outputs never become accepted history.
7. Explicit special-book modifier and manual identity-preserving regeneration remain out of this new-identity variation flow.
8. `/aicraft debug variations` shows held item's variation metadata and recent accepted history. `/aicraft debug selftest` includes exact positional fingerprint test. VerificationSuite checks schema/limits, AI context, ID, metadata and commit ordering.

### Fixes during implementation
- History initially read old `templateId`; corrected to exact `templateRegistryId`.
- Visual summary is now stored under `visualDescription` from `ItemResult.visual_description`.
- Corrected max-index calculation after retention cap.
- Fixed duplicate `verifyCraftVariationContinuity` method accidentally inserted during repeated verification edits; only one combined test remains.
- Added per-player ID suffix after noticing that global SpecialItemManager keys could collide between two players crafting the same concept/recipe.
- Corrected prompt concept to original normalized concept instead of the suffixed ID.

### Validation and owner tests
- Exact-head Push 51770387174 PASS; PR 51770393168 PASS.
- Runtime fingerprint selftest is wired but has not yet been executed in a launched Minecraft world.
- Owner should use a backup world: craft the same concept/grid at least three times, verify #1/#2/#3 names and IDs, inspect each held item with `/aicraft debug variations`, restart server and verify history persists, test two players with the same recipe, run `/aicraft debug selftest`, and verify special-book/manual-regeneration behavior remains unchanged.

### Honest limitations
- No UI presenting several alternative variations simultaneously. Current UX creates the next new variation on the next repeat craft.
- Local OpenAI planner receives prior variants. Legacy remote proxy fallback does not receive prior visual summaries; only generated ID/name and saved metadata change. Do not claim guaranteed visual uniqueness in proxy mode.
- No ML training corpus or millions-of-crafts retrieval/training/evaluation is implemented by this feature.
- Stage 1 remains incomplete; overall owner-list estimate ~52%.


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


## DEC-20261225-011 — Persistent real NeoForge test branch and runtime environment (2026-12-25)

**Owner decision:** create and use the exact branch name `start-testing` as the persistent test line. Each candidate code/JAR must be ported there for testing; never run tests against an untracked/stale package. Goal is to reduce pointless owner-side manual testing by running actual Minecraft 1.21.1 / NeoForge 21.1.244+ / Java 21 server/client commands, original-behavior regression, block template/placement tests, persistence/network checks and stress tests.

**Environment inspection:** local execution container has OpenJDK 21.0.12.1, Xvfb, Mesa GL libraries and 32 GB overlay disk, but only 3 CPU cores, no `/dev/dri`, and DNS/network access is unavailable (`curl` to Mojang metadata and GitHub failed with DNS resolution errors). Therefore downloading a full Minecraft runtime and launching a real client locally is BLOCKED. Do not claim a local Minecraft launch or gameplay test. GitHub Actions runner is network-enabled and uses Java 21, so a real dedicated-server smoke workflow was added to `start-testing/.github/workflows/runtime-smoke.yml`; it launches Gradle's actual `runServer` task, waits for the NeoForge server `Done` state, and uploads logs. This tests a real dedicated server if it passes, but is not a graphical client or a player-command interaction test.

**Build failure discovered:** exact candidate HEAD `414edc4973b874e7d3a3400ae47ab8c91d59d5ae` had failed Build run `51778411190`. Job `160071944807` log confirms compile errors:
- `GPTBlockGenerator.java` referenced `BlockOutputIntent` without importing it.
- `BlockOutputIntent.java` referenced `BlockJudge.Plan` without importing `com.watermelon0117.aicraft.gpt.opanai.BlockJudge`.
These are compile-time missing imports, not a runtime block-placement root cause. Import-only fixes were ported to both `chief/restart-2.0.0-from-original` and `start-testing`; exact-head CI must confirm them.

**Testing branch setup:** `start-testing` existed already at parent `414edc...`; it is not newly created in this session. Added `BRANCH_STATUS.md` test environment/owner invariants, added `.github/workflows/runtime-smoke.yml`, and added `start-testing` to the build workflow push branches. Runtime workflow has not yet been observed passing. Next: verify branch heads, exact-head Build, runtime smoke, inspect logs, then implement actual command/GameTest tests. Keep main untouched and PR #14 Draft.

**Status boundary:** no overall completion percentage increase from this setup alone; no block-crafting success claim. The owner's request for full real Minecraft runtime remains active.


### DEC-20261225-011 correction — first runtime workflow attempt (2026-12-25)

The first GitHub Actions runtime smoke attempt `51779546280` failed before Gradle started: Git checkout did not mark `gradlew` executable, so the shell returned exit code 126 (`Permission denied`). No server process was launched. Fixed by adding an explicit `chmod +x ./gradlew` step to `start-testing/.github/workflows/runtime-smoke.yml`, commit `41a7e882e4ad0171be158e1f5c53bee14b306180`. The corrected workflow must run and pass before server-runtime validation can be claimed. The normal Build workflow on `start-testing` HEAD `2fee4c970164a9b1ea94219db84e81d9920de65a` was still in progress at the time of this note; no exact-head PASS is claimed yet.


### DEC-20261225-012 — clean test-instance packaging and owner-provided Minecraft world (2026-12-25)

Owner requires a downloadable test folder with only minecraft/ at archive root. Put the candidate AICraft JAR into minecraft/mods/, preserve only needed files inside the instance (config, options, icon, saves and one concise README), and exclude repository/build/source/Gradle files, RAR/ZIP source archives, original reference JAR from mods, stale logs, caches and non-instance files. The original reference JAR is never to be installed alongside AICraft.

Inspected both attachments at /mnt/data/minecraft.zip and /mnt/data/minecraft.rar using ZIP and libarchive readers. They contain the same 34 non-directory files; only difference is the ZIP's empty minecraft/downloads/log.json. Both have the same Minecraft world/config/options. Supplied latest.log reports Minecraft 1.21.1, NeoForge 21.1.268, and mod discovery explicitly found 0 mods in the instance's minecraft/mods folder. This is the correct owner's current profile and can load the test world, but its launcher libraries/profile metadata live outside the uploaded minecraft/ folder; do not describe the ZIP as a full standalone launcher installation.

Built candidate JAR was sourced from successful GitHub Actions Build artifact for start-testing run 51781337304 on code HEAD adf24fabb36436e3507110340ded7a0026583f08. Build PASS. Artifact 17847152463; JAR is 774,672 bytes, SHA-256 f38267e45bea5a6a5e582a0109d2ceb06e9a311f8f1a47baa88ffe51b573fe1b. Metadata says mod ID aicraft, Minecraft [1.21.1], NeoForge [21.1.244,); this fits supplied NeoForge 21.1.268. The original reference included in the CI artifact was verified unchanged (465,010 bytes, SHA-256 6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971) and intentionally excluded from mods/.

Owner wants the supplied world itself tested, including an actual recipe/AI-table flow, not only a ready folder. Local container has Java 21 but no network/DNS or /dev/dri and the supplied folder lacks launcher libraries/version metadata, so a local graphical client launch is not available. The runtime workflow on start-testing was updated to build, copy the exact uploaded minecraft/saves/testing world into a disposable Gradle dedicated-server run directory, execute live AICraft debug commands from the running server console, place/query the AICraft table BlockEntity and restart the world to check persistence. This runtime attempt is still pending; even if successful, it does not simulate player GUI interaction, AI provider response or completion of an actual 3x3 user recipe. Be clear about that boundary.


### DEC-20261225-013 — replace stdin-driven runtime smoke with in-server harness (2026-12-25)

Earlier runtime test root cause: run 51781971630 on HEAD d470e2ddafd4f448fc1b86fbf11b47cb98bb6f0b booted the owner's supplied testing save under NeoForge and loaded AICraft, but the Gradle userdev runServer process did not consume the workflow's FIFO/stdin console commands. The workflow waited for Self-test result and failed. No live selftest, block placement, or save/reload commands were run in that attempt. The earlier workflow's control-plane assumption was wrong; server boot itself worked.

Replacement: added RuntimeSmokeTest on start-testing, enabled only when JVM property aicraft.runtimeSmokeTest=true. EventHandler dispatches it from NeoForge ServerStartedEvent, after the server and world are ready. When not explicitly enabled, the code is dormant and ordinary gameplay does not execute this test.

- create mode invokes aicraft debug audit and block selftest using the actual server command dispatcher.
- Builds a real 3x3 vanilla-material recipe and inserts the nine ItemStacks into the real AICraftingTableBlockEntity inventory.
- Uses the table's real beginGeneration and armGeneratedResult methods to check that an authorized fresh AICraft BlockItem can occupy the result slot.
- Produces a deterministic 64x64 PNG fixture (explicitly NOT an AI model image), chooses exact registered BLOCK template minecraft:stone, uses BlockOutputIntent.fromProxyImage and AIBlockInstaller.install to create a fresh AICraft output with its template properties/provenance and saved textures.
- Uses the real ItemStack.useOn(UseOnContext) placement path with NeoForge FakePlayerFactory.getMinecraft(level); verifies the placed block is an AIBlockEntity carrying the new output ID, exact template ID and verified mechanic status.
- Calls save-all and stops server. verify mode starts the same supplied save again and checks the crafting table result slot/recipe authorization, placed AIBlockEntity provenance and all three saved texture faces persist.
- This is actual dedicated-server integration against a copy of the owner's saved world. It does NOT prove the graphical AI table GUI, network packet delivery to a real player, external idea/image provider or the user-facing AI output selection path. Those remain manual/client integration tests. No API key or external AI service is called.

Harness bug discovered and fixed: first compile of RuntimeSmokeTest failed at line 246 because Commands.performPrefixedCommand returns void; assigning it to int was a type error. Changed runCommand to parse and execute with Brigadier dispatcher.execute(dispatcher.parse(command, source)) and catch CommandSyntaxException. Current test branch HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e; exact Build 51783210220 and runtime run 51783210287 were pending at note time. Do not mark as successful before those runs finish.

No Stage 1 feature progress is gained solely from adding a test harness. Keep main untouched and PR #14 Draft.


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


### DEC-20261225-018 — full Minecraft 1.21.1 client files plus authenticated NeoForge server install/boot pipeline (2026-12-25)

**Owner requirement:** the real test environment must include the complete Minecraft 1.21.1 client runtime and assets (not only a headless server or synthetic texture fixture), and server startup must be included in the verification. The supplied world is the source world; automated server runs must use a disposable copy. Do not remove assets from the running test profile or claim a full client GUI test when only a server was launched.

**Implementation and evidence (branch start-testing):**
- Added .github/workflows/full-minecraft-runtime.yml to install official vanilla Minecraft 1.21.1 files using minecraft-launcher-lib==8.0, then install the official NeoForge 21.1.268 client profile and standalone server using the same Maven installer. Initial workflow commit: ebf7827acf96d2fcdf82805ba43fcea912fa1892.
- Full vanilla installation verification passed on GitHub Actions: official client JAR and version metadata present; libraries present; asset index present; 3,890 downloaded asset objects; original minecraft/saves/testing/level.dat preserved. These are installed on the ephemeral CI runner for testing, not committed to or redistributed from the public repository.
- The NeoForge 21.1.268 installer was downloaded from the official NeoForged Maven artifact URL and its .sha256 sidecar matched the downloaded installer. The installer advertises both --installClient and --installServer.
- First client installer attempt (run 51786204618, commit ebf7827...) failed with: "There is no minecraft launcher profile ... you need to run the launcher first!" The vanilla client files/assets had already passed. Root cause: the NeoForge installer requires a launcher profiles metadata file before it writes the client profile. Added a minimal empty minecraft/launcher_profiles.json with no username, UUID, token, password or account data; fix commit 6694b0bc23e58064669d5ee96b032458c01a01e8. The client install then passed.
- AICraft successfully built against exact NeoForge 21.1.268 with ./gradlew build -Pneo_version=21.1.268 --no-daemon --stacktrace. The official installer also successfully created a standalone server; the same built aicraft-2.0.0.jar was installed in both client and server mods/ folders on the CI runner.
- The provided testing world was copied to the disposable standalone-server directory. The source copy in minecraft/saves/testing was not modified.
- Server properties now explicitly keep online-mode=true. Commits setting this for the full installer and existing smoke workflow: f13880fbbc74889a212e091d6e08353c8fbddd46 and 7a4011cd170cdb6cf0636ffa8e6eb6d8d52c32fe. Never disable account verification as a workaround; this task tests installation/startup, not an unauthenticated player connection.
- First successful installed-server boot evidence (run 51786391197, pre-auth-correction commit 6694b0...) reached Done; however this run used the earlier online-mode=false test configuration and is not the final secure result.
- Secure installed-server boot evidence (run 51786786376, commit 7a4011cd..., with online-mode=true): the log explicitly contains Found mod file "aicraft-2.0.0.jar", AI Crafting Table 2.0.0 (aicraft), NeoForge 21.1.268 for MC 1.21.1, and Done (0.719s). The job was nevertheless marked FAIL because the outer timeout sent SIGINT then SIGKILL after the server remained alive; exit code was 137. This is a shutdown-harness defect, not a server boot or mod-discovery failure. It does NOT prove graceful shutdown.
- Corrected the installed-server harness at 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0: keep the server console FIFO open, wait for both Done and AICraft mod discovery, then send the normal stop command and require a clean process exit. Exact-head full-install workflow run 51787530452 was pending at the time of this note; do not mark graceful server stop as verified until its logs prove it.
- Exact-head regular Build run on 7a4011cd... passed: 51786786393.

**Independent AICraft runtime gate (not the same as a successful server boot):**
- The existing Gradle NeoForge runtime smoke on the secure online-mode=true commit 7a4011cd... reached server Done, loaded the project and ran aicraft debug audit, but failed 34/40 self-tests (six failures). Exact failed checks:
  1. Accept three arbitrary untagged distinct material Item identities.
  2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
  3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
  4. Verified Elytra flight capability is described in item Lore.
  5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
  6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.
- The audit still reports 47/47 resources found and runtime catalogue 1,347 items / 1,067 blocks PASS.
- Because this audit fails, the existing RuntimeSmokeTest aborts before its controlled 3x3 recipe, fresh AICraft block result, FakePlayer placement and save/reload verification. Those block behavior checks remain NOT TESTED / NOT VERIFIED. Do not mark Stage 1 runtime gate or owner gameplay testing ready.
- Latest exact-head runs after the console shutdown correction: full install 51787530452, runtime smoke 51787530435, regular Build 51787530449. Check their final results before changing this status.

**Scope and limitation:**
- This pipeline proves the full game-file/asset installation and real dedicated-server boot path. It does not launch a graphical Minecraft client or test player GUI interactions, because no authorized Minecraft/Microsoft launcher session is available to this unattended runner. Do not request the owner's password/session token or fabricate an authenticated profile. Do not claim graphical client launch, connected-player test, AI-provider response, or GUI craft workflow.
- Official Mojang client assets, game JARs and libraries must not be added to public Git commits or uploaded as workflow artifacts. Keep only the user's supplied instance files in the repo and upload textual logs/checksums/reports as evidence.

**Next safe actions:** check 51787530452 to verify the FIFO stop flow; inspect its exact log for Done and AICraft discovery; keep the six AICraft audit failures separately open; fix them with regression coverage; only after the audit is green run controlled block craft/place/save/reload and only then prepare an owner test package.


### DEC-20261225-019 — final result of exact-head full Minecraft install/server run and remaining mod audit gate (2026-12-25)

This entry corrects the pending status recorded in DEC-20261225-018 after the workflows completed.

**Exact current test branch HEAD:** 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0.
**Full install and standalone server workflow:** run 51787530452 — SUCCESS.
**Regular Build:** run 51787530449 — SUCCESS.
**Independent AICraft runtime smoke:** run 51787530435 — FAILED at the AICraft debug audit, while the actual server boot itself reached Done.

Full run 51787530452 completed all 17 steps successfully:
- Full vanilla Minecraft 1.21.1 client JAR and version metadata downloaded.
- Libraries, asset index and 3,890 asset objects verified.
- User-supplied testing world still exists in the source instance.
- Empty launcher profile metadata created without any account credentials.
- Official NeoForge 21.1.268 installer downloaded from Maven and verified against the official SHA-256 sidecar.
- NeoForge client profile installed at minecraft/versions/neoforge-21.1.268.
- AICraft built against exact NeoForge 21.1.268; Gradle reported BUILD SUCCESSFUL.
- Official NeoForge 21.1.268 standalone server installed.
- The same AICraft 2.0.0 JAR installed in the ephemeral test client's mods folder and standalone server mods folder.
- A disposable copy of minecraft/saves/testing prepared; the source world was not used as the server's writable save.
- Server properties explicitly used online-mode=true.
- Standalone server log confirmed Found mod file "aicraft-2.0.0.jar", AI Crafting Table 2.0.0 (aicraft), NeoForge 21.1.268 for Minecraft 1.21.1, then Done (0.845s).
- FIFO console shutdown delivered the normal stop command. Log showed "Stopping the server", saving chunks for overworld, Nether and End; the step emitted SERVER_BOOT_AND_GRACEFUL_STOP_PASS.
- The complete workflow, including client inventory report and textual evidence artifact, concluded SUCCESS.

This proves that the complete vanilla file/asset base was installed on the CI runner and that an independently installed NeoForge 21.1.268 dedicated server can load AICraft and the supplied test-world copy, reach Ready, and stop gracefully. It does NOT mean the graphical client was launched or that a player authenticated/connected. The full game files are ephemeral CI-runner contents; they are not committed or redistributed through public repo artifacts. The branch does not retain Mojang assets, libraries or game client JARs.

The separate runtime smoke run 51787530435 on the same HEAD used online-mode=true and reached server Done (0.545s), but stopped when aicraft debug audit reported 34/40 PASS. The same six red checks remain:
1. Accept three arbitrary untagged distinct material Item identities.
2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
4. Verified Elytra flight capability is described in item Lore.
5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.

The runtime audit therefore still aborts before the controlled 3x3 recipe, generated AICraft block output, placement and save/reload verification. Block crafting/placement/persistence remain NOT VERIFIED. Do not mark Stage 1 acceptance or owner gameplay-test readiness complete based on a server boot alone.

No authenticated graphical client session was available to the unattended CI runner. Do not request or store account credentials, fabricate a profile or disable online-mode. Client file installation/profile creation is verified; GUI launch, player connection, crafting GUI, and external AI provider response are NOT TESTED.

Next step: investigate/fix the six red runtime audit assertions with focused regression tests; rerun the real-server CREATE/VERIFY harness until it passes the audit and the controlled block craft/place/save/reload checks. Only then place that exact tested JAR into the tracked test instance and package it for owner gameplay testing.


## DEC-20261225-018 — Owner request: whole-list progress and full Minecraft client/server verification (2026-12-25)

The owner asked for an honest completion percentage against the **entire Stage 1 owner checklist**, and for an actual check of the complete Minecraft installation, graphical client, and dedicated server. The owner also explicitly asked that every new requirement and validation result be persisted in project memory rather than existing only in chat. This update records that requirement and the latest evidence.

### Progress accounting rule
- Report the overall completion percentage against the complete canonical Stage 1 owner requirements/checklist, not against the 40 assertions in the AICraft debug self-test.
- The latest recorded overall estimate remains **approximately 52%**. Do not convert the 34/40 debug audit result into 85% project completion: those 40 checks are one narrow runtime test suite, not the full project requirements.
- No percentage increase is awarded for downloading Minecraft files, installing NeoForge, creating test workflows, starting a server, or adding test infrastructure. These are validation/environment milestones, not completion of the mod's feature requirements.
- Keep the 60% owner target visible, and only increase the estimate when checklist requirements are closed with the appropriate source, automated, and/or actual-game evidence.

### Latest complete Minecraft installation and dedicated-server evidence
- Testing branch at workflow start: `start-testing`, HEAD `eefff716470638d0f854110450aef6d565858539`.
- Full installation workflow: [run 51788154528](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154528), completed SUCCESS; 17 workflow steps completed.
- The workflow downloaded Minecraft Java 1.21.1 client JAR and version metadata, libraries, asset index and 3,890 asset objects; verified the official NeoForge 21.1.268 installer SHA-256; installed the NeoForge 21.1.268 client profile; built AICraft against that exact NeoForge version; put the exact AICraft JAR into ephemeral client and dedicated-server mods directories.
- A standalone NeoForge 21.1.268 server started with AICraft, used a disposable copy of the owner's `testing` world, kept `online-mode=true`, reached `Done`, accepted the normal console `stop` command, and saved Overworld/Nether/End chunks. The supplied original world was not used as a writable server copy.
- The full installation workflow explicitly states: **client authentication and interactive GUI launch were not attempted**. Therefore the vanilla client files, full resources and NeoForge client profile are installed, but the graphical client itself has NOT been launched. No main menu, rendering, in-game resource loading, player login, client-to-server connection, player GUI, or client packet interaction is claimed PASS.
- No account credentials or authentication tokens may be requested, stored in the repository, fabricated, or bypassed merely to force a client launch. If a valid authorized session is unavailable in the test environment, keep the graphical-client gate marked NOT TESTED/BLOCKED and report the exact limitation.
- The mod JAR/profile installation took place on the ephemeral CI runner. This does not mean the tracked `minecraft/` folder has become a clean downloadable modded instance; re-check `minecraft/mods/` before claiming the owner package is ready.

### Latest AICraft gameplay runtime audit
- Independent server smoke workflow: [run 51788154524](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154524), FAILED at the in-game debug audit; the server itself reached `Done`.
- The live audit reports **34/40 PASS** and **6 FAIL**. Exact failing checks:
  1. Accept three arbitrary untagged distinct material Item identities.
  2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
  3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
  4. Verified Elytra flight capability is described in item Lore.
  5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
  6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.
- The same audit reports block/resource self-tests 8/8 PASS and runtime safe catalogue 1,347 items / 1,067 blocks PASS. However the six red checks stop the harness before its controlled 3x3 generated-block craft, fresh AICraft block result, placement, and save/reload test. These are NOT VERIFIED.
- Build passed in the full-runtime workflow, and the standalone server boot passed. Neither fact overrides the failed AICraft gameplay audit or proves a client launch.

### New explicit acceptance gates
- Treat full vanilla Minecraft client files/assets installed, NeoForge client profile installed, actual graphical client launched, client loaded resources, client joined the standalone server, player GUI exercised, and client/server interaction verified as separate evidence levels.
- Treat standalone dedicated-server boot, mod discovery, supplied-world copy load, gameplay fixture execution, block creation/placement, save/reload, networking/reconnect, stress and multiplayer as separate evidence levels.
- A test workflow must not label a client test PASS merely because it installed the client JAR and assets or placed a mod JAR in the client `mods` directory.
- Include both client and dedicated-server checks in future reports, but explicitly say which were actually executed.
- This owner clarification and the run outcomes must stay in the canonical checklist, owner memory, engineering notebook, restart handoff, continuity file, `start-testing/BRANCH_STATUS.md`, and Control Room Issue #5.

Current conclusion: full Minecraft client files/resources + NeoForge profile installation PASS; real standalone NeoForge server boot with AICraft and the disposable supplied world PASS; graphical client launch/player interaction NOT TESTED; AICraft runtime gameplay acceptance FAIL pending the six audit items; Stage 1 remains NOT COMPLETE at approximately 52%.

### Runtime evidence interpretation note
The 40-assertion live debug audit is a subset of Stage 1 evidence. The latest result 34/40 must not be used as the overall Stage 1 percentage. Its six exact failures are copied above and in Issue #5. The successful full-install workflow is environment/server evidence only; it does not close original-mod parity, client GUI, player/network, generated-block craft, placement, persistence, or AI provider requirements.


## DEC-20261225-019 — 60% target and stricter block-shape/runtime evidence (2026-12-25)

Owner target: reach at least 60% against the complete Stage 1 owner checklist. The latest whole-list estimate remains approximately 52%; do not use 39/40 from the 40-assertion live debug audit as project completion. Add percentage only when real requirements close with exact code/test/runtime evidence.

Baseline on `start-testing` HEAD `32f4cd5d1101fb5113569a499bee4299940f3d6b`:
- Build, full Minecraft/NeoForge install + standalone-server workflow and runtime smoke workflow succeeded.
- Live AICraft audit: 39/40; staff/wand focus/role test was the one red assertion.
- Actual single cube AICraft block path passed 3x3 table-result setup, fresh AICraft BlockItem installation, real `ItemStack.useOn` placement, AIBlockEntity metadata, texture writes, save-all and second-server reload.
- Six shapes cube/slab/stairs/fence/wall/cross had output/template/property/texture persistence checks, but individual placement had not been run. This remains open until the exact-shape placement path is tested.

Candidate commit `3d623e32565f7fe6f9095fc4605da5fba20a4673` applies:
- Staff/wand focus predicate uses `hasActiveAttributeModifiers(stack)` rather than rejecting simple component presence. Active modifier stacks remain rejected.
- Additional diagnostic positives/negatives expose empty-component vs active-modifier behavior and each semantic slot role.
- Each of six generated shape outputs is now placed via `ItemStack.useOn`, checked against the exact generated BlockItem and AIBlockEntity data, and checked again after a second server-process reload.
- VerificationSuite requires the actual per-shape placement and reload assertions.
- Runtime workflow now makes full debug audit a separate hard gate after CREATE and VERIFY complete; a red audit cannot be hidden by successful block lifecycle tests.

Exact-head CI runs started on `3d623e3...`: Build 51797691043; runtime smoke 51797690513; full Minecraft/NeoForge standalone server run 51797690509. At note time they were still running. Record their eventual exact-head status in the next addendum before making claims.

### Test quality rules
1. Keep test outcomes granular: build, source-contract, live debug audit, base block placement, per-shape placement, save/reload, client launch, player GUI, provider response and multiplayer are different gates.
2. Log each failing check and the diagnostic values needed to reproduce it. Avoid summary-only logs such as 39/40 without the red test name.
3. Do not let the smoke job return success solely because CREATE/VERIFY markers exist when the independent full debug audit is red.
4. Use the same exact candidate SHA across Push Build, smoke and full-runtime checks; never test stale JARs.
5. Preserve the user's supplied world by copying it into an isolated disposable server folder before writes.

Current whole Stage 1 estimate remains ~52%. No progress increase for test harness improvements alone; raise only after verified feature requirements close.


## DEC-20261225-020 — 41/41 live audit, exact word boundaries, enchantment/durability and brush status

The owner target is >=60% full Stage 1. Keep weighted estimate ~52%; do not convert the 41/41 runtime audit to a whole-project percentage.

Production bug fixed on `start-testing` HEAD `692cbcd7bb1a2eb16b13db8ee354ba7552513882`: `ItemMechanicValidator.detectRequirements` formerly searched a compact normalized phrase for `axe`, which matched inside `pickaxe`. The new `containsToolIntentWord(originalConcept, ...)` scans tokenized original words, with English and Russian fixtures. A live debug audit now reports 41/41 PASS in both server CREATE and VERIFY runs.

Exact-head runs: Build [51803631234](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631234), runtime [51803631246](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631246), full Minecraft + NeoForge server [51803631162](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631162); all PASS.

Runtime CREATE/VERIFY evidence:
- all six supported generated block shape families created, individually placed through `ItemStack.useOn`, and exact IDs/template/mechanic metadata survived second server process reload;
- apple/honey-bottle behavior/payload survived reload;
- one energy source at 735/1200 yielded an AICraft output at 785/1200 after operations and reload; multiple ambiguous sources remain UNKNOWN/no capability;
- variation history restored two accepted variants and returned next index 3 with two prior records; positional ingredient change creates distinct history;
- fresh AICraft template-backed output inherited Efficiency III, Unbreaking II, Mending I, damage 390/1561 and exact provenance; values/provenance survived reload.

Brush: real archaeology use remains **NOT TESTED**. The core workflow logs BRUSH_RUNTIME_NOT_TESTED_SKIPPED because FakePlayer did not reproduce the vanilla client archaeology use-tick raycast. Do not count as a pass. Optional diagnostic source is retained under `aicraft.runtimeSmokeTest.brush`.

Client main menu/graphical launch, real player GUI, actual external provider response/image, multiplayer/reconnect, modpack interoperability, full original 2.0.0 parity remain unverified. Full client file/profile installation and dedicated server boot are not equivalent to graphical client launch. main untouched; PR #14 Draft.


## DEC-20261225-021 — bounded accepted-craft example retrieval, slot evidence and prompt serialization (2026-12-25)

Exact source HEAD: `d799f0f9f9484b3a82744694bbed51de3537b2fe`.
- Build [51805706690](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706690) PASS.
- NeoForge runtime smoke [51805706751](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706751) PASS.
- Full MC 1.21.1 + NeoForge 21.1.268 server [51805706739](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706739) PASS.

Implementation:
1. `CraftVariationHistorySavedData` SavedData schema v2 adds backward-compatible per-player accepted item craft examples with nine slot snapshots: registry ID, display name, Java class, count, damage, role, component summary and item tags. Record-level evidence adds recipe shape/material, concept/output/template/visual summary, historical mechanic status, positional fingerprint, variation identity/seed and timestamp. Old v1 records load but have no complete example snapshot and are excluded from retrieval.
2. `retrieveExamples(playerUUID, recipe, 3)` is per-player and bounded. Up to three previous accepted examples are prompt candidates; scores combine exact positional fingerprint, recipe shape, positional ingredient overlap and shared ingredient identities.
3. `SGenIdeaPacket` retrieves examples for the authenticated player and the exact server-side recipe.
4. Only local `GPTIdeaGenerator` receives the structured `retrieved_craft_examples` field. Prompt rules treat example content as untrusted history and mark historical mechanic status as not evidence.
5. The public legacy proxy contract remains unchanged: fallback still calls the original three-argument proxy method with no retrieval fields.
6. Runtime harness adds two accepted variants, verifies exact vs moved-slot retrieval ranking and nine slot evidence, restarts the server, reloads SavedData, then validates the prompt JSON serialization with and without examples on CREATE and VERIFY.

Observed runtime results:
- Exact query: 2 examples, top score 150.
- Moved one ingredient: related examples still found, score 35 (lower than exact).
- All nine slot snapshots persisted after second server process reload.
- Prompt JSON self-test passed before and after reload.
- Full runtime audit remained 41/41 in both processes, and all prior block/energy/enchantment/variation tests remained green. Brush remains explicitly NOT TESTED.

Package I should be changed from OPEN to **PARTIAL / VERIFIED** in checklist. Do not mark the entire section done: the owner gold+gold+rails example, cross-player/global dataset, millions corpus, licence/privacy, model training/evaluation and block/legacy-provider retrieval remain OPEN. No external AI call or visual-quality outcome was tested. Overall Stage 1 estimate remains ~52%; do not promote to 60% on this subfeature alone.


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


## DEC-20261225-023 — owner clarification: start-testing is a full playable Minecraft environment

The owner explicitly clarified that `start-testing` is intended to become a full, reproducible Minecraft launch environment where testing can be carried out as in the owner's own game instance. A Gradle build, complete game-file installation, or headless dedicated-server boot alone does not satisfy this target.

### Required separate acceptance gates
1. Install complete Minecraft 1.21.1 client files/assets and NeoForge 21.1.268 client profile.
2. Reproduce the owner's actual mod collection and required libraries, with pinned versions and relevant configs, resource packs, datapacks and options. A hand-picked representative mod set is supplemental only.
3. Launch the actual graphical Minecraft client under a usable virtual display and prove it reaches an observable main menu. Preserve client logs and screenshots. Never report client launch from file/profile installation alone.
4. Connect the client to a matching local dedicated server and disposable owner test world; open and interact with the real AICraftingTable GUI.
5. Test real player flows: idea generation/selection, crafting, item/block output, use/equip, textures/rendering, relevant third-party mod interactions, save/reload and client/server sync.
6. Keep dedicated-server-only tests distinct; they are useful but cannot replace graphical client, GUI or gameplay acceptance.

### Current evidence and limitations
Earlier successful gates installed complete Minecraft 1.21.1 client files/assets and the official NeoForge 21.1.268 profile, then booted a dedicated server using a disposable copy of the owner's test world. This did **not** launch a graphical client, reach the main menu, log in a player, open the crafting GUI or exercise player interaction. The tracked clean testing instance did not contain an owner `minecraft/mods/` directory/JAR set at inspection time; its saved clean log listed only Minecraft and NeoForge. Therefore the exact owner modpack is not yet reproduced.

The new JEI + Curios API + Waystones + Balm (+ required libraries) workflow is a representative **server-side** compatibility fixture only; it is not the owner's modpack and is not client/GUI compatibility evidence. Do not overstate it.

### Constraints and implementation direction
Build a persistent, reproducible `start-testing` client environment using a managed virtual display, the actual available owner mod manifest/configs and disposable world, and collected client/server logs plus screenshots. Do not request/store account credentials, fabricate authenticated profiles or bypass online authentication. If the authentication/session boundary blocks a player login, report that exact boundary; do not fake a graphical or authenticated test.

This requirement is part of the central purpose of `start-testing`, not a later optional enhancement. Build, dedicated server, graphical client, login/connection, GUI, gameplay and persistence remain separately reported statuses.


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

**Agent / claim:** `chatgpt-chief-solo`, CHIEF / SOLO IMPLEMENTATION.  
**Working branch:** `start-testing`.  
**Code candidate tested:** `d132ab2d855de45d067b71b69d05f250de148c99`.  
**Branch documentation HEAD after the owner recorded the result:** `758979856f8908c90e7f43759054885bb9551a95` (documentation-only commit; its parent is the tested code candidate).  
**Owner memory SHA:** `cf82351ba1b862a668b3e0c881be4c6e76d050cc`.  
**Entry prompt SHA:** `d7511bc8690b997180ba8057991ed01f4074db73`.  
**Latest Issue #5 sync read:** comment `8073012488`.

### Problem and confirmed cause

The previous opt-in BrushItem runtime check treated `BrushableBlockEntity.getHitDirection()` as if it were persistent state and attempted to use that transient animation/interaction field as the reload assertion. That is the wrong persistence contract for Minecraft 1.21.1. The behavior under test must be proven by generated archaeology loot stored in the brushable block entity, not by requiring the transient hit-direction field to survive a server restart. This was a test expectation defect; no production BrushItem behavior change was required.

### Minimal correction

On candidate `d132ab2d855de45d067b71b69d05f250de148c99`, `VerificationSuite.verifyRuntimeSmokeBrush` was tightened to isolate `verifySavedBrush` and reject any reload assertion that reads `getHitDirection()`. It requires the saved verifier to check `brushable.getItem().isEmpty()` and the explicit `savedArchaeologyLoot` evidence. The commit diff changes only `src/verification/java/com/watermelon0117/aicraft/common/VerificationSuite.java`; the production `MainBrushItem` implementation is unchanged. Earlier runtime-smoke code on the tested candidate performs the inherited native BrushItem use-tick path.

### Expected versus observed

- CREATE expected: a fresh AICraft output (not `Items.BRUSH`) backed by `MainBrushItem extends BrushItem` must be accepted by suspicious gravel; the inherited native use tick must activate the native brush action and generate loot.
- CREATE observed in the real NeoForge server: `BRUSH_CREATE` reported output `runtime_generated_brush`, class `com.watermelon0117.aicraft.items.MainBrushItem`, animation `BRUSH`, duration 200, first action remaining 196, `action=CONSUME`, `nativeUseTick=true`, `hitDirection=north`, and one generated `minecraft:oak_hanging_sign` loot item. `BRUSH_CREATE_PASS` emitted.
- VERIFY expected: after a distinct server process reload, the generated brush identity/provenance and the brushable block entity's stored loot must still exist. The verifier must not depend on transient `hitDirection`.
- VERIFY observed: the chest retained the generated AICraft brush with its identity/template/recipe/mechanic state and 64-durability BrushItem behavior; the suspicious-gravel block entity still contained one `minecraft:oak_hanging_sign`. `BRUSH_RELOAD_PASS` and the overall `VERIFY_PASS` emitted.

### Exact-head evidence

All four workflow runs reported conclusion `success` and identify code HEAD `d132ab2d855de45d067b71b69d05f250de148c99`:
- Build: run `51825280618`.
- NeoForge CREATE/VERIFY runtime smoke: run `51825280612`.
- Full Minecraft 1.21.1 client-file/assets + NeoForge 21.1.268 client-profile installation and standalone server: run `51825280615`.
- Representative third-party mod server compatibility: run `51825280620`.

The live AICraft audit was `41/41 PASS` with `DEBUG AUDIT PASSED` in both CREATE and VERIFY. Block self-test was `8/8 PASS`. The representative compatibility fixture completed server CREATE and reload with pinned JEI, Curios API, Waystones, Balm and mezz_config; each pass logged 41/41 and 8/8. The full standalone server loaded AICraft 2.0.0, reached `Done`, stopped gracefully and saved the disposable supplied-world copy.

### Scope and remaining limits

This verifies the server-side inherited BrushItem archaeology action and persistence of generated loot across a distinct server process restart. It does **not** prove graphical client launch, authenticated player login, player GUI/table interaction, the owner's complete modpack, client rendering/synchronization, multiplayer/reconnect, external AI provider response/image, or full original AICraftingTable 2.0.0 parity. Those remain NOT TESTED / OPEN.

This is a test-contract correction and verification closure, not a new production feature increment. Keep whole Stage 1 at approximately 53%; the owner's >=60% target remains open. Keep `main` untouched and PR #14 Draft.

## DEC-20261225-027 — swarm active and rolling task queue

Owner's newer direct instruction activates the swarm and supersedes the earlier SOLO-only state: owner stated the swarm was connected by the supplied prompt, confirmed seven active agents, and confirmed ChatGPT is Chief. Chief recorded this activation in Issue #5 comment 8073135719 and issued the keep-active directive in comment 8073172466.

Created canonical planning file `SWARM_TASK_QUEUE.md` with:
- active assignment register and separate current task status;
- sequential handoff validation and re-assignment protocol;
- prioritized follow-on backlog for exact-primary runtime acceptance, graphical client gates, owner modpack manifest, Elytra adapter, item-state transfer audit, original 2.0.0 parity fixes, artifact packaging, real GUI/player regression, external provider acceptance and repeated Stage 1 gap audits;
- exact-SHA, file-ownership, evidence and integration rules.

This records project coordination only. It does not complete a gameplay feature, does not by itself increase Stage 1 percentage, and does not guarantee independent agent processes remain alive in the background. Every new task must be meaningful, non-overlapping and explicitly assigned by Chief after the previous report is reviewed. Main remains untouched; PR #14 remains Draft; current Stage 1 estimate remains approximately 53%.



## DEC-20261225-028 — exact-primary Q-01 server CREATE/VERIFY and artifact evidence

**Purpose:** distinguish the current PR #14 primary source from the divergent, earlier tested `start-testing` source. The validation branch is `chief/q01-primary-runtime-acceptance@32ef73524d021c1e1921e4378140039c0afdd2a4`, based exactly on primary `chief/restart-2.0.0-from-original@c8e78429f89587e11d6eec5a99f6e6b113bda2ec`. Relative to primary, the branch adds exactly two new runtime workflow YAMLs and one new opt-in test helper. No existing production Java/resources, primary source, start-testing source, or main were changed.

**Implementation/test harness:** the new opt-in `RuntimeSmokeTest` requires `-Daicraft.runtimeSmokeTest=true` and runs one of two modes. CREATE uses the real AICraft table's 3x3 generation authorization/result, `BlockOutputIntent.fromProxyImage` as deterministic test texture input, `AIBlockInstaller.install`, fresh registered AICraft BlockItem identity, real `ItemStack.useOn` placement with FakePlayer on a NeoForge server, verifies the placed `AIBlockEntity`, stores the generated item in a persistent ChestBlockEntity, and saves/stops. VERIFY is a distinct second server process and checks table output, placed block metadata, textures and chest-stored item identity/metadata after world reload. The deterministic texture fixture is not an external AI response.

**Exact-head evidence:**
- Runtime smoke [51831770914](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770914): primary source guard PASS; separate world fixture PASS; Java 21/Gradle Build and `verifyModLogic` PASS; official NeoForge 21.1.268 server install PASS; CREATE and second-process VERIFY PASS; Block self-test 8/8 PASS; save/graceful stop PASS. Overall workflow FAILURE at the separate primary baseline-audit gate.
- Full Minecraft install/server [51831770934](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770934): vanilla Minecraft 1.21.1 client-file/assets install PASS (3,890 objects), official NeoForge 21.1.268 installer checksum and client profile PASS, primary AICraft build/staging PASS, separate world fixture PASS, dedicated server CREATE/VERIFY PASS, Block self-test 8/8 PASS, save/graceful stop PASS. Overall workflow FAILURE at the separate primary baseline-audit gate.
- Both CREATE runs emitted `TABLE_RESULT_CREATE_PASS`, `BLOCK_ITEM_USE_ON_CREATE_PASS`, `CONTAINER_ITEM_CREATE_PASS`, `CREATE_PASS`, `SAVE_PASS`; both VERIFY runs emitted `TABLE_RESULT_RELOAD_PASS`, `BLOCK_ENTITY_RELOAD_PASS`, `CONTAINER_ITEM_RELOAD_PASS`, `VERIFY_PASS`, `SAVE_PASS`. Reloaded block metadata: template `minecraft:stone`, mechanicStatus `verified`, textureBytes 375.
- Both artifacts upload exactly six text evidence files including separate CREATE/VERIFY logs. Runtime artifact 17865344788, SHA-256 `c1f0e23437d5140de97de128d2323eb8c70e843937d23b49e78feb66ce47e9f2`; full artifact 17866747493, SHA-256 `8335c5691649575626f7bf44568ba0800b6262dbeb3b75f82dc70e06ef804ff8`.

**Primary baseline defect findings:** the existing primary debug audit reports 34/40 in both server processes and emits `DEBUG AUDIT FAILED`. Six failed categories remain visible and are separately blocking final acceptance:
1. arbitrary distinct untagged material acceptance;
2. BlockItem vs BLOCK/legacy/TNT catalog semantics;
3. real Efficiency transfer from enchanted book;
4. verified Elytra flight capability Lore;
5. staff/wand focus with distinct shaft/handle roles;
6. trusted template-output adapter, fresh-stack creation and unknown-ID rejection.

Both workflow final hard gates require `DEBUG AUDIT PASSED` in both CREATE and VERIFY logs. The CI failure is therefore correct; successful feature CREATE/VERIFY does not mask the six baseline defects. Do not repair these production problems in the Q-01 test-only branch. Each needs its own source scope, review and exact-head test on a new authorized implementation branch.

**Limitations:** authenticated graphical client/main menu, player GUI/rendering, player login, multiplayer/reconnect, external AI provider response and owner's exact modpack remain NOT TESTED. The Q-01 FakePlayer feature test is not a real player GUI/client acceptance test.

**Coordination/acceptance:** Chief Q-01 [REPORT] comments 8073980611 and [HANDOFF] 8073981176. Independent Q-09 read-only review is dispatched in Issue #5 and remains pending. Whole Stage 1 stays approximately 53%; this is validation infrastructure and defect discovery, not a feature-completion percentage increment. `main` untouched; PR #14 remains Draft.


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


## 2026-12-28 — independent capability review: BORON / owner installability constraint

Reviewed BORON public repository at main `4db8a7f8fad05221fe7fb8e24e6be1c07b156135`. Independently authored analysis lives in the implementation branch at `docs/INDEPENDENT_METHODS_ADAPTATION.md`, commit `ba245d754256cf6361199dac21f1c1f66c3e9ab7`. Control Room decision comment #8151375861.

Owner clarified the product must differentiate on **easy installation and flexibility**. Architectural consequence: keep the current table and one required mod JAR; no mandatory external daemons, Python runtime, Linux service units, multiple permanent Minecraft servers, or external compiler. The original owner-disabled daily crafting quota stays disabled.

Useful capabilities to independently design: provider profiles; separate intent/template/mechanic/visual planning; validated structured pixel-art output; declarative mechanic plans; trusted compiled adapters; deterministic test fixtures; asynchronous bounded queue/concurrency/backpressure; progress/cancellation; state provenance and server-side validation.

Safety/scope boundary: no arbitrary model-generated Java compilation/execution or downloaded client code execution. A mechanic blueprint is data only and cannot create executable behavior without a trusted registered adapter. Tests must distinguish source-level checks, deterministic logic tests, dedicated-server CREATE/VERIFY, and actual graphical client/player tests.

Provenance boundary: no BORON code, prompts, resource assets, UI, tests, module API text, or config text copied. This record captures broad capability ideas and our own architecture decisions. Existing upstream and contributor licenses/notices remain applicable; a clean-room approach is risk reduction, not a legal guarantee. No Stage 1 completion percentage is awarded for this review.


## 2026-12-28 — clean-room original rewrite opened (DEC-20261228-002)

Owner has strengthened the originality requirement: the final mod must be fully original, not only free of copied BORON code. The required implementation is independently designed and written. The old AICraftingTable 2.0.0 artifact is a black-box behavior contract only; no copying, decompilation, method reconstruction, light adaptation, or renamed reuse of its implementation. BORON contributes broad engineering concepts only; no source, prompt, tests, assets, UI, config or API text may be copied.

Created `chief/original-clean-room-rewrite` from preservation snapshot `f0626080995e333f6e19bccc7a090ed568406268`. This is a transitional branch and still contains inherited source/resources; it must not be called fully original until these are replaced and absent from the packaged mod. Full plan: `docs/CLEAN_ROOM_ORIGINAL_REWRITE.md`. The previous implementation branch remains a preservation/reference stream; transfer specifications and black-box tests, not source.

First new domain component: `com.mismotomos.aicraft.composition.TemplateCompositionEngine` (`6e623a91daf275103d57ab9b5b586d3002426b52`). It ranks one candidate at a time, requires one fresh-output route, verifies all required mechanics and state transfers on that same candidate, treats ingredient roles as preferences only, separates UNKNOWN/MISSING/REJECTED, and refuses cross-template behavior fusion. Deterministic fixtures were wired into `verifyModLogic` in `3fd5bb656276695952ce48fdf70e7516d5d19509`. Build workflow includes the branch and excludes the legacy reference JAR from the clean-room artifact (`36c3e803bdc4458d8cda144d096e95f6e4ee0f0d`).

Current branch status update: `69ddf83b83be673ee18b5a81237cdbde8c3a9a59`. Exact-head Build was queued/running at the time of this journal entry; earlier runs were cancelled by subsequent pushes. Re-check the current branch head and run before claiming success. No Stage 1 percentage uplift. Existing upstream/legal notices remain until covered material is removed after provenance and artifact checks.


## DEC-20261228-004 — owner-source archive is canonical

The owner's literal requirement messages are preserved at `archive/project-memory/Original owner pastes`. This is the source of truth for what the owner actually requested. Do not rewrite, correct, shorten, translate, reorder or annotate messages inside that file. Only append complete owner messages verbatim. Keep engineering interpretation, architecture proposals, progress reporting and implementation decisions in separate documents and reference the original archive. Do not describe a proposed engineering detail as an owner instruction unless it exists in the source messages.


## DEC-20261228-BOOTSTRAP — supplied NeoForge instance and dedicated-server validation

**Implementation branch:** \`chief/neoforge-instance-bootstrap\`  
**Exact tested code HEAD:** \`d90fe32fd8d28d22f0d446e692fd83f08f69f9fa\`  
**Follow-up evidence/documentation HEAD:** \`eb2622e88fc1070641f6aabdb5d48fd4d9642c8b\`  
**Target baseline:** \`start-testing\` at \`e0b6331b9724de3d0df9ba6355db0330505850be\`  
**Instance manifest:** \`1.21.1 NeoForge/mmc-pack.json\` → Minecraft 1.21.1 / NeoForge 21.1.268. Java 21.

### Small-step integration
Added an isolated instance-stage script plus six Python tests. The script validates launcher versions, the fresh built JAR mod ID, the supplied test world, and SHA-256 integrity of the source/copy world level file. It copies only to a disposable server world and never starts the owner's original world as a writable save. It replaces the source test AICraft JAR with the fresh build, copies configs, and reports any additional JARs rather than silently loading them.

Build CI runs the six Python tests before Gradle. The full runtime workflow installs the exact official NeoForge version for a standalone server and for the client profile, builds against the exact target, stages the supplied world/config, launches the server, sends console commands, flushes save, stops gracefully and launches a second server process for reload verification.

### Config correction
The supplied config claimed the legacy idea/craft quotas were disabled, but its values were 50 and 5 while production defaults also enforced 50 and 5. Updated:
- \`ideaRequestsPerCooldown=-1\`
- \`craftsPerCooldown=-1\`
- \`RateLimitManager\` returns the unlimited result before consulting SavedData when the value is negative.
- Positive quota values remain an explicit admin opt-in; no daily craft cap is enabled by default.
- Gradle default NeoForge version is now 21.1.268.
- Added a VerificationSuite contract tying together disabled defaults, handler facade calls, instance TOML and mmc-pack version.

NeoForge performed a one-time schema correction on the first server boot after the range/default change. The workflow accepts that first migration only if the resulting server config contains both values as -1; the second process must not emit the correction warning. Exact-head test confirms this behavior.

### Exact-head evidence
- Build [52351833570](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52351833570): SUCCESS. Six Python staging tests and Gradle build passed.
- Full installed Minecraft/NeoForge runtime [52351833535](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52351833535): SUCCESS.
- Installed vanilla Minecraft 1.21.1 client metadata/JAR and 3,890 asset objects.
- Installed the official NeoForge 21.1.268 client profile and standalone server using the SHA-256 verified official installer.
- Built AICraft against exactly NeoForge 21.1.268, placed the resulting JAR in the standalone server and client mods folders.
- Source instance contained exactly one JAR (\`aicraft-clean-room-test.jar\`); it was replaced with the fresh build. Zero non-AICraft JARs were present. This does not certify third-party modpack compatibility.
- First and second server logs each show AICraft loaded, \`Done\`, and \`Resource audit: 47/47 FOUND\`.
- First server process performed the expected one-time config schema correction; generated config persisted both limits as -1. Second server process had no repeated config-correction warning.
- Both server sessions accepted \`list\`, \`aicraft debug resourceaudit\`, \`save-all flush\`, and \`stop\`; both logged graceful stop and world save. Second process successfully loaded the saved disposable world.
- Staging JSON confirms \`source_world_unchanged=true\` and \`disposable_world_matches_source=true\`; source level.dat SHA-256 is \`2811cd35d2f66460617f94a998c6ec0ae37b1b64ddf5be3a680d4545aa2813b4\`.
- Full runtime evidence artifact is attached to run 52351833535 as \`full-minecraft-runtime-evidence\`.

### Explicit limitations
Graphical Minecraft client launch, authenticated player login, player GUI/table interaction, external AI provider response/image, multiplayer/reconnect, and the complete owner/third-party modpack remain NOT TESTED. The server-side resource audit is not a crafting gameplay acceptance test. This environment bootstrap does not count as a Stage 1 feature increment and does not increase the canonical whole-list percentage.

Detailed branch record: \`BRANCH_STATUS.md\` on \`chief/neoforge-instance-bootstrap\`. \`main\` and \`start-testing\` remain untouched; work awaits owner review.


## CHECKPOINT-20261229-60PCT — Stage 1 60% audit (2026-12-29)

### Scope and exact evidence
- Audited the canonical `archive/project-memory/STAGE1_START_CHECKLIST.md` and `OWNER_PROJECT_MEMORY.md` against `chief/stage1-60pct-cik-2026-12-29`.
- Audited branch HEAD: `1e4124518bebb2ca9fd56e0613f217eb25c062dc`.
- Exact-head Build: [52499571647](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52499571647) — PASS. This is compilation/verification evidence only; it is not an in-game Stage 1 acceptance run.
- Prior build failure [52498257016](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52498257016) at `75337d4805c948423f56401969cec38b77a2d8f1) was caused by a missing `net.minecraft.world.item.Item` import in `RuntimeSmokeTest.java`. The import appears in the later source commit and the later exact-head build passes.

### Important acceptance finding
- The newer `Stage1CraftingDesignService` route is not yet a compliant clean-room fresh-output implementation. It creates `Stage1GeneratedItem extends MainItem`, and the crafting packet path invokes the inherited `GeneratedItem` / `ItemGenerator` Visual Architect flow before stamping the Stage 1 metadata onto that legacy output.
- Therefore its registry/planner/provenance assertions do not establish an independently implemented AICraft output adapter, nor do they prove actual full player crafting behavior. They must not be counted as a closed clean-room feature until replaced with an independent implementation and accepted through the full runtime path.
- The Stage 1 smoke assertions currently test calls through the inherited generated-item path; Build PASS alone does not prove CREATE/VERIFY, save/reload, networking, visual rendering, or actual GUI use.
- The current feature branch has no accepted exact-head Stage 1 dedicated-server CREATE → save/stop → second-process VERIFY result at the audited SHA. Per owner direction, Minecraft client/server launches belong only on `start-testing`; no gameplay launch is credited from a feature branch.
- Issue #5 duplicate-chat lock #8180935645 names shared guarded files. The read-only audit report #8183845908 records post-lock edits to `LiveTemplateCatalogBridge.java` and `RuntimeSmokeTest.java`. Do not overwrite or reverse concurrent changes; re-check the lock, current HEAD and file ownership before further source edits.

### Percentage decision
- **No percentage increase is accepted from this checkpoint.** Build repair, policy/self-test changes, runtime assertions, catalogue indexing hints and coordination are not independently accepted gameplay features.
- The last accepted full Stage 1 estimate remains **approximately 54%** (the prior native Elytra adapter + server CREATE/VERIFY milestone recorded in the canonical checklist). The owner's >=60% target remains OPEN; approximately 6 percentage points remain.
- Do not use the number of passing self-tests, commit count, branch activity or successful compilation as the whole-list percentage.

### Next required implementation route
1. Replace the inherited `MainItem` / `GeneratedItem` output dependency with an independently authored fresh AICraft output type and trusted adapter under `com.mismotomos.aicraft`.
2. Connect that output route to the actual Stage 1 crafting selection/result flow without weakening the original feature-preservation contract.
3. Add deterministic tests for identity, selected template, mechanics and provenance read-back.
4. Stage the tested code on `start-testing` with owner-authorized, reviewed changes; run dedicated-server CREATE → save/stop → reload VERIFY and graphical client/player GUI tests there only.
5. Increase the whole Stage 1 percentage only after the relevant owner checklist items reach their required evidence level.

This checkpoint records an audit and a rejected progress claim, not a feature-completion increment. `main`, `start-testing`, PR #14 and preservation branches were not modified by this checkpoint.


## ACCEPTANCE-20261229-60PCT — Stage 1 feature checkpoint (2026-12-29)

### Exact tested refs
- Test branch: `start-testing`
- Exact code SHA: `6857d9d2a65ba3dd39d172e2b6a447b4ca6edbeb`
- Build: [52513688344](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688344) — SUCCESS.
- Dedicated-server runtime smoke: [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555) — SUCCESS.
- Representative third-party compatibility: [52513688258](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688258) — SUCCESS. This does not certify the owner's entire modpack.
- Full Minecraft client + dedicated server: [52513688377](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688377) — SUCCESS. Vanilla MC 1.21.1 assets + NeoForge 21.1.268 installed, same AICraft jar used by client/server, dedicated server booted, graphical client launched and joined the localhost server under a synthetic offline test identity, world saved, server stopped, evidence artifact uploaded (ID 18141597997).

### Confirmed functional closures
1. The previously red runtime-audit areas now pass on the exact testing SHA:
   - arbitrary untagged distinct material identities accepted while duplicate identities are rejected;
   - BlockItem vs BLOCK registry separation, legacy fallback and TNT rejection;
   - enchanted-book Efficiency transfer to a compatible fresh AICraft pickaxe;
   - Elytra without a trusted flight adapter remains UNKNOWN in Lore, rather than false-green;
   - staff/wand focus, shaft and handle roles, including empty-but-inactive attribute components; active modifiers and ordinary focus are rejected;
   - trusted template output adapter creates a fresh AICraft stack and rejects unknown template IDs.
   Both real dedicated-server processes emitted `Self-test result: 41/41 PASS` and `DEBUG AUDIT PASSED`.
2. The six supported generated block shapes (cube/slab/stairs/fence/wall/cross) all traverse the real `ItemStack.useOn` path, create the expected `AIBlockEntity` identity/template/mechanic metadata, then survive world save and a second server process reload. Markers: `SHAPE_MATRIX_CREATE_PASS templates=6` and `SHAPE_MATRIX_RELOAD_PASS templates=6`.
3. Q-05 clean-room utility attribute adapter was implemented on `chief/stage1-60pct-cik-2026-12-29@4532d186603b91175f03974b3eb069238c0fc524`, Build PASS on [52513180599](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513180599), then transferred as a narrow nine-path change to `start-testing`. It creates a new registered `Stage1UtilityOutputItem` (no inheritance from `MainItem` or `GeneratedItem`), binds the selected template to exactly one of nine real ingredient slots, allowlists only non-combat utility attributes, preserves unsupported fields as `PRESERVED_NOT_APPLIED`, marks missing/ambiguous/unknown sources conservatively, and records `APPLIED` only after component read-back. It does not generically copy CustomData.
4. Q-05 real server acceptance uses an explicit test JVM property, not the normal play path. First server process created `aicraft:stage1_utility_output` from `minecraft:paper` in slot 4, applied a movement-speed modifier amount 0.05, and stored the output in SavedData:
   `[AICRAFT_STAGE1_ATTRIBUTE] CREATE_PASS output=aicraft:stage1_utility_output template=minecraft:paper sourceSlot=4 applied=1 fingerprint=stage1-q05-utility-attribute-fixture-v1`
   First process ran save-all and stopped. The second server process reloaded the saved output and verified ID, source slot, exact modifier ID/amount, recipe fingerprint and APPLIED field ledger:
   `[AICRAFT_STAGE1_ATTRIBUTE] RELOAD_PASS`
   The full Minecraft workflow blocks before client launch unless both markers are present.

### Percentage decision
- The previous accepted whole-list estimate was approximately 54% (native Elytra feature).
- This checkpoint closes the six named red runtime-audit feature categories, the six-shape place/save/reload package, the no-false-green audit gate, and Q-05 utility attribute transfer.
- **Updated evidence-based whole Stage 1 estimate: approximately 60%.** This is a package-level whole-checklist judgement, not a conversion of 41/41 or a self-test ratio. Stage 1 remains NOT COMPLETE; Stage 2 is not authorized.

### Explicit remaining limits (not counted)
- Graphical client launch and synthetic offline localhost join passed; authenticated Microsoft login and actual player interaction with the AICraftingTable GUI/idea selection/crafting remain NOT TESTED.
- Full user-provided 172-mod pack was not run; compatibility workflow uses a representative fixture set.
- Actual external AI provider response/image and visual-quality review in a real player session remain NOT TESTED.
- Real vanilla archaeology brush interaction from a graphical player remains NOT TESTED; existing brush test still uses a FakePlayer diagnostic path.
- Full observable 2.0.0 parity, remaining state-transfer fields/foreign capabilities, complete debug search/pagination, provider-neutral layer, large-scale craft corpus/training/evaluation, and clean-room removal/provenance of inherited implementation/resources remain open.
- Repeat-concept history/prompt context survives restart, but manual owner GUI acceptance and the explicit multi-variation selector remain open.

`main`, PR #14, preservation branches and the source testing world/configs/mods/archives were not modified by the runtime tests. All Minecraft launches were on `start-testing`.


## CORRECTION-20261229-Q05 — scope boundary for utility attribute transfer

A source-flow recheck after the 60% checkpoint found that `Stage1UtilityAttributeTransfer` is exercised by the opt-in server acceptance fixture but is **not yet called from the normal AI Crafting Table result-selection path**. The first server process constructs the exact nine-slot fixture and calls the new independent output factory directly; the second process reloads that SavedData output and verifies the component and field ledger.

Therefore:
- Q-05's independent Item registration, transfer policy, field ledger, APPLIED read-back and real server CREATE/save/reload fixture are implemented and verified.
- Q-05 **normal player-crafting integration remains OPEN**. Do not describe the transfer as already applying during ordinary player crafting.
- The whole-list ~60% estimate remains a package-level estimate based on the separately closed runtime audit cases and block-shape placement package; it does not depend on claiming Q-05 normal GUI integration.
- The owner GUI/manual crafting, authenticated login, full owner modpack and original 2.0.0 parity remain open.

Canonical checklist updated in `STAGE1_START_CHECKLIST.md` at commit `7201806a4cd71a890ff6236c046e37536d89c8ef`.

## Q-05 NORMAL RESULT PATH INTEGRATION — VERIFIED FOLLOW-UP (2026-12-29)

**Exact code HEAD tested:** f318c610944d35df585ecc32a26cf3ca442637a7 on start-testing.

The earlier CORRECTION-20261229-Q05 accurately recorded the original 60% checkpoint boundary: at that earlier HEAD the adapter existed only in the opt-in server fixture and was not wired into the normal output path. This follow-up supersedes that open status for the current code.

- SSelectIdeaPacket.applyGeneratedResult now calls Stage1UtilityAttributeTransfer.applyGeneratedOutput for ordinary generated item results after their server-side identity metadata has been initialized and before the item is registered with SpecialItemManager and armed in the table result.
- The adapter reads the selected template registry ID from the generated output's server-authored aicraft.templateRegistryId value. It requires the exact template identity to occur exactly once in the nine authoritative recipe slots; absent and ambiguous source cases fail closed.
- Block results and identity-preserving special-book operations are excluded. Armor outputs remain under the dedicated armor adapter.
- Existing native GeneratedItem attribute-state behavior is intentionally preserved. Q-05 adds allowed utility modifiers when absent; exact pre-existing values are verified from the output component and logged APPLIED without duplicate insertion. The exact existing-value case is part of the server acceptance fixture. Non-allowlisted entries are not applied by Q-05; this does not claim that all older attribute behavior has been removed.
- The acceptance fixture checks independent Stage 1 output, ordinary AICraft result-stack contract, absent/ambiguous source, unsupported combat modifier rejection by Q-05, and exact already-present modifier/no-duplicate. First server process saves both outputs; a second server process reloads and verifies the normal output identity, selected template, modifier and APPLIED ledger.

### Exact-head evidence

- Build [52575763136](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763136) — PASS.
- Runtime smoke [52575763103](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763103) — PASS; 41/41 self-test and DEBUG AUDIT PASSED in both server processes; block self-test 8/8; six block shapes have CREATE and RELOAD markers.
- Representative third-party compatibility [52575763134](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763134) — PASS; pinned representative set only, not the owner's complete modpack.
- Full MC 1.21.1 / NeoForge 21.1.268 client + dedicated server [52575763119](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763119) — PASS. The workflow explicitly requires NORMAL_FLOW_CREATE_PASS and NORMAL_FLOW_RELOAD_PASS before final success, then verifies graphical client join/save/stop.

### Remaining boundary

The normal result adapter is wired in source and its normal-stack acceptance fixture passes server CREATE/RELOAD. However, the full graphical client test does not click through the AICraftingTable GUI, select an idea, call a real external AI provider or execute a user-driven craft. Microsoft authentication remains NOT TESTED. The representative mod fixture is not the owner's full modpack. Brush archaeology still uses a FakePlayer server diagnostic rather than a real graphical player. Original 2.0.0 parity, remaining foreign capability/state adapters and clean-room provenance remain open.

The whole-list Stage 1 estimate remains approximately 60%, with stronger evidence for Q-05 normal result-path integration. This is a package-level judgment, not a percentage derived from the 41/41 suite. Stage 1 remains NOT COMPLETE; Stage 2 is not authorized. main, PR #14, preservation branches and the owner's test world/config/mod/archive contents remain untouched.
## STAGE 1 — 70% CHECKPOINT: energy + Visual Architect + native Elytra (2026-12-31)

**Exact tested code HEAD:** `bcb1bdd392da6cd817e7d6dbe002fdfc3094728f` on `start-testing`.

The previous accepted estimate was approximately 60%. This checkpoint advances the package-level whole-list estimate to approximately 70% because three real functional areas were completed and tested at the same exact code HEAD.

### Energy state semantics and output capability
- `Stage1EnergySnapshot` provides CHARGED / EMPTY / NO_CAPABILITY / UNKNOWN. A null capability is never interpreted as an empty battery. Non-positive capacity, stored below zero, stored above capacity and throwing capability getters produce UNKNOWN; no charge is clamped or invented.
- `GeneratedItem.transferEnergyState` uses the real selected ingredient stack where available. If capability inspection is incomplete, it refuses to choose a supposedly unique alternate source. The output capability is configured and read back for stored value, capacity, receive and extract.
- The existing `sourceEnergyState=TRANSFERRED` contract remains preserved. More precise `sourceEnergyCondition` metadata and energy/energy_capacity/energy_charge transfer outcomes carry the distinct state.
- Full-runtime CREATE and second-process RELOAD prove charged 735/1200, empty 0/1200 and NO_CAPABILITY cases as fresh AICraft output ItemStacks.

### Visual Architect resolution end-to-end
- `SSelectIdeaPacket.applyGeneratedTexture` is the shared production helper. It reads the selected Visual Architect resolution, calls the real TextureManager/SpritePixelizer path, verifies final PNG dimensions, writes the canonical PNG into the world texture folder, and records texture ID, applied width/height, reason and SHA-256 on the result ItemStack.
- The full-runtime test creates three distinct fresh AICraft results at 16×16, 24×24 and 32×32; saves them to SavedData; stops the first server; reloads the three outputs and validates actual PNG file dimensions/hash against stack metadata.
- The standard `CAddTexturePacket` login sync then creates client DynamicItemInstance entries and the workflow requires a client marker for each native size. Actual manual owner visual-quality review and an external AI provider response remain NOT TESTED.

### Native AICraft Elytra output
- The only trusted route is exact `minecraft:elytra` plus explicit `output_adapter_id=aicraft:elytra_gliding`. Other item families, wrong IDs and mismatched templates are not accepted by this adapter.
- `AICraftElytraItem` is a fresh registered subclass of Minecraft `ElytraItem` and implements `AICraftGeneratedOutput`. It explicitly delegates `canElytraFly` and `elytraFlightTick` to vanilla. It is chest-equippable, uses vanilla 432 durability and single-stack limit, and inherits vanilla Elytra repair/gliding behaviour.
- CREATE uses a real nine-slot recipe with the exact Elytra at slot 4 and damage 37. The acceptance verifies exact template/adapter metadata, source damage provenance, CHEST slot, 432 max durability, max stack size 1, positive native gliding checks on the undestroyed output and rejection of the fully damaged copy. SavedData second-process RELOAD checks the same output.
- A backward-compatibility correction preserves older provider responses that omit `output_adapter_id`: those still use a generic fallback and remain UNKNOWN for flight; they do not get silently upgraded to native Elytra. Incorrect adapter ID or non-Elytra template remains rejected.

### Exact-head CI evidence

| Gate | Exact tested code HEAD | Run | Result |
|---|---|---:|---|
| Java 21 / NeoForge build | `bcb1bdd392da6cd817e7d6dbe002fdfc3094728f` | [52880775584](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775584) | PASS |
| NeoForge runtime smoke, 41/41 debug audit, brush + six block shapes CREATE/RELOAD | same | [52880775596](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775596) | PASS |
| Representative third-party mod server compatibility + reload | same | [52880775586](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775586) | PASS |
| Full Minecraft 1.21.1 / NeoForge 21.1.268 install, server CREATE/RELOAD, graphical client join/save/stop | same | [52880775580](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775580) | PASS |

The full client/server workflow additionally required Q-05 normal-result CREATE/RELOAD, energy CREATE/RELOAD, Visual Architect CREATE/RELOAD plus 16/24/32 client sync, and Elytra CREATE/RELOAD before success. It finished the graphical client local-server join/save/stop; the report says the owner test world file was preserved. Runtime smoke retained 41/41 PASS, DEBUG AUDIT PASSED in both processes, 8/8 block self-test and six-shape block CREATE/RELOAD. Compatibility passed on a representative pinned set, not the full owner's modpack.

### Scope still not complete
- Manual owner interaction with the AICraftingTable GUI, selecting the three suggestions, actual player crafting and real player gliding review.
- Microsoft account authentication, full owner-provided modpack, actual external AI provider answer/image and visual review.
- Full original 2.0.0 behaviour parity and completed clean-room provenance review.
- Broad state/capability transfer to arbitrary modded items (fluids, containers, arbitrary NBT/CustomData); inventory movement/reconnect/multiplayer and full player client energy synchronization.
- Simultaneous multi-variation selection UI; existing automatic repeat-variation history does not prove owner selector acceptance.
- Other missing mechanic families and the full owner retest corpus.

**Updated whole Stage 1 estimate: approximately 70%.** This is a package-level whole-list judgement. It is not derived from the runtime self-test ratio and does not award percentage for tests/docs alone. Stage 1 remains NOT COMPLETE; Stage 2 is not authorized. `main`, PR #14, preservation branches and owner world/config/mod/archive data remain untouched.

## DEC-20261231-UNLIMITED-CRAFTING-AND-EXACT-HEAD-GUI-ACCEPTANCE

**Implementation branch:** `start-testing`  
**Exact tested code HEAD:** `c59aa60b685549bde157251827053c49121488b0`  
**Environment:** Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21

### Owner requirement: no artificial crafting limits

The owner explicitly reiterated that AI Crafting must work without crafting limits. Source inspection found two active rolling-window quotas in the old implementation: 50 idea requests per 24 hours and 5 AI-item crafts per 24 hours. Those gates were removed from the production paths:

- `SGenIdeaPacket` no longer calls `RateLimitManager.tryConsumeIdea`.
- `SSelectIdeaPacket` no longer calls `RateLimitManager.checkCraft`.
- The mod no longer registers `AICraftingTableServerConfigs` / `aicraft-server.toml`, so these obsolete quota/cooldown controls are no longer active.
- A single in-flight request guard (`ACTIVE_REQUESTS`) remains per player to prevent overlapping simultaneous writes while a request is executing. It does not impose a count, post-completion cooldown, daily limit or lifetime crafting cap.
- Old rate-limit helper/SavedData classes remain inert source/history; active crafting handlers do not call them.
- Permanent verification method `verifyNoArtificialCraftingLimits` is part of `VerificationSuite` and emits `[AICraft verification] No artificial idea/craft quotas or cooldowns: PASS`.

### Exact-head evidence — all four workflows PASS

| Gate | Workflow | Exact tested HEAD | Result |
|---|---:|---|---|
| Java 21 / NeoForge build | [53014602621](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602621) | `c59aa60...` | PASS |
| NeoForge server runtime smoke | [53014602619](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602619) | `c59aa60...` | PASS |
| Representative third-party compatibility | [53014602553](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602553) | `c59aa60...` | PASS |
| Full graphical client + dedicated server | [53014602608](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602608) | `c59aa60...` | PASS |

Server smoke evidence on the exact HEAD:
- Focused verification: `No artificial idea/craft quotas or cooldowns: PASS`; all focused regression checks passed.
- Real NeoForge CREATE and second-process VERIFY: live self-test `41/41 PASS` and `DEBUG AUDIT PASSED` in both processes.
- Block self-test `8/8 PASS`; six block shapes, food/drink, utility attribute transfer, energy state, variation history, craft examples/prompts, enchantment state, brush and save/reload fixture markers passed.
- Original 2.0.0 reference archive integrity was checked by SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971` and its inventory. This is archive integrity, not proof of full gameplay parity.

Representative compatibility evidence on the exact HEAD:
- Pinned JEI, Curios API, Waystones, Balm and mezz_config fixture set loaded together with AICraft.
- Both the CREATE and second-process RELOAD phases emitted `41/41 PASS` and block self-test `8/8 PASS`.
- This is not the owner's complete 172-mod pack.

Full graphical client/server evidence on the exact HEAD:
- Vanilla Minecraft 1.21.1 client + NeoForge 21.1.268 and dedicated server used the same AICraft JAR; exact client/server JAR SHA comparison passed.
- Client joined a localhost disposable server using a synthetic offline CI identity (not Microsoft authentication).
- The test helper found the visible X11 Minecraft window by title and sent unique chat marker `AICRAFT_INWORLD_PROBE_2d1c5eedf60b`; the dedicated-server log observed the player's chat message.
- An in-world screenshot was captured while the player was connected.
- Actual login texture sync passed for native 16x16, 24x24 and 32x32 client sprites.
- Q-05 attribute, energy, Visual Architect texture and Elytra CREATE/RELOAD markers all passed.
- Dedicated server saved the disposable world and stopped cleanly. The owner's source testing world remained preserved.
- Evidence artifact: Actions artifact `18350732292`, `full-minecraft-runtime-evidence`.

### Important limits remain OPEN

- Manual owner-driven AICraftingTable GUI interaction, selection among all three AI suggestions, and an actual owner/player-driven craft through the production AI provider were not exercised by the synthetic GUI smoke.
- Microsoft account authentication was not tested; CI uses an offline synthetic identity.
- Compatibility tested a representative pinned fixture, not the owner's complete 172-mod pack.
- Full original AICraftingTable 2.0.0 gameplay parity is still open; checking the original JAR's checksum/inventory is not a behavioral parity run.
- Actual external AI provider response/image quality, owner visual review, reconnect/multiplayer, the explicit multi-variation UI, remaining mechanic/state-transfer families and full owner retest corpus remain open.

**Whole Stage 1 estimate remains approximately 70%.** It remains an evidence-backed package-level estimate; no percentage uplift is claimed for removing quotas or improving the test harness. Stage 1 is **INCOMPLETE**; Stage 2 is not authorized. Keep `main`, PR #14, preservation branches and owner world/config/mod/archive data untouched.


## 2026-12-31 — Registry discovery and persistence audit

**Branch / source identity**
- Test-only branch: `start-testing`.
- Test HEAD: `9d78a2f3378e0c3be80add2fde53d48993a46adf`.
- Production source baseline: `c59aa60b685549bde157251827053c49121488b0`; test HEAD only added external registry assertions in the compatibility workflow.
- No changes were made to `main`, PR #14, source testing world, original reference binary, or owner-provided mod/config/archive data.

**Exact-head CI results**
- Build #53017558401 — PASS.
- Runtime smoke #53017558407 — PASS.
- Third-party compatibility #53017558426 — PASS.
- Full graphical Minecraft/NeoForge client + standalone server #53017558404 — PASS.

**All-registry source and live proof**
- `RuntimeImplementationCatalog.buildSnapshot()` walks `BuiltInRegistries.ITEM` and `BuiltInRegistries.BLOCK`; it does not depend on a small, manually curated mod-ID list.
- The item and block descriptors retain full namespaced ID, mod owner, Java class hierarchy, tags/components/attributes or block state/tags/properties, plus reachable mechanic evidence.
- Bounded search is offset/page-size based. Prompt serialization carries page offset, total, generation and hasMore so the AI can request another page rather than receiving the whole registry in one prompt.
- The pinned five-mod compatibility server (JEI, Curios API, Waystones, Balm and mezz_config) performed real searches in both CREATE and second-process RELOAD:
  - `waystones:return_scroll` → ITEM, mod namespace `waystones`, ReturnScrollItem class hierarchy.
  - `waystones:waystone` → BLOCK, mod namespace `waystones`, WaystoneBlock hierarchy, placeable=true.
  - Unknown Waystones hooks and block facts remained UNKNOWN, not VERIFIED.
  - Search totals: 408 allowed ITEM records and 1,109 allowed BLOCK records, with page 1-20 and hasMore=true.
- Each CREATE/RELOAD server pass also returned 41/41 general self-tests and 8/8 block tests, then saved cleanly.

This verifies the registry's cross-mod discovery foundation against live third-party registrations. It does not mean every mod behavior is natively reproduced: arbitrary hidden helper classes/private systems require exposed APIs or trusted adapters, and the user's entire 172-mod pack was not present in the test fixture.

**Persistence checks**
- Runtime test uses two separate server processes with world save/stop between CREATE and VERIFY.
- Verified reload: energy value/capacity 785/1200; enchanted pickaxe damage plus Efficiency III, Unbreaking II and Mending I; six block-shape outputs; food/drink; brush state; variation history and next index; accepted item/block examples and prompt evidence; owner gold+gold+rails example.
- Ambiguous source custom data remains UNKNOWN rather than being copied as an assumed value.
- Full graphical workflow confirms client/server both load the same AICraft jar, client joins dedicated server and emits in-world marker observed by the server, captures screenshot, receives 16x16 / 24x24 / 32x32 textures, and server saves/stops. It used synthetic offline identity and logged `EXTRA_MOD_JAR_COUNT=0`.

**GUI source review**
- Parser requires exactly three generated item names and three translations.
- Client creates three distinct suggestion buttons; button 0/1/2 sends corresponding suggestion index and exact candidate implementation ID.
- Server checks that selected ID/name/implementation match the pending server-side ideas.
- This is source-level wiring confirmation only. Manual owner click through real AICraftingTable GUI and production AI-provider crafting remain NOT TESTED.

**Confirmed open behavior: fireworks**
- The current allow filter rejects `minecraft:firework_rocket`: path contains `rocket`, and vanilla class `FireworkRocketItem` is on the disallowed class list.
- No trusted fresh AICraft FireworkRocketItem adapter is registered. An ordinary `MainItem` fallback would not reproduce native firework launch/boost behavior.
- Keep this as an explicit Stage 1 task until there is a dedicated AICraft output adapter, relevant component/state transfer and an exact server runtime test. No real-world fireworks instructions are part of this game-only task.

**Remaining acceptance gates**
- Full owner 172-mod pack compatibility.
- Manual AICraftingTable GUI and three-way player choice; actual external-provider craft and provider/image quality review.
- Original 2.0.0 behavioral parity (binary hash/inventory is not parity).
- Authenticated Microsoft login, multiplayer/reconnect.
- Remaining native item/block mechanic adapters and broad state transfer (CustomData/NBT, fluids, arbitrary mod capabilities, etc.).
- Explicit multi-variation selection UI and complete owner retest corpus.

Whole Stage 1 estimate: **~72%**. This is a conservative checklist-level estimate, not the percentage of tests passing. Stage 1 remains **INCOMPLETE**; do not claim 80% or begin Stage 2.


## 2026-12-31 — Stage 1 80% checkpoint / native mechanics CREATE-RELOAD acceptance

**Exact code HEAD tested:** `ae10806a02063aa294212c1f5cecd84220d3bd75` on `start-testing`.

Exact-head CI gates:
- Build #53033536840 — PASS.
- Dedicated-server runtime smoke CREATE + second-process RELOAD #53033536687 — PASS.
- Pinned five-mod compatibility CREATE/RELOAD #53033536749 — PASS.
- Full graphical Minecraft 1.21.1 / NeoForge 21.1.268 client + dedicated server #53033536665 — PASS.

### New native item outputs

**Written/writable books**
- `AICraftWrittenBookItem extends WrittenBookItem`; `AICraftWritableBookItem extends WritableBookItem`.
- Registry routes exact template subtypes to corresponding fresh AICraft stacks.
- GeneratedItem copies native `WRITTEN_BOOK_CONTENT` only to a WrittenBookItem output and `WRITABLE_BOOK_CONTENT` only to a WritableBookItem output.
- CREATE and second-process RELOAD verify exact title, author, generation, written pages and writable pages; each field is read back and records `APPLIED` only on equality.

**Spyglass**
- `AICraftSpyglassItem extends SpyglassItem`.
- A real server use begins; animation and 1,200-tick use duration match vanilla. The saved output remains usable after second-process reload.

**Fishing rod**
- `AICraftFishingRodItem extends FishingRodItem`.
- ItemMechanicValidator now has a distinct FISHING requirement, verified only where the exact output exposes `FISHING_ROD_CAST`.
- Runtime smoke starts from a real vanilla fishing rod source at damage 19, generates a fresh AICraft output, confirms native cast action and mechanics, invokes native `use` to spawn a live `FishingHook`, then calls `use` again to retrieve/remove the hook.
- CREATE result: `castStarted=true hookRetrieved=true durability=19/64 ability=true mechanic=true`.
- Second-process RELOAD repeats live cast/retrieve and confirms `durability=19/64` after reload.

### New native block shape: axis-aware pillar

- `AIPillarBlock extends RotatedPillarBlock` and uses the native Axis property.
- Registered as `aicraft:ai_pillar`, has an AICraft BlockItem, BlockEntity validity, log-based model, blockstate variants for axis=x/y/z and prompt/intent recognition from English/Russian pillar/log/column concepts.
- Actual server placement against UP/EAST/SOUTH support faces produced Y/X/Z axis states.
- The AICraft BlockEntity's generated ID, template registry ID and verified mechanic status survived; each axis and output survived distinct-process world reload.
- Shape matrix now includes seven shapes including the pillar. The matrix chest was separated from shared food/state fixtures, and the original shared chest is created explicitly to keep tests order-independent.

### Client GUI choices

- In the actual graphical Minecraft client, the smoke flag creates the real OptionsComponent and sends left-click mouse events to the center of each of the three button hitboxes.
- The client requires callbacks to return exactly indices `[0, 1, 2]` and logs `THREE_BUTTON_CLICK_PASS`.
- The same full client workflow confirms join, in-world chat probe, screenshot, same AICraft client/server JAR, login texture sync 16/24/32 and graceful save/stop.
- Scope boundary: this validates the three clickable choice hitboxes and index routing, not a complete owner/manual AICraftingTable craft through the production AI provider.

### Compatibility / search / runtime totals

- Pinned fixture: JEI, Curios API, Waystones, Balm and mezz_config.
- CREATE and second-process RELOAD both find Waystones `return_scroll` as ITEM and `waystone` as BLOCK, including namespace/class hierarchy and evidence. Unclassified hooks remain UNKNOWN.
- Search reports 408 generation-allowed ITEM records and 1,110 generation-allowed BLOCK records after pillar registration.
- Runtime general checks 41/41 PASS and block checks 8/8 PASS; full previous energy, enchantment, brush, food/drink, accepted examples and variation persistence remain green.

### Still OPEN — do not close these from this test

- The owner full ~172-mod modpack was not staged: full graphical workflow logged `EXTRA_MOD_JAR_COUNT=0`; pinned five-mod fixture is representative only.
- Manual full AICraftingTable idea selection/craft through the production AI provider, external response/image quality and owner visual approval.
- Original AICraftingTable 2.0.0 behavioral parity.
- Microsoft authenticated login, multiplayer/reconnect.
- Explicit same-concept variation selection UI.
- Broader remaining adapters and CustomData/NBT, fluids and arbitrary mod capability state transfer.
- Full owner retest corpus.
- Vanilla fireworks remain excluded by the current safe filter; no dedicated fresh AICraft-native FireworkRocketItem adapter exists. Keep this explicit OPEN.

**Whole Stage 1 estimate: approximately 80%.** This is a conservative weighted estimate of accepted feature packages, not the percentage of tests passing or checklist checkbox ratio. Stage 1 remains **INCOMPLETE**; Stage 2 is not authorized.
