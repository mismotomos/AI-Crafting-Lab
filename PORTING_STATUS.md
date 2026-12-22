# AI Crafting Lab — Porting Status

Updated: 2026-12-22  
Target: Minecraft 1.21.1 · NeoForge >= 21.1.244 · Java 21 · mod version 2.0.0  
Integration branch: `chief/generated-blocks-neoforge`  
Integration PR: https://github.com/mismotomos/AI-Crafting-Lab/pull/11  
Status snapshot HEAD before this documentation update: `b62265e0487c0cbf21fe081d5941ae2f71b1c121`

## Completion estimate

**About 63% of the full release acceptance checklist is implemented.** This is an engineering estimate, not a test pass percentage. A green build alone does not close the release gate.

## Implemented on the integration branch

- ItemStack snapshots include registry ID/class context, components/custom data, damage/durability, enchantments, active/default attributes and EnergyStorage state (stored/capacity/canReceive/canExtract, including UNKNOWN).
- Mechanics are checked from runtime evidence, not from images or display names. Combined requirements are evaluated against one candidate implementation. UNKNOWN is not accepted as VERIFIED.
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

The in-game `/aicraft debug selftest` suite covers recipe shapes, arbitrary Item identity matching, mechanic statuses, item attributes, stack snapshots, book/enchantment handling, red names/Lore, pixelization and exact candidate-ID packet serialization. `/aicraft debug audit` combines item, block and packaged-resource diagnostics.

## Incomplete / not yet release-verified

1. **Full original-JAR parity is not complete.** The authentic reference archive is present and checked, but every original class and data/resource behavior still needs a mapped comparison with an explicit replacement/equivalent or a documented intentional retirement. The original archive inventory is 299 entries, including 183 classes, 63 asset entries and 28 data entries.
2. **CORE-02 descriptor handoff is still incomplete.** The current cached registry catalogue gathers registered Item/Block metadata, but the dedicated immutable descriptor schema/API, fake-mod fixtures and independent performance report have not been accepted from the CORE-02 agent. Generic capabilities and arbitrary custom hooks cannot be assumed discoverable without a trusted adapter.
3. The actual special turquoise book registry ID/component from the user's modpack is unknown. The exact-ID registration command is available, but this cannot be marked verified until the real item is inspected in the target modpack.
4. The restored front texture/model mapping and the remaining asset files still need byte-for-byte comparison against the original archive; presence is not proof of exact visual parity.
5. No actual NeoForge client launch, dedicated-server launch, placement/rendering, loot/drop, save/reload/restart, reconnect, texture-sync or full modpack session has been recorded. The shaped-block client/server integration and restored options texture have only source-level and CI validation so far.
6. EnergyStorage copy behavior, enchanted-book transfer, network candidate enforcement and old-world data migration have source-level checks/debug paths, but their end-to-end behavior in a real modpack has not yet been run.
7. CI success on SHA `422e457096a4acf5f30775aab6eb81da0c68f97a` confirmed the restored options GUI, shaped-block integration and PNG header guard compiled and produced an artifact (push run `51128978280`; PR run `51128985597`). Later SpritePipeline and class-matrix changes are newer; their exact latest SHA requires its own CI result.

## Release gate

Do not merge this PR into `main` or publish a release JAR until:
- CI build and verification suite pass on the final exact SHA;
- class/resource/data parity matrix is complete;
- CORE-02 and PROMPT-01 handoffs have been reviewed and integrated;
- actual turquoise-book ID is verified in the target modpack;
- client + dedicated server tests cover block placement/rendering, ItemStack mechanics, save/reload/reconnect and packet synchronization;
- all debug checks pass and remaining NOT TESTED items are explicitly closed or accepted by the project owner.

`main` remains unchanged by this integration branch.
