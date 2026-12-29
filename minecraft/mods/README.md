# Test client mods

This is the mod staging folder for the canonical `start-testing` Minecraft client.

The full-runtime workflow copies the freshly built `aicraft-2.0.0.jar` here and installs the byte-identical JAR into the matching dedicated server.

Compatible Minecraft 1.21.1 / NeoForge 21.1.268 test mod JARs belong here. The supplied instance archives remain unchanged at `1.21.1 NeoForge/minecraft.zip` and `1.21.1 NeoForge/minecraft.rar`.

The extracted supplied instance currently has `aicraft-clean-room-test.jar` under `1.21.1 NeoForge/minecraft/mods/`. No other third-party JARs are currently tracked as individual files in the extracted folder tree; archive contents have not been unpacked or altered by this change.
