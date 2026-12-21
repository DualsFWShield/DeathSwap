# 📚 DeathSwap — Technical Wiki (English)

> **[Wiki Français](WIKI.md)**
>
> Complete technical documentation for the DeathSwap plugin for **Paper 1.18.2 – 26.4.1+** (and compatible forks: Purpur, etc.). Compiled for **Java 17+** (`api-version: '1.18'`).
>
> ⚠️ **Not compatible with Spigot/Bukkit** — The plugin uses Paper's native Adventure API.

---

## 📋 Table of Contents

- [Full Commands](#-full-commands)
- [Detailed Configuration](#️-detailed-configuration)
- [Permissions](#-permissions)
- [Interface Modes (UI)](#-interface-modes)
- [Gamerules](#-gamerules)
- [Seeds & Voting](#-seeds--voting)
- [Statistics](#-statistics)
- [Challenges](#-challenges)
- [Team System](#-team-system)
- [Player Configuration (Lobby)](#️-player-configuration-lobby)
- [Custom Sounds](#-custom-sounds)
- [Admin Dashboard](#️-admin-dashboard)
- [Multi-Arenas](#️-multi-arenas)
- [Admin Set Properties](#-admin-set-properties)
- [World Engine, Dynamic Instances & Dependencies](#-world-engine-dynamic-instances--dependencies)
- [FAQ and Troubleshooting](#-faq-and-troubleshooting)
- [Reference Configuration Files](#-reference-configuration-files)
- [Anti-Solo Protection](#️-anti-solo-protection)
- [Developer API](#️-developer-api-deathswapapi)
- [Release Notes](#-release-notes)
- [License](#-license)

---

## 📋 Full Commands

### Player Commands

| Command                       | Description                                    | Permission         |
| ----------------------------- | ---------------------------------------------- | ------------------ |
| `/ds join [arena]`          | Join an arena (`default` by default; auto-spawns dynamic clone if busy and `dynamic-instances.enabled: true`) | `deathswap.play` |
| `/ds leave`                  | Leave the current game                         | `deathswap.play` |
| `/ds stats [player]`         | Display statistics                             | `deathswap.play` |
| `/ds top [category]`         | Leaderboard (wins/kills/deaths/time/games)     | `deathswap.play` |
| `/ds vote <arena> <choice>`  | Vote for a seed                                | `deathswap.play` |
| `/ds help`                   | Main help in chat                              | `deathswap.play` |
| `/ds help gui`               | Open the visual help menu (GUI)                | `deathswap.play` |
| `/ds list`                   | List arenas, status, and active ephemeral worlds | `deathswap.play` |
| `/ds tp <player>`            | TP to a player (spectator only)                | `deathswap.play` |

### Admin Commands

| Command                                          | Description                                   | Permission          |
| ------------------------------------------------ | --------------------------------------------- | ------------------- |
| `/ds start [debug]`                             | Start game (debug = 1 player min)             | `deathswap.admin` |
| `/ds stop [arena]`                              | Stop an arena                                 | `deathswap.admin` |
| `/ds swapnow`                                   | Force an immediate swap                       | `deathswap.admin` |
| `/ds reload`                                    | Reload full configuration                     | `deathswap.admin` |
| `/ds language <lang>`                           | Change plugin language (`fr` / `en`)          | `deathswap.admin` |
| `/ds settings`                                  | Open Settings GUI for current arena           | `deathswap.admin` |
| `/ds help commands`                             | Display admin commands in chat                | `deathswap.admin` |
| `/ds admin`                                     | Open the Admin Dashboard (`ArenaListGUI`)     | `deathswap.admin` |
| `/ds admin list`                                | List arenas (`ArenaListGUI`)                  | `deathswap.admin` |
| `/ds admin create <name>`                       | Create an arena                               | `deathswap.admin` |
| `/ds admin edit <arena>`                        | Open Settings GUI for an arena                | `deathswap.admin` |
| `/ds admin delete <name>`                       | Delete an arena (confirmation required)       | `deathswap.admin` |
| `/ds admin clone <src> <dst>`                   | Clone an arena                                | `deathswap.admin` |
| `/ds admin save`                                | Save global configuration                     | `deathswap.admin` |
| `/ds admin set <arena> <prop> <val>`            | Modify an arena property                      | `deathswap.admin` |
| `/ds admin gamerule <arena> set <r> <v>`        | Add/modify a gamerule                         | `deathswap.admin` |
| `/ds admin gamerule <arena> remove <r>`         | Remove a gamerule                             | `deathswap.admin` |
| `/ds admin command <arena> tp <command>`        | Change TP command (or `default`/`none`)       | `deathswap.admin` |
| `/ds admin command <arena> reset <preset>`      | Change reset: `builtin`, `internal`, `cwr` (built-in engine), `mv`, `none` or custom (`;`-separated) | `deathswap.admin` |

> **Alias:** `/deathswap` also works.

---

## ⚙️ Detailed Configuration

### `config.yml` File (Global)

`config.yml` stores global settings. On first boot, any `arenas.*` block present in the default `config.yml` (such as `default`) is automatically migrated into `plugins/DeathSwap/arenas/<id>.yml` and removed from `config.yml`.

```yaml
# =========================================
#   DeathSwap Configuration
# =========================================

# World players are sent to when leaving / after game ends
hub-world: "world"

# Optional custom teleport command (empty = native Paper async teleport)
teleport-command: ""

# Integrated world reset engine (inspired by CyberWorldReset)
world-reset:
  preload-radius: 1          # Chunk radius preloaded around each player spawn (1 = 3x3)
  auto-save-game-world: false # Keep false for maximum speed & zero disk-flush lag spikes

# On-the-fly dynamic arena instances (auto-created when players join a busy arena)
dynamic-instances:
  enabled: true              # true = spawn as many match worlds as needed on demand
  max-concurrent-worlds: 0   # 0 = unlimited concurrent ephemeral match worlds
  auto-cleanup-empty: true   # Immediately remove empty waiting dynamic lobbies

# Invisible RAM & performance optimizations applied to created game worlds
world-optimization:
  enabled: true
  world-border-size: 1500    # Diameter in blocks (0 = disabled; auto-enlarged if spawn-radius is wider)
  view-distance: 7           # Loaded chunk radius sent to clients (2-32, -1 = inherit server)
  simulation-distance: 4     # Ticking chunk radius (2-32, -1 = inherit server; always <= view-distance)
  inject-paper-world-yml: true # Inject optimized paper-world.yml using server's _version
  chunk-sweep-interval-seconds: 30 # Unload idle non-player chunks periodically (0 = disabled)
  mob-caps:
    enabled: true
    monster: 45
    animal: 8
    ambient: 0               # No cave bats
    water-animal: 3
    water-ambient: 4
    water-underground: 2
    axolotl: 2
    monster-spawn-ticks: 2

# Default world reset commands ("builtin" uses the integrated reset engine)
world-reset-commands:
  - "builtin"

# Default Language
language: "fr"

# Chat prefixes per game mode
prefixes:
  deathswap: "&8[&6DeathSwap&8]"
  deathshuffle: "&8[&dDeathShuffle&8]"
  blockshuffle: "&8[&bBlockShuffle&8]"

# =========================================
#   Game-start commands
# =========================================
# Console commands run when a game starts, after players are teleported
# into the game world. A command containing %player% runs once per player;
# any other command runs once. Placeholders: %player%, %uuid%, %arena%,
# %world%, %players%, %player_count%. A leading / is optional.
# An arena can override this list with its own game-start-commands
# in arenas/<id>.yml (use [] there to disable it for that arena).
# Starter kit example:
# game-start-commands:
#   - "give %player% minecraft:water_bucket"
#   - "give %player% minecraft:bread 8"
game-start-commands: []

# =========================================
#   Features & Toggles
# =========================================

stats:
  enabled: true
  auto-save-minutes: 5

voting:
  enabled: true
  vote-time: 15
  options-count: 3

challenges:
  enabled: false # Default disabled as requested
  list:
    - { type: CRAFT, target: CRAFTING_TABLE, amount: 1, reward: SPEED, description: "Craft une table de craft" }
    - { type: MINE, target: COAL_ORE, amount: 3, reward: NIGHT_VISION, description: "Mine 3 charbons" }
    - { type: KILL, target: ZOMBIE, amount: 1, reward: STRENGTH, description: "Tue un zombie" }
    - { type: CRAFT, target: FURNACE, amount: 1, reward: FASTER_DIGGING, description: "Craft un four" }
    - { type: MINE, target: IRON_ORE, amount: 1, reward: RESISTANCE, description: "Trouve du fer" }

sounds:
  enabled: true
  game-start: { type: "entity.ender_dragon.growl", volume: 1.0, pitch: 1.0 }
  countdown-tick: { type: "block.note_block.hat", volume: 1.0, pitch: 1.0 }
  countdown-go: { type: "entity.experience_orb.pickup", volume: 1.0, pitch: 1.2 }
  swap: { type: "entity.enderman.teleport", volume: 1.0, pitch: 1.0 }
  shuffle: { type: "block.note_block.chime", volume: 1.0, pitch: 1.5 }
  death: { type: "entity.wither.death", volume: 0.5, pitch: 1.0 }
  win: { type: "ui.toast.challenge_complete", volume: 1.0, pitch: 1.0 }
  round-success: { type: "entity.player.levelup", volume: 1.0, pitch: 1.5 }
  round-fail: { type: "entity.villager.no", volume: 1.0, pitch: 0.8 }
  challenge-complete: { type: "entity.player.levelup", volume: 1.0, pitch: 1.5 }
  vote-cast:
    type: "ui.button.click"
    volume: 1.0
    pitch: 1.0

# =========================================
#   Arenas (migrated to arenas/ on first boot)
# =========================================
arenas:
  default:
    game-type: DEATHSWAP
    single-world-mode: true
    # world-border-size: -1
    game-world: "world"
    game-world-nether: "world_nether"
    game-world-end: "world_the_end"
    lobby-world: "world"
    min-players: 2
    max-players: 20
    timers:
      load-time: 5
      swap-mode: FIXED
      swap-interval: 300
      swap-min: 120
      swap-max: 420
      max-game-time: 1800
      spawn-protection: 30
      swap-blindness-duration: 3
      spawn-radius: 100
      min-player-distance: 50
      grace-period-buffer: 15
      end-game-delay: 5
      challenge-reward-duration: 30
      rtp-max-retries: 10
    round-timers:
      easy: 300
      medium: 600
      hard: 900
      extreme: 1200
    game:
      pvp-enabled: true
      nether-enabled: false
      end-enabled: false
      world-load-enabled: false
      world-unload-enabled: false
      world-load-command: "mv load %world%"
      world-unload-command: "mv unload %world%"
    seeds:
      - { seed: "-3542283819777", name: "Temple & Village" }
      - { seed: "8490605437877207559", name: "Village & Ice Spikes" }
      - { seed: "-13377777", name: "Désert & Pyramide" }
      - { seed: "123456789", name: "Île de survie" }
      - { seed: "-69420", name: "Manoir" }
```

### Arena Structure

```
plugins/DeathSwap/arenas/
├── example.yml     ← Reference only (ignored by the plugin)
├── default.yml     ← "default" arena
├── arena2.yml      ← Another arena...
└── ...
```

Each `.yml` file contains the **complete** configuration for an arena:

```yaml
game-type: DEATHSWAP          # DEATHSWAP, DEATHSHUFFLE, BLOCKSHUFFLE
single-world-mode: true       # true = ephemeral dimension on the fly, false = dedicated persistent world
world-border-size: -1         # -1 = inherit global config.yml, 0 = disabled
game-world: "world"           # Game world
game-world-nether: "world_nether"
game-world-end: "world_the_end"
lobby-world: "world"          # Lobby world
min-players: 2
max-players: 20
ui-mode: RICH                 # RICH or CLEAN

timers:
  load-time: 5                # Countdown overlapped with async reset & preload (seconds)
  swap-mode: FIXED            # FIXED or RANDOM
  swap-interval: 300          # Used if FIXED
  swap-min: 120               # Used if RANDOM
  swap-max: 420               # Used if RANDOM
  max-game-time: 1800         # 0 = unlimited
  spawn-protection: 30

round-timers:                 # For DeathShuffle / BlockShuffle
  easy: 300
  medium: 600
  hard: 900
  extreme: 1200

game:
  pvp-enabled: true
  nether-enabled: false
  end-enabled: false
  # Optional advanced toggles:
  # lightning-start: false
  # teams-enabled: false
  # team-size: 0
  # debug-mode: false

# Optional launch behavior:
# launch-mode: MINIMUM # MINIMUM or MAXIMUM
# force-start-delay: 30
# prevent-cancel-after-countdown: false

# Optional per-arena command overrides:
# teleport-command: ""
# world-reset-commands: ["builtin"]

gamerules:                    # snake_case or camelCase (auto-translated per MC version)
  keep_inventory: "false"
  natural_health_regeneration: "false"
  mob_griefing: "true"
  show_death_messages: "true"
  show_advancement_messages: "true"
  immediate_respawn: "true"
  random_tick_speed: "3"
  spawn_mobs: "true"
  spawn_phantoms: "true"
  spawn_wandering_traders: "true"
  spawn_wardens: "true"
  spawner_blocks_work: "true"
  spawn_monsters: "true"
  drowning_damage: "true"
  fall_damage: "true"
  fire_damage: "true"
  freeze_damage: "true"

# Console commands run when the game starts, after players are teleported
# into the game world. A command containing %player% runs once per player;
# any other command runs once. Placeholders: %player%, %uuid%, %arena%,
# %world%, %players%, %player_count%. Without this key, the global
# game-start-commands list from config.yml is used; [] disables it here.
# Starter kit example:
# game-start-commands:
#   - "give %player% minecraft:water_bucket"
#   - "give %player% minecraft:bread 8"

seeds:
  - seed: "-123456789"
    name: "Coastal Village"
  - seed: "987654321"
    name: "Snowy Mountains"
```

---

## 🔐 Permissions

| Permission          | Description         | Default         |
| ------------------- | ------------------- | --------------- |
| `deathswap.play`  | Play DeathSwap      | `true` (all)  |
| `deathswap.admin` | Full admin access   | `op`          |

### Details

- **`deathswap.play`**: Grants access to `join`, `leave`, `stats`, `top`, `vote`, `help`, `help gui`, `list`, `tp`.
- **`deathswap.admin`**: Grants access to **everything**: `start`, `stop`, `swapnow`, `reload`, `language`, `settings`, `help commands`, `admin` and all sub-commands.

---

## 🎨 Interface Modes

| Mode        | BossBar | ActionBar | Chat | Titles |
| ----------- | ------- | --------- | ---- | ------ |
| **RICH**  | ✅       | ✅         | ✅    | ✅      |
| **CLEAN** | ❌       | ❌         | ✅    | ❌      |

- **RICH** (default): Immersive experience with BossBar for timers, ActionBar for real-time info, and Titles for events (swap, death, victory).
- **CLEAN**: Chat only. Ideal for lightweight servers.

Modifiable via:
- Arena file: `ui-mode: RICH`
- Settings GUI: `/ds settings` or `/ds admin edit <arena>`
- Command: `/ds admin set <arena> uimode CLEAN`

---

## 🎮 Gamerules

Minecraft gamerules are configurable **per arena** — both **snake_case** (1.21.11+/26.x) and **camelCase** (1.18.2–1.21.10) names are automatically translated by `util/Compat.java`.

### Default Gamerules

| Gamerule | Value | Description |
| --- | --- | --- |
| `keep_inventory` | `false` | Keep inventory on death |
| `natural_health_regeneration` | `false` | Natural health regeneration |
| `mob_griefing` | `true` | Mob griefing |
| `show_death_messages` | `true` | Show death messages |
| `show_advancement_messages` | `true` | Announce advancements |
| `immediate_respawn` | `true` | Immediate respawn |
| `respawn_radius` | `0` | Respawn radius |
| `random_tick_speed` | `3` | Random tick speed |
| `advance_time` | `true` | Day/night cycle |
| `advance_weather` | `true` | Weather cycle |
| `send_command_feedback` | `false` | Command feedback |
| `log_admin_commands` | `false` | Log admin commands |
| `reduced_debug_info` | `false` | Reduced F3 debug info |
| `locatorBar` | `false` | Locator bar |

> Spawning (`spawn_mobs`, `spawn_monsters`, `spawn_phantoms`, `spawn_wandering_traders`, `spawn_wardens`, `spawner_blocks_work`), drop (`entity_drops`, `mob_drops`, `block_drops`), and damage (`drowning_damage`, `fall_damage`, `fire_damage`, `freeze_damage`) rules all default to `true`.

### In-Game Modification

1. **GUI**: `/ds settings` → Gamerules section → Click to toggle
2. **Set Command**: `/ds admin gamerule <arena> set <rule> <value>`
3. **Remove Command**: `/ds admin gamerule <arena> remove <rule>`

> **Info:** Both `snake_case` (e.g., `keep_inventory`) and `camelCase` (e.g., `keepInventory`) keys are automatically recognized and translated for your server version.

---

## 🌱 Seeds & Voting

### Predefined Seeds

Each arena can contain a list of seeds in its config file:

```yaml
seeds:
  - { seed: "-3542283819777", name: "Temple & Village" }
  - { seed: "8490605437877207559", name: "Village & Ice Spikes" }
  - { seed: "-13377777", name: "Desert & Pyramid" }
```

### Global Seeds (`seeds.yml`)

If an arena has no local seeds configured or to enrich your games, you can configure a large list of global seeds in the `seeds.yml` file. 
These will be added to the available seed pool at startup.

```yaml
seeds:
  - seed: "8214184745"
    name: "Ruined Portal & Jungle Temple 001"
  - seed: "8554217320"
    name: "Shipwreck & Portal 001"
```

### Voting System

When `voting.enabled: true` in `config.yml`:

1. On game start, the system randomly picks `options-count` seeds
2. Players vote via **clickable chat buttons** (`/ds vote <arena> <choice>`) during `vote-time` seconds
3. The winning seed is used for world generation

If no seeds are defined in the arena or globally (or if disabled), a classic random seed is generated.

> **Note:** It is possible to isolate an arena so that it **only** uses its own local seeds by enabling the `custom-arena-seed-only` option in `/ds settings`.

---

## 📊 Statistics

### Categories

| Stat (`/ds top`) | YAML key | Description |
| --- | --- | --- |
| `wins` | `wins` | Number of wins |
| `kills` | `kills` | Number of kills |
| `deaths` | `deaths` | Number of deaths |
| `games` / `games_played` | `games-played` | Number of games played |
| `time` / `survival_time` | `survival-time` | Total survival time (seconds) |

### Commands

- `/ds stats` — View your own stats
- `/ds stats <player>` — View another player's stats
- `/ds top [category]` — Global leaderboard

### Storage

- **Single** YAML file: `plugins/DeathSwap/stats.yml`
- Auto-saved every `stats.auto-save-minutes` minutes and on plugin shutdown

---

## 🎯 Challenges

> **DeathSwap mode only**

### Challenge Types

| Type    | Description    | Example target           |
| ------- | -------------- | ------------------------ |
| `CRAFT` | Craft an item  | `DIAMOND_PICKAXE`       |
| `MINE`  | Mine a block   | `DIAMOND_ORE`           |
| `KILL`  | Kill a mob     | `ENDERMAN`              |

### Rewards (potion effects)

| Effect        | Config name         |
| ------------- | ------------------- |
| Speed         | `SPEED`           |
| Strength      | `STRENGTH`        |
| Night Vision  | `NIGHT_VISION`    |
| Resistance    | `RESISTANCE`      |
| Haste         | `FASTER_DIGGING`  |

### Example Config

```yaml
challenges:
  enabled: true
  list:
    - { type: CRAFT, target: DIAMOND_PICKAXE, amount: 1, reward: STRENGTH, description: "Craft a diamond pickaxe" }
    - { type: MINE, target: DIAMOND_ORE, amount: 5, reward: SPEED, description: "Mine 5 diamonds" }
    - { type: KILL, target: ENDERMAN, amount: 3, reward: NIGHT_VISION, description: "Kill 3 endermen" }
```

---

## 🤝 Team System

A complete team management system is integrated for all game modes (DeathSwap, BlockShuffle, DeathShuffle).

### Joining a Team

- When `game.teams-enabled: true` (set in the arena file or toggled via the lobby Hopper `PlayerConfigGUI`), players receive a **Compass**. Clicking it opens `TeamSelectGUI` to join a color team.
- Players with no team at launch are dispatched by `TeamManager` **automatically and evenly**.

### Team Game Mechanics

- **DeathSwap:** The swap happens by team (Team A and Team B trade spots). After each swap, teammates' main inventories are merged and redistributed evenly (round-robin, excluding armor and offhand).
  - **Death Penalty:** If a player dies, `1/N` of the team's combined items are removed, *and* surviving teammates' maximum health is permanently halved (min. 1 heart).
- **Block & Death Shuffle:** The score is collective. The first team member reaching the target scores for the entire team (BlockShuffle marks the whole team completed; DeathShuffle awards +1 point to the team).

---

## ⚙️ Player Configuration (Lobby)

In addition to server-wide `/ds settings`, players receive a **Hopper** in the lobby. Clicking it opens `PlayerConfigGUI` to dynamically tweak the upcoming game:
- **Swap Timer** (`±30s`), **PvP** (toggle), **Spawn Protection** (`±5s`), **Spawn Radius** (`±50`)
- **Swap Blindness Duration** (`±1s`)
- **Teams** (toggle) and **Team Size** (`±1` or dynamic)
- **Dimensions:** Enable or disable the **Nether** and **End**

---

## 🔊 Custom Sounds

Every game event can have a custom sound. The full list of Bukkit sounds is available on the [Spigot documentation](https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/Sound.html).

### Sound Events

| Config key             | Event                  |
| ---------------------- | ---------------------- |
| `game-start`         | Game start             |
| `countdown-tick`     | Countdown tick         |
| `countdown-go`       | Go! (start)            |
| `swap`               | Player swap            |
| `shuffle`            | New round              |
| `death`              | Player death           |
| `win`                | Victory                |
| `round-success`      | Round passed           |
| `round-fail`         | Round failed           |
| `challenge-complete` | Challenge completed    |
| `vote-cast`          | Vote registered        |

### Customization Format

```yaml
sounds:
  swap: { type: "entity.ghast.scream", volume: 0.5, pitch: 1.5 }
```

- **`type`**: Paper dot-notation recommended (e.g., `entity.ghast.scream`). Legacy enum names (e.g., `ENTITY_GHAST_SCREAM`) are automatically normalized by `SoundManager`.
- **`volume`**: from `0.0` (silent) to `2.0` (loud)
- **`pitch`**: from `0.5` (low) to `2.0` (high). `1.0` = normal

---

## 🛠️ Admin Dashboard

The Admin Dashboard is a GUI system accessible via `/ds admin`. It provides a complete graphical interface for managing arenas and players.

### Access

- **Command:** `/ds admin`
- **Permission required:** `deathswap.admin`
- **Player only** (not console)

### Dashboard Pages

#### 1. Main Page (`ArenaListGUI`)

Opened by `/ds admin` or `/ds admin list`.

| Element | Action |
|---------|--------|
| **Arena item** (colored concrete: Green = `RUNNING`/`STARTING`, Yellow = `WAITING`, Cyan = inactive/unloaded) | Shows status, mode, and player count |
| **Left-click** on arena | → Opens `ArenaDetailsGUI` |
| **Shift+Left-click** on arena | → Teleport to arena lobby |
| **Right-click** on arena | → Delete arena → **⚠ Confirmation required** |
| **Book** | Displays total arena count |
| **Emerald** | Creates a new arena (`arena_N`) and opens `SettingsGUI` |
| **Barrier** | Close GUI |

> **Note:** Use `/ds reload` to reload global configuration.

### 🛠️ In-Game Configuration (`SettingsGUI`)

Accessible via the **Comparator** button in `ArenaDetailsGUI`, or via `/ds settings` / `/ds admin edit <arena>`.
This menu allows modifying the arena without editing files:

- **Core:** Game mode, worlds (lobby/game via chat input), gamerules, UI mode (`RICH`/`CLEAN`)
- **Timers & Players:** Vote time, swap/round timer, max game time, `load-time`, PvP, min/max players, spawn protection/radius/min distance, blindness duration
- **Dimensions & Advanced:** Nether, End, seeds, `lightning-start`, TP/Reset commands, launch mode (`MINIMUM`/`MAXIMUM`), `debug-mode`, Shuffle pool configuration

**Status Colors (`ArenaDetailsGUI`):**

| Color | State |
|-------|-------|
| 🟡 Yellow | `WAITING` — Waiting for players |
| 🟢 Light green | `STARTING` — World loading & players are invulnerable |
| 🟩 Green | `RUNNING` — Game in progress |
| 🔴 Red | `ENDED` — Game finished |
| ⬛ Barrier | `DISABLED` — Arena disabled / unloaded |

#### 2. Arena Details (`ArenaDetailsGUI`)

| Button | Action |
|--------|--------|
| ⚔️ **Start** (Emerald, if WAITING/DISABLED) | Left: normal / Shift+Left: force start / Right: debug solo |
| 🛑 **Stop** (Barrier, if RUNNING/STARTING) | Stop the game |
| 🔮 **Force Swap** (Ender Pearl, if RUNNING) | Trigger an immediate swap |
| 💥 **Regenerate World** (TNT, if WAITING/DISABLED) | Reset via `WorldResetManager` or configured commands → **⚠ Confirmation required** |
| 👥 **Manage Players** | → Opens `PlayerListGUI` |
| ⚙️ **Settings** (Comparator) | → Opens `SettingsGUI` |
| ⬅️ **Back** | → Return to `ArenaListGUI` |

#### 3. Player List (`PlayerListGUI`)

Displays all players in the arena with their **head**, **health** (❤) and **hunger** (🍗).

| Action | Result |
|--------|--------|
| **Left-click** on a player | → Opens `PlayerActionGUI` |
| **⬅️ Back** | → Return to `ArenaDetailsGUI` |

#### 4. Player Actions (`PlayerActionGUI`)

| Button | Action | Description |
|--------|--------|-------------|
| 🔮 **Teleport** | TP admin to player | Direct teleportation |
| 📦 **View Inventory** | Opens player inventory | View/modify inventory |
| 👢 **Kick from Arena** | Send to hub | Remove from arena |
| ⛔ **Ban** | Kick + `/ban` | → **⚠ Confirmation required** |
| ⬅️ **Back** | — | Return to `PlayerListGUI` |

#### 5. Confirmation Screen (`ConfirmationGUI`)

Destructive actions (**Regenerate World**, **Delete Arena**, and **Ban**) go through a confirmation screen.

| Slot | Item | Action |
|------|------|--------|
| 11 | 🟩 **Green Wool** | **Cancel** — return |
| 13 | 💥 **TNT** | Info: description + ⚠ "This action is irreversible!" |
| 15 | 🟥 **Red Wool** | **Confirm** — executes action |

---

## 🏟️ Multi-Arenas

### Concept

Each arena is an **independent instance** with:
- Its own game world and lobby (including configurable Nether and End dimensions)
- Its own complete configuration
- Its own players and game

### Adding an Arena

**Method 1: Via file**

1. Copy `plugins/DeathSwap/arenas/example.yml` → `plugins/DeathSwap/arenas/myarena.yml`
2. Edit the values (worlds, timers, mode, etc.)
3. `/ds reload`
4. Join: `/ds join myarena`

**Method 2: Via command**

1. `/ds admin create myarena` — Creates with default values
2. `/ds admin edit myarena` — Opens GUI to configure
3. Or via `/ds admin set myarena <prop> <val>`

**Method 3: Via cloning**

1. `/ds admin clone default myarena` — Copies an existing arena
2. Modify if needed via GUI or commands

### Deleting an Arena

- **Command:** `/ds admin delete myarena` (with confirmation)
- **Manually:** Delete the file `arenas/myarena.yml` then `/ds reload`

---

## 📝 Admin Set Properties

The `/ds admin set <arena> <property> <value>` command supports the following properties:

| Property | Type | Description | Example |
| --- | --- | --- | --- |
| `lobby` | String | Lobby world | `/ds admin set default lobby world` |
| `game` | String | Game world | `/ds admin set default game world` |
| `singleworld` | Boolean | Ephemeral single-world mode | `/ds admin set default singleworld true` |
| `worldborder` | Int | WorldBorder diameter (`-1` = global, `0` = disabled) | `/ds admin set default worldborder 1500` |
| `gametype` | Enum | Game mode | `DEATHSWAP`, `DEATHSHUFFLE`, `BLOCKSHUFFLE` |
| `minplayers` | Int | Minimum players | `2` |
| `maxplayers` | Int | Maximum players | `20` |
| `uimode` | Enum | Interface mode | `RICH` or `CLEAN` |
| `loadtime` | Int | Lobby countdown before TP (sec) | `/ds admin set arena2 loadtime 5` |
| `swapmode` | Enum | Swap mode (`FIXED` or `RANDOM`) | `/ds admin set arena2 swapmode random` |
| `swapinterval` | Int | Time between swaps (`FIXED`, sec) | `/ds admin set arena2 swapinterval 300` |
| `swapmin` / `swapmax` | Int | Random swap time range (`RANDOM`, sec) | `/ds admin set arena2 swapmin 120` |
| `maxgametime` | Int | Maximum game time (sec) | `/ds admin set arena2 maxgametime 1800` |
| `spawnprotection` | Int | Spawn protection duration (sec) | `/ds admin set arena2 spawnprotection 30` |
| `swapblindnessduration` | Int | Post-swap blindness duration (sec, `0` = off) | `/ds admin set arena2 swapblindnessduration 3` |
| `roundtimeeasy` | Int | [Death/BlockShuffle] Easy round time (sec) | `/ds admin set arena2 roundtimeeasy 300` |
| `roundtimemedium` | Int | [Death/BlockShuffle] Medium round time (sec) | `/ds admin set arena2 roundtimemedium 600` |
| `roundtimehard` | Int | [Death/BlockShuffle] Hard round time (sec) | `/ds admin set arena2 roundtimehard 900` |
| `roundtimeextreme` | Int | [Death/BlockShuffle] Extreme round time (sec) | `/ds admin set arena2 roundtimeextreme 1200` |
| `pvp` | Boolean | PvP enabled | `true` / `false` |
| `nether` | Boolean | Nether enabled | `true` / `false` |
| `end` | Boolean | End enabled | `true` / `false` |
| `forcestart` | Int | Force-start delay once `min-players` reached (sec) | `/ds admin set arena2 forcestart 30` |
| `preventcancel` | Boolean | Prevent countdown cancellation after start | `/ds admin set arena2 preventcancel true` |
| `difficultymode` | Enum | [BlockShuffle] `PROGRESSIVE`, `THEMATIC_EASY`, `THEMATIC_MEDIUM`, `THEMATIC_HARD`, `THEMATIC_EXTREME`, `RANDOM`, `BALANCED` | `/ds admin set arena2 difficultymode random` |
| `maxitems` | Int | [BlockShuffle] Max blocks/items per match | `/ds admin set arena2 maxitems 10` |

---

## 🌍 World Engine, Dynamic Instances & Dependencies

### Zero external dependencies required

Starting with **v3.0.0**, DeathSwap embeds its own high-speed world reset engine (`WorldResetManager`, inspired by CyberWorldReset) along with native Paper async teleportation and chunk preloading. **Neither external CyberWorldReset nor Multiverse-Core is required.**

### Single-world mode (default: `single-world-mode: true`)

- At rest, **only the server's default world (`world`)** stays loaded in RAM.
- On match start, a dedicated ephemeral dimension (`deathswap:ds_slot_<N>`, plus Nether/End if enabled) is created with `autoSave = false`.
- Spawn chunks are asynchronously preloaded during the countdown (`load-time: 5`, radius `world-reset.preload-radius`).
- On match end, players return to the hub and the ephemeral dimension is unloaded and deleted asynchronously. Orphan cleanup runs on server startup.

### Unlimited on-the-fly dynamic instances (`dynamic-instances`)

```yaml
dynamic-instances:
  enabled: true              # Spawn as many match worlds as needed on demand
  max-concurrent-worlds: 0   # 0 = unlimited
  auto-cleanup-empty: true   # Immediately remove empty waiting dynamic lobbies
```

When a player runs `/ds join <arena>` and the template arena is busy or full, `ArenaManager.resolveJoinableArena()` automatically spawns or reuses a dynamic clone (`<arena>_2`, `<arena>_3`, ...) backed by a reusable global slot (`ds_slot_1`, `ds_slot_2`, ...).

### Invisible RAM & CPU optimizations (`world-optimization`)

```yaml
world-optimization:
  enabled: true
  world-border-size: 1500            # Diameter in blocks (0 = disabled; auto-enlarged if spawn-radius requires)
  view-distance: 7                   # Loaded chunk radius (2-32, -1 = inherit server)
  simulation-distance: 4             # Ticking chunk radius (2-32, <= view-distance)
  inject-paper-world-yml: true       # Injects optimized paper-world.yml with auto-detected _version
  chunk-sweep-interval-seconds: 30   # Unloads idle non-player chunks (max 64/sweep, 0 = off)
  mob-caps:
    enabled: true
    monster: 45
    animal: 8
    ambient: 0                       # No cave bats
    water-animal: 3
    water-ambient: 4
    water-underground: 2
    axolotl: 2
    monster-spawn-ticks: 2
```

- Each arena can override the border diameter via `world-border-size` (`-1` = inherit global, `0` = disabled).
- `inject-paper-world-yml` reads `_version` from `config/paper-world-defaults.yml` to disable spawn-chunk keeping, limit treasure map chunk generation, and reduce entity/hopper pressure.

### Dedicated multi-world mode & optional Multiverse-Core

- To use dedicated persistent worlds, set `single-world-mode: false` in `arenas/<id>.yml`:
  - `world-reset-commands: ["builtin"]`: atomic in-place reset (preserves `paper-world.yml`, moves old folder into `.world_trash` for background deletion).
  - `world-reset-commands: []`: static map (no reset).
  - Custom `;`-separated commands or the `mv` preset.
- **Multiverse-Core (4.x/5.x)** is a purely optional `softdepend` (detected via reflection for portal/spawn sync when installed).

---

## ❓ FAQ and Troubleshooting

### Plugin does not start

- Check that Java 17+ is installed (`java -version`)
- Check that **Paper 1.18.2 – 26.4.1+** (or a fork like Purpur) is used — Spigot/Bukkit are **not** supported
- Check console logs for errors

### Worlds do not load

- In single-world mode (`single-world-mode: true`, default), Multiverse is not required — ephemeral dimensions are created automatically
- In dedicated multi-world mode (`single-world-mode: false`), check that world names in `arenas/*.yml` match and that the server has write permissions to create/reset them

### Swap does not work

- Check that `timers.swap-mode` is `FIXED` or `RANDOM`
- In `RANDOM` mode, check that `swap-min` < `swap-max`
- Check that there are at least 2 players alive

### Stats are not saving

- Check that `stats.enabled: true` in `config.yml`
- Check write permissions for `plugins/DeathSwap/stats.yml`

### Regeneration does not work

- Check that `world-reset-commands` includes `"builtin"` in `config.yml` (built-in engine — no external CyberWorldReset required)
- Check write permissions for `plugins/DeathSwap/.world_trash` and check console logs
- Regeneration does not run while a game is `RUNNING`

### Sounds are not playing

- Check that `sounds.enabled: true`
- Use Paper dot-notation (`entity.enderman.teleport`); legacy enum names are normalized automatically
- Minecraft client volume must be enabled

### Cannot join an arena

- If `dynamic-instances.max-concurrent-worlds` > 0, the concurrent ephemeral world limit may have been reached
- If `dynamic-instances.enabled: false`, the arena might be full (`max-players` reached)
- You might already be in an arena (`/ds leave` first)
- Arena doesn't exist (check name with `/ds list`)

### Gamerules not applying

- Both `snake_case` and `camelCase` keys are translated automatically; make sure the gamerule exists in your Minecraft version
- Gamerules are only applied at game start

---

## 📂 Reference Configuration Files

### Default `config.yml`

```yaml
# =========================================
#   DeathSwap Configuration
# =========================================

# World players are sent to when leaving / after game ends
hub-world: "world"

# Optional custom teleport command (empty = native Paper async teleport)
teleport-command: ""

# Integrated world reset engine (inspired by CyberWorldReset)
world-reset:
  preload-radius: 1          # Chunk radius preloaded around each player spawn (1 = 3x3)
  auto-save-game-world: false # Keep false for maximum speed & zero disk-flush lag spikes

# On-the-fly dynamic arena instances (auto-created when players join a busy arena)
dynamic-instances:
  enabled: true              # true = spawn as many match worlds as needed on demand
  max-concurrent-worlds: 0   # 0 = unlimited concurrent ephemeral match worlds
  auto-cleanup-empty: true   # Immediately remove empty waiting dynamic lobbies

# Invisible RAM & performance optimizations applied to created game worlds
world-optimization:
  enabled: true
  world-border-size: 1500    # Diameter in blocks (0 = disabled; auto-enlarged if spawn-radius is wider)
  view-distance: 7           # Loaded chunk radius sent to clients (2-32, -1 = inherit server)
  simulation-distance: 4     # Ticking chunk radius (2-32, -1 = inherit server; always <= view-distance)
  inject-paper-world-yml: true # Inject optimized paper-world.yml using server's _version
  chunk-sweep-interval-seconds: 30 # Unload idle non-player chunks periodically (0 = disabled)
  mob-caps:
    enabled: true
    monster: 45
    animal: 8
    ambient: 0               # No cave bats
    water-animal: 3
    water-ambient: 4
    water-underground: 2
    axolotl: 2
    monster-spawn-ticks: 2

# Default world reset commands ("builtin" uses the integrated reset engine)
world-reset-commands:
  - "builtin"

# Default Language
language: "fr"

# Chat prefixes per game mode
prefixes:
  deathswap: "&8[&6DeathSwap&8]"
  deathshuffle: "&8[&dDeathShuffle&8]"
  blockshuffle: "&8[&bBlockShuffle&8]"

# =========================================
#   Game-start commands
# =========================================
game-start-commands: []

# =========================================
#   Features & Toggles
# =========================================

stats:
  enabled: true
  auto-save-minutes: 5

voting:
  enabled: true
  vote-time: 15
  options-count: 3

challenges:
  enabled: false # Default disabled as requested
  list:
    - { type: CRAFT, target: CRAFTING_TABLE, amount: 1, reward: SPEED, description: "Craft une table de craft" }
    - { type: MINE, target: COAL_ORE, amount: 3, reward: NIGHT_VISION, description: "Mine 3 charbons" }
    - { type: KILL, target: ZOMBIE, amount: 1, reward: STRENGTH, description: "Tue un zombie" }
    - { type: CRAFT, target: FURNACE, amount: 1, reward: FASTER_DIGGING, description: "Craft un four" }
    - { type: MINE, target: IRON_ORE, amount: 1, reward: RESISTANCE, description: "Trouve du fer" }

sounds:
  enabled: true
  game-start: { type: "entity.ender_dragon.growl", volume: 1.0, pitch: 1.0 }
  countdown-tick: { type: "block.note_block.hat", volume: 1.0, pitch: 1.0 }
  countdown-go: { type: "entity.experience_orb.pickup", volume: 1.0, pitch: 1.2 }
  swap: { type: "entity.enderman.teleport", volume: 1.0, pitch: 1.0 }
  shuffle: { type: "block.note_block.chime", volume: 1.0, pitch: 1.5 }
  death: { type: "entity.wither.death", volume: 0.5, pitch: 1.0 }
  win: { type: "ui.toast.challenge_complete", volume: 1.0, pitch: 1.0 }
  round-success: { type: "entity.player.levelup", volume: 1.0, pitch: 1.5 }
  round-fail: { type: "entity.villager.no", volume: 1.0, pitch: 0.8 }
  challenge-complete: { type: "entity.player.levelup", volume: 1.0, pitch: 1.5 }
  vote-cast:
    type: "ui.button.click"
    volume: 1.0
    pitch: 1.0

# =========================================
#   Arenas (each = independent game)
# =========================================
arenas:
  default:
    game-type: DEATHSWAP
    single-world-mode: true
    # world-border-size: -1
    game-world: "world"
    game-world-nether: "world_nether"
    game-world-end: "world_the_end"
    lobby-world: "world"
    min-players: 2
    max-players: 20
    timers:
      load-time: 5
      swap-mode: FIXED
      swap-interval: 300
      swap-min: 120
      swap-max: 420
      max-game-time: 1800
      spawn-protection: 30
      swap-blindness-duration: 3
      spawn-radius: 100
      min-player-distance: 50
      grace-period-buffer: 15
      end-game-delay: 5
      challenge-reward-duration: 30
      rtp-max-retries: 10
    round-timers:
      easy: 300
      medium: 600
      hard: 900
      extreme: 1200
    game:
      pvp-enabled: true
      nether-enabled: false
      end-enabled: false
      world-load-enabled: false
      world-unload-enabled: false
      world-load-command: "mv load %world%"
      world-unload-command: "mv unload %world%"
    seeds:
      - { seed: "-3542283819777", name: "Temple & Village" }
      - { seed: "8490605437877207559", name: "Village & Ice Spikes" }
      - { seed: "-13377777", name: "Désert & Pyramide" }
      - { seed: "123456789", name: "Île de survie" }
      - { seed: "-69420", name: "Manoir" }
```

### Example Arena (`arenas/example.yml`)

> **Note:** Copy this file to create new arenas (e.g., `default.yml`). The plugin ignores `example.yml`.

```yaml
# ==========================================
#      DEATHSWAP ARENA CONFIGURATION
# ==========================================
# ID: example
# This file serves as a reference for all settings.

# Mode de jeu : DEATHSWAP, DEATHSHUFFLE, BLOCKSHUFFLE
game-type: DEATHSWAP

# Mode solo-monde : true = seul le monde par défaut ("world") reste chargé au repos.
# Une dimension éphémère ultra-rapide est créée au lancement et supprimée en fin de partie.
single-world-mode: true
# Diamètre max du WorldBorder (-1 = valeur globale config.yml, 0 = désactivé)
world-border-size: -1

# Mondes (par défaut le monde principal du serveur, aucun Multiverse requis)
game-world: "world"
game-world-nether: "world_nether"
game-world-end: "world_the_end"
lobby-world: "world"

# Joueurs
min-players: 2
max-players: 20
ui-mode: RICH  # RICH (BossBar + ActionBar) ou CLEAN (Chat uniquement)

timers:
  load-time: 5
  swap-mode: FIXED
  swap-interval: 300
  swap-min: 120
  swap-max: 420
  max-game-time: 1800
  spawn-protection: 30

round-timers:
  easy: 300
  medium: 600
  hard: 900
  extreme: 1200

game:
  pvp-enabled: true
  nether-enabled: false
  end-enabled: false

gamerules:
  keep_inventory: "false"
  natural_health_regeneration: "false"
  mob_griefing: "true"
  show_death_messages: "true"
  show_advancement_messages: "true"
  immediate_respawn: "true"
  random_tick_speed: "3"
  spawn_mobs: "true"
  spawn_phantoms: "true"
  spawn_wandering_traders: "true"
  spawn_wardens: "true"
  spawner_blocks_work: "true"
  spawn_monsters: "true"
  drowning_damage: "true"
  fall_damage: "true"
  fire_damage: "true"
  freeze_damage: "true"

# game-start-commands:
#   - "give %player% minecraft:water_bucket"
#   - "give %player% minecraft:bread 8"

seeds:
  - seed: "-123456789"
    name: "Village Côtier"
  - seed: "987654321"
    name: "Montagnes Enneigées"
```

### Game Modes

#### `modes/deathshuffle.yml`

Contains only the `causes:` section (auto-discovered from Bukkit `EntityDamageEvent.DamageCause`, 30+ configurable causes):

```yaml
causes:
  # difficulty: 1 (Easy), 2 (Medium), 3 (Hard), 4 (Extreme)
  DROWNING:
    enabled: true
    difficulty: 1
  FALL:
    enabled: true
    difficulty: 1
  LAVA:
    enabled: true
    difficulty: 2
  # ...
```

#### `modes/blockshuffle.yml`

Contains only the `blocks:` section (auto-discovered from Bukkit `Material`, 1000+ configurable entries). `type` is `STAND` or `CRAFT`:

```yaml
blocks:
  # difficulty: 1 (Easy), 2 (Medium), 3 (Hard), 4 (Extreme)
  # type: STAND (default) or CRAFT
  DIRT:
    enabled: true
    difficulty: 1
    type: STAND
  OAK_LOG:
    enabled: true
    difficulty: 1
    type: STAND
  # ...
```

### ⚙️ Configuration Interfaces (GUIs)

*Shuffles* modes now feature advanced options available via the **"Configure Mode"** button inside the `/ds settings` GUI:

1. **Item Race** (BlockShuffle only): The first player to find/craft the item wins the round (others fail).
2. **Death Run** (DeathShuffle only): The first player to die from the specified cause wins the round (others fail).
3. **Unique Targets/Deaths**: Gives a different target/cause to each player for the round.
4. **Pool Configuration**: Edit targets (Blocks/Causes) directly in-game using the paginated menu (Left click to toggle ON/OFF, Right click to change difficulty).

---

## 🛡️ Anti-Solo Protection

To prevent a game from running indefinitely when a player is left alone (opponent forfeit or disconnect), a software protection has been implemented:

1. At startup, if the arena contains **less than 2 players**, the countdown is automatically cancelled.
2. Mid-game, if the number of alive players drops to `1`, the remaining player instantly wins and the game gracefully ends, returning them to the Hub.
3. *Exception:* Activating **`debug-mode`** in the arena settings (`/ds settings` GUI) bypasses this security and allows starting or playing a game alone (useful for testing Shuffle blocks).

---

## 🛠️ Developer API (DeathSwapAPI)

DeathSwap exposes an API through the `be.dualsfwshield.deathswap.api.DeathSwapAPI` class allowing developers to expand the plugin's functionalities.

### 1. How to register a new game mode?

1. Ensure you have `DeathSwap` as a dependency (`depend` or `softdepend`) in your `plugin.yml`.
2. Create a class extending `GameInstance` containing your game logic.
3. Register your Factory with the API during server startup:

```java
import be.dualsfwshield.deathswap.api.DeathSwapAPI;
import org.bukkit.plugin.java.JavaPlugin;

public class MyAddon extends JavaPlugin {
    @Override
    public void onEnable() {
        // Registering the new game mode
        DeathSwapAPI.registerMode(
            "MY_MODE",            // Internal ID
            "My Awesome Mode",    // Display name in GUIs
            "&8[&aMyMode&8]",     // Default chat prefix
            MyAwesomeModeInstance::new // Factory
        );
    }
}
```

Once registered, your mode is selectable via the `game-type: MY_MODE` setting inside arena configurations.

### 2. Accessing Managers & Events

The main instance `DeathSwapPlugin` allows accessing the logic core:

```java
import be.dualsfwshield.deathswap.ArenaManager;
import be.dualsfwshield.deathswap.DeathSwapPlugin;
import be.dualsfwshield.deathswap.GameInstance;
import be.dualsfwshield.deathswap.GameState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

DeathSwapPlugin plugin = (DeathSwapPlugin) Bukkit.getPluginManager().getPlugin("DeathSwap");
if (plugin == null) return;

// Resolve an existing or on-the-fly dynamic joinable arena
ArenaManager arenaManager = plugin.getArenaManager();
GameInstance instance = arenaManager.resolveJoinableArena("default");
if (instance != null && instance.getState() == GameState.WAITING) {
    instance.startGame(false); // true = debug mode (solo allowed)
}

// Record persistent win stats for a player (stats.yml)
plugin.getStatsManager().addWin(player.getUniqueId(), player.getName());

// Inspect active ephemeral worlds
int activeWorlds = plugin.getWorldResetManager().getActiveEphemeralWorldCount();
```

---

## 📝 Release Notes

### v3.0.0
- ⚡ Integrated high-speed world reset engine (`WorldResetManager`, inspired by CyberWorldReset) — zero external dependencies required
- 🌍 Single-world mode by default (`world` only at rest, ephemeral `deathswap:ds_slot_<N>` match dimensions created on launch and deleted on end)
- ♾️ Unlimited on-the-fly dynamic arena instances (`dynamic-instances`) backed by reusable global slots
- 🧠 Invisible RAM & CPU world optimizations (`world-optimization`): WorldBorder, view/simulation distance, mob caps (no cave bats), auto-injected `paper-world.yml`, periodic idle chunk sweeper
- 🚀 Full **Paper 1.18.2 – 26.4.1+** / Java 17+ backward compatibility via `util/Compat.java` (native async teleportation and spawn-chunk preloading, `load-time: 5`)
- 🛠️ New admin properties (`singleworld`, `worldborder`, `swapblindnessduration`, `forcestart`, `preventcancel`) and `game-start-commands`

### v1.0.0
- 🎮 3 game modes (DeathSwap, DeathShuffle, BlockShuffle)
- 🏟️ Multi-arena support (individual files in `arenas/`)
- 🎛️ Complete Admin Dashboard with GUI
- 📊 Statistics and leaderboards
- 🗳️ Seed voting system
- 🎯 Challenges with rewards
- 🔊 Customizable sounds
- 🎨 Two UI modes (RICH / CLEAN)
- ⚙️ In-game configurable gamerules (snake_case)
- 🌍 Configurable world regeneration
- ⚠️ Confirmation screen for destructive actions
- 🌐 French and English support

---

*Documentation for DeathSwap v3.0.0 — Plugin by [DualsFWShield](https://dualsfwshield.be)*

---

## 📜 License

This project is under a **custom license**.
See the [LICENSE.md](LICENSE.md) file for full details.

* **Usage and Modification**: Free (private or public).
* **Redistribution**: Allowed with mandatory credit.
* **Commercial Use**: Strictly prohibited without prior agreement.
