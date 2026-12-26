# AI Swarm Restart Handoff — Original AICraftingTable 2.0.0

> **ARCHIVE COPY:** This document is kept in `archive/project-memory`. Source code changes belong on the active implementation/feature branches; append project-wide history here and branch-specific work in each branch's `BRANCH_STATUS.md`.

**Owner directive:** latest user request in the main coordination chat, 2026-12-24. This document supersedes earlier assumptions that PR #2, #11, or #13 are a working final implementation. Those branches remain untouched and are read-only references unless the owner explicitly reassigns them.

## Clean baseline

- Repository: https://github.com/mismotomos/AI-Crafting-Lab
- Restart branch: `chief/restart-2.0.0-from-original`
- Branch base: `main` at `2db91bafe7239754dcd9d28775f92d4346663398`
- Original reference: `AICraftingTable-1.21.1-2.0.0 (1).jar`
- Expected SHA-256 from the recorded original-JAR audit: `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`
- Reference audit: 299 ZIP entries, 183 class files, 63 asset entries, 28 data entries; Minecraft 1.21.1, mod 2.0.0, NeoForge minimum 21.1.244, Java 21.

The source currently on `main` is not a complete source-equivalent of that JAR. The repository's parity inventory lists 106 original classes, 32 original assets, and 15 original data paths absent from the incomplete candidate. A successful build alone is not proof of parity. First restore and prove original behavior, then extend it.

## Non-negotiable design from the owner

Read `docs/ROADMAP_PHASES.md` for the staged development sequence. Stage 1 must complete and validate base creation first. Stage 2 then refines/balances the created item, prepares settings for Stage 3, and can add features such as particles or a 3D item model. Stage 3 is not yet specified. `Just` is the weakest analysis-quality profile and is separate from the development stages.

1. Preserve the original AI Crafting Table workflow, UI, idea generation, recipe book/ghost recipes, persistence, texture pipeline, networking, data, and generated block features. Do not replace the mod with a different crafting system.
2. **Generate a new custom item or block. Never use a pre-existing vanilla/mod item or block as the crafting output.** A registered Item/Block is only a behavior/class template and evidence source. The output must have its own AICraft ID, name, stack, data, and registered generated implementation. Do not copy the template's registry ID as the output.
3. The current implementation target is **Stage 1: base functionality design during crafting**. Understand the user's intended result from the nine grid positions, ingredient identities, arrangement, tags, classes, components, state, and surrounding recipe context. Return an explicit design plan and select a compatible template/adapter. Do not implement Stage 2 before Stage 1 is completed.
4. Discover templates dynamically from all loaded vanilla and mod ITEM/BLOCK registrations, including Java class, superclass/interfaces, namespace, ItemStack/BlockState, components, actions, attributes, capabilities, and real hooks. Do not rely on names, icons, or images as proof. Separate discovery from safe construction: a class is selectable only when a trusted AICraft adapter can create a **new** output with the required mechanics.
5. The same candidate must satisfy every required mechanic (AND). Never combine proof from separate items. Distinguish VERIFIED, MISSING, and UNKNOWN. RED means the required functionality cannot be supplied and the idea would be a placeholder/non-functional result. GREEN is allowed only when the chosen trusted template/adapter provides the required base behavior. Never call UNKNOWN green.
6. Classify recipe silhouettes conservatively. Determine whether the player is actually crafting a pickaxe, axe-for-harvesting, shovel, hoe, armor piece, brush, block, or another category from exact slot positions, handle slots, ingredient roles, material identity/tags, and modded classes. Do not classify every arrangement as a tool. Never design combat weapons or combat-use functionality.
7. Make the displayed name describe the requested result. Keep display name separate from a stable machine ID. Do not silently rename an Oak/Turquoise/etc. board, book, tool, or block to a generic type.
8. Preserve input data when compatible with the new implementation: enchantments (only compatible enchantments), durability, charge/energy, capacity, attributes, CustomData/NBT, data components, fluid/container state, and other modded state. Read state from the actual input ItemStack/capability. UNKNOWN is not zero. Do not copy incompatible components onto an unrelated class.
9. Repeating the same ingredient arrangement may offer distinct ideas/variations; store the exact recipe snapshot, positions, state, selected design, template/adapter, and variation so it can be audited and reproduced.
10. Generated inventory textures use native Minecraft pixel art, transparent pixels, and a restrained palette. 16×16 is the default, not a hard maximum: a strict Visual Architect may choose 24×24 or another justified resolution when the item's silhouette/details need it. Never force a valid chosen resolution back to 16×16.
11. Provide comprehensive permission-gated debug commands for grid/recipe, registry/templates, mechanics/evidence, a held stack's components/state/charge, selected candidate, generated ID, texture pipeline, persistence/network, and self-tests.
12. The requested "millions of crafts" must be treated honestly. Do not claim a model has been trained on millions of examples unless a real dataset, training job, and resulting model are present and validated. Build a repeatable, extensible crafting-pattern dataset/generation/evaluation pipeline and measure its coverage; label synthetic examples as synthetic.
13. Nulls, missing registries, inaccessible capabilities, malformed AI responses, invalid images, and stale menu/recipe state must fail safely and explain the cause. The server validates every chosen implementation.

## Required architecture boundaries

- **Context and intent:** nine-slot row-major snapshot, stable slot identity/order, item/block identity, quantities, tags, class hierarchy, recipe/shape/material role, and stack-specific state.
- **Template catalogue:** immutable registry snapshot indexed after all mod registrations; all loaded mods, bounded prompt retrieval, no full-registry scan in render/tooltip hot paths.
- **Mechanic evidence:** per-mechanic VERIFIED/MISSING/UNKNOWN with provenance; stack-specific capability data is separate from class-level facts.
- **Construction adapters:** trusted, namespaced, versioned factories that create a new AICraft output. They may wrap supported vanilla/modded mechanics; no GPT-generated Java, arbitrary class loading, or reusing the template ItemStack as output.
- **Design plan:** requested output name/type, matched recipe context, template/adapter ID, required mechanics, evidence, output data-transfer plan, texture brief, and reason for any red status.
- **Generation/persistence:** stable AICraft identity, custom name, architect-selected texture dimensions/key, source recipe + slot positions + ingredient state snapshot + variant index + selected template/adapter + verification report.
- **Validation/UI:** server-authoritative result validation; red/green labels and explicit tooltips; do not produce a supposedly working item if required mechanics are absent/unknown.

## Required implementation order

A. Read and verify the exact JAR from the GitHub repository; record its SHA-256 and manifest. Extract complete class/assets/data inventories. Keep the original file unchanged.
B. Build a binary parity matrix: every original class/resource -> current or restored source equivalent -> behavior evidence -> test -> PASS/FAIL/NOT VERIFIED.
C. Restore missing original functionality/resources before adding new behavior. Use previous PR branches and upstream source only as read-only references; do not assume they are correct or complete.
D. Establish a green CI baseline from the clean branch and runtime/GameTest plan.
E. Implement Phase-1 item design as small testable slices: context/shape recognition; registry discovery; mechanics evidence; trusted adapters; new-item construction; state transfer; names/variants; adaptive-resolution textures; diagnostics.
F. Add tests for each slice and full build after meaningful changes. Run real Minecraft 1.21.1 client + dedicated server tests when environment is available. Report NOT TESTED honestly otherwise.

## Current concrete finding to fix

The current `GeneratedItemClassRegistry.resolve()` returns `new ItemStack(item)` or `new ItemStack(block.asItem())` for selections of type `item` or `block`. `GeneratedItem.makeItem()` also contains a path that deliberately reuses an ingredient when it is the same Item object as the output template. This violates rule 2 and must be replaced with a trusted new-output adapter model. A selected registry entry may describe the template, never be returned as the output.

## Verification and release policy

- Keep `main` unchanged; use this restart branch and a draft PR.
- Do not merge previous PRs or overwrite their branches.
- Build success, unit tests, GameTests, client tests, dedicated-server tests, save/reload and multiplayer/network tests are separate evidence categories.
- Record every commit's intent, changed files, preservation impact, exact commands, exact SHA, CI run IDs, and outstanding risks in this handoff / swarm notes.
- No release/complete claim while parity or gameplay verification remains incomplete.

## First task status

The branch was created from the exact current `main` SHA. The Build workflow is temporarily configured to include the untouched original reference JAR in its CI artifact so it can be extracted and audited byte-for-byte; this is for baseline inspection, not a change to the original JAR.


## Import and independent audit — 2026-12-24

The restart branch uses the PR #11 source snapshot at exact SHA 13fe733c5c9e427af4fb241760b259ba5d699880 as a porting candidate, not as accepted functionality. Its CI build passed on run 51137176380. We downloaded its exact build artifact, compared its compiled JAR with the original JAR, and wrote the result to docs/RESTART_BINARY_AUDIT.md.

The exact original JAR SHA matches 6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971. Original paths for all 47 asset files and all 17 data files are present in the candidate; 12 asset files and 5 data files differ byte-for-byte, so their intended changes still need review. The candidate contains 235 compiled classes; 154 original class paths match exactly, 24 GPT classes are relocated from openai to opanai, two packets use replacement payload flows, and three nested/synthetic classes have structural changes requiring review.

Confirmed blocking defects are listed in the binary audit and must be fixed in this restart branch: template item/block is still reused as output; top-row pickaxe materials must currently be identical instead of distinct; the original recipe-remainder helper is missing; and armor/energy/output adapters, 16x16 texture enforcement, variation persistence and complete diagnostics remain incomplete. No in-game testing is claimed.

This import is a source restoration step only. Every future commit must record: exact SHA, files changed, idea behind each change, original behavior preserved, exact tests, CI run, and remaining gaps. Main and the historical PR branches remain untouched.


## Block-template provenance slice (pending build)

A block template registry ID now flows from the planner response through ItemGenerator -> GPTBlockGenerator -> BlockJudge -> GeneratedBlock -> AIBlockInstaller. The selected ID and Java class are written into the generated AICraft block item custom data. The block judge receives static properties, tags, light, render shape, and whether the selected template has a BlockEntity. A template with a BlockEntity is marked MISSING because AICraft's generic dynamic block does not implement that custom block-entity logic. The old GeneratedBlock constructor remains available through an overload. Build pending; runtime not tested.


## Historical regression analysis — why the crafting table changed behavior (2026-12-24)

The original JAR was inspected from bytecode, not inferred from the current source tree:

