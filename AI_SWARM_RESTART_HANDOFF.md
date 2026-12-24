# AI Swarm Restart Handoff — Original AICraftingTable 2.0.0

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

1. Preserve the original AI Crafting Table workflow, UI, idea generation, recipe book/ghost recipes, persistence, texture pipeline, networking, data, and generated block features. Do not replace the mod with a different crafting system.
2. **Generate a new custom item or block. Never use a pre-existing vanilla/mod item or block as the crafting output.** A registered Item/Block is only a behavior/class template and evidence source. The output must have its own AICraft ID, name, stack, data, and registered generated implementation. Do not copy the template's registry ID as the output.
3. The only item-design phase in scope is **Phase 1: base functionality design during crafting**. Understand the user's intended result from the nine grid positions, ingredient identities, arrangement, tags, classes, components, state, and surrounding recipe context. Return an explicit design plan and select a compatible template/adapter. Do not start a later progression/upgrade stage.
4. Discover templates dynamically from all loaded vanilla and mod ITEM/BLOCK registrations, including Java class, superclass/interfaces, namespace, ItemStack/BlockState, components, actions, attributes, capabilities, and real hooks. Do not rely on names, icons, or images as proof. Separate discovery from safe construction: a class is selectable only when a trusted AICraft adapter can create a **new** output with the required mechanics.
5. The same candidate must satisfy every required mechanic (AND). Never combine proof from separate items. Distinguish VERIFIED, MISSING, and UNKNOWN. RED means the required functionality cannot be supplied and the idea would be a placeholder/non-functional result. GREEN is allowed only when the chosen trusted template/adapter provides the required base behavior. Never call UNKNOWN green.
6. Classify recipe silhouettes conservatively. Determine whether the player is actually crafting a pickaxe, axe-for-harvesting, shovel, hoe, armor piece, brush, block, or another category from exact slot positions, handle slots, ingredient roles, material identity/tags, and modded classes. Do not classify every arrangement as a tool. Never design combat weapons or combat-use functionality.
7. Make the displayed name describe the requested result. Keep display name separate from a stable machine ID. Do not silently rename an Oak/Turquoise/etc. board, book, tool, or block to a generic type.
8. Preserve input data when compatible with the new implementation: enchantments (only compatible enchantments), durability, charge/energy, capacity, attributes, CustomData/NBT, data components, fluid/container state, and other modded state. Read state from the actual input ItemStack/capability. UNKNOWN is not zero. Do not copy incompatible components onto an unrelated class.
9. Repeating the same ingredient arrangement may offer distinct ideas/variations; store the exact recipe snapshot, positions, state, selected design, template/adapter, and variation so it can be audited and reproduced.
10. Generated inventory textures should normally be native Minecraft 16x16 pixel art, with transparent pixels and a restrained palette; no oversized foreign-looking art or post-hoc shrinking that makes the object tiny.
11. Provide comprehensive permission-gated debug commands for grid/recipe, registry/templates, mechanics/evidence, a held stack's components/state/charge, selected candidate, generated ID, texture pipeline, persistence/network, and self-tests.
12. The requested "millions of crafts" must be treated honestly. Do not claim a model has been trained on millions of examples unless a real dataset, training job, and resulting model are present and validated. Build a repeatable, extensible crafting-pattern dataset/generation/evaluation pipeline and measure its coverage; label synthetic examples as synthetic.
13. Nulls, missing registries, inaccessible capabilities, malformed AI responses, invalid images, and stale menu/recipe state must fail safely and explain the cause. The server validates every chosen implementation.

## Required architecture boundaries

- **Context and intent:** nine-slot row-major snapshot, stable slot identity/order, item/block identity, quantities, tags, class hierarchy, recipe/shape/material role, and stack-specific state.
- **Template catalogue:** immutable registry snapshot indexed after all mod registrations; all loaded mods, bounded prompt retrieval, no full-registry scan in render/tooltip hot paths.
- **Mechanic evidence:** per-mechanic VERIFIED/MISSING/UNKNOWN with provenance; stack-specific capability data is separate from class-level facts.
- **Construction adapters:** trusted, namespaced, versioned factories that create a new AICraft output. They may wrap supported vanilla/modded mechanics; no GPT-generated Java, arbitrary class loading, or reusing the template ItemStack as output.
- **Design plan:** requested output name/type, matched recipe context, template/adapter ID, required mechanics, evidence, output data-transfer plan, texture brief, and reason for any red status.
- **Generation/persistence:** stable AICraft identity, custom name, 16x16 texture key, source recipe + slot positions + ingredient state snapshot + variant index + selected template/adapter + verification report.
- **Validation/UI:** server-authoritative result validation; red/green labels and explicit tooltips; do not produce a supposedly working item if required mechanics are absent/unknown.

## Required implementation order

A. Read and verify the exact JAR from the GitHub repository; record its SHA-256 and manifest. Extract complete class/assets/data inventories. Keep the original file unchanged.
B. Build a binary parity matrix: every original class/resource -> current or restored source equivalent -> behavior evidence -> test -> PASS/FAIL/NOT VERIFIED.
C. Restore missing original functionality/resources before adding new behavior. Use previous PR branches and upstream source only as read-only references; do not assume they are correct or complete.
D. Establish a green CI baseline from the clean branch and runtime/GameTest plan.
E. Implement Phase-1 item design as small testable slices: context/shape recognition; registry discovery; mechanics evidence; trusted adapters; new-item construction; state transfer; names/variants; 16x16 textures; diagnostics.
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
