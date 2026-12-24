# Owner clarification — battery state and Visual Architect

**Owner-confirmed:** 2026-12-24. Binding for the single craft-time Phase 1. This clarification supersedes older wording that treats 16×16 as the only possible final texture size.

## Battery and ingredient state

Characteristics mean the actual live state of the ingredient ItemStack, not only its class or item identity. When a charged battery is used, the newly created AICraft output must start with the compatible transferred charge and capacity semantics. A new output must not silently start at zero.

Read the real source slot/capability and persist source registry ID, slot, capability type/evidence, stored energy, capacity, receive/extract semantics, and transfer result. Distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN. Missing capability is not zero; unreadable capability is UNKNOWN. Do not arbitrarily sum batteries. If output capacity differs, use an explicit conversion rule and record source/result values. Apply the result to a real capability on the new AICraft item, then verify save/load, reconnect, stack movement, and client/server synchronization. The same actual-stack principle applies to compatible durability, enchantments, attributes, components, CustomData/NBT, fluid/container state and trusted mod state. Record APPLIED, PRESERVED_NOT_APPLIED, MISSING, or UNKNOWN instead of silently discarding data.

## Visual Architect and resolution

A strict **Visual Architect** chooses both the composition and final resolution.

- **16×16 is the default, not a hard maximum.**
- The architect may choose **24×24** or another justified size if the object's silhouette/detail would be unclear or cramped at 16×16.
- Choose the smallest size that keeps the whole item readable and Minecraft-like. Do not upscale without a reason.
- Keep transparent backgrounds, crisp pixel clusters, coherent palette, full centered silhouette, and consistency with the original AICraftingTable visual direction.
- The selected dimensions must survive storage, resource/model/atlas registration, synchronization, reload, rendering and validation. Never force-normalize a valid 24×24 result back to 16×16.
- Use one deliberate pixel-art recovery/normalization process, not repeated pixelization.

## Learn from crafts, not just individual ingredients

The architect must reason from exact ingredient slots/IDs, counts, materials, tags/classes, recipe shape, requested result and previously validated craft examples. Example: gold + gold + rails should teach that similar future crafts may harmoniously use golden/metallic colors and rail-like structural motifs when those fit the requested item. Do not copy the rail sprite, paste ingredient icons together, or hardcode a gold/rail exception.

Build a traceable dataset and retrieval/training path that links crafting context to the finished visual design, palette, silhouette, motifs and selected resolution. Label synthetic data. Use player-contributed data only with appropriate opt-in/provenance. Do not claim training has happened until a real dataset, training run, model/version and evaluation evidence exist. AICraft-AI endpoint/training backend remains unconfirmed unless the owner supplies it.

## Scope, output, tests

Everything happens during the one craft-time Phase 1. No item evolution, later upgrades, levels, or progression stage. The result is a new AICraft item/block with its own identity and provenance; vanilla/mod entries remain templates/evidence.

Required tests include partially charged/full/empty batteries, missing vs unreadable capabilities, persistence and synchronization of output charge, 16×16 default selection, justified 24×24 selection, and end-to-end rendering/sync/reload without forced downscaling. Record chosen resolution/rationale, charge transfer, example IDs, texture hash/dimensions and processing provenance.

These are requirements, not proof of implementation. The active restart branch still needs adaptive-resolution implementation, Visual Architect decision logic, craft-example retrieval/training, and end-to-end state-transfer verification.