- In original `GeneratedItem.makeItem`, the result was always created as a new `ItemStack(ItemInit.MAIN_FOOD_ITEM)` when edible or `ItemStack(ItemInit.MAIN_ITEM)` otherwise. The server then wrote the generated ID/name and behavior flags into AICraft data. It did not return a registered vanilla/mod item as the result.
- Original `GPTItemGenerator` instructed the model: “It is a new item: imagine its look from its name”; it sent the requested name and nine grid positions to the model, generated an image, and ran the sprite pipeline.
- Original `ItemGenerator` retained a `ProxyItemGenerator` path when `useOpenAI=false`. The current source's early-return failure when no local OpenAI key is configured is a separate compatibility regression.
- The original JAR class inventory contains no `GeneratedItemClassRegistry`; that registry belongs to later source changes, not to the 2.0.0 binary baseline.

### First semantic drift and first actual output regression

1. Commit `34492b89f59fb664355da0a63a987479f45731fb` (“Let AI choose from live item and block registries”) changed the model contract to choose a “REAL registered implementation”, use exact ITEM/BLOCK registry IDs, and use legacy dynamic factories only when no existing implementation is a better fit. This was the prompt-level drift from “design a new AICraft item” to “select an existing game item”. At this point the response fields were introduced, but the output path was not yet switched to consume them.
2. **Commit `cbb2805aacfd41ac516bb42e96c16da4f8c5e610` (“Create output stacks from selected registry implementations”) is the first confirmed runtime break.** It replaced `GeneratedItemClassRegistry.normalize(json.item_class, ...)` + `createStack(...)` (whose built-in factories create new AICraft MainItem/MainFoodItem/MainBrushItem stacks) with `resolve(json).stack()`. The resolver returns `new ItemStack(item)` for ITEM selections and `new ItemStack(block.asItem())` for BLOCK selections. From that commit onward the crafted result is the selected existing registered item/block-item, merely tagged and renamed, rather than a new AICraft-generated item.
3. Commit `098413013e867a6fc49c80b0f4117c1de9473fe3` (“Handle AI textures only for dynamic generated items”) then stopped requesting generated textures for non-MainItem implementations. That removed the original custom sprite pipeline for the newly reused vanilla/mod outputs.
4. Commit `b716229414d36f1b10fb832373af3698371d5d17` (“Keep existing textures for reused modded blocks and items”) further codified keeping the source item's visual instead of generating the new output's visual.
5. Commit `92496aff57194839a7bc0e99bc691b5a96f677f0` broadened `MainItem.isMainItem` to treat any stack bearing AICraft ID/itemClass metadata as a generated item. This is downstream accommodation for putting AICraft metadata on reused external item instances; it does not make them new item implementations.

### Other independent behavior regressions

- **No-key fallback removed:** commit `40e6b1889cc081e2302ec17a5cf645dc2d9b1baa` removed the `ProxyItemGenerator` fallback from `delegate/ItemGenerator` and made generation fail when no local OpenAI key is present. The original 2.0.0 JAR explicitly branches to `ProxyItemGenerator` when `useOpenAI=false`. This alone can make the table appear completely dead in installations using the original no-key mode.
- **Tool intent inferred from shape alone:** commit `40e6...` began reading a Pickaxe shape directly from ingredient names; commit `83e5ee422c9a83f05eb47b0387126d3147b2eee9` expanded automatic shape-derived required-tool checks to pickaxe/axe/shovel/hoe. Those checks did not first confirm that the selected result name actually requested that tool. Commit `d5bcd514bc0d0c8e5797839e2634e2537f881d52` adds result-name gating; retain it and add more positive/negative fixtures.
- **Wrong source baseline:** the repository README and SOURCE_PROVENANCE explicitly say the editable source imported at `faf1edaa652146a35ff928033458c8ca9ac0a4ee` is upstream port **1.2.0 / NeoForge 21.1.241**, whereas the supplied JAR is **2.0.0 / NeoForge >=21.1.244**. Commit `87834285bddaf95ada9cb04135850da28e98d97b` added the 2.0.0 binary as a file only; it did not replace or synchronize the source. Therefore the pre-restart `main` branch was never an exact editable source reconstruction of the reference JAR.

### Restart corrections already made

The restart branch's current implementation work reverses the central `cbb2805` mistake: external registry IDs are treated as behavior-template provenance, and outputs are made from AICraft adapters; block templates route to the AICraft dynamic-block generator. This is still WIP: armor and functional EnergyStorage output adapters are not finished, the original proxy fallback is not yet restored, and full client/dedicated-server/modpack tests are NOT TESTED. Do not mark the restart complete until these are resolved.

### Latest test correction

The helmet test had an invalid grid: it placed the center ingredient in slot 4. A vanilla helmet pattern uses occupied slots 0,1,2,3,5. The fixture has been corrected; this was a verification-test setup error, not evidence that the game runtime had crashed.


## Compatibility restoration slice — original provider fallback (2026-12-24)

The original 2.0.0 bytecode contains `ProxyIdeaGenerator` and `ProxyItemGenerator`, and the original delegate chooses them when local OpenAI use is disabled. A later source change replaced that with an immediate API-key error, which made the crafting table unusable in the original no-key mode. This restart restores that fallback while running local mechanic inspection on the actual ItemStack recipe and resolving any evidence-backed template through the same server-side AICraft output path. Older provider JSON without `implementation_type` is mapped to the legacy AICraft output factories, never to an external registered ItemStack. Remote-provider mechanics remain subject to local validation; the proxy cannot turn an unknown mechanic green.

The CI artifact packaging step now copies the original JAR from its actual tracked path under `reference/`; the earlier workflow build itself succeeded, but artifact packaging failed because it attempted to copy from the repository root.


## Registry prompt scalability correction — 2026-12-24

The complete live registry remains indexed and available locally for all loaded mods. The previous request builder serialized every registered item and block into every GPT prompt, which could exceed model context limits on modpacks and prevent any idea from being generated. The new builder ranks candidates over the complete local registry using the requested result name, exact grid ingredient IDs/classes/tags, detected pattern, class hierarchy, components, attributes, and static evidence. It sends a bounded set (80 item templates + 48 block templates), always retaining an evidence-backed required candidate. The model sees totals and is told that the candidate subset is ranked; the server still resolves selections against the full live registry. This preserves discovery across mods without forcing the entire registry dump into each request.


## Operational EnergyStorage adapter — WIP implementation (2026-12-24)

Added a real per-ItemStack `AICraftEnergyStorage` implementation backed by saved AICraft CustomData. It is registered through NeoForge `RegisterCapabilitiesEvent.registerItem` for the generated AICraft item, food and brush output types. The provider returns a capability only when that particular generated stack has `energyEnabled=true`; ordinary items remain without energy capability. The transfer path now prefers the exact selected template ingredient, otherwise accepts one unambiguous energy-bearing ingredient, otherwise reads only the selected template's empty default stack. It copies exact `capacity`, `stored`, `canReceive`, and `canExtract` values to the new AICraft result. Multiple unrelated energy sources or read exceptions become UNKNOWN instead of being summed/guessed. `/aicraft debug energytest` checks capability registration, receive/extract simulation, live mutation, and copied-stack persistence; `/aicraft debug selftest` includes the same check. This change is awaiting a fresh CI build and in-game charging/modpack validation.


## Build correction — 1.21.1 enchantment API (2026-12-24)

The first EnergyStorage commit did not compile because it referenced `DataComponents.ENCHANTABLE`, which is not present in the target Minecraft 1.21.1 API. That component was removed. The restart now uses the native 1.21.1 rule: only a damageable, single-stack tool can store enchantments, and compatibility is determined by the vanilla `minecraft:enchantable/*` item tags. `aicraft:meta_item` is added only to mining, mining_loot, and durability groups. Unsupported source enchantments are retained in AICraft provenance with `PRESERVED_NOT_APPLIED` instead of being silently dropped or incorrectly activated. The debug test now configures a real generated pickaxe and also checks transfer from an already-enchanted ingredient into a fresh output. This correction is pending CI.


## Original recipe-remainder behavior restored for AICraft outputs (2026-12-24)

Binary inspection of the original `ResultSlotItemHandler` showed that it called `RecipeManager.getRemainingItemsFor` on a `TransientCraftingContainer`, then mapped the compact shaped input's `left`/`top` offsets back to the player's 3x3 grid. The current source had only used each input item's own `getCraftingRemainingItem()`, losing recipe-specific remainder behavior. The restart now restores the original recipe-aware remainder lookup and position mapping **while keeping the crafted output exclusively as a new AICraft result**. If the current grid has no vanilla recipe match (the normal case for saved AI recipes), per-item remainders remain the fallback. Added `ResultSlotItemHandler.selfTestRemainingItemMapping()` and included it in `/aicraft debug selftest`. Standard existing vanilla items are not made outputs by this change; the AICraft-only result authorization remains intact.



## Armor-shape validation correction — 2026-12-24

The review found that `RecipeShapeMatcher` already recognized helmet/chestplate/leggings/boots patterns, but `GeneratedItem.makeItem` only enforced required gameplay validation for mining tools. An armor-shaped recipe could therefore avoid an equipment mechanic check unless the model independently declared one. This contradicted the owner's rule that the result must actually equip and must not be green merely because the name says "armor".

Changes in commit `8599f4ed9985b6fdad72c23664384f5250830c10`:
- Derive an explicit required equipment feature (`Can be equipped`) from the exact armor silhouette and requested output name.
- Include equipment/armor intent in mechanic validation for these four silhouettes.
- Require the generated output stack to expose the actual EQUIPPABLE behavior before it can be marked verified/green.
- Missing equipment behavior remains red; unsupported inspection remains unknown/yellow. No fake armor stats or decorative-only success.

Regression coverage in commit `9c7adc83ecc4d605ed3573f912d13984f1fdc703` adds separate exact-slot fixtures for helmet, chestplate, leggings, and boots, alongside the negative pickaxe/helmet mismatch checks.

Verification status at handoff update:
- Previous branch head `3daed2140d0ec3c78678750b6afe1565fc5c4a9f` passed CI build and focused verification (workflow run `51582648198`).
- The armor enforcement and expanded fixtures were committed after that passing run. Their current-head CI is pending; do not treat the older green run as verification of these latest commits.
- No live Minecraft client, dedicated-server, or third-party energy-mod test is claimed.
- The generic EnergyStorage capability registration and persisted per-stack storage are implemented, but remain runtime-unverified. The current adapter only transfers the standard NeoForge `EnergyStorage.ITEM` capability; other mod-specific charge systems require trusted adapters.
- A real armor output adapter is not yet implemented. Correct behavior is intentionally red until one exists.


## Latest owner clarification — charged state + adaptive visual architecture (2026-12-24)

This section is binding and is further specified in [OWNER_CLARIFICATION_2026-12-24.md](docs/OWNER_CLARIFICATION_2026-12-24.md). It supersedes older strict-16×16 wording.

