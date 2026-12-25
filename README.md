# AI Crafting Lab

Minecraft 1.21.1 · NeoForge 21.1.244+ · Java 21 · Mod ID: `aicraft`

## Start here
- **[Branch status](BRANCH_STATUS.md)** — what this branch is for, what is done, and what remains.
- **[Project memory archive](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory)** — single authoritative source of owner requirements, engineering notebook, AI handoff, Stage 1 checklist, and all-branch index.
- **[Stage 1 start checklist](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/STAGE1_START_CHECKLIST.md)** — ordered implementation packages and acceptance gate.
- **[Engineering notebook](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/ENGINEERING_NOTEBOOK.md)** — bugs, decisions, exact evidence, tests, and known gaps.
- **[Control Room](https://github.com/mismotomos/AI-Crafting-Lab/issues/5)** — claims, assignments, updates, handoffs, and blockers.

## What this branch is
The main implementation and integration branch. It starts from the original AICraftingTable 2.0.0 product foundation and preserves its crafting flow while improving it through focused, compatible changes.

**Active integration:** [PR #14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14) — draft; do not merge until owner acceptance and release gates pass.

## Architecture and owner specifications
Read these before changing the corresponding systems:
- [Implementation blueprint](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/IMPLEMENTATION_BLUEPRINT.md)
- [Stage roadmap](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/ROADMAP_PHASES.md)
- [Stage 1 owner specification](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/PHASE1_OWNER_SPEC.md)
- [Latest owner clarification: state transfer + Visual Architect](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/OWNER_CLARIFICATION_2026-12-24.md)
- [Restart binary audit](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/RESTART_BINARY_AUDIT.md)
- [Class parity](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/CLASS_PARITY.md) · [Resource parity](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/RESOURCE_PARITY.md)
- [Generated item classes](docs/GENERATED_ITEM_CLASSES.md) · [Extension guide](docs/EXTENDING_ITEM_CLASSES.md)

## Important implementation rules
- A vanilla/mod item or block is a template/evidence source, never the ordinary crafted output. Create a fresh AICraft result.
- Required mechanics must be genuinely implemented and server-verified. Missing/incomplete mechanics are red; unknown evidence is never green.
- Read actual ingredient ItemStacks and slot positions. Transfer compatible charge, enchantments, durability, and components into the new output, or record why not.
- 16×16 is the default item texture size; a justified adaptive size must survive the full pipeline. Current adaptive texture limitation is recorded in the archive notebook.
- Do not claim full 2.0.0 parity, custom model training, AICraft-AI integration, or client/server runtime verification without exact evidence.

## Build
Requires JDK 21.

Windows: `gradlew.bat build`  
Linux/macOS: `./gradlew build`

Record the exact commit SHA and workflow result. A successful build is not proof of in-game behavior or original-JAR parity.

## Safety rails
- Keep `main` frozen and untouched.
- Work in the assigned feature branch; read its `BRANCH_STATUS.md` before editing.
- Append branch-specific work to that status file and project-wide evidence to the [memory archive](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory).
- Preserve attribution and all applicable upstream licenses. See [ATTRIBUTION.md](ATTRIBUTION.md).
