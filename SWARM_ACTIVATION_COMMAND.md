# AI Swarm Activation Command

**Project:** AI-Crafting-Lab  
**Owner:** mismotomos  
**Canonical rule:** This file is the dedicated source for the owner's swarm activation trigger.

## Exact activation trigger

The swarm may be started only after the owner sends this exact standalone message:

`ПОДКЛЮЧАЙ`

Interpretation rules:

- Until the exact standalone command is received from the owner, ChatGPT is the sole active Chief and implementation agent.
- Do not start, invoke, delegate to, assign, or coordinate any additional AI agents before activation.
- Mentioning, quoting, discussing, or asking about the command is **not** activation.
- When the exact command is received, the Chief may start coordinating the swarm immediately, but must first refresh `OWNER_PROJECT_MEMORY.md`, `AI_SWARM_ENTRY_PROMPT.md`, the current development branch/HEAD, file ownership, and the latest Control Room Issue #5 messages.
- Assign non-overlapping tasks and explicit file ownership. Do not let agents edit the same files concurrently.
- The owner may revoke or change this instruction with a newer direct instruction.

## Current mode

**SWARM ACTIVE — owner activation completed.** The owner directly instructed the Chief to connect the swarm using the supplied prompt, then confirmed seven agents are active and that ChatGPT is Chief. This newer direct owner instruction supersedes the earlier SOLO state and is recorded in Control Room Issue #5 comment 8073135719. The standalone phrase above remains the historical trigger for the original activation protocol; it is not a reason to block the already-activated swarm.

Chief maintains the rolling queue in `SWARM_TASK_QUEUE.md`. After accepting an agent's handoff, Chief gives the next meaningful unclaimed task with explicit non-overlapping ownership and acceptance tests. No filler work. Do not claim or promise background process execution; each agent must continue in its own live session and leave a resumable report if it cannot continue.

## Progress and delivery

Continue Stage 1 work toward the owner's 60%, 70%, 80%, 90% and 100% evidence-backed checkpoints. Do not treat activation itself, documentation, CI volume, or test-count growth as feature completion. At each checkpoint, provide the owner a tested AICraft JAR from an exact SHA with SHA-256, test evidence, install/test steps, and known limitations. Never package the original reference JAR or proprietary Minecraft client/assets.
