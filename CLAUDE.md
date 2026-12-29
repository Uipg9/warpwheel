# Warp Wheel: working notes for Claude

- Minecraft 26.4 Fabric mod. Java 25. Unobfuscated: use Mojang names, never add mappings/yarn.
- TDD: write a failing JUnit test in `src/test` first, then implement. In-game checks go in
  `src/client/.../*ClientGameTest.java`.
- Shell is Windows PowerShell: use `.\gradlew.bat`. Filter Gradle output to errors only.
- Verify with `.\scripts\verify.ps1` (build + unit tests + client gametest). Read the gametest
  screenshots in `build\run\clientGameTest\screenshots\` to check what actually rendered.
- Never kill processes to stop the client: `runClientGameTest` exits by itself.
- UI is plain vanilla widgets (no Pocket libraries) so CI builds and Controlify navigates natively.
  26.4: screens draw in `extractRenderState(GuiGraphicsExtractor)` (mouse via `g.mouseX()/mouseY()`), open with `mc.gui.setScreen(...)`.
- Controlify is compileOnly + optional (`controlify` entrypoint `WarpwheelControlify`); the radial-menu
  candidate comes from `assets/controlify/controller/radial_icons.json` (Controlify 4+ path).
- Layout: pure rules in `warp/` (unit-tested), server handler in `server/WarpServer`, one C2S `WarpRequest`
  and one S2C `WarpListPayload`. Nothing checks command permissions, so it works with cheats off.
- Mod Menu is dev-only (`localRuntime`); do not make it a hard dependency.
