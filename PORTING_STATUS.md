# AI Crafting Lab — Porting Status

Updated: 2026-12-23  
Target: Minecraft 1.21.1 · NeoForge >= 21.1.244 · Java 21 · mod version 2.0.0  
Integration branch: `chief/generated-blocks-neoforge`  
Integration PR: https://github.com/mismotomos/AI-Crafting-Lab/pull/11  
Status snapshot HEAD before this documentation update: `14c3f224e2f7bd5ce995f5178ed640f9d9a6e4ff`

## Current feature-branch snapshot — 2026-12-23

- Active feature branch: `feat/offline-ai-mod-compat-book`; draft PR: [#13](https://github.com/mismotomos/AI-Crafting-Lab/pull/13).
- The bundled offline provider remains pretrained Qwen3-4B Q4_K_M running locally via llama.cpp; optional OpenAI/custom-compatible providers remain. Qwen3 is text-only; sprites are created by the local pixel-art renderer.
- The complete live registry catalogue indexes all loaded mod ITEM/BLOCK entries. The prompt receives a bounded relevance-ranked subset; server-side exact resolution still uses the complete registry.
- **New output architecture:** existing vanilla/mod Items are behavior templates only. The model must select an exact `implementation_type=template` registry ID. The server creates a new AICraft meta item, persists `templateId`, and delegates supported source-class hooks. Direct existing `implementation_type=item` output is rejected. New blocks use only `aicraft:ai_block`; existing blocks are reference/property templates.
- Added persistent generated-item EnergyStorage state; output stacks retain copied compatible attributes/components, durability/stack limits and enchantments where supported. Book modifiers retain the selected target template and original texture workflow.
- Added new AICraft equipment bases for helmet/chestplate/leggings/boots with native equipment slots, plus generated brush delegation. Recipe-shape-aware names normalize supported tool/armor categories and mixed-material pickaxe labels.
- Added `/aicraft debug templates [query]` and `/aicraft debug templateheld [concept]`; prior descriptor, stack, self-test and local-AI diagnostics remain.
- The full design brief and hard invariants for future agents are in [AI_HANDOFF.md](AI_HANDOFF.md). `AGENTS.md` now requires reading/updating it for every meaningful generation change.
- **Build 689 on exact code head `1fab098d71c614028182650f7a83ff8960bc7c30` passed**: `compileJava`, `compileVerificationJava`, `verifyModLogic`, `check`, and `build`; log reports `All focused regression checks passed`. Downloaded JAR SHA-256: `9b09a741056230a7fc221ef5ec76b9eb5888c40c45809f5f3ca9a3ab9cd87eae`. Archive integrity and presence of new template runtime, energy storage, equipment base, name resolver and armor model/localization resources were inspected. The runtime `/aicraft debug selftest` additions are compiled into the JAR but have not yet been executed in a live game.
- Actual Minecraft client/server startup, real Qwen inference, third-party mod template actions, energy roundtrip, book modifier flow, texture sync/save/reload and full target-modpack compatibility remain unverified. A successful CI build is not a runtime test.

## Completion estimate

**About 68% of the full release acceptance checklist is implemented.** This is an engineering estimate, not a test pass percentage. A green build alone does not close the release gate.

## Implemented on the integration branch

- ItemStack snapshots include registry ID/class context, components/custom data, damage/durability, enchantments, active/default attributes and EnergyStorage state (stored/capacity/canReceive/canExtract, including UNKNOWN).
- Mechanics are checked from runtime evidence, not from images or display names. Combined requirements are evaluated against one candidate implementation. UNKNOWN is not accepted as VERIFIED.
- CORE-02 now has immutable `ImplementationDescriptor` and `MechanicEvidenceDescriptor` records for registered ITEM and BLOCK entries: exact namespaced registry ID, mod owner, class/interface hierarchy, static properties, and per-mechanic evidence source/scope/state.
- `RuntimeImplementationCatalog.refresh()` builds an immutable snapshot after mod registration; lookups reuse the cached index and expose a generation counter. Candidate retrieval is bounded. Full registry scans are not performed in render/tooltip hot paths.
- `assessItem(fullRegistryId, concept, actualRecipeStack)` validates the exact stack identity and reads stack-bound mechanics on that supplied ingredient. Default-stack probes cannot confirm stored/fully charged energy; charge evidence remains UNKNOWN until the real recipe ItemStack is inspected.
- Each mechanic evidence record is tied to one exact candidate registry ID. The AND aggregator rejects mixed candidate IDs and any non-VERIFIED evidence. Block assessment similarly rejects a BlockState belonging to another Block implementation.
- Trusted compiled mod adapters are now available via `TrustedItemMechanicAdapter` and `TrustedBlockMechanicAdapter`. They inspect the actual supplied ItemStack/BlockState, report typed VERIFIED/MISSING/UNKNOWN evidence and provenance, and never load GPT-generated Java. Adapter failures/null evidence remain UNKNOWN. No actual third-party adapter has yet been supplied or runtime-tested.
- Required mechanics make unsupported ideas/results red; result Lore explains verified/missing/unknown status. Decorative wings do not satisfy flight.
- Recipe matching uses real ItemStack identities. The mixed pickaxe pattern supports three distinct top-row item identities and handle-like items in slots 4 and 7; untagged material-like items are not restricted to a fixed material-name whitelist.
- Idea DTOs carry candidate implementation registry IDs. The candidate ID is displayed in the tooltip, survives the idea packet, is checked against server-side pending ideas, and is required by the item-generation response when a mechanic candidate is present.
- Book modifier handling preserves the exact target implementation. Idea checks for a book modifier inspect the exact target stack. Normal enchanted books transfer compatible stored enchantments while retaining existing compatible enchantments.
- The special-book marker is exact-ID/tag/config based; no marker is inferred from turquoise colour or display name. Debug commands can register and inspect the actual item ID.
- Item sprite processing now has an explicit restored `SpritePipeline` stage with recorded normal/fallback/unreadable routes. It prefers a recovered grid + exact legacy round-trip; when the model image has no recoverable grid or exact legacy encoding, it still outputs a bounded 16–32px sprite for the current direct renderer. The debug selftest exercises normal and unreadable routes.
- Item sprite processing uses a pixel-art/pixelizer pipeline targeted at 16–32 px, and the original sprite is reused for book-state variants rather than regenerated.
- Added `docs/CLASS_PARITY.md`: all 183 original class entries are mapped at source-path level (157 direct, 24 relocated package files, 2 packet equivalences). This is not a behavior/runtime pass.
- Exact reference-JAR resource path comparison reports 47/47 original asset files and 17/17 original data files present in `src/main/resources`; byte parity and runtime load still require separate verification.
- Generated block classes/variants, block entity persistence, model/atlas pipeline, bounded block texture packets and block debug/self-test commands are present in this port.
- The original full-block-to-slab/stairs/wall/fence path is reconnected: the client reads the selected model's top/underside/side faces, sends bounded PNG payloads, and the server independently validates the actual crafting grid before installing the copied-shape block and learned recipe. Unreadable model faces fall back to normal AI generation.
- `/aicraft debug blockselftest` now includes regression fixtures for all original shaped layouts, sanitized IDs and Russian shape names.
- The original three-choice options GUI sheet, shared background, hover/focus states and sizing are restored; mechanic red/green labels and evidence tooltips remain layered on top.
- The upstream `ai_pool.png` and `options_3_buttons.png` assets have been restored with source provenance recorded in `docs/RESOURCE_PARITY.md`. These are source-lineage restorations, not yet byte-for-byte comparisons against the 2.0.0 reference JAR.
- The dynamic food particle remains registered as a special ItemStack-rendered particle; its upstream `dyn_food.json` is intentionally an empty object, not a missing sprite-sheet definition. The real runtime render path remains NOT TESTED.
- Restored `/aicraft generateItem` and `/aicraft generateBlock`, a shared generated-result installer, stable generated-item ordering, the original OpenAI-config spelling migration and `RecipeManager.updateItem` for regenerated outputs.
- The original repair recipe serializer, recipe class and data JSON have been restored. Durability math is covered by a dependency-free regression check.
- Old 1.20.1 ItemStack NBT is passed through Minecraft's data fixer before 1.21.1 ItemStackHandler deserialization.
- The exact original reference JAR is included at `reference/AICraftingTable-1.21.1-2.0.0 (1).jar` from the existing repository Git blob. The verification task checks its declared SHA-256, byte length and ZIP entry/class/asset/data counts.

## Automated checks added

The `verification` Gradle source set is wired into `check`. It covers:
- repair durability formula and invalid input handling;
- detection of legacy ItemStack NBT and non-rewriting of modern handler data;
- reference JAR checksum, size and archive inventory.

The in-game `/aicraft debug selftest` suite covers recipe shapes, arbitrary Item identity matching, mechanic statuses, item attributes, stack snapshots, book/enchantment handling, red names/Lore, pixelization and exact candidate-ID packet serialization.
Additional diagnostics include `/aicraft debug descriptors`, `catalogrefresh`, `stackmechanic <concept>`, exact implementation evidence output, cache-generation checks, namespace collision fixtures, same-candidate AND vs split-candidate rejection, stack-bound charge tests, trusted-adapter dispatch/scope checks, BlockState identity rejection, shaped-block layout tests and oversized PNG header rejection. `/aicraft debug audit` combines item, block and packaged-resource diagnostics.

## Incomplete / not yet release-verified

1. **Full original-JAR parity is not complete.** The authentic reference archive is present and checked, but every original class and data/resource behavior still needs a mapped comparison with an explicit replacement/equivalent or a documented intentional retirement. The original archive inventory is 299 entries, including 183 classes, 63 asset entries and 28 data entries.
2. CORE-02 descriptor schema/API and trusted adapter extension points are implemented on PR #11 and documented in `docs/MECHANIC_DESCRIPTOR_API.md`. The separate `qwen/core-02-runtime-mechanic-descriptors` branch has not been independently reconciled; PR #13 adds the bundled Qwen3 inference runtime. Independent review, real mod fixtures, large-modpack performance measurements, and at least one third-party adapter test remain outstanding. Generic private mechanics still require a trusted adapter.
3. No measured performance numbers from a large modpack have been recorded. The index is cached and bounded, but actual scan/build cost and memory footprint remain NOT TESTED at scale.
4. The actual special turquoise book registry ID/component from the user's modpack is unknown. The exact-ID registration command is available, but this cannot be marked verified until the real item is inspected in the target modpack.
5. The restored upstream `ai_pool.png` and `options_3_buttons.png` still need byte-for-byte comparison against the original archive; presence is not proof of exact visual parity. The front texture/model mapping also needs visual verification.
6. No actual NeoForge client launch, dedicated-server launch, placement/rendering, loot/drop, save/reload/restart, reconnect, texture-sync or full modpack session has been recorded. The shaped-block client/server integration and restored options texture have only source-level and CI validation so far.
7. EnergyStorage copy behavior, enchanted-book transfer, network candidate enforcement and old-world data migration have source-level checks/debug paths, but their end-to-end behavior in a real modpack has not yet been run.
8. CI success on exact SHA `14c3f224e2f7bd5ce995f5178ed640f9d9a6e4ff` confirms the descriptor/adapters integration, debug fixtures, block-state candidate guard and all prior code compiled and produced an artifact. Push run `51136356173` and PR run `51136364202` both completed SUCCESS. Push artifact ID `17580021658` (611,493 bytes; SHA-256 `a9209fd816b7f789f59d30dc0b164b38d8988d325c58f7597eb2d50e720a88d5`). These are build/check results only, not a Minecraft runtime test.
9. PR #11 still targets base SHA `251564db764814618de84bc49e7598df5b7c8c60`, which is behind current main SHA `2db91bafe7239754dcd9d28775f92d4346663398`. Base reconciliation and final integrated build are required before merge.

## Release gate

Do not merge this PR into `main` or publish a release JAR until:
- CI build and verification suite pass on the final exact SHA;
- source-level class/resource mapping is reviewed, all mapped equivalences are verified in code, and remaining byte/runtime parity differences are closed;
- CORE-02 API is independently reviewed; PROMPT-01 prompt branch is rebased/reconciled and integrated on the final base;
- actual turquoise-book ID is verified in the target modpack;
- client + dedicated server tests cover block placement/rendering, ItemStack mechanics, save/reload/reconnect and packet synchronization;
- all debug checks pass and remaining NOT TESTED items are explicitly closed or accepted by the project owner.

`main` remains unchanged by this integration branch.

## Additional work on `feat/offline-ai-mod-compat-book`

The feature branch is no longer a rule-based-only planner. Its current implementation includes:

- A selectable `BUILTIN`, `OPENAI` or `CUSTOM_OPENAI_COMPATIBLE` provider. `BUILTIN` uses the bundled pretrained Qwen3-4B GGUF model via a local llama.cpp server; it does not require an API key or internet access for inference.
- A separate Windows x64 package containing the mod JAR, Qwen3 model, llama.cpp CPU/CUDA runtimes, licenses and first-start instructions. CUDA is attempted first, with CPU fallback.
- Qwen3-generated crafting ideas and structured item/block implementation plans. The server independently resolves exact registry IDs and validates requested mechanics; neural output is not mechanic proof.
- A local pixel-art renderer for item/block sprites. Qwen3-4B is text-only; it does not generate the sprites.
- The complete server-side index includes every registered item/block from all loaded mods. Each model prompt receives a bounded relevance-ranked subset (currently up to 32 item templates and 6 block templates) to fit the local model context; this is prompt-context management, not an item-generation allowlist or quota.
- Generic NeoForge ItemHandler and FluidHandler inspection, trusted compiled ServiceLoader adapters, the special-book modifier flow, bounded preference learning, and `/aicraft debug localai`.

**Important limits:** the bundled model is a pretrained general-purpose model, not fine-tuned on this mod. The first packaged runtime targets Windows x64. A successful CI build/package does not establish live in-game inference or modpack compatibility. Private or undocumented mechanics still require a trusted adapter; no actual third-party adapter or target-modpack session has yet been verified.


## New-item template architecture — 2026-12-23

The product invariant is that the crafting result is a **new AICraft item/block**, not a pre-existing source item. Existing registered entries provide implementation templates only. This includes vanilla and all loaded third-party mods; no mod-name whitelist should be required. The exact template ID and Java class are stored separately from the generated AICraft output registry identity.

Current implementation pieces:
- `GeneratedItemClassRegistry.resolve`: resolves template IDs, instantiates AICraft meta bases, rejects direct source item output; only `aicraft:ai_block` is permitted for a newly generated block.
- `TemplateItemRuntime`: generic delegation for supported Item methods such as use/useOn, tool actions, mining, attributes, consumption timing, inventory tick, flight and equipment hooks. Some private APIs or methods that insist on source ItemStack identity still require trusted adapters/specific bridges.
- `GeneratedItemEnergyStorage`: persistent generated-stack EnergyStorage state.
- `MainEquipmentItem` and four slot-specific AICraft item registrations: generated armor can remain AICraft-owned while exposing the correct native equipment slot.
- `RecipeNameResolver`: recipe-shape-authoritative item naming.
- `AI_HANDOFF.md`: full requirements, explicit limitations and release gate.

Important unresolved validation:
1. Generic delegation is not guaranteed for arbitrary third-party methods that check `stack.is(sourceItem)`, rely on a private capability provider, or route behavior through mod events. Add a trusted adapter or template bridge; otherwise status stays UNKNOWN/MISSING.
2. Energy state and serialized components are preserved at source level, but fluid/item-handler capability transfer must be separately implemented/tested before claiming full capability cloning.
3. No live Minecraft client/server session or actual target-modpack test has been recorded. Validate real template classes, tool actions, armor equipment, brushing/staff interaction, red/green names, books, save/reload and texture sync.
4. Qwen is not fine-tuned on a million crafting examples. The bounded adaptive memory stores successful template preferences only; it does not train neural weights.
5. Allow abstract Minecraft item categories; do not add real-world weapon/explosive construction or operational guidance.

## Corrective item-generation work — Build 746

- Latest code revision (Build 746): e326b842ea8142456e03c7e53623c02dfab7275f.
- CI passed compileJava, compileVerificationJava, verifyModLogic, check and build; the log contains All focused regression checks passed.
- Packaged aicraft-2.0.0.jar: 758,203 bytes; SHA-256 6634b773099b077a3a3ca0a2dd5ec651e34ac74e3954b83ead1a7a014656b202.
- Construction intent is routed before item-template selection. BlockItem entries are excluded from ordinary item candidates, and placeable results go through the AICraft AIBlockInstaller path.
- New building 3x3 patterns: door, trapdoor, fence, fence gate, chest, slab, stairs, sign, ladder and generic block. Patterns are grounded in actual ItemStacks and namespaced IDs; exact mod/vanilla recipes are separately surfaced from the active world's RecipeManager.
- CraftingKnowledgeBase supplies up to 8 matching recipe examples (4,000 character cap) to idea, item and block prompts. This is runtime retrieval, not neural-network fine-tuning.
- MinecraftPixelItemArt creates category-specific 16x16 pixel art with material-derived palettes and 24/32 scaling options. External image generation still uses the separate visual provider; built-in Qwen remains text-only.
- Dynamic texture packets are applied on the client work queue and each new generated item records its own textureId.
- New debug command: /aicraft debug craftknowledge. Self-tests cover construction silhouettes, rejection of BlockItem as item template and local pixel-art silhouettes.
- Door/trapdoor/gate open-close state is not implemented in the generic block adapter and stays MISSING/red. The current stake/post route uses a generic cube base; dedicated post geometry remains outstanding.
- Generic use/useOn is no longer treated as proof of archaeology brush or staff semantics. Vanilla BrushItem behavior is verifiable; custom staff actions require a trusted adapter.
- Qwen3 is not trained on millions of recipes. No fine-tuning was performed. Live RecipeManager lookups are examples/context only.
- Not runtime-verified: no actual Minecraft client/server session has yet confirmed placement, custom textures rendering on clients, mod-specific hooks, save/reload, books, or full target modpack behavior. Keep PR #13 draft pending the user's in-game test and follow-up fixes.

## Position-aware recipe and mechanic-intent correction — 2026-12-23

The idea generator now receives an explicit row-major 3x3 occupancy mask in addition to the nine full ItemStack records. Standard tool/armor ideas are retained, but a category whose input layout does not match a supported silhouette is marked MISSING/red and cannot be reported as mechanically verified. This preserves creative AI options while exposing unsupported functionality. The reported five-log pattern 101 / 000 / 111 must not be green as a pickaxe or shovel merely because the ingredients are wood.

Generated-item mechanic validation now distinguishes the player's requested functionality from incidental model prose. A wooden shovel requires shovel mining, not an unrelated battery/energy subsystem. Power mechanics are kept when named by the concept or grounded by a real energy-bearing ingredient. Unsupported special effects remain UNKNOWN/red instead of being marked verified by a generic use hook.

Existing mod items remain implementation templates; crafted results remain newly generated AICraft stacks. Added debug mask output and regressions for the five-log layout, the Oak Shovel energy-description false positive, red status in the idea list, and red status on the final generated AICraft stack for an unsupported tool layout.

No neural weights were trained on millions of crafting examples. RecipeManager retrieval and adaptive preference memory are not model fine-tuning; true fine-tuning remains a separate dataset/training/release task.

## Owner-requested prompt GUI, unlimited generation, and agent guard — 2026-12-23

- Removed effective player idea/craft quotas: the legacy RateLimitManager facade now returns unlimited capacity; server config compatibility defaults use -1. The table still serializes one in-flight idea request per player to protect model memory, but it does not cap total generated ideas or crafts.
- Fixed click priority for the three generated idea choices: the custom OptionsComponent receives clicks before the recipe-book component. Added an optional 512-character EditBox prompt to the AICraftingTable screen.
- The prompt is carried by both network payloads: it reaches idea-name generation, then selected item/block design generation. It is a creative preference, not trusted system policy, and cannot override real ingredient positions/data or mechanic/template validation.
- BUILTIN text planning remains the bundled Qwen3 provider. Block planning no longer takes the deterministic BuiltInCraftingAI shortcut; it uses the configured neural chat planner and only draws pixel-art textures locally.
- Added /aicraft debug ai for an actual configured-provider smoke test and /aicraft debug unlimited for a quota status check.
- Removed registry-name/class/sword-action filters that excluded registered item/block templates. Every registered external non-AICraft item/block can be evaluated as an in-game behavior/property template; AICraft still creates the result identity. Game combat/defense categories are allowed only as abstract Minecraft mechanics, not real-world guidance.
- Added AGENT_PROMPT.md, AGENT_TASKS.md, scripts/agent_tasks.py, .github/CODEOWNERS and .github/workflows/agent-policy.yml. The prompt hash guard fails CI if the protected prompt is changed without an owner-approved hash update.
- Runtime verification still required: actual clicking/selecting all three options, editing the prompt and seeing it affect both model stages, running /aicraft debug ai with the bundled Qwen3 package, repeated crafts without quota messages, block/item generation, and save/reload on the target modpack. CI alone is not a live game test.
- Fine-tuning caveat: no million-recipe training run was performed. Live crafting-recipe retrieval and bounded preference memory are not fine-tuning.


### Internal item-prompt forwarding correction — 2026-12-23

A compile failure in the first CI run identified a missing `customPrompt` parameter in `GPTItemGenerator.generateInternal`. The internal signature and both call sites have been aligned; the selected player prompt now reaches the final structured item-planning payload. An exact-head rebuild is required after this fix.


## User-reported texture, BlockItem, null and recipe-category corrections — 2026-12-23

- Log diagnosis: Oak Axe/Pickaxe completed item sprite conversion, but one recovered image had a 5×5 visible region on a 16×16 canvas. Added a nearest-neighbor alpha-bound fitting stage that expands small sprites to a 12–14 px visible silhouette on a transparent 16×16 canvas before the legacy encoder/texture sync.
- Qwen's local item/block renderer now receives the actual ordered 3×3 recipe snapshot. Remote item-image requests also receive the material/state snapshot. Added a wooden board/plank icon fallback.
- Oak Board routing now goes to the generated AICraft block pipeline. BlockItem IDs are explicitly excluded from item-template candidates and the server gives a targeted validation error if the model nevertheless selects one. The correction prompt includes that exact validation error.
- Replaced the unconditional “any non-excluded stack is material” branch in RecipeShapeMatcher with a conservative set of material tags, block mining tags and registry/class identity clues. Food and wearable items can no longer become axe/pickaxe heads from shape alone.
- Added explicit tool/armor category metadata to the structured planner prompt. The selected armor template must implement Equipable for the exact expected slot; an incompatible armor template is marked MISSING/red.
- Added null handling for ItemStackArray/deep copy/name/details, recipe arguments, malformed base64/image payloads, null sprites, PNG writing and unsafe texture IDs. Invalid remote images fall back to the recipe-aware local sprite.
- Added regression code for tool-vs-food material selection, axe/helmet/chestplate/boots silhouettes, board block routing/name preservation, icon sizing and null/texture input handling. These fixtures need exact-head CI execution before being called test-passed.
- No explicit NullPointerException trace was included in the supplied excerpt. The patch protects identified null-sensitive paths, not a confirmed stack trace.
- Remaining runtime checks: install the resulting exact-head JAR, verify the item/block sprite side-by-side in inventory and JEI, craft Oak Board, rerun Oak Axe/Pickaxe, verify armor slots, and inspect server/client logs. CI alone does not establish texture appearance in the real target modpack.
