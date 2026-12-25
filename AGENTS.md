# Project requirements

- Target: Minecraft 1.21.1
- Loader: NeoForge 21.1.244 or newer within the 21.1 line.
- Java: 21
- Mod ID must remain: aicraft
- Release version target: 2.0.0.
- Preserve all original functionality.
- Do not remove broken classes merely to make the build pass.
- Do not replace implementations with empty stubs.
- Run `./gradlew build --no-daemon --stacktrace` after every meaningful change.
- Check NeoForge 1.21.1 documentation before replacing APIs.
- Record completed and unresolved work in `docs/UPSTREAM_PORTING_STATUS.md`.
- Never claim in-game, GameTest, dedicated-server, or client verification from compilation alone.
- Keep production work on isolated branches and open pull requests; do not commit directly to `main`.
