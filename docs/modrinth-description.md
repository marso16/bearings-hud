# Bearings HUD

**Always know where you are, which way you're facing, and how to get back.**

Bearings HUD is a lightweight, client-side navigation HUD. It shows the essentials in a small panel, and extra info **only when it's useful**: elytra stats while flying, ore levels while mining, a warning where mobs can spawn. Save spots, and an arrow points you back to them. Die, and it points you back to your items.

Works in singleplayer and on **any server**, because the server doesn't need it.

---

## ✨ Features

### 📍 The essentials
- **Coordinates** of the block you're standing on
- **Nether ↔ Overworld coordinates**: where you'd be in the other dimension (÷8 / ×8), so linking portals is easy
- **Facing direction** with the axis, e.g. `North (-Z)`
- **Biome name**, in your game language

### 🧭 Navigation
- `/bearings mark home` saves a spot; `/bearings goto home` points the HUD at it
- **Arrow** relative to where you're looking, plus **distance**, **height difference** and an **ETA** at your current speed
- Overworld targets work **from the Nether** (and vice versa): coordinates are converted for you, shown as "via Nether"
- **Automatic death point**: after you respawn, the HUD points you back to your items
- Arrive within 3 blocks and the target clears itself
- Spots are saved **per world and per server**

### 💡 Context lines: shown only when relevant
| When | You see |
|---|---|
| Flying with an elytra | Speed, altitude above ground, and a red **⚠ PULL UP!** when the ground is less than ~2.5 s away |
| Riding a horse, boat, pig… | Speed in blocks/second |
| Standing where hostile mobs can spawn | ⚠ warning (Overworld, light 0) |
| Underground | Which ores are most common at your Y level, or the Ancient Debris level in the Nether |
| Night or thunderstorm | "You can sleep now" |

### 📤 Share your location
`/bearings share` (or a key you bind) copies `123 64 -456 (Overworld)` to your clipboard, with one click to put it in chat.

### ⚙ Customizable
Settings screen (`/bearings config`, a key, or Mod Menu's gear button):
- Corner (any of the four), size (50–200%), text color, background opacity
- Turn every line on or off

---

## ⌨ Controls & commands

| Key | Default | Action |
|---|---|---|
| Toggle HUD | `H` | Show / hide |
| Open settings | unbound | Settings screen |
| Copy location | unbound | Share your location |

| Command | Action |
|---|---|
| `/bearings help` | In-game guide (clickable) |
| `/bearings config` | Settings screen |
| `/bearings mark <name>` | Save your current spot |
| `/bearings goto <name>` | Point the HUD at a saved spot (`death` = last death) |
| `/bearings list` | Saved spots with clickable [go] / [delete] |
| `/bearings stop` | Stop pointing |
| `/bearings share` | Copy your location |

---

## ⚡ Performance
The HUD text is rebuilt at most **20 times a second** (once per game tick), never per frame, and does nothing at all while hidden. It uses only Fabric API's standard hooks (no mixins), which keeps it light and unlikely to conflict with other mods.

## 📦 Requirements
- **Fabric Loader** and **[Fabric API](https://modrinth.com/mod/fabric-api)**
- Optional: **[Mod Menu](https://modrinth.com/mod/modmenu)** for the settings button on the Mods screen

## 🐞 Issues & source
Found a bug or have an idea? Open an issue on [GitHub](https://github.com/marso16/bearings-hud/issues).
Source code is available under GPL-3.0.
