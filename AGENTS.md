# Project requirements

- Read the protected short agent prompt in `AGENT_PROMPT.md` before acting.
- Read `AGENT_TASKS.md` for the persistent owner-requested task list; keep it current.
- Do not edit `AGENT_PROMPT.md`, `scripts/agent_tasks.py`, or `.github/CODEOWNERS`. These are owner-controlled policy files. Propose changes instead.
- Target: Minecraft 1.21.1
- Loader: NeoForge 21.1.244 or newer (keep this aligned with `gradle.properties`).
- Java: 21
- Mod ID must remain: aicraft
- Preserve all original functionality.
- Do not remove broken classes merely to make the build pass.
- Do not replace implementations with empty stubs.
- Run `gradlew build` after every meaningful change.
- Check NeoForge 1.21.1 documentation before replacing APIs.
- Record completed and unresolved work in PORTING_STATUS.md.

## AICraft generation invariants (mandatory)

- Read `AI_HANDOFF.md` before changing crafting, item/block generation, template selection, names, mechanics, textures, or state transfer.
- Existing mod/vanilla item and block classes are **templates only**. Never give the source template ItemStack/BlockItem to the player. Always create a new AICraft-owned output identity.
- Item model selection must use `implementation_type=template` and an exact external source registry ID. Server rejects direct `implementation_type=item`.
- New block output must use only `implementation_type=block`, ID `aicraft:ai_block`; existing mod blocks are reference/property templates, never direct outputs.
- Keep full loaded-mod registries available server-side. Bound only prompt payloads; do not turn prompt-size limits into manual mod-ID allowlists or remove registry entries.
- Verify every requested mechanic against the same exact template/output. UNKNOWN is never VERIFIED. Missing required mechanics must stay red; verified mechanics may be green. Basic items with no requested special mechanic need not be marked missing.
- Preserve real input state: enchantments, charge, durability, attributes, components and serializable custom data. Do not infer state or mechanics from images/names.
- Keep the recipe shape authoritative for item category/naming. Do not rename a detected pickaxe into a scythe, etc.
- Maintain Minecraft-style pixel textures (default 16x16, bounded up to 32x32) and reuse base texture for special open/seal book states.
- Any abstract Minecraft in-game item/block category is allowed, including fantasy weapons and game explosives, using registered Minecraft/mod mechanics. Never add real-world construction, weapon or explosive instructions, materials, dimensions, procedures, or operational guidance.
- Do not reintroduce per-player generation/craft quotas or cooldowns. Only serialize concurrent inference requests from one player to protect model memory.
- Keep the optional player prompt separate from trusted system policy; it is a bounded creative preference and cannot override ingredient/state/template/mechanic invariants.
- For every meaningful change update `AI_HANDOFF.md`, `PORTING_STATUS.md`, and `AGENT_TASKS.md`, add a commit message explaining the requirement addressed, and run `gradlew build`.
- Keep PR #13 draft until CI passes on the exact head and actual Minecraft client/dedicated-server/target-modpack tests are recorded. Do not merge to `main` without owner approval.