- **Real state transfer:** a charged battery ingredient must produce a new AICraft output that starts with the compatible transferred charge and capacity semantics, not an item reset to zero. Read the actual source ItemStack/capability. Distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN; never treat missing/unreadable capability as zero. Apply state to a real output capability, record APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN, and verify save/load/network/stack movement.
- **Visual Architect:** a separate strict visual-architecture role chooses composition *and final resolution*. 16×16 is the default, not a hard ceiling. It may choose 24×24 or another justified size when the item's silhouette/detail needs it. Preserve transparent Minecraft pixel art and do not force a valid non-16 result back to 16×16.
- **Craft-learning for visuals:** the architect must reason from actual crafting examples—ingredient identities, exact slots, materials, recipe shape, output concept and resulting art. For example, gold + gold + rails should teach reusable golden/metallic and rail-like visual associations for similar recipes, not literal sprite collage or a hardcoded gold/rail rule. Build a traceable dataset/retrieval/training path; never claim model training until a real dataset, run, model and evaluation exist.
- This is the Stage 1 foundation. The project continues to Stage 2 only after Stage 1 is complete; Stage 2 handles refinement/balancing, settings for Stage 3, and may introduce particles or a 3D model. Stage 3 remains undefined. Quality profile `Just` is the weakest analysis setting and is separate from the stage roadmap.
- Record these requirements in the canonical addendum and update the handoff for future agents. Requirements are not proof that the features are already implemented.


## Handoff log — owner clarification captured (2026-12-24)

The owner clarified that battery characteristics must be carried into the newly created AICraft item: a charged source must result in a crafted item that is already charged, not reset to zero. The actual source ItemStack/capability is authoritative; distinguish EMPTY from missing/unreadable capability and verify the resulting output's persistence.

The owner also assigned resolution and composition decisions to a strict Visual Architect. 16×16 is only the default; 24×24 is allowed when a particular item benefits from the extra pixels. The architect must design a harmonious output based on the exact craft and learn/retrieve associations from crafting examples. Gold + gold + rails is the owner's illustrative example: similar crafts should inherit fitting golden/metallic and rail-like visual cues, not a copied ingredient collage.

Recorded in `docs/OWNER_CLARIFICATION_2026-12-24.md`; supersedes old strict-16×16 wording. Implementation remains pending: current texture pipeline still has a 16×16 normalization baseline; no complete Visual Architect/training system or end-to-end third-party energy state transfer is claimed.


## Handoff log — owner clarified staged roadmap (2026-12-24)

The owner replaced the earlier one-stage-only assumption. Stage 1 creates the base AICraft item during crafting. Only after Stage 1 is complete does Stage 2 begin: refine/balance the existing item, add/configure settings for Stage 3, and introduce new possibilities such as particles or a 3D item model. Stage 3 is not yet specified, so agents must not invent its scope. The analysis profile **Just** is the weakest quality setting and is independent of stage number.

Canonical source: `docs/ROADMAP_PHASES.md`. This is a requirements update only; it does not claim Stage 1/2/3 are implemented.


## Handoff log — implementation blueprint and continuity (2026-12-24)

The owner explicitly clarified that Stage 1 must be an **improved version of the original AICraftingTable 2.0.0 system**. It is not a clean replacement, a new table/menu, or an unrelated generator. Keep the original table/menu/recipe/idea/result/texture/output/persistence/network flow wherever it works. Use the original JAR as immutable behavioral reference; restore/verify parity before declaring Stage 1 complete; prefer adapters and localized extensions over rewrites.

Created canonical architecture guide: `docs/IMPLEMENTATION_BLUEPRINT.md`. Created swarm continuity guide: `https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/AI_SWARM_CONTINUITY.md`. These record read order, branch ownership, exact CLAIM/UPDATE/HANDOFF/BLOCKER/REPORT formats, Control Room Issue #5 usage, implementation architecture, tests, and current stage gates.

The quality ladder includes **Just as the weakest analysis setting**, separate from development stages. Just still performs mandatory server-side identity/mechanic/state validation. The owner roadmap remains: Stage 1 improved 2.0.0 creation system; Stage 2 post-creation balancing/refinement including possible particles and 3D models plus Stage 3 settings; Stage 3 is undefined until the owner specifies it.

This documentation update does not claim that full original parity, all Stage 1 enhancements, or later-stage functionality is implemented. Always inspect current code and exact-head CI before resuming.


## Handoff log — improved original 2.0.0 implementation blueprint + swarm memory (2026-12-24)

The owner clarified that **Stage 1 is an improved version of the original AICraftingTable 2.0.0 system**. It is not a replacement mod or a from-scratch table. Preserve the familiar original table/menu, idea flow, result selection, item/food/brush/block outputs, texture pipeline, recipes, persistence, synchronization and all other verified original behavior. The 2.0.0 JAR remains immutable and is the behavioral reference. Restore/prove parity first, then extend through focused adapters, wrappers, validators and data fields. Do not rewrite entire working subsystems for architectural neatness.

New canonical documents:
- `docs/IMPLEMENTATION_BLUEPRINT.md` — full architecture for Stage 1, input/catalogue/intent analysis, template → trusted adapter → new AICraft output, actual state transfer, mechanics validation, Visual Architect, craft-example retrieval, stage gates and tests.
- `https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/AI_SWARM_CONTINUITY.md` — mandatory read order, branch ownership, Control Room communication, and exact CLAIM / UPDATE / HANDOFF / BLOCKER / REPORT formats.
- `docs/ROADMAP_PHASES.md` — Stage 1 improved original system; Stage 2 post-creation balancing/refinement, settings for Stage 3, possible particles and 3D model; Stage 3 unspecified.
- `docs/PHASE1_OWNER_SPEC.md` — detailed Stage 1 spec; its filename is historical and does not mean the project stops at Stage 1.
- `docs/OWNER_CLARIFICATION_2026-12-24.md` — charged battery transfer, adaptive Visual Architect and crafting-example visual learning.

The weakest AI analysis setting is **Just**. It is independent of stage number. Even Just retains mandatory server-side schema, identity, mechanics, and state validation.

The owner also asked that other AI chats can resume without repeating settled questions. The canonical project-memory archive is `archive/project-memory`. The Control Room is GitHub Issue #5. A coordination update was posted there (comment ID `8037846984`) with the current branch links, requirements and verification state. The coordination contract and mirrored documents are on `coordination/ai-chief-charter`; historical implementation branches remain read-only.

### Documentation commit record
Implementation branch:
- Blueprint: `ccf68d917b220b827a9f8470c0e19caaa030942e`
- Swarm continuity: `bcbacdb8e9379d340fcdb0adac1d8dc5b1f9f4ab`
- Stage 1 owner spec improvements and Just profile were added in subsequent commits, latest spec commit before this handoff: `daa0125bf32b9ff5e67918cc1b64234cedfaeaa8`.
- Stage roadmap explicitly aligned with original 2.0.0 foundation: `b288a301ca5dc97962b34946cb3992e71988927b`.
- README no longer claims the project has only one stage: `13490f3480913f891a994dbc229c9085c56712e1`.
- Master swarm prompt clarifies Stage 1 is the improved original system: `3db7d103b316e487100cac49bf3fe802549f05a3`.

Coordination branch:
- Mirrored blueprint: `a00b364d36f852fefeee2c25f71f6fedbb7b8fac`.
- Mirrored swarm continuity: `e34b91623b65e69a8febbb0a9ac8652f8be0ccdc`.
- Coordination contract and current Stage 1 original-system wording updated in `642a07e1ca98a42bfc051ec43f2f92f6a942cbed`.
- Coordination README updated in `420247b574c212aaeef943488ba4cd7cf9fcbba1`.
- Coordination roadmap explicitly aligned with original 2.0.0 in `e4b0750bbcc23ff999ec681338fe0f6c3a8ea8a8`.

### Verification boundary
These commits add owner requirements, technical plan and AI continuity instructions; they do not implement every described feature. Full 2.0.0 parity, adaptive texture resolution, craft-example learning, end-to-end charged-state persistence, Stage 1 acceptance and all Stage 2/3 features remain separate engineering/test gates. Check the latest exact branch HEAD and workflow result before making any status claim.


---

## Engineering notebook and latest verified finding — 2026-12-24

The owner explicitly requires detailed durable notes in GitHub branches so the next AI can resume without repeating investigation. Read `https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/ENGINEERING_NOTEBOOK.md` before editing. For every error, record exact trigger conditions, expected/observed behavior, source/log evidence, proven root cause versus hypothesis, smallest safe fix, tests/CI tied to exact SHA, runtime gaps, compatibility and next action. For each solution/decision, record rationale, rejected alternatives, invariants, files/interfaces, tests, status and unresolved risks. Append corrections; never erase earlier evidence.

**BUG-20261224-001 — adaptive texture size hard-coded to 16×16 (static source finding, not yet fixed).**
- Observed at implementation HEAD before this documentation commit: `711cdd520f78eb73798785e5f3c2e3151d6e7bff`.
- Trigger path: selected idea returns a non-null raw PNG → `SSelectIdeaPacket.applyGeneratedResult` → `TextureManager.applyTexture` → `SpritePipeline.process` → unconditional `SpritePixelizer.fitNativeInventoryIcon`.
- Expected: Visual Architect chooses 16×16 by default or justified 24×24/32×32, and the chosen dimensions survive processing/storage/sync/render.
- Observed: `TextureManager.applyTexture` always invokes the fitter that allocates exactly 16×16, and `GPTImageGenerator` prompt also commands exactly 16×16. Therefore 24×24 is currently impossible end-to-end.
- Additional evidence: recovered sprite pipeline accepts square 16–32; final fitter defeats that range. Dynamic item renderer already allocates using actual square image dimensions, but runtime rendering is not tested.
- Root cause is confirmed by source inspection; it has not been runtime-reproduced.
- Minimal next fix: add backward-compatible architect resolution + reason schema (legacy default 16), validated size, target-size final fitter, prompt contract, output provenance dimensions, and fixtures for 16/24/32. Keep old 16 path unchanged. Do not touch block texture pipeline.
- Required gates: build/verification suite and exact-head CI; live client rendering, texture packet sync, save/reload and older texture compatibility remain NOT TESTED.
- See full entry `BUG-20261224-001` in `https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/ENGINEERING_NOTEBOOK.md`.

**Important:** this note is a finding and an implementation plan, not a claim that adaptive textures or Visual Architect are implemented.


---

## Repository structure and Stage 1 readiness — 2026-12-24

The owner asked for the repository to be organized so each branch has one clear purpose and the next AI can recover the full context immediately.

