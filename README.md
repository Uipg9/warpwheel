# Warp Wheel

Simple warps for Minecraft **26.3** (Fabric). Works in single-player survival with **cheats off**: no commands needed.

![icon](src/main/resources/assets/warpwheel/icon.png)

## How to use
- **Open Warps** opens your warp list. It's unbound by default: set a key in *Options > Controls > Key Binds > Warp Wheel*.
- **Controller ([Controlify](https://modrinth.com/mod/controlify))**: open the radial menu's edit screen and add **Open Warps** (ender pearl icon) to a slot. Picking it from the wheel opens the list. You can also bind it to a button in Controlify's controls.
- **Add Here** saves where you stand. Leave the name blank and it's named after the biome and coordinates (e.g. `Plains 120, -45`).
- Each warp has **Go**, **Rename** and **X** (delete, with a confirmation).
- Warps are per player and per world, and work across dimensions. Up to 64 warps.

## Config
`config/warpwheel.json`, re-read whenever a world starts:

```json
{ "costType": "NONE", "costAmount": 1, "cooldownSeconds": 0 }
```

- `costType`: `NONE` (free, the default), `XP_LEVELS` or `ENDER_PEARLS`.
- `costAmount`: how many levels or pearls each warp costs (0 to 64).
- `cooldownSeconds`: wait between warps (0 to 3600).

Creative and spectator players never pay and have no cooldown.

## Requirements
Fabric Loader 0.20.1+, Fabric API, Java 25. Controlify is optional. Must be installed on the server side too (in single player, that's automatic).

## Building
`.\gradlew.bat build`. The jar goes to `build\libs\`.

## License
CC0-1.0
