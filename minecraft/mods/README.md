# User-uploaded Minecraft mods

**Upload your additional mod `.jar` files directly into this folder.**

This is the permanent mod folder for the canonical `start-testing` Minecraft client.

The full Minecraft runtime workflow:
1. Keeps the uploaded JARs in the client folder `minecraft/mods/`.
2. Copies each uploaded JAR into the disposable dedicated-server `mods/` folder.
3. Verifies that every copied client/server mod JAR is byte-identical.
4. Launches the graphical NeoForge client and dedicated server with the same mod set.

Target: Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21.

Use mods compatible with that exact Minecraft/NeoForge version. Do not upload archives instead of mod JARs; place each `.jar` file directly here. A conflicting filename on the client/server side causes the test to fail rather than silently overwrite a different JAR.

The freshly built AICraft JAR is staged by CI as `aicraft-2.0.0.jar`; you do not need to upload that separately.

The original supplied instance archives and its separate existing mod folder remain at `1.21.1 NeoForge/minecraft.zip`, `1.21.1 NeoForge/minecraft.rar`, and `1.21.1 NeoForge/minecraft/mods/`. They are preserved and are not overwritten by this upload folder.