### Canonical layout
- `archive/project-memory` — only canonical long-term memory, owner requirements, technical history, engineering notebook, AI handoff/master prompt, Stage 1 checklist, original JAR parity evidence and all-branch index.
- `chief/restart-2.0.0-from-original` — primary source-code implementation/integration branch; PR #14 remains draft.
- `coordination/ai-chief-charter` — shared agent contract, ownership and coordination; no duplicate implementation notebook/specs.
- Every other non-main work/coordination branch has its own `BRANCH_STATUS.md` and README navigation to this archive.
- `main` remains frozen. This cleanup did not alter its ref.

### Owner requirements verified in the canonical memory
The full owner contract covers: red missing-mechanic placeholder semantics; fresh custom AICraft output vs template-only registered items; craft intent/name/context; nine-slot recipe pattern recognition for tools/armor/brushes/staffs/food/blocks; full loaded registry catalogue and pagination; real ItemStack charge/state transfer; compatible enchantment retention; trusted adapter classes; Stage 1 craft-time base functionality only; original 2.0.0 preservation; 16×16 default with justified adaptive resolution; craft-example visual retrieval (gold + gold + rails); same-concept variations; full provenance; complete debug suite; and honest training/integration claims.

### Stage 1 execution preparation
Read `STAGE1_START_CHECKLIST.md`. It separates partial foundations, open implementation, static defects, test requirements and the final acceptance gate. Do not mark requirements complete just because they are written down.
The first recommended code task remains a focused adaptive item-texture fix for `BUG-20261224-001`, after inspecting the exact current code HEAD and checking original-JAR parity impact. Preserve the 16×16 default and old provider compatibility; prove 24×24/32×32 dimensions survive processing with deterministic fixtures before claiming runtime support.

### Validation limits
This was a documentation/navigation reorganization. It did not modify Minecraft source code, does not complete Stage 1, does not prove full original-JAR parity, does not add custom model training, and does not provide in-game client/server verification. Exact code and runtime tests remain open.

## Final owner-requirements audit and restart status — 2026-12-24

The owner's latest full restatement was checked point-by-point against OWNER_PROJECT_MEMORY.md and STAGE1_START_CHECKLIST.md. No requirement category is missing from the canonical contract. The binding requirements include: fresh AICraft-only output; template-only discovery; correct name/intent and exact slot-aware pattern classification; registered vanilla+loaded-mod catalogue; real compiled adapters; RED/UNKNOWN/GREEN/NEUTRAL semantics; actual-stack charge/enchantment/durability/component transfer; one craft-time Stage 1; strict Visual Architect (16x16 default, justified adaptive sizes); traceable craft-example learning toward millions without false training claims; same-concept repeat variations; complete provenance; and operator debug coverage. Preserve original 2.0.0 behavior and do not rewrite whole subsystems without proof and a compatibility/rollback plan.

### Documentation consistency repairs
- OWNER_PROJECT_MEMORY.md now points all missing project-wide documents to archive/project-memory, not the implementation branch.
- AI_SWARM_CONTINUITY.md and AI_SWARM_MASTER_PROMPT.txt now require OWNER_PROJECT_MEMORY.md as the first read.
- The master prompt's stale RED/UNKNOWN wording and repeat-recipe wording were aligned with the canonical owner contract.
- Full project-wide memory is intentionally centralized. Current working branches have their own BRANCH_STATUS.md; do not repopulate duplicate owner-memory copies across branches. main retains an obsolete historical snapshot and remains untouched.

### Current implementation snapshot at primary HEAD 9949f4ef616340afa999f47cd5e1303129d15b1f
PR #14 is open/draft. The latest exact HEAD has no reported commit-status checks. Do not claim CI success for it by referring to earlier SHAs.

- Original no-local-key ProxyIdeaGenerator/ProxyItemGenerator fallback restoration is present in the restart work; older handoff/audit statements that said it was still removed describe an earlier point and are superseded.
- The full loaded-mod runtime registry is indexed locally; prompt selection is ranked and bounded to up to 80 item and 48 block candidates. The complete AI-facing search/pagination path remains a separate open requirement.
- A per-stack AICraft EnergyStorage implementation and real source-state transfer path are in the source. It still needs exact-HEAD build/CI and in-game charge, capacity, receive/extract, copy, save/load, reconnect, sync and modpack verification.
- Enchantment compatibility moved to Minecraft 1.21.1 native item-tag rules after removal of the invalid DataComponents.ENCHANTABLE reference. Fixtures exist; exact-HEAD CI/runtime verification remains pending.
- Original recipe-aware remainder lookup and shaped-grid offset mapping have been restored, with ResultSlotItemHandler.selfTestRemainingItemMapping() included in debug selftest. Run it on the current exact HEAD.
- Armor/equipment adapters remain incomplete. Adaptive item texture resolution remains open: 16x16 stays default; the selected justified 24x24/other size must survive the entire pipeline. Craft-example retrieval/evaluation, same-concept variant persistence and the full debug surface remain incomplete/unverified.
- Client startup/GUI, dedicated server, multiplayer, save/reload/reconnect, third-party capability interoperability and representative modpack tests remain NOT TESTED unless a newer exact-SHA evidence record proves otherwise.

This is a documentation audit and source-status summary, not a Stage 1 completion certificate. Follow STAGE1_START_CHECKLIST.md and its acceptance gate before declaring Stage 1 ready.

### Exact HEAD correction after branch-status audit note

The audit's append-only update to the primary branch BRANCH_STATUS.md created documentation-only tip 4219d8eaa0a67fa86010673bec11f3f9a4d69f2c. GitHub commit inspection confirms its sole changed file is BRANCH_STATUS.md (14 additions, 0 deletions), and its parent is the last code-bearing HEAD 9949f4ef616340afa999f47cd5e1303129d15b1f. PR #14 now points to 4219d8e. The new tip has no reported commit-status checks. Always refresh the live HEAD and distinguish documentation-only commits from code-bearing commits.

## Stage 1 implementation progress — Visual Architect adaptive size slice (2026-12-25)

