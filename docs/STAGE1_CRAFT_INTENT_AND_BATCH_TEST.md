# Stage 1 — craft intent, fresh outputs, and randomized regression command

**Owner requirements clarified:** 2026-12-28  
**Implementation branch:** chief/original-clean-room-rewrite  
**Status:** independent domain analysis started; live recipe/runtime adapter and the command are not yet integrated.

This note is an owner-requirements handoff. It preserves the intended AICraftingTable idea and is not permission to redesign the mod as a generic crafting simulator.

## Product rule: design a new object from a behavior template

A selected registry entry is a behavior template, never the final crafted stack. AICraft must create a completely new AICraft item or block with its own identity, name, data, texture, recipe snapshot, variation history, and provenance. The source template is evidence for how the new output should work. It must remain unchanged and must not be copied as the result.

The output must actually implement the requested behavior. A tooltip, requested name, texture, class name, recipe silhouette, or AI assertion alone cannot prove that behavior. If a mechanic is required but the new output does not implement it, is not inspected, or has no trusted adapter, the result must be marked red / MISSING or UNKNOWN. A decorative or inert pair of wings must not be presented as working flight gear; a turquoise book that is expected to store/apply a book operation must not be green until that operation works on the new book.

## One development stage only

Stage 1 chooses and composes the base implementation. It does not create Java, compile scripts, generate arbitrary executable code, or silently invent a mechanic. A rare requested feature can use a first-party custom AICraft implementation class only when that class and its behavior have been independently implemented and registered in the mod. AI selects among approved descriptors/adapters; it cannot upload executable behavior.

## Intent analysis must read the real nine-slot recipe

Before template discovery/ranking, capture all 9 ItemStacks with exact slot order, registry ID, count, class hierarchy/interfaces, tags, data components, attributes, durability, enchantments, and capabilities where readable. Unknown/unreadable facts remain UNKNOWN. The planner must interpret the requested output together with this evidence.

### Pattern rules

- Pickaxe: three head-material positions and two handle positions. Different valid head materials are allowed. The name/intent must agree with pickaxe; the same silhouette requested as a book is not a pickaxe.
- Shovel, axe, and hoe: each gets its own supported silhouette and semantic roles; never infer every metal/wood recipe as a tool.
- Helmet, chestplate, leggings, boots: separate armor silhouettes, each requiring the corresponding result intent and material evidence.
- Brush: bristle + core + handle; the selected template/output must provide real brush behavior.
- Staff and wand: separate focus/shaft/handle patterns and identities; neither should be mistaken for a shovel or one another.
- Blocks: use block-capable ingredient evidence and the desired block shape. Output must be a new placeable AICraft block with a registered placeable item representation.
- Anvil: recognize the anvil-shaped pattern (three upper block materials plus four metal-ingot positions), and retain semantic roles. This must permit a custom material variant such as a netherite anvil without returning an existing vanilla anvil.
- Books: distinguish ordinary books, enchanted inputs, and requested operations such as opening/sealing a turquoise book. Preserve book appearance/identity where the intended variation is a change of function, not an unrelated redesign.
- Food, Elytra, and other specialized families require their own intent checks; do not infer them from one ingredient token.

If multiple families remain equally plausible or the requested name contradicts the arrangement, return AMBIGUOUS and do not silently guess.

## Complete template discovery

The catalogue is built after all mods have registered. It must enumerate all relevant loaded ITEM and BLOCK registry entries, including relevant superclass and interface facts, rather than a short vanilla list or manually maintained mod-ID whitelist. Search results are paged until the real end of the registry. The catalogue should expose all eligible candidates and the exact reason each entry is allowed, excluded, UNKNOWN, or unsupported.

The selection is a two-level decision:
1. Intent planner determines the expected output family and semantic ingredient roles from the recipe.
2. Template ranker evaluates each registry candidate against the requested family, exact mechanic evidence, output adapter, and transferable state. One selected candidate supplies the base behavior. Never combine unrelated behavior from multiple candidates.

Ingredient roles and material similarity rank candidates but do not prove mechanics. The final adapter must create a fresh AICraft output and a trusted inspector must examine that exact output stack/block.

## Output name, status color, and transfer rules

