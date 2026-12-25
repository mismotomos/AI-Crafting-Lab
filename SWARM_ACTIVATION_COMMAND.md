# AI Swarm Activation Command

**Project:** AI-Crafting-Lab  
**Owner:** mismotomos  
**Canonical rule:** This file is the dedicated source for the owner's swarm activation trigger.

## Historical exact activation trigger — already superseded for the current swarm

The original activation protocol used the exact standalone owner message:

`ПОДКЛЮЧАЙ`

This phrase remains recorded for historical context. It is **not a current blocking condition**. The owner later directly instructed Chief to connect the agents using the supplied prompt, confirmed seven active agents and confirmed ChatGPT as Chief. That newer direct owner instruction activated the current swarm and supersedes the initial SOLO gate (Control Room Issue #5 comment 8073135719 and subsequent active-swarm dispatches).

Do not wait for the historical phrase again while the owner's current SWARM ACTIVE direction remains in force. Do not treat quoting or discussing it as a new activation or revocation. A newer direct owner instruction may change this operating state.

For every new assignment, Chief must refresh `OWNER_PROJECT_MEMORY.md`, `AI_SWARM_ENTRY_PROMPT.md`, this file, the current branch/HEAD, exclusive file ownership and the latest Control Room Issue #5 messages. Assign one unique agent-id to one non-overlapping task at a time; require an exact [CLAIM] before that agent edits its assigned files.

## Current mode

**SWARM ACTIVE — owner activation completed.** The owner directly instructed the Chief to connect the swarm using the supplied prompt, then confirmed seven agents are active and that ChatGPT is Chief. This newer direct owner instruction supersedes the earlier SOLO state and is recorded in Control Room Issue #5 comment 8073135719. The standalone phrase above remains the historical trigger for the original activation protocol; it is not a reason to block the already-activated swarm.

Chief maintains the rolling queue in `SWARM_TASK_QUEUE.md`. After accepting an agent's handoff, Chief gives the next meaningful unclaimed task with explicit non-overlapping ownership and acceptance tests. No filler work. Do not claim or promise background process execution; each agent must continue in its own live session and leave a resumable report if it cannot continue.

## Progress and delivery

Continue Stage 1 work toward the owner's 60%, 70%, 80%, 90% and 100% evidence-backed checkpoints. Do not treat activation itself, documentation, CI volume, or test-count growth as feature completion. At each checkpoint, provide the owner a tested AICraft JAR from an exact SHA with SHA-256, test evidence, install/test steps, and known limitations. Never package the original reference JAR or proprietary Minecraft client/assets.