Primary branch HEAD: 9bcbbe2a13b078d173fe9047c1244625009a573a (PR #14 draft). Starting source code base was 9949f4ef616340afa999f47cd5e1303129d15b1f.

Implemented the first scoped Stage 1 package for BUG-20261224-001:
- ItemResult/GPTItemGenerator now accept the Visual Architect's size+rationale decision (16 default; 24/32 only with a reason; invalid/missing choices safely default 16).
- GPTImageGenerator retains a 16-default compatibility overload and receives the new resolution on the new planning path.
- SpritePixelizer, SpritePipeline and TextureManager preserve 16/24/32 through recovered, legacy-encoder and fallback routes; prior APIs stay as 16x16 default wrappers.
- Generated AICraft CustomData now records the chosen size/reason and applied dimensions/status.
- VerificationSuite tests all supported sizes, fallback processing, repeated normalization and legacy responses.

Self-review fixes:
- Literal backslash-n in the initial prompt patch corrected.
- Resolved size/rationale are captured before normalizing ItemResult, preventing rationale loss.
- Added fallback and idempotence fixtures after review found the first fixture insufficient.
- Added exact requested resolution to recovered/legacy SpritePipeline routes after reviewing the full path.

Changed files: ItemResult.java, GPTItemGenerator.java, GPTImageGenerator.java, SpritePixelizer.java, SpritePipeline.java, TextureManager.java, GeneratedItem.java, SSelectIdeaPacket.java, VerificationSuite.java.

Exact-HEAD CI: run 51747327698 (push) and 51747330385 (pull_request) for SHA 9bcbbe2a13b078d173fe9047c1244625009a573a. They were in progress when this handoff update was prepared; check final result before treating compilation/verification as PASS. Client, dedicated-server, persistence, reconnect, networking and modpack runtime tests NOT TESTED. The package is not a Stage 1 completion certificate; continue the remaining checklist and do not send the JAR for user gameplay testing until all Stage 1 acceptance gates pass.

### CI result for the Visual Architect slice — 2026-12-25

The code-bearing commit 9bcbbe2a13b078d173fe9047c1244625009a573a passed both GitHub Actions Build runs:
- push run 51747327698 — SUCCESS;
- PR run 51747330385 — SUCCESS.

Both ran the Gradle mod build, original-reference-JAR inclusion and artifact upload. Artifact 17833281790 contains aicraft-2.0.0.jar (684,804 bytes) plus the untouched original reference JAR. Built JAR SHA-256: 413ceef2007963955c1d383d7faa3f7dd7372fe6b8d649a025a0ed1a8558218b. Metadata confirms MC 1.21.1 / mod 2.0.0 / NeoForge minimum 21.1.244.

The branch then received a documentation-only status update; the new branch/PR tip is 9193dfce8246020cc3edd4a61e1e8ef4f4a39511, whose parent is the successful code-bearing SHA 9bcbbe2a13b078d173fe9047c1244625009a573a. Only BRANCH_STATUS.md changed. Do not confuse these two SHAs.

This remains one tested compile/automated-verification slice, not a finished Stage 1. Minecraft client/server runtime, actual art quality, save/reload, reconnect, networking and modpack tests remain NOT TESTED. Continue all remaining Stage 1 acceptance work before providing a final user gameplay-test build.

## Stage 1 armor adapter progress — 2026-12-25

Primary implementation branch: chief/restart-2.0.0-from-original  
Latest code HEAD when recorded: b9b2ebf13325b5cdd584fcf3c01367f992af79d2  
PR #14 remains draft.

Added dedicated fresh AICraft ArmorItem outputs for helmet/chestplate/leggings/boots, exact selected template-slot validation, effective attribute/durability transfer, actual damage transfer only from an exact selected stack, compatible dye/trim state, first-layer armor texture resolution and provenance. Native MC 1.21.1 Equipable is used for mechanic detection. A live test covering all 4 slots plus a negative mismatched-template case runs through /aicraft debug selftest after server registries load.

Self-review fixes: Holder<ArmorMaterial> constructor; missing AICraftArmorItem import after first failed compile; source-vs-runtime tests separated because Gradle VerificationSuite is not a launched MC server; final metadata writes now reread live stack CustomData to avoid erasing adapter provenance; exact actual-stack damage is copied only when present.

Important packaging discovery: root data/minecraft/tags/item was stored in git but was absent from the earlier successful JAR. A narrow build.gradle processResources rule now copies that root data into JAR /data/. Latest exact HEAD b9b2ebf13325b5cdd584fcf3c01367f992af79d2 workflows were in progress; inspect their results and verify the tag paths inside the new JAR before declaring this package compiled/packaged.

Do not claim live runtime tested: armor item registration, equip behavior, worn textures, enchantment, repair, damage, save/reload, reconnect, resource reload and multiplayer remain NOT TESTED. Multi-layer source armor currently copies only the first worn texture layer and reports extra layers as partial. Continue the owner Stage 1 checklist; this is not Stage 1 completion.

### Package I exact build and JAR evidence — 2026-12-25

Code SHA 094ff0d9654fa873d5566a640090da46c92a7555 passed push Build run 51753899833. Artifact 17836226103 was downloaded and inspected. Built mod JAR SHA-256: e5bdb090eb2229f971c254cb133d16181b65f6e480e6c43ed9653d39aef0fe59; 700,681 bytes; 384 entries. It contains four armor item models; four base armor slot tags; four enchantable armor slot tags; durability, dyeable and trimmable_armor tags. The original reference JAR was included and its SHA-256 matches the canonical original binary exactly. ZIP SHA-256: 30987e224c42b6111d3ab63befab4abb2226f3d4db66b79b4bea582e87d6d45d.

PR Build run 51753902677 was still in progress at handoff time. Client/server runtime and live /aicraft debug selftest remain NOT TESTED. Multi-layer armor visuals still partial. Do not treat this as user gameplay-test build or Stage 1 complete.

## Package J — latest verified provenance build (2026-12-25)

Primary implementation HEAD: b8292d50dd99c26c1f4680abe9cc0732c6ade9ba. PR #14 remains draft. Push Build 51756084181 and PR Build 51756091214 both PASS on the exact same SHA. Artifact 17836283966 (1,078,290 bytes), ZIP SHA-256 959125977dec939a90faab0a508e8b97cdce486f18615741fb5f677f58db86a8. Built mod JAR SHA-256 46f20577db23c1f59d870d28a08693ad7c7f431f07903d1bb0c8ac2ed1abb037; 706,426 bytes; 384 entries. Original reference JAR included unchanged and SHA-verified.

Package J stores all 9 recipe positions, semantic roles, exact item IDs/classes/counts, durability, active/stored enchantments, effective attribute summary, bounded component and source CustomData provenance, and per-stack energy state. Operator command: /aicraft debug provenance. Live in-game use and persistence/sync remain NOT TESTED.

Build failure at 2aad9cec was caused by accidentally removing snapshotText; restored at b8292d5, after which both exact-head workflows passed. Next: add the per-field transfer outcome ledger (APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN) with exact source slot/ID/reason. Do not treat snapshot/provenance alone as proof of live behavior.

## Latest owner-list audit handoff — AUDIT-20261225-001

The owner's complete restated list was audited against current implementation source. Result: Stage 1 is NOT complete. Three scoped packages have source/build evidence: Package H adaptive 16/24/32 item texture size, Package I armor adapter/resources (multi-layer appearance remains partial), Package J nine-slot provenance v2. The exact code-bearing SHA is b8292d50dd99c26c1f4680abe9cc0732c6ade9ba; the latest pre-audit implementation branch tip was e17753e3baead1d55d702a5e2459e48f57882bd7 (documentation-only status commit), with push/PR checks 51756522784 and 51756528895 SUCCESS. PR #14 remains draft, main untouched.

Still missing/partial:
1. AI-facing complete registry search and pagination/cursor; only top 80 item / 48 block candidates are sent per prompt.
2. Broad trusted output adapters for modded unique mechanics and staff/rod behavior; current built-ins are generic item/tools, food, BrushItem, four armor slots and dynamic block.
3. A complete semantic name/intent consistency validator and broader pattern coverage.
4. Per-field state-transfer ledger APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN with source slot, registry ID, values and reason; operational application of most generic custom attributes/components; non-NeoForge energy API integrations.
5. Traceable craft-example retrieval/dataset/training/evaluation (the million-example target is NOT IMPLEMENTED).
6. Same-concept repeat variations with persisted variant ID/seed.
7. Complete provenance fields and runtime save/load/network/reconnect/multiplayer proof.
8. Full permission-gated debug search/pages/adapter/quality/budget/transfer/variation/persistence/network coverage.
9. Live client/dedicated-server/armor/brush/battery/enchantment/modpack tests and full original 2.0.0 parity evidence.

The exact point-by-point evidence and conclusions are in docs/ENGINEERING_NOTEBOOK.md under AUDIT-20261225-001 and in STAGE1_START_CHECKLIST.md. Do not mark Stage 1 complete or provide the final owner test build before all acceptance gates pass.


## Package K handoff — transfer outcome ledger (2026-12-25)

Implementation branch `chief/restart-2.0.0-from-original`, latest code/test commit `b4f4f1bdefedd046ef9db8cb774238e6524b4483`. New shared ledger `aicraft.transferOutcomes` records per-field status, source slot/registry ID, source/output summaries, reason and adapter. `/aicraft debug provenance` displays it. Source fallback now refuses ambiguous multiple stateful ingredients (UNKNOWN instead of silently taking the first). Energy capacity and actual ingredient charge are separate outcomes. Provenance-only CustomData/attributes are not APPLIED. Ledger capped at 128 entries with truncation flag.

Exact-head Build: push 51758240963 and PR 51758249318 were IN_PROGRESS at note time. Refresh exact SHA results before claiming PASS. Runtime remains NOT TESTED.

Self-review notes: removed an accidental energy self-test invocation from the crafting path; fixed ambiguous source fields to UNKNOWN; split energy capacity from charge; added debug display and source contract tests.

Next owner/AI tasks:
1. Refresh exact-head CI and inspect build/test output.
2. Review enchantment outcome semantics for cases where output already had the same enchantment.
3. Add direct normal-craft pre-enchanted pickaxe test.
4. Add charged-battery live test and verify charge/capacity/permissions after save, reload, reconnect, stack copy and client sync.
5. Continue full AI-facing template pagination, trusted modded/staff adapters, learned example retrieval/evaluation, same-concept variations, full debug and original binary parity.
6. Keep PR #14 draft and main untouched. Stage 1 is NOT complete.

## Package L restart handoff — catalogue, semantic slots and real archaeology BrushItem

Current implementation status commit: `2212c25f057f70c941c681af94ee241434731382` on `chief/restart-2.0.0-from-original`. Exact-head push Build run 51761745115 was queued when this handoff was added. Read DEC-20261225-005 in the engineering notebook.

Package L added bounded live-registry item/block pagination, AI-driven catalogue requests, Russian search synonyms, exact semantic roles for all nine crafting slots, stricter DiggerItem subtype/pattern matching, special turquoise-book registry gating, real Brush pattern matching and generated MainBrushItem output verification, plus a debug inventory distinguishing evidence adapters from output factories.

Important verification boundary:
- Previous Build PASS at SHA `60d28d2...` is pre-Package L. Do not cite it as validation of Package L.
- Workflow runs for interim Package L commits were repeatedly cancelled due rapid head changes.
- Current push Build 51761745115 is the first candidate exact-head run. Check its conclusion before claiming Package L passes. Run PR check if one appears.
- The server debug selftest now creates a brush output from minecraft:brush and inspects the exact new output. It is not proof until executed inside a launched Minecraft server. Actual archaeology block interaction/render/client sync remain untested.

Next steps after current Build:
1. Read exact-head build logs and fix compile or verification failures.
2. Execute `/aicraft debug selftest` in a real 1.21.1 NeoForge test world; record individual checks.
3. Test brush archaeology action, durability, texture/icon and save/reload.
4. Continue the remaining core Stage 1 gaps: large craft-example dataset/retrieval/training/evaluation, persisted concept variations, trusted output/mechanic adapters for modded staff/wands/unique items, general component transfer, energy/enchantment persistence/sync, complete debug and original binary parity.
5. Keep PR #14 draft and main untouched. Stage 1 NOT COMPLETE.

## Package M restart handoff — explicit generated AICraft identity for third-party output adapters

Implementation status commit: `fd68a83af24664520970de430eacf60fd959f6cf` on `chief/restart-2.0.0-from-original`. Exact-head Build run IDs: push 51766087108 and PR 51766092873 (pending at handoff). Read DEC-20261225-006 in the engineering notebook and `docs/TRUSTED_ITEM_ADAPTERS.md`.

Key requirements:
- AI explicitly picks the exact listed `output_adapter_id` for a source template when an adapter is available.
- The output factory returns a fresh Item whose Item class implements `AICraftGeneratedOutput`; a different ordinary Item is not a valid AICraft result.
- Common generation strips stale nested `aicraft` metadata from the output prototype, writes new ID/name and provenance, then invokes `initializeAICraftOutput`.
- Mechanic inspectors must inspect the exact generated result, not source template state.
- Brush/armor share the red name-status behavior; MainFoodItem inherits from MainItem.
- Late mechanic adapter registration refreshes the cached index.
- Debug selftest tests full `GeneratedItem.makeItem` through a temporary registered adapter, checks generated ID/name/mechanic state, and rejects unrelated Item/unknown adapter ID.

Next:
1. Refresh exact-head push and PR Build 51766087108 / 51766092873; fix any failures.
2. Run `/aicraft debug selftest` in a real Minecraft 1.21.1 NeoForge server and record individual outcomes.
3. Test the brush visually and on actual archaeology blocks; test output adapter's exact stack identity, custom rendering and generated name status.
4. Write and validate at least one real modded staff adapter only after inspecting that mod's public behavior and API; do not create placeholder mechanics.
5. Continue missing Stage 1: example corpus/retrieval/training/evaluation, repeated-craft variations, energy/enchantment persistence/sync, generic component adapters, full debug and original 2.0.0 parity.
6. Keep PR #14 draft, main untouched, Stage 1 open.


## Full audit / execution continuity — 2026-12-25

The point-by-point owner requirements audit and remaining Stage 1 blockers are in docs/ENGINEERING_NOTEBOOK.md, section FULL OWNER REQUIREMENTS AUDIT — STAGE 1. Corrected overall estimate: ~50%; Stage 1 NOT COMPLETE.

Current PR #14 head 079cbcb486dc53e52233e78f7785f685fb0be62c. After fixing stale brush source test, Push 51766864913 PASS and PR 51766869078 PASS. Do not mistake CI for live gameplay tests.

Critical workflow: every code inspection must proceed into the next safe missing Stage 1 implementation item, not just report findings. Add regression tests and record each change/fix/idea in implementation BRANCH_STATUS, archive docs and Issue #5. Keep PR #14 Draft. Do not alter main.


## Package N — staff/wand patterns and owner gameplay test package (2026-12-25)

Code head `1e029f5432d2318853328e085ffe468fa7da3fc8`; Push Build 51768360283 PASS; PR Build 51768367645 PASS. See implementation BRANCH_STATUS.md Package N.

Staff: focus slot 0; two shaft pieces at 4 and 8. Wand: focus slot 1; handle slot 4. Focus is strict gem/crystal/metal; regular plank/tool/food/handle fails. The nine-slot AI context receives separate semantic roles. Selecting Staff/Wand adds exact-output mechanic requirement: `staff use` or `wand casting`; if no trusted mechanic inspector supports the fresh output, status is UNKNOWN/RED, not green. Do not claim a functioning spellcasting staff without an integration.

There was a matcher C-token bug: focus was validated but not returned as matched material. Both ItemStack and string matchers now store it. Server selftest and VerificationSuite fixtures added.

Owner test build is ready:
- JAR SHA-256 `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`.
- CI artifact 17840889824; ZIP SHA-256 `ca1582125f92cbe6c330757d9690ce526c433463e304da8df6c83b2b46190680`.
- Original reference JAR SHA remains `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`.

Test in backup/throwaway world: run `/aicraft debug selftest`; test brush archaeology; staff slots 0/4/8; wand slots 1/4; expected staff/wand output RED/UNKNOWN until true mod adapters exist. Keep logs/crash/latest.log. Runtime acceptance remains NOT TESTED.

Overall list estimate ~51%; Stage 1 NOT COMPLETE. No final release. PR #14 stays Draft.


Latest branch-head/artifact refresh: PR head `a3e353b23d88c441752201c5242695b0104323b3` (BRANCH_STATUS-only commit after code SHA `1e029f5...`). Push Build 51768698071 PASS and PR Build 51768703824 PASS at the latest head. Current artifact ID 17841028404. Mod JAR SHA unchanged: `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`; ZIP SHA `7160c813f09d697c55a018f9ec331ef4ecc9ae2a8cf2403fce96f201f35b016b`.


## Package O — BlockItem routing and legacy provider compatibility

Owner reported two AI-workbench errors: an ITEM selection resolving to a BlockItem, followed by an unregistered legacy implementation. Source review showed the BlockItem wrapper was allowed into the ITEM catalogue even though its paired Block is available in the BLOCK catalogue; legacy handling also copied arbitrary old `item_class` values into strict `implementation_id`, bypassing the original normalizer.

Current repair:
- BlockItem is rejected by `isAllowedItemImplementation`; corresponding registered Blocks remain available in the BLOCK catalogue and still use the fresh AICraft block-generation path.
- Old responses without a newer `implementation_id` remain in `legacy` mode. The resolver maps recognized aliases and otherwise applies safe standard/food fallback. An explicitly supplied unknown legacy ID is still rejected.
- Correction prompt carries the actual validator message and instructs the AI to select a BLOCK entry for blocks, not a BlockItem.

Runtime fixtures and source-contract tests were added and wired into `/aicraft debug selftest`. Exact-head Push 51770015594 / PR 51770020534 were in progress on head `8832f2a3ae257ee3d3f679f9bf8f79f6f676546c`; refresh before declaring PASS. Owner retest in Minecraft is still outstanding. This is a narrow compatibility repair, not Stage 1 completion. Maintain PR #14 Draft and leave `main` untouched.


## Package O final CI + artifact handoff

Code head `1aea68f543d23d6b8d76686ed4959177b31debe2`; Push Build 51770387174 PASS; PR Build 51770393168 PASS on the same head. The initial compile failure was only a missing `MainItem` import in `AICraftDebugCommand`; commit `e8a244bfcb5208122bcaa9ca3b26b9a25e182f92` fixed it. `verifyModLogic` reports `BlockItem catalogue separation and original legacy fallback: PASS`, and all focused regression checks passed.

Artifact 17843135088: mod JAR SHA-256 `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; ZIP SHA-256 `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`; reference JAR SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971` unchanged. ZIP includes new JAR plus reference JAR.

Do not treat CI as proof of live gameplay. Owner still needs to run `/aicraft debug selftest`, make a real block craft to check the BLOCK path/fresh AICraft output, and verify the original legacy provider response path if that provider is active. Keep latest.log if either error returns. Stage 1 remains incomplete; overall ~51%; PR #14 Draft; main untouched.

## Package P handoff — repeat-concept variations (2026-12-25)

Implementation code SHA `1aea68f543d23d6b8d76686ed4959177b31debe2`; latest BRANCH_STATUS-only commit `411364b0c81632a2c510d6839dea15fdd899d623`. Push 51770387174 PASS and PR 51770393168 PASS. PR #14 remains Draft, main untouched.

Files:
- `common/CraftVariationHistorySavedData.java` — per-player/concept/exact-9-slot recipe history, SHA-256, max 512 total/8 per group, accepted variants only.
- `gpt/opanai/GPTItemGenerator.java` — receives previous variants and seed, instructs same concept/same functionality, different visual treatment; prompt uses base concept.
- `gpt/delegate/ItemGenerator.java` — carries VariationContext into local planner.
- `network/SSelectIdeaPacket.java` — repeat ID `-vN-playerKey`, label suffix, cache bypass on repeat, attach metadata and persist only after result arm.
- `commands/AICraftDebugCommand.java` — `/aicraft debug variations`; fingerprint fixture wired into selftest.
- `VerificationSuite.java` — one combined `verifyCraftVariationContinuity`, not duplicate.

Important limits: legacy proxy does not receive prior visual history; no simultaneous multi-choice variation selector exists. Current behavior creates next variation when same concept/grid is crafted again. Runtime world persistence/multiplayer tests remain.

Owner test build artifact 17843135088; mod JAR SHA `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; ZIP SHA `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`. The ZIP includes the unchanged original 2.0.0 reference JAR.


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


## Handoff — real NeoForge test line (2026-12-25)

Owner requires a persistent branch exactly named `start-testing`; port every current candidate to it and test the exact branch HEAD. It already existed at parent `414edc4973b874e7d3a3400ae47ab8c91d59d5ae`. Added a branch status, a build trigger for pushes to start-testing, and a dedicated-server smoke workflow. Local runtime is blocked: Java 21 exists, but DNS/network is unavailable and no `/dev/dri` GPU device exists. Do not claim a local full Minecraft/client launch. CI's `runServer` task is the viable real dedicated-server test; inspect its result and logs.

Latest confirmed failure on parent candidate: Push Build run `51778411190`, job `160071944807`, failed compilation due missing `BlockOutputIntent` import in `GPTBlockGenerator` and missing `BlockJudge` import in `BlockOutputIntent`. Both import-only fixes were ported to the implementation and test branches; exact-head Build still needs verification. Continue Package R end-to-end: exact BLOCK template ID -> shape/property mapping -> fresh AICraft BlockItem -> placement on real server -> exact-output mechanic inspection. Do not mark block crafting done before real placement. Keep original mod parity and main untouched / PR #14 Draft.


## Handoff — owner Minecraft instance packaging and test expectations (2026-12-25)

Owner's exact packaging shape: archive root contains only minecraft/; install candidate JAR into minecraft/mods/; preserve configs/options/icon/saves/testing; one concise README inside minecraft/; omit repository/Gradle/source/CI files, original reference JAR, duplicate archives, stale logs and caches. Never put original 2.0.0 reference JAR in the same mods folder as the fork.

Both owner attachments minecraft.zip and minecraft.rar were compared; they have identical world/settings files (ZIP includes one extra empty downloads/log.json). Latest log proves Minecraft 1.21.1 + NeoForge 21.1.268 and that the supplied mods folder had zero mods. Build candidate from test branch run 51781337304 PASS; JAR SHA-256 f38267e45bea5a6a5e582a0109d2ceb06e9a311f8f1a47baa88ffe51b573fe1b, mod ID aicraft, MC 1.21.1, NeoForge >= 21.1.244. Keep the provided world.

Owner specifically wants assistant-side test of the actual table and a recipe. Local container cannot launch the supplied client because no networking/DNS, no GPU device, and archive omits launcher libraries/profile metadata. start-testing runtime workflow is being expanded to boot the actual NeoForge dedicated server on a copy of the owner's world, run mod debug commands after registry bootstrap, place/query the AICraft table block entity, and check save/reload. Even a PASS does not prove a player GUI or external provider recipe generation; mark that as pending until a client test actually happens.


## Handoff — runtime harness replaces broken stdin smoke commands (2026-12-25)

A real server boot on supplied testing world was successful, but CI FIFO/stdin console input was not consumed, so no commands ran. A RuntimeSmokeTest class is now gated by JVM property aicraft.runtimeSmokeTest=true, invoked from ServerStartedEvent. It has create and verify modes. Create calls server audit/block tests, fills nine slots on actual AICraft table BE with vanilla stones, begins/arms a generated result, creates a fresh AICraft block via deterministic PNG fixture plus minecraft:stone template, installs and places it through ItemStack.useOn with NeoForge FakePlayer, checks AIBlockEntity metadata, and saves. Verify restarts same supplied save and checks table result, recipe, placed block provenance and texture files. No external AI provider or graphical client/player GUI is involved.

First harness compile error: assigned the void Commands.performPrefixedCommand to int; fixed with Brigadier dispatcher execute(parse(...)). Current test HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e, Build 51783210220 and Runtime 51783210287 pending last check. Confirm both exact HEAD results before package. No main changes; PR #14 remains Draft.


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


## 2026-12-25 handoff — full Minecraft client assets and standalone server validation

Owner clarified that the test environment must include the actual Minecraft 1.21.1 client files and textures as well as a server launch. start-testing now has .github/workflows/full-minecraft-runtime.yml. It downloads the official vanilla 1.21.1 client via minecraft-launcher-lib, verifies client JAR/version metadata/libraries/asset index and 3,890 asset objects, downloads NeoForge 21.1.268 from official Maven with SHA-256 verification, installs both the NeoForge client profile and standalone server, builds the mod against 21.1.268, adds the resulting AICraft JAR to both mods folders on the runner, and uses a disposable copy of minecraft/saves/testing.

Important installation bug/fix: the NeoForge client installer initially refused the test directory because no launcher_profiles.json existed. A minimal empty JSON metadata file (no credentials or account token) resolved that; exact commit 6694b0bc23e58064669d5ee96b032458c01a01e8. Vanilla assets and libraries already passed in the failed first installer run, with 3,890 asset objects.

Security correction: both test workflows now set online-mode=true. Do not change this to false to make client connections easier. No owner credentials or tokens are to be requested or stored.

Server result distinction:
- On 7a4011cd170cdb6cf0636ffa8e6eb6d8d52c32fe, standalone NeoForge 21.1.268 loaded aicraft-2.0.0.jar, identified AI Crafting Table 2.0.0, and reached Done (0.719s) using the test-world copy. The job still failed because the timeout forcibly killed the server with code 137 after SIGINT did not end it. Therefore boot/mod discovery is proven; graceful stop was not.
- Commit 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0 updates the harness to keep stdin open via a FIFO and send the normal stop command after the server is ready and AICraft is confirmed. Full install run 51787530452 must be checked before saying graceful shutdown passed.

The independent AICraft debug audit on the same secure branch still reports 34/40, with six failing checks: untagged materials; BlockItem/BLOCK catalog/TNT; Efficiency enchanted book transfer; Elytra lore; staff/wand focus pattern; trusted template output adapter. The audit aborts before controlled block crafting, placement and save/reload. Stage 1 runtime gate is still NOT READY.

Do not claim a graphical client launch, player GUI flow, authorized account login, external AI-provider response, or generated-block gameplay test. The complete client assets were downloaded on the ephemeral CI runner for testing and must not be committed or redistributed through public artifacts. Only text evidence may be uploaded. See DEC-20261225-018 in docs/ENGINEERING_NOTEBOOK.md for full run IDs, exact commits and evidence.


## 2026-12-25 final full Minecraft install/server result

Correction to the pending run note above: exact-head full install run 51787530452 on start-testing HEAD 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0 completed SUCCESS. All 17 steps passed: vanilla Minecraft 1.21.1 client JAR/version/libraries/asset index, 3,890 Mojang asset objects, NeoForge 21.1.268 installer SHA-256, client profile install, exact 21.1.268 AICraft build, standalone server install, disposable copy of the owner's testing world, and server boot/graceful stop.

The standalone server log explicitly shows the aicraft-2.0.0.jar mod file found, identifies AI Crafting Table 2.0.0, identifies NeoForge 21.1.268 for MC 1.21.1, reaches Done (0.845s), then accepts stop, saves the overworld/Nether/End chunks, and emits SERVER_BOOT_AND_GRACEFUL_STOP_PASS. The earlier exit 137 was only the previous timeout-based stop harness and is fixed by the FIFO console command at commit 8014d6ab08ae36d0e11f4dbb028aae8c64fa40b0.

Important separate result: Build 51787530449 is PASS, but runtime smoke 51787530435 still fails AICraft debug audit at 34/40 with the same six failed assertions. It reaches Done but aborts before controlled block crafting/placement/save/reload. Stage 1 acceptance and owner gameplay-test readiness remain NOT READY.

The full vanilla game client files/assets and NeoForge client profile were installed on the ephemeral CI runner, not saved into the public repo. Only textual evidence was uploaded; do not redistribute Mojang game assets. No graphical client launch, authenticated player connection, crafting GUI or external provider call was tested. Server uses online-mode=true; do not weaken that setting.


## Latest owner clarification — full project percentage and Minecraft client/server verification (2026-12-25)

- Always calculate/report progress against the complete Stage 1 owner checklist. The 34/40 result is a narrow AICraft debug suite, not project completion. Current full-list estimate remains approximately 52%; no percentage increase from installing Minecraft/NeoForge or booting the server.
- Latest full Minecraft workflow on `start-testing` HEAD `eefff716470638d0f854110450aef6d565858539`: run [51788154528](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154528) PASS. It installed Minecraft 1.21.1 client files, libraries, assets (3,890 objects), NeoForge 21.1.268 client profile, built AICraft, staged the mod in ephemeral client/server mods folders and booted an official standalone NeoForge server with AICraft and a disposable copy of the owner world `testing`. The online-mode server reached `Done`, stopped normally and saved its dimensions.
- This did NOT launch the graphical client. The workflow explicitly skipped authentication and GUI. No actual player login, client mod loading, resource rendering, server join or player GUI test is proven. Do not request or store credentials or bypass authentication.
- Independent gameplay smoke [51788154524](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154524) failed the live AICraft audit at 34/40. Six failing checks: arbitrary untagged materials; BlockItem/BLOCK/legacy/TNT catalogue behavior; enchanted-book Efficiency transfer; Elytra Lore; staff/wand real-focus and role pattern; trusted output adapter fresh-stack/unknown-ID handling. Server reached Done, resource/block selftests and catalogue passed, but generated block craft/placement/save-reload were not reached.
- Keep client install, actual graphical launch, player GUI, dedicated-server boot, real gameplay fixture, block placement, save/reload, client-server networking and provider response as separate evidence levels. Maintain approximate 52% full-list estimate until real requirements close. See DEC-20261225-018 and checklist section M.


## Current owner target — reach 60% with evidence-backed Stage 1 progress

Owner explicitly asks to reach >=60% of the full Stage 1 checklist using `start-testing`, while testing more carefully. The last confirmed overall estimate was ~52%; do not claim 60% yet.

Last verified source/test baseline: `start-testing` commit `32f4cd5d1101fb5113569a499bee4299940f3d6b`.
- Build, dedicated-server smoke and full Minecraft/NeoForge standalone server setup were green.
- Live debug audit 39/40. The remaining red was staff/wand focus/slot classification.
- Base cube output: actual ItemStack useOn placement, metadata, generated texture, save/reload passed.
- Six shape families had output and metadata/texture save/reload coverage, but not individual placement.

Current candidate `3d623e32565f7fe6f9095fc4605da5fba20a4673`:
- fixes the focus predicate to distinguish empty default attribute components from active modifiers and adds detailed live diagnostics;
- places every shape family through real ItemStack.useOn and validates the placed AICraft BlockEntity after second-server reload;
- makes the full live audit an independent hard gate; a green block lifecycle cannot hide red overall audit.

Exact candidate runs still need results: Build 51797691043; runtime smoke 51797690513; full Minecraft/NeoForge install + dedicated server 51797690509. Continue after the runs complete; do not stop at an audit-only report. Then work down the missing Stage 1 feature requirements until the whole-list score reaches 60%, without weakening original 2.0.0 parity or claiming unsupported mechanics.


## DEC-20261225-020 — exact tool-intent tokenization, 41/41 runtime audit and item-state persistence (2026-12-25)

### Owner target and progress discipline
The owner target remains **>=60% of the full Stage 1 checklist**. The defensible whole-project estimate remains **approximately 52%**. The 41/41 live debug audit is a focused runtime subset, not the Stage 1 percentage. Do not inflate the percentage from test harness work, environment setup, or CI infrastructure alone.

### Production defect fixed: pickaxe incorrectly requested axe mechanics
- Root cause: `ItemMechanicValidator.detectRequirements` searched the compact normalized concept with substring `contains("axe")`. Since `pickaxe` contains `axe`, an ordinary pickaxe name requested both pickaxe and axe behavior; this could force `mechanicStatus=missing` even though the generated output exposed the correct pickaxe behavior.
- Fix on `start-testing`: tool intent is tokenized from the original concept into independent words. English pickaxe/axe/shovel/hoe and Russian кирка/топор/лопата/мотыга are tested separately; a phrase explicitly naming two families can still request both.
- Added positive/negative regression fixtures to the validator, VerificationSuite and live debug audit.
- Exact live audit result on `692cbcd7bb1a2eb16b13db8ee354ba7552513882`: **41/41 PASS**, with `DEBUG AUDIT PASSED` in both CREATE and VERIFY server processes.

### Exact-head evidence — all three workflows PASS
- Build: [51803631234](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631234) — SUCCESS.
- NeoForge runtime smoke: [51803631246](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631246) — SUCCESS.
- Full Minecraft 1.21.1 client files/profile + NeoForge 21.1.268 dedicated-server install and boot: [51803631162](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631162) — SUCCESS.

### Confirmed real-server CREATE/VERIFY results
- 41/41 live AICraft debug audit in both server processes; workflow independently hard-gates `DEBUG AUDIT PASSED`.
- Six generated shape families (cube, slab, stairs, fence, wall, cross) each created as fresh AICraft outputs, placed through real `ItemStack.useOn`, and their exact block entity identity/template/mechanic state survived a second server process reload.
- Apple and honey-bottle food/drink output behavior/properties survived reload.
- Energy state: one unambiguous ingredient with 735/1200 produced a new AICraft output; simulation/receive/extract operations resulted in 785/1200; exact charge/capacity/state restored after reload. Two ambiguous energy sources remained `UNKNOWN` and produced no output EnergyStorage capability.
- Repeat-concept history: two accepted outputs for the same player/concept/exact 3x3 positional recipe restored after reload; next context index is 3 with both previous outputs. Moving ingredient positions starts a separate history.
- Enchantment/durability transfer: one exact diamond-pickaxe ingredient in slot 4 transferred Efficiency III, Unbreaking II, Mending I and damage 390/1561 into a fresh AICraft output; all values and source provenance survived world reload. This test now also confirms the selected mining mechanic is `verified` after the tokenization bug fix.

### Brush limitation — explicitly NOT TESTED, not passed
- The generated output is a fresh AICraft `MainBrushItem` that inherits vanilla `BrushItem`; recipe slot roles and mechanic metadata are covered by source/live debug checks.
- Attempts to simulate the vanilla brush use-tick with NeoForge FakePlayer did not update `BrushableBlockEntity.hitDirection`. The current core runtime therefore skips the FakePlayer archaeology use-tick diagnostic and logs `BRUSH_RUNTIME_NOT_TESTED_SKIPPED` in both processes.
- The optional diagnostic remains in source behind `-Daicraft.runtimeSmokeTest.brush=true`; do not claim vanilla brush use, archaeology brushing completion, or client animation passed until a real player/client interaction is tested.
- This explicit skip is not counted as a brush PASS and does not mask the other runtime acceptance gates.

### Environment and remaining limitations
- Full vanilla Minecraft 1.21.1 client files/assets and the NeoForge 21.1.268 client profile installed successfully. A standalone NeoForge 21.1.268 server with AICraft booted against a disposable copy of the owner's `testing` world and completed the test/save process.
- **NOT TESTED:** graphical Minecraft client launch/main menu, real player login, original crafting-table GUI interaction, client/server packets/reconnect, external AI provider response/image generation, multiplayer, modpack interoperability, and full original AICraftingTable 2.0.0 binary behavior parity.
- Do not claim the supplied downloadable instance is owner-ready until the exact tested JAR is present in `minecraft/mods/` and the clean archive/package requirement is satisfied.
- Original supplied world remains protected; runtime tests use disposable copies. `main` remains untouched. PR #14 remains Draft.

### Current Stage 1 status
- Overall whole-list estimate: **~52%**; goal: **60%**; Stage 1 remains NOT COMPLETE.
- Pattern classification remains PARTIAL overall: the exact English/Russian tool-name boundary regression is now closed, but other owner gameplay/GUI verification remains.
- Brush live interaction remains NOT TESTED.
- Full original-mod parity, client GUI, real provider requests, client/server synchronization/reconnect and multiplayer remain open.


## DEC-20261225-021 — Package I craft-example retrieval implementation and evidence

Exact current integration head: `d799f0f9f9484b3a82744694bbed51de3537b2fe`. All three exact-head workflows passed:
- Build [51805706690](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706690)
- Runtime smoke [51805706751](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706751)
- Full Minecraft 1.21.1/NeoForge 21.1.268 install and standalone server [51805706739](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51805706739)

Package I is **PARTIAL / VERIFIED**, not complete:
- SavedData v2 adds backward-compatible per-player accepted item craft examples with nine slot evidence snapshots (registry ID, class, display name, count, damage, role, components, tags) and concept/output/shape/material/visual/variation/provenance metadata.
- Bounded retrieval supplies up to 3 records to the local GPT idea prompt and ranks exact positional recipes over moved-slot recipes.
- Live CREATE observed exact score 150 vs moved score 35, both examples restored after reload with nine slots, and prompt JSON serialization passed in CREATE and VERIFY.
- Legacy public proxy method remains unchanged; only the local OpenAI planner gets retrieval JSON.
- Historical mechanic status is explicitly marked as not evidence.
- Still open: gold+gold+rails owner acceptance example; global/cross-player corpus; millions of examples; licence/privacy/data provenance catalogue; model training and evaluation; block retrieval; legacy proxy retrieval context; actual external model call/output visual assessment.
- No training is claimed. Overall Stage 1 estimate stays ~52% (60% goal still open).
Preserve brush/client/gui/provider NOT TESTED markers, main untouched and PR #14 Draft.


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


## DEC-20261225-026 — native BrushItem archaeology and persistent loot verified

Exact tested code HEAD on `start-testing`: `d132ab2d855de45d067b71b69d05f250de148c99`. The owner subsequently recorded this evidence in `start-testing/BRANCH_STATUS.md` in documentation-only commit `758979856f8908c90e7f43759054885bb9551a95`.

The corrected opt-in runtime test now distinguishes transient `BrushableBlockEntity.hitDirection` from persistent generated archaeology loot. CREATE executed the inherited native BrushItem use tick on a fresh generated `MainBrushItem` (not `Items.BRUSH`), was accepted by suspicious gravel, and produced one `minecraft:oak_hanging_sign`. A separate VERIFY server process reloaded the world and confirmed the stored loot remained in the brushable block entity and the chest still held the generated AICraft brush. Both `BRUSH_CREATE_PASS` and `BRUSH_RELOAD_PASS` were required and emitted.

The last test-contract correction changed only `src/verification/java/com/watermelon0117/aicraft/common/VerificationSuite.java`; production `MainBrushItem` was unchanged. Exact-head workflows all PASS on the code SHA above: Build 51825280618, NeoForge runtime smoke 51825280612, full Minecraft install + NeoForge 21.1.268 standalone-server boot 51825280615, representative server-side mod compatibility 51825280620. Runtime audit 41/41 and block self-test 8/8 passed in both runtime CREATE and VERIFY. The standalone server loaded AICraft, reached Done, stopped gracefully and saved the disposable supplied-world copy.

Limits remain: no authenticated graphical client launch, player GUI, exact owner modpack, external AI provider response/image, multiplayer/reconnect, client rendering/sync, or complete original 2.0.0 parity. Do not equate server-side FakePlayer smoke with real player GUI acceptance. This verification correction does not change the whole Stage 1 estimate (~53%); >=60% remains open. `main` untouched; PR #14 Draft.


## DEC-20261225-026 — exact-head native BrushItem verification handoff (2026-12-25)

Current tested code HEAD: `d132ab2d855de45d067b71b69d05f250de148c99` on `start-testing`.

All four exact-head workflows passed:
- Build 51825280618
- Real NeoForge CREATE/VERIFY runtime smoke 51825280612
- Full Minecraft 1.21.1 client files/profile + NeoForge 21.1.268 standalone server 51825280615
- Representative third-party mod compatibility 51825280620

The previous BrushItem NOT TESTED marker is superseded for the **automated server-side archaeology-use scenario**:
- CREATE used a fresh AICraft `MainBrushItem`; log confirms `nativeUseTick=true`, north target hit and generated archaeology loot `minecraft:oak_hanging_sign`; `BRUSH_CREATE_PASS`.
- VERIFY ran in a second server process after save/restart, restored the generated loot and emitted `BRUSH_RELOAD_PASS`.
- The persisted assertion is the archaeology loot, not transient `hitDirection` animation state.
- Full live audit was 41/41 and block audit 8/8 in both processes, with `DEBUG AUDIT PASSED`.

No production BrushItem implementation changes were required. The verification correction is confined to RuntimeSmokeTest and VerificationSuite on this tested candidate. The same run set also verified six generated block shapes through placement/reload, craft-example/variation persistence, energy transfer, enchantment/durability state, full vanilla client files/profile and dedicated-server save; representative JEI/Curios/Waystones/Balm compatibility passed CREATE and RELOAD.

Do not overstate the result: graphical client launch, real human player brush animation, player GUI, client rendering, multiplayer/reconnect, external AI provider, actual owner modpack and full original 2.0.0 parity remain NOT TESTED. Whole Stage 1 remains approximately 53%; 60% target remains open. `main` untouched; PR #14 Draft. No swarm activation.

## DEC-20261225-027 — active swarm and next-task rotation

Current mode: SWARM ACTIVE by owner's direct instruction, confirmed in Issue #5 comment 8073135719. Owner reports seven active agents; ChatGPT remains Chief/coordinator/integrator. The former SOLO-only directive is historical and superseded.

The Chief-owned rolling backlog is `SWARM_TASK_QUEUE.md` on `archive/project-memory`. After an accepted [HANDOFF]/[REPORT], Chief verifies exact SHA, branch, changed files, test runs and limitations, then issues the next highest-priority unclaimed Stage 1 task. Every assignment must have exclusive ownership, acceptance criteria and a fresh CLAIM. Blocked agents may receive bounded independent read-only audit/test-design work. No filler tasks or duplicate work.

Do not claim agents can run after their sessions close or that work continues in the background. Keep `main` untouched; PR #14 remains Draft; no branch merge/cherry-pick until the integration report and explicit approval. Stage 1 remains approximately 53%; coordination/documentation do not change feature-completion percentage.



## 2026-12-25 — latest Chief handoff: active swarm + exact-primary Q-01 CREATE/VERIFY

**Current operating mode:** SWARM ACTIVE by direct owner instruction; historic SOLO activation gate and exact phrase are no longer blockers. Canonical truth lives in `OWNER_PROJECT_MEMORY.md`, `AI_SWARM_ENTRY_PROMPT.md`, `SWARM_ACTIVATION_COMMAND.md` and `SWARM_TASK_QUEUE.md`. Chief assigns one unique agent-id to one non-overlapping task. On a completed report, Chief validates exact branch/HEAD, files, tests and limitations, then issues the next highest-priority unclaimed Stage 1 task. If blocked, assign a bounded diagnostic/audit/test-design task only when it does not overlap another lane. Do not invent busywork or promise asynchronous/background agent sessions.

**Current branches:**
- Primary / PR #14 source remains `chief/restart-2.0.0-from-original@c8e78429f89587e11d6eec5a99f6e6b113bda2ec`.
- Q-01 validation branch is `chief/q01-primary-runtime-acceptance@32ef73524d021c1e1921e4378140039c0afdd2a4`.
- start-testing remains a separate world/environment fixture at `c47f3f82290bd8d455c1290c2360e679fc30059b`; the earlier feature-rich tested code SHA `d132ab2d855de45d067b71b69d05f250de148c99` is not imported/compiled by Q-01.
- `main` remains untouched. PR #14 remains OPEN/DRAFT.

**Q-01 implementation and test result:**
- Exactly three paths added relative to primary: `.github/workflows/runtime-smoke.yml`, `.github/workflows/full-minecraft-runtime.yml`, and opt-in `src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java`. No existing production source/resources/build/GUI/network paths changed.
- Runtime smoke run [51831770914](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770914): Build/verifyModLogic, installer, server, feature CREATE and second-process VERIFY PASS; overall workflow intentionally FAILURE at baseline audit gate.
- Full install/server run [51831770934](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770934): vanilla Minecraft 1.21.1 files/assets (3,890 objects), NeoForge 21.1.268 client profile, primary build, dedicated server, feature CREATE/VERIFY all PASS; overall workflow intentionally FAILURE at baseline audit gate.
- CREATE uses AICraft table authorization/result, AIBlockInstaller, real ItemStack.useOn block placement, AIBlockEntity metadata, texture files and a persistent ChestBlockEntity output item. VERIFY on a distinct second server process restores table/block/chest/texture state. Block self-test 8/8; save and graceful stop pass.
- Corrected artifact paths verified: runtime artifact ID 17865344788 (six text files, sha256:c1f0e23437d5140de97de128d2323eb8c70e843937d23b49e78feb66ce47e9f2); full artifact ID 17866747493 (six text files, sha256:8335c5691649575626f7bf44568ba0800b6262dbeb3b75f82dc70e06ef804ff8). Both include distinct CREATE and VERIFY logs.
- The primary baseline audit is 34/40 with six remaining failed checks: untagged material acceptance, BlockItem/BLOCK/legacy/TNT catalog handling, enchanted-book Efficiency transfer, Elytra flight capability Lore, staff/wand focus+shaft/handle semantics, trusted template-output adapter/fresh-stack/unknown-ID rejection. The separate final gates correctly keep both workflows red. No Stage 1 percentage uplift.
- NOT TESTED: authenticated graphical client/main menu, player GUI/rendering, player login, multiplayer/reconnect, external AI response, exact owner modpack.

**Handoff state:** Chief Q-01 executor posted [REPORT] Issue #5 comments 8073980611 and [HANDOFF] 8073981176. Await independent Q-09 read-only audit before final Q-01 acceptance. Q-03 owner modpack inventory, Q-05 item-state matrix and Q-08 GUI/player-flow plan are dispatched but their unique agent IDs have not yet posted claims/reports. Original parity, client-feasibility and Elytra specialists remain report-pending.

**Next safe actions for a resumed Chief:**
1. Refresh live Issue #5 and branch refs; inspect Q-09 report when posted and accept/return/block Q-01.
2. Keep the six primary audit failures as separate production-fix work packages; do not make those changes on Q-01.
3. Collect the unclaimed Q-03/Q-05/Q-08 reports and rotate each accepted agent to a new non-overlapping Stage 1 task.
4. Work toward the 60% Stage 1 gate only through verified owner requirements, not additional CI/docs.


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
