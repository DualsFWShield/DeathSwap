# 🎮 DeathSwap Plugin

> **[Version Française](README.md)**
>
> **A professional Minecraft plugin** for **Paper 1.18.2 – 26.4.1+** (and compatible forks: Purpur, etc.) with 3 game modes, multi-arenas, admin dashboard and full customization.
>
> **Note:** The plugin supports **French** and **English** (configurable).
>
> ⚠️ **Not compatible with Spigot/Bukkit** — The plugin uses Paper's native Adventure API.
> ♻️ **Backward-compatible with Paper 1.18.2 → 26.4.1+** (Java 17/21/25) via `util/Compat.java` — automatic translation of gamerules (`snake_case` ↔ `camelCase`), attributes, effects, enchantments, sounds, `InventoryView`, and dimension layout (`ds_slot_*` vs `dimensions/deathswap/`).

[![Java 17+](https://img.shields.io/badge/Java-17%2B-orange)](https://adoptium.net)
[![Paper 1.18.2 - 26.4.1+](https://img.shields.io/badge/Paper-1.18.2--26.4.1%2B-blue)](https://papermc.io)
[![License](https://img.shields.io/badge/license-Custom-yellow)](LICENSE.md)

---

## ✨ Features

### 🕹️ 3 Game Modes

| Mode | Description |
| ---------------------- | --------------------------------------------------------------------------------------------------------- |
| **DeathSwap** | Players are randomly swapped. Trap the area before the swap! |
| **DeathShuffle** | Die the right way to survive! (Causes editable in-game via GUI, includes "Death Run" & "Unique Causes" sub-modes) |
| **BlockShuffle** | Find and stand or craft the correct block! (Blocks editable in-game via GUI, includes "Item Race" & "Unique Targets" sub-modes) |

### 🤝 Team System

- **Full Cooperation:** Play all modes as a team!
- **Team Selection:** When `game.teams-enabled: true` (also toggleable via the lobby Hopper `PlayerConfigGUI`), players receive a **Compass** opening `TeamSelectGUI` to join a color. Auto-balancing is active if no team is selected.
- **Coop DeathSwap:** Teams swap together! Main inventories are merged and redistributed evenly after each swap (armor and offhand excluded). If a teammate dies, surviving allies permanently lose half their max health (min. 1 heart) and a fraction of shared loot evaporates.
- **Block & Death Shuffle:** Shared scoring and cooperative progression within the team.

### 🏟️ Multi-Arenas & Ephemeral Worlds

- Each arena is **independent** (world, players, config, timers)
- **Single-world mode (default):** zero external plugins required — only the server's default world (`world`) stays loaded at rest; an ephemeral dimension (`deathswap:ds_slot_<N>`) is created on match start and deleted when it ends
- **Unlimited on-the-fly dynamic instances** (`dynamic-instances.enabled: true`): joining a busy or full arena automatically spawns or reuses a dynamic clone (`<template>_2`, etc.) with its own ephemeral world, auto-cleaned when empty or finished
- **Invisible RAM & CPU optimizations** (`world-optimization`): configurable WorldBorder, per-world view/simulation distance, lowered mob caps (no cave bats), auto-injected `paper-world.yml`, and periodic idle chunk sweeper
- Per-arena configuration via individual files in `plugins/DeathSwap/arenas/`

### 🎛️ Admin Dashboard (`/ds admin`)

- Overview of all arenas (`ArenaListGUI`)
- Full in-game configuration (`SettingsGUI`): Worlds, Gamerules, Timers, Launch Mode, etc.
- Force start/stop games and force swap
- World regeneration (built-in engine inspired by CyberWorldReset, or Multiverse/custom commands)
- Player management (kick, ban, teleport, inventory)

### 🔧 Deep Customization

- **UI Mode**: RICH (BossBar + ActionBar) or CLEAN (chat only)
- **Gamerules**: Configurable in-game via GUI or commands (`snake_case` and `camelCase` automatically translated per MC version)
- **Sounds**: Every sound event is configurable (Paper dot-notation, automatic fallback for legacy enum names)
- **Seeds**: Voting system via clickable chat buttons with predefined seeds and exclusive arena isolation via `custom-arena-seed-only`
- **Advanced Shuffle Modes**: In-game GUI to toggle blocks/causes, sub-modes "Item Race", "Death Run", "Unique Targets", etc. Auto-discovery of new Blocks/Causes on launch.
- **Anti-Solo Protection**: Software prevention stopping one player from getting stuck alone forever. Aborts countdown or forces win (`debug-mode` bypasses this for solo testing).
- **Optional Worlds & Dimensions**: Native Paper support for the **Nether** and **End** (ephemeral dimensions in single-world mode, or dedicated worlds in multi-world mode — Multiverse optional). Access dimension settings right from `PlayerConfigGUI`.
- **Lightning Start**: Option `game.lightning-start` to reduce wait delays to a minimum.
- **Built-in Reset Engine & Async Preloading**: CyberWorldReset-inspired engine built directly into `WorldResetManager` — atomic move to `.world_trash` with async background deletion, `autoSave=false`, and async spawn-chunk preloading overlapped with the countdown (`load-time: 5`).
- **Game-Start Commands (`game-start-commands`)**: Console commands executed on game start after teleportation (starter kits, placeholders `%player%`, `%arena%`, `%world%`, etc.).
- **API Custom Modes**: Integration of `DeathSwapAPI.registerMode()` allowing third-party developers to add their own game modes via an addon plugin.
- **Challenges**: Craft, mine, kill with rewards (DeathSwap)
- **Configurable Commands**: Teleportation and World Reset fully configurable (native Paper async TP / built-in engine by default, Vanilla/other plugins support)
- **Localization**: Messages in French and English

### 📊 Statistics

- Kills, deaths, wins, survival time, games played
- Leaderboards by category (`/ds top`)
- Auto-save in a single YAML file (`plugins/DeathSwap/stats.yml`)

---

## 📥 Installation

### Prerequisites

| Component       | Version | Required                                                            |
| --------------- | ------- | ------------------------------------------------------------------- |
| Java            | 17+     | ✅ (Java 17 / 21 / 25)                                              |
| Paper (or fork) | 1.18.2 – 26.4.1+ | ✅ Paper, Purpur, etc. — **not** Spigot/Bukkit             |
| Multiverse-Core | 4.x/5.x | ⬜ Optional (native Paper world management & async TP built in)     |
| CyberWorldReset | —       | ✅ Integrated directly into the plugin (no external plugin needed)  |

### Installation

```bash
# 1. Build the plugin
mvn clean package

# 2. Copy the JAR to the server
cp target/DeathSwap-3.0.0.jar /path/to/server/plugins/

# 3. Restart the server
# config.yml and arenas/example.yml will be generated automatically
```

### Quick Setup

1. Drop `DeathSwap-3.0.0.jar` into `plugins/` and restart your **Paper 1.18.2 – 26.4.1+** server
2. `config.yml` and `arenas/default.yml` (auto-migrated from `config.yml`) are generated in **single-world mode** (`world` only — no Multiverse or CyberWorldReset required)
3. Players can run `/ds join` immediately: an optimized ephemeral match world is created on the fly and deleted at match end
4. *(Optional)* Customize arenas via `/ds admin`, `/ds settings`, or `plugins/DeathSwap/arenas/<id>.yml` (or set `single-world-mode: false` for dedicated persistent multi-world setups)

---

## 📋 Commands

### Player

| Command                       | Description                               | Permission         |
| ----------------------------- | ----------------------------------------- | ------------------ |
| `/ds join [arena]`          | Join an arena (default: `default`; auto-spawns dynamic clone if busy and `dynamic-instances.enabled: true`) | `deathswap.play` |
| `/ds leave`                  | Leave the current game                    | `deathswap.play` |
| `/ds stats [player]`         | View statistics                           | `deathswap.play` |
| `/ds top [category]`         | Leaderboard (wins/kills/deaths/time/games)| `deathswap.play` |
| `/ds vote <arena> <choice>`  | Vote for a seed                           | `deathswap.play` |
| `/ds help`                   | Display main commands in chat             | `deathswap.play` |
| `/ds help gui`               | Open the visual help menu                 | `deathswap.play` |
| `/ds list`                   | List arenas, status, and active ephemeral worlds | `deathswap.play` |
| `/ds tp <player>`            | TP to a player (spectator only)           | `deathswap.play` |

### Admin

| Command                                          | Description                                        | Permission          |
| ------------------------------------------------ | -------------------------------------------------- | ------------------- |
| `/ds start [debug]`                             | Start game (debug = 1 player min)                  | `deathswap.admin` |
| `/ds stop [arena]`                              | Stop an arena                                      | `deathswap.admin` |
| `/ds swapnow`                                   | Force an immediate swap                            | `deathswap.admin` |
| `/ds reload`                                    | Reload configuration                               | `deathswap.admin` |
| `/ds language <lang>`                           | Change plugin language (`fr` / `en`)               | `deathswap.admin` |
| `/ds settings`                                  | Open Settings GUI for current arena                | `deathswap.admin` |
| `/ds help commands`                             | Display admin commands in chat                     | `deathswap.admin` |
| `/ds admin`                                     | Open the Admin Dashboard (`ArenaListGUI`)          | `deathswap.admin` |
| `/ds admin list`                                | List arenas (`ArenaListGUI`)                       | `deathswap.admin` |
| `/ds admin create <name>`                       | Create a new arena                                 | `deathswap.admin` |
| `/ds admin edit <arena>`                        | Open Settings GUI for an arena                     | `deathswap.admin` |
| `/ds admin delete <name>`                       | Delete an arena (with confirmation)                | `deathswap.admin` |
| `/ds admin clone <src> <dst>`                   | Clone an arena                                     | `deathswap.admin` |
| `/ds admin save`                                | Save global configuration                          | `deathswap.admin` |
| `/ds admin set <arena> <prop> <val>`            | Modify an arena property                           | `deathswap.admin` |
| `/ds admin gamerule <arena> set/remove <r> [v]` | Modify gamerules                                   | `deathswap.admin` |
| `/ds admin command <arena> tp/reset <val>`      | Configure TP (`default`/`none`/cmd) or Reset (`builtin`/`internal`/`cwr`, `mv`, `none`, or `;`-separated cmds) | `deathswap.admin` |

> **Alias:** `/deathswap` works as well instead of `/ds`

---

## ⚙️ Configuration

### File Structure

```
plugins/DeathSwap/
├── config.yml              # Global config (hub, world-reset, dynamic-instances, world-optimization, sounds, stats, votes, challenges)
├── messages_fr.yml         # French messages (Lang)
├── messages_en.yml         # English messages (Lang)
├── seeds.yml               # Global predefined seeds pool
├── stats.yml               # Player statistics (single YAML file)
├── arenas/
│   ├── example.yml         # Reference arena (ignored by the plugin)
│   ├── default.yml         # "default" arena (auto-migrated on first boot)
│   └── arena2.yml          # Additional arenas...
└── modes/
    ├── blockshuffle.yml    # Configurable blocks/items for BlockShuffle
    └── deathshuffle.yml    # Configurable death causes for DeathShuffle
```

### `config.yml` (Global Configuration)

<details>
<summary><b>📂 View the commented global configuration</b></summary>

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
#   Arenas (each = independent game)
# =========================================
arenas:
  default:
    # --- Game Type ---
    # DEATHSWAP, DEATHSHUFFLE, BLOCKSHUFFLE
    game-type: DEATHSWAP

    # --- Single-World Mode ---
    # true: keep only the default server world ("world") loaded at rest;
    #       a temporary ephemeral dimension is created for the game and deleted on end.
    single-world-mode: true
    # Optional per-arena world border diameter (-1 = inherit global, 0 = disabled)
    # world-border-size: -1

    # --- Worlds ---
    game-world: "world"
    game-world-nether: "world_nether"
    game-world-end: "world_the_end"
    lobby-world: "world"

    # --- Player Limits ---
    min-players: 2
    max-players: 20

    # --- Timers (seconds) ---
    timers:
      load-time: 5               # Lobby countdown overlapped with async world reset & preload
      swap-mode: FIXED           # FIXED or RANDOM
      swap-interval: 300         # FIXED mode: exact interval (seconds)
      swap-min: 120              # RANDOM mode: minimum interval
      swap-max: 420              # RANDOM mode: maximum interval
      max-game-time: 1800        # Max game duration (30 min)
      spawn-protection: 30       # Invulnerability at start (seconds)
      swap-blindness-duration: 3 # Duration of blindness upon swapping (0 to disable)
      spawn-radius: 100
      min-player-distance: 50
      grace-period-buffer: 15
      end-game-delay: 5
      challenge-reward-duration: 30
      rtp-max-retries: 10

    # --- Round Timers (DeathShuffle / BlockShuffle) ---
    round-timers:
      easy: 300
      medium: 600
      hard: 900
      extreme: 1200

    # --- Game Rules ---
    game:
      pvp-enabled: true          # false = players can't hit each other, but can attack mobs
      nether-enabled: false
      end-enabled: false
      # World management (only needed for legacy dedicated multi-world setups)
      world-load-enabled: false            # Integrated reset handles loading automatically
      world-unload-enabled: false          # Ephemeral single-world dimension auto-unloads on game end
      world-load-command: "mv load %world%"     # %world% = world name placeholder
      world-unload-command: "mv unload %world%"

    # --- Seeds ---
    seeds:
      - { seed: "-3542283819777", name: "Temple & Village" }
      - { seed: "8490605437877207559", name: "Village & Ice Spikes" }
      - { seed: "-13377777", name: "Désert & Pyramide" }
      - { seed: "123456789", name: "Île de survie" }
      - { seed: "-69420", name: "Manoir" }
```

</details>

### Arena File (`arenas/<id>.yml`)

  <details>
  <summary><b>📂 View the commented arena configuration (example.yml)</b></summary>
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

# ==========================================
#                 TIMERS
# ==========================================
timers:
  load-time: 5            # Compte à rebours en parallèle du reset + préchargement async (secondes)
  swap-mode: FIXED        # FIXED (fixe) ou RANDOM (aléatoire)
  swap-interval: 300      # Temps entre les swaps (si FIXED)
  swap-min: 120           # Minimum temps de swap (si RANDOM)
  swap-max: 420           # Maximum temps de swap (si RANDOM)
  max-game-time: 1800     # Durée max de la partie (secondes). 0 = Illimité.
  spawn-protection: 30    # Invulnérabilité au début (secondes)

# ==========================================
#              ROUND TIMERS
# ==========================================
# Utilisés uniquement pour DeathShuffle / BlockShuffle
round-timers:
  easy: 300
  medium: 600
  hard: 900
  extreme: 1200

# ==========================================
#              GAME RULES
# ==========================================
game:
  pvp-enabled: true
  nether-enabled: false
  end-enabled: false

# Règles classiques Minecraft (format Snake Case 1.21+)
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

# ==========================================
#           GAME-START COMMANDS
# ==========================================
# Commandes console exécutées au lancement de la partie, après la
# téléportation des joueurs. %player% = exécutée pour chaque joueur,
# sinon exécutée une seule fois. Placeholders : %player%, %uuid%,
# %arena%, %world%, %players%, %player_count%.
# Sans cette clé, la liste globale de config.yml est utilisée.
# Kit de départ, par exemple :
# game-start-commands:
#   - "give %player% minecraft:water_bucket"
#   - "give %player% minecraft:bread 8"

# ==========================================
#           STRUCTURES (SEEDS)
# ==========================================
# Liste des seeds disponibles pour la génération du monde
seeds:
  - seed: "-123456789"
    name: "Village Côtier"
  - seed: "987654321"
    name: "Montagnes Enneigées"
```

</details>

### Global Seeds (`seeds.yml`)

Arenas can either use their own seeds (as shown above) or draw from the global `seeds.yml` file. 
This file contains a very large collection of default seeds (Villages, Temples, etc.) to ensure a fresh map structure for each game.

```yaml
seeds:
  - seed: '8214184745'
    name: Ruined Portal & Jungle Temple 001
  - seed: '8554217320'
    name: Shipwreck & Portal 001
```

### 🏟️ Adding an Arena

**Method 1: Via file** — Copy `arenas/example.yml` → `arenas/myarena.yml`, edit the values, then `/ds reload`.

**Method 2: Via command** — `/ds admin create myarena` then edit via the Settings GUI.

**Method 3: Via cloning** — `/ds admin clone default myarena` to duplicate an existing arena.

---

## 🔐 Permissions

| Permission          | Description         | Default         |
| ------------------- | ------------------- | --------------- |
| `deathswap.play`  | Play DeathSwap      | `true` (all)  |
| `deathswap.admin` | Full admin access   | `op`          |

---

## 🎨 Interface Modes (UI Modes)

### RICH (default)

- **BossBar** for swap/round timer
- **ActionBar** for real-time info
- Visual titles for events

### CLEAN

- Information via **chat** only
- Ideal for lightweight servers or players who prefer less HUD

Modifiable via:

- Arena file → `ui-mode: RICH` or `CLEAN`
- In-game → Settings GUI (`/ds settings` or `/ds admin edit <arena>`)

---

## 📊 Statistics & Leaderboards

### Tracked Stats

| Stat         | Command            |
| ------------ | ------------------ |
| Wins         | `/ds top wins`   |
| Kills        | `/ds top kills`  |
| Deaths       | `/ds top deaths` |
| Play time    | `/ds top time`   |
| Games played | `/ds top games`  |

### Storage

- Single YAML file: `plugins/DeathSwap/stats.yml`
- Configurable auto-save (`stats.auto-save-minutes`) and on plugin shutdown

---

## 🎯 Challenges (DeathSwap only)

Available types:

- **CRAFT** – Craft an item
- **MINE** – Mine a block
- **KILL** – Kill a mob

Rewards = potion effects (`SPEED`, `STRENGTH`, `NIGHT_VISION`, etc.)

Enable in `config.yml` → `challenges.enabled: true`

---

## 🗳️ Voting System

When enabled, players vote for a seed before the game starts:

1. The system proposes `X` random seeds (configurable)
2. Players click interactive **chat buttons** (`/ds vote <arena> <choice>`)
3. The winning seed is used for world generation

---

## 🔊 Custom Sounds

Every sound event is configurable in `config.yml` → `sounds.*`

| Event              | Config key             |
| -------------------- | ---------------------- |
| Game start           | `game-start`         |
| Countdown tick       | `countdown-tick`     |
| Go!                  | `countdown-go`       |
| Swap                 | `swap`               |
| Shuffle (new round)  | `shuffle`            |
| Death                | `death`              |
| Win                  | `win`                |
| Round success        | `round-success`      |
| Round fail           | `round-fail`         |
| Challenge completed  | `challenge-complete` |
| Vote cast            | `vote-cast`          |

Disable all sounds: `sounds.enabled: false`

---

## 🛠️ Admin Dashboard

Accessible via `/ds admin` or `/ds admin list` (permission `deathswap.admin`), which opens **`ArenaListGUI`**.

### Navigation

```
📋 Arena List (ArenaListGUI)
├── 🏟️ [Arena] (left-click → Details, Shift+left-click → TP lobby, right-click → Delete ⚠)
│   ├── ⚔️ Start (left normal / Shift+left force / right debug) or 🛑 Stop
│   ├── 🔮 Force Swap (if RUNNING) / 💥 Regenerate World (if WAITING/DISABLED → ⚠ Confirmation)
│   ├── ⚙️ Settings (SettingsGUI — Comparator)
│   └── 👥 Manage Players (PlayerListGUI)
│       └── 👤 Player Actions (PlayerActionGUI)
│           ├── 🔮 Teleport
│           ├── 📦 View Inventory
│           ├── 👢 Kick from Arena
│           └── ⛔ Ban from Server → ⚠ Confirmation
├── 📘 Arena count info (Book)
├── 🟢 Create Arena (Emerald → creates arena_N and opens SettingsGUI)
└── ❌ Close (Barrier)
```

> 💡 Destructive actions (**Regenerate World**, **Delete Arena**, and **Ban**) go through `ConfirmationGUI` ("Are you sure?"). Use `/ds reload` to reload the configuration.

---

## 🏗️ Project Architecture

```
src/main/java/be/dualsfwshield/deathswap/
├── DeathSwapPlugin.java      # Main class
├── GameInstance.java          # Game logic (base)
├── GameState.java             # States (WAITING/STARTING/RUNNING/ENDED/DISABLED)
├── GameType.java              # Extensible game mode registry class (API)
├── DifficultyMode.java        # Difficulty enum (PROGRESSIVE/THEMATIC/RANDOM/BALANCED)
├── SwapMode.java              # FIXED/RANDOM enum
├── UIMode.java                # RICH/CLEAN enum
├── SeedEntry.java             # Predefined seed record
├── ArenaManager.java          # Multi-arena & on-the-fly dynamic instance management
├── ConfigManager.java         # YAML configuration
├── TeamManager.java           # Team management (colors, auto-balance, penalties)
├── api/
│   └── DeathSwapAPI.java      # Public API for custom modes
├── commands/
│   └── DeathSwapCommand.java  # All /ds commands
├── gui/
│   ├── AdminGUI.java          # Admin dashboard
│   ├── ArenaListGUI.java      # Arena list
│   ├── ArenaDetailsGUI.java   # Arena details
│   ├── SettingsGUI.java       # Per-arena settings
│   ├── GamerulesGUI.java      # In-game gamerules
│   ├── SwapTimerGUI.java      # Swap timer
│   ├── BlockShuffleGUI.java   # BlockShuffle blocks config
│   ├── DeathShuffleGUI.java   # DeathShuffle causes config
│   ├── PlayerConfigGUI.java   # Player lobby config (Hopper)
│   ├── TeamSelectGUI.java     # Team selection (Compass)
│   ├── PlayerListGUI.java     # Player list
│   ├── PlayerActionGUI.java   # Player actions
│   ├── ConfirmationGUI.java   # Destructive action confirmation
│   ├── HelpGUI.java           # Visual help menu
│   └── GuiUtils.java          # GUI utilities
├── listeners/
│   ├── GameListener.java      # Bukkit events (death, damage, etc.)
│   ├── LobbyListener.java     # Lobby events
│   ├── ReadyListener.java     # Ready toggle in lobby
│   ├── ChatInputListener.java # Text input via chat
│   └── SpectatorListener.java # Spectator events
├── modes/
│   ├── DeathShuffleInstance.java
│   ├── DeathShuffleListener.java
│   ├── BlockShuffleInstance.java
│   └── BlockShuffleListener.java
├── world/
│   ├── WorldResetManager.java  # Integrated reset engine (ephemeral single-world, slot pool, RAM optimizations)
│   └── WorldResetListener.java # Portal routing & respawn protection for ephemeral worlds
├── stats/
│   ├── PlayerStats.java
│   ├── StatsManager.java
│   └── LeaderboardManager.java
├── challenges/
│   ├── Challenge.java
│   ├── ChallengeManager.java
│   └── ChallengeListener.java
├── vote/
│   └── VoteManager.java
├── sounds/
│   └── SoundManager.java
└── util/
    ├── Compat.java            # Paper 1.18.2 → 26.4.1+ compatibility bridge
    └── Lang.java              # i18n management (FR/EN)
```

---

## 📄 Full Documentation

📖 See [WIKI_EN.md](WIKI_EN.md) for the complete technical documentation.

---

## 🏗️ Diagrams

### Simplified Architecture

```mermaid
graph TD
    Plugin[DeathSwapPlugin] --> CM[ConfigManager]
    Plugin --> AM[ArenaManager]
    Plugin --> WRM[WorldResetManager]
    Plugin --> CMD[DeathSwapCommand]
    Plugin --> L[Listeners]
    Plugin --> Lang[Lang - i18n]
  
    AM --> GI[GameInstance]
    GI --> BSI[BlockShuffleInstance]
    GI --> DSI[DeathShuffleInstance]
  
    GI --> WRM
    GI --> VM[VoteManager]
    GI --> CHM[ChallengeManager]
    GI --> SM[SoundManager]
    GI --> STM[StatsManager]
  
    CMD --> AM
    CMD --> GUIs
  
    L --> AM
    L --> GI
    WRL[WorldResetListener] --> WRM
```

### Complete Class Diagram

```mermaid
classDiagram
    class DeathSwapPlugin {
        +onEnable()
        +onDisable()
        +getArenaManager()
        +getConfigManager()
        +getWorldResetManager()
        +getStatsManager()
        +getSoundManager()
        +getTeamSelectGUI()
        +getPlayerConfigGUI()
        +getHelpGUI()
    }
  
    class ConfigManager {
        +load()
        +save()
        +saveArena()
        +createArena()
        +deleteArena()
        +cloneArena()
        +getArenaConfig()
    }
  
    class ArenaManager {
        -Map~String, GameInstance~ arenas
        +initArenas()
        +getArena(id)
        +resolveJoinableArena(id)
        +unregisterDynamicArena(id)
        +getPlayerArena(player)
        +reload()
    }

    class WorldResetManager {
        +resetArenaWorlds()
        +cleanupEphemeralWorld()
        +applyWorldOptimizations()
        +getActiveEphemeralWorldCount()
    }
  
    class GameInstance {
        -GameState state
        -Set~Player~ players
        +joinLobby()
        +startGame(debug)
        +stopGame()
        +performSwap()
        +removePlayer()
    }
  
    class BlockShuffleInstance {
        +startNextRound()
        +onPlayerStandOnBlock()
    }
  
    class DeathShuffleInstance {
        +startNextRound()
        +onPlayerDeath()
    }
  
    class Listeners {
        <<Group>>
        +GameListener
        +LobbyListener
        +ReadyListener
        +SpectatorListener
        +ChatInputListener
        +BlockShuffleListener
        +DeathShuffleListener
        +WorldResetListener
    }
  
    class Managers {
        <<Group>>
        +VoteManager
        +ChallengeManager
        +SoundManager
        +StatsManager
        +LeaderboardManager
        +TeamManager
    }
  
    class GUIs {
        <<Group>>
        +AdminGUI
        +ArenaListGUI
        +ArenaDetailsGUI
        +SettingsGUI
        +GamerulesGUI
        +SwapTimerGUI
        +BlockShuffleGUI
        +DeathShuffleGUI
        +PlayerConfigGUI
        +TeamSelectGUI
        +PlayerListGUI
        +PlayerActionGUI
        +ConfirmationGUI
        +HelpGUI
    }

    DeathSwapPlugin --> ConfigManager
    DeathSwapPlugin --> ArenaManager
    DeathSwapPlugin --> WorldResetManager
    DeathSwapPlugin --> Managers
    DeathSwapPlugin --> GUIs
  
    ArenaManager --> GameInstance
    GameInstance <|-- BlockShuffleInstance
    GameInstance <|-- DeathShuffleInstance
  
    GameInstance --> WorldResetManager
    GameInstance --> Managers
  
    Listeners --> ArenaManager
    Listeners --> GameInstance
```

---

## 💻 Developer API (Custom Modes)

DeathSwap exposes a simple API that allows third-party developers to register their own game modes natively!
You simply need to create a class extending `GameInstance` and call `DeathSwapAPI.registerMode()`.

```java
import be.dualsfwshield.deathswap.api.DeathSwapAPI;

// Inside your addon plugin's onEnable():
DeathSwapAPI.registerMode(
    "MY_CUSTOM_MODE",            // Internal ID
    "My Custom Mode",            // Display Name
    "&8[&aMyMode&8]",            // Chat Prefix (& format)
    MyCustomGameInstance::new    // Factory (Constructor Reference)
);
```

You can then use `game-type: MY_CUSTOM_MODE` in any of your `/plugins/DeathSwap/arenas/arena1.yml`.

---

## 👤 Author

- **DualsFWShield** — [dualsfwshield.be](https://dualsfwshield.be) — [GitHub](https://github.com/DualsFWShield)

---

## 📝 License

This project is under a custom license.

- **Usage and Modification**: Free (private or public).
- **Redistribution**: Allowed with mandatory credit.
- **Commercial Use**: Strictly prohibited without prior agreement (see [LICENSE.md](LICENSE.md)).