- Generated name must express the player's requested object and match the actual selected output family. Do not call a generic empty item "turquoise book", "working wings", or "netherite anvil" unless those semantics are implemented.
- Green means the exact required behavior is VERIFIED on the freshly created output. Red means a required mechanic is MISSING or UNKNOWN/unverified. No false-positive green status.
- Transfer source facts from actual stacks, not images or display names. Preserve state when supported: battery charge and capacity, enchantments, durability/damage, stored/container contents, and other registered properties. Each transfer records source slot and registry ID, target property, status, and reason.
- Do not silently set a battery's charge to zero when its state is readable. If a transfer cannot be performed safely, record it as UNKNOWN/NOT_APPLIED and do not claim it was preserved.
- Retain the recipe snapshot, source stack/component facts, chosen template, adapter, intent, generated identity, transfer ledger, and mechanic evidence.
- Repeating the same recipe should offer controlled variations of the same requested object. Persist variation history and keep the result's underlying intent/family stable.
- Visual Architect uses 16x16 by default to fit Minecraft's pixel-art language. It may choose 24x24 or another justified size if the silhouette/detail needs it. Texture decisions use ingredients, their positions/materials, recipe identity, and learned examples; avoid a visually alien style.

## Million-craft learning claim

The product target includes learning from a large collection of crafting examples (eventually millions). Do not claim that a model was trained on a million examples until a real dataset has been gathered, normalized, licensed/permission-checked, versioned, used in a real training or retrieval build, and evaluated against held-out recipes with measured results. Until then, report registry coverage and dataset counts exactly; synthetic examples and runtime registry descriptors are not equivalent to a trained million-example corpus.

## /degcrafting <count> test contract

Example: /degcrafting 10.

- Permission-gated debug command. The argument is the number of unique random recipes to test; it must not impose a daily crafting quota.
- Discover actual crafting recipes from the live server's loaded recipe manager, including modded recipe IDs. Build candidate 3x3 inputs from their real ingredient alternatives and verify the assembled input matches the source recipe before using it.
- Select unique random recipes without modifying a player's inventory, world blocks, or recipe data. Keep random seed and recipe IDs in the report so a failure can be reproduced.
- The source recipe's assembled output is an expectation/oracle only: use it to identify intended object family/category/name and recipe behavior. Never put that vanilla/mod output into the AICraft output slot as the result.
- Run the normal Stage 1 intent → template catalogue/ranking → fresh AICraft output adapter → transfer ledger → mechanic inspection pipeline on the sample.
- Check: correct intended family (item vs placeable block, tool vs armor vs ordinary item, food/brush/book/etc.); requested name/material consistency; new generated identity distinct from every source template/ingredient and expected output stack; selected template exists in the live registry; output adapter is trusted and produced a new AICraft object; every required mechanic is VERIFIED; required readable item state is transferred; block result has a valid placeable block/item pair; recipe snapshot/provenance is retained.
- A case passes only if all required assertions pass. MISSING/UNKNOWN, wrong family/name, copied source output, no adapter, failed transfer, or unverified mechanics are failures (or separately reported inconclusive where the runtime cannot inspect a property). Never count "non-empty ItemStack" alone as success.
- Process the batch incrementally on the server and bound concurrency. Report progress, final PASS/FAIL/INCONCLUSIVE counts, exact recipe IDs, selected template and adapter, expected family, actual family, transfer checks, mechanic checks, and concise failure reasons.
- Include deterministic regression fixtures in addition to the requested random sample: block output/placeability, anvil/netherite-material pattern, mixed-material pickaxe vs non-tool recipe, armor piece distinction, brush behavior, turquoise book behavior, enchanted-input preservation, charged-energy state transfer, repeated-recipe variation continuity. These fixtures must not inflate or replace the requested random recipe count.

The command must not report successful generation while the fresh-output pipeline is not connected. During development, it must explicitly say that runtime generation/verification is not integrated rather than manufacture PASS results.

## First clean-room code package

- TemplateCompositionEngine: independently authored domain-level one-template selection with VERIFIED/MISSING/UNKNOWN separation.
- CraftIntentAnalyzer: independently authored nine-slot intent and semantic-role analysis, with first fixtures for mixed-material pickaxe, name/pattern disagreement, helmet, anvil with netherite ingots, brush, turquoise book, enchantments, and energy state.
- Both remain domain components until a first-party live registry snapshot, fresh output adapters, and runtime verification runner are implemented and connected.
