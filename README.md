# Bearings HUD

A lightweight client-side Fabric mod that shows where you are and which way you're facing.

![Minecraft 26.4](https://img.shields.io/badge/Minecraft-26.4-green) ![Fabric](https://img.shields.io/badge/loader-Fabric-blue)

## Features
- **XYZ coordinates** of the block you're standing on
- **Nether ↔ Overworld coordinates**: in the Overworld shows where you'd be in the Nether (÷8), and vice versa (×8), for linking portals
- **Facing direction** with axis, e.g. `North (-Z)`
- **Biome name**, translated to your game language
- **Toggle key**: press `H` to show/hide (rebind under Options → Controls → Key Binds → Bearings HUD). Remembered across restarts.

## Commands
Client-side, so they work on any server. Type `/bearings help` in chat for an in-game guide (commands are clickable).

| Command | What it does |
|---|---|
| `/bearings` or `/bearings help` | Show the in-game guide |
| `/bearings toggle` | Show/hide the HUD (same as the toggle key) |
| `/bearings portal` | Show whether the Nether ↔ Overworld line is on |
| `/bearings portal on` / `off` | Show/hide the Nether ↔ Overworld line |

The first time you join a world, a one-line chat tip explains the toggle key and `/bearings help`.

## Config
Settings are stored in `config/bearings-hud.json` in your game folder:

| Setting | Default | Meaning |
|---|---|---|
| `visible` | `true` | HUD shown or hidden (same as the toggle key) |
| `showPortalCoords` | `true` | Show the Nether ↔ Overworld line |
| `welcomeShown` | `false` | Set to `true` after the first-join tip; set back to `false` to see it again |

The HUD sits in the top-left corner and hides itself while the F3 debug screen or F1 (hidden GUI) is active.
It's client-side only, so it works in singleplayer and on any server.

Text is rebuilt at most once per game tick and only when something changes, so it has no noticeable FPS impact.

## Requirements
- Minecraft 26.4
- Fabric Loader 0.20.1+
- Fabric API

## Building
Requires JDK 25.

```sh
./gradlew build
```

The mod jar is written to `build/libs/bearings-hud-<version>.jar` (ignore the `-sources.jar`).

## License
GPL-3.0. See [LICENSE](LICENSE).
