# Changelog

## 1.4.2
- `/bearings help` is now compact enough to fit in the chat window with its title (14 short lines).
- Fixed: the mob-spawn warning appeared while flying or falling. It now only shows when you're standing on the ground.

## 1.4.1
- Fixed: the ore hint flickered on and off with every block while digging straight down. "Underground" is now judged by the surrounding terrain instead of the sky above your own shaft.

## 1.4.0
- **New icon**: a pixel-art brass compass.
- **Context lines**, shown only when relevant:
  - Elytra: speed, altitude above ground, and a **⚠ PULL UP!** warning near the ground
  - Mount speed while riding horses, boats, pigs, etc.
  - Warning when standing where hostile mobs can spawn
  - Ore hint for your Y level while underground (Ancient Debris level in the Nether)
  - "You can sleep now" at night or during thunderstorms
- **Navigation**: `/bearings mark`, `goto`, `list`, `stop`, `delete`. The HUD shows an arrow, distance, height difference and ETA. Works across the Overworld and Nether. Saved per world/server.
- **Automatic death point**: the HUD points you back to where you died.
- **Settings screen**: `/bearings config`, an optional key, or Mod Menu's gear button. Corner, size, text color, background opacity, and every line on/off.
- **Share location**: `/bearings share` or an optional key copies your coordinates to the clipboard.
- Code reorganized into packages.

## 1.2.0
- `/bearings help`: an in-game guide with clickable commands.
- `/bearings toggle` and `/bearings portal on|off`.
- One-time tip the first time you join a world.
- Fuller description and links in Mod Menu.

## 1.1.0
- Toggle key (`H` by default, rebindable), remembered across restarts.
- Nether ↔ Overworld coordinates line.
- Config file: `config/bearings-hud.json`.

## 1.0.0
- First release: coordinates, facing direction and biome.
