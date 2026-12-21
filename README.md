# 🎮 DeathSwap Plugin

> **[English Version](README_EN.md)**
>
> **Un plugin Minecraft professionnel** pour **Paper 1.18.2 – 26.4.1+** (et forks compatibles : Purpur, etc.) avec 3 modes de jeu, multi-arènes, dashboard admin et personnalisation complète.
>
> **Note :** Le plugin supporte le **Français** et l'**Anglais** (configurable).
>
> ⚠️ **Non compatible Spigot/Bukkit** — Le plugin utilise l'API Adventure native de Paper.
> ♻️ **Rétrocompatible Paper 1.18.2 → 26.4.1+** (Java 17/21/25) via `util/Compat.java` — traduction automatique des gamerules (`snake_case` ↔ `camelCase`), attributs, effets, enchantements, sons, `InventoryView` et disposition des dimensions (`ds_slot_*` vs `dimensions/deathswap/`).

[![Java 17+](https://img.shields.io/badge/Java-17%2B-orange)](https://adoptium.net)
[![Paper 1.18.2 - 26.4.1+](https://img.shields.io/badge/Paper-1.18.2--26.4.1%2B-blue)](https://papermc.io)
[![License](https://img.shields.io/badge/license-Custom-yellow)](LICENSE.md)

---

## ✨ Fonctionnalités

### 🕹️ 3 Modes de Jeu

| Mode                   | Description                                                                                                 |
| ---------------------- | ----------------------------------------------------------------------------------------------------------- |
| **DeathSwap**    | Les joueurs sont échangés aléatoirement. Piège la zone avant le swap !                                  |
| **DeathShuffle** | Meurs de la bonne façon pour survivre ! (Causes éditables en jeu via GUI, inclut sous-mode "Death Run" & "Morts Uniques") |
| **BlockShuffle** | Trouve et tiens-toi ou craft le bon bloc ! (Blocs éditables en jeu via GUI, inclut sous-mode "Item Race" & "Cibles Uniques") |

### 🤝 Système d'Équipes

- **Coopération Totale :** Jouez à tous les modes en équipe !
- **Choix d'Équipe :** Quand `game.teams-enabled: true` (modifiable aussi via le Hopper `PlayerConfigGUI` dans le lobby), les joueurs reçoivent une **Boussole** ouvrant `TeamSelectGUI` pour choisir une couleur. Auto-équilibrage actif si aucune équipe n'est choisie.
- **DeathSwap Coop :** Les équipes swapent ensemble ! L'inventaire principal est fusionné et redistribué équitablement à chaque swap (hors armure et main secondaire). Si un coéquipier meurt, ses alliés perdent définitivement la moitié de leur vie max (min. 1 cœur) et une fraction du butin partagé s'évapore.
- **Block & Death Shuffle :** Score commun et progression coopérative en équipe.

### 🏟️ Multi-Arènes & Mondes Éphémères

- Chaque arène est **indépendante** (monde, joueurs, config, timers)
- **Mode solo-monde (par défaut) :** aucun plugin externe requis — seul le monde principal du serveur (`world`) reste chargé au repos ; une dimension éphémère (`deathswap:ds_slot_<N>`) est créée au lancement et supprimée en fin de partie
- **Instances dynamiques à la volée illimitées** (`dynamic-instances.enabled: true`) : rejoindre une arène occupée ou pleine crée ou réutilise automatiquement un clone dynamique (`<template>_2`, etc.) avec son propre monde éphémère, nettoyé automatiquement lorsqu'il est vide ou terminé
- **Optimisations RAM & CPU invisibles** (`world-optimization`) : WorldBorder configurable, view/simulation distance par monde, mob caps ajustés (sans chauves-souris), injection automatique de `paper-world.yml`, et déchargement périodique des chunks inactifs
- Configuration par arène via des fichiers individuels dans `plugins/DeathSwap/arenas/`

### 🎛️ Dashboard Admin (`/ds admin`)

- Vue d'ensemble de toutes les arènes (`ArenaListGUI`)
- Configuration complète en jeu (`SettingsGUI`) : Mondes, Gamerules, Timers, Mode de lancement, etc.
- Force start/stop de jeux et swap forcé
- Régénération de monde (moteur intégré inspiré de CyberWorldReset, ou Multiverse/commandes custom)
- Gestion des joueurs (kick, ban, teleport, inventaire)

### 🔧 Personnalisation Profonde

- **UI Mode** : RICH (BossBar + ActionBar) ou CLEAN (chat uniquement)
- **Gamerules** : Configurable en jeu via GUI ou commandes (`snake_case` et `camelCase` automatiquement traduits selon la version MC).
- **Sons** : Chaque événement sonore est configurable (notation pointée Paper, fallback sur les anciens noms enum)
- **Seeds** : Système de vote par boutons cliquables dans le chat avec seeds prédéfinies et isolation par arène via `custom-arena-seed-only`.
- **Modes Shuffle Avancés** : GUI en jeu pour (dés)activer les blocs/causes, sous-modes "Course d'Item", "Death Run", "Cibles uniques", etc. Auto-découverte des nouveaux Blocs/Causes au lancement.
- **Anti-Solo Protection**: Prévention logicielle interdisant qu'un seul joueur soit bloqué indéfiniment. Fin automatique ou annulation du compte à rebours (`debug-mode` pour tester en solo).
- **Mondes Optionnels & Dimensions** : Support natif Paper du **Nether** et de **l'End** (dimensions éphémères en mode solo-monde ou mondes dédiés en mode multi-mondes — Multiverse optionnel). Accès aux réglages de dimensions depuis le `PlayerConfigGUI`.
- **Démarrage Éclair** : Option `game.lightning-start` pour réduire les délais d'attente au minimum.
- **Moteur de Reset Intégré & Préchargement Async** : Moteur inspiré de CyberWorldReset intégré directement dans `WorldResetManager` — déplacement atomique vers `.world_trash` avec suppression asynchrone en arrière-plan, `autoSave=false`, et préchargement asynchrone des chunks de spawn en parallèle du compte à rebours (`load-time: 5`).
- **Commandes de Départ (`game-start-commands`)** : Commandes console exécutées au lancement après téléportation (kits de départ, placeholders `%player%`, `%arena%`, `%world%`, etc.).
- **API Custom Modes** : Intégration de `DeathSwapAPI.registerMode()` permettant aux développeurs tiers d'ajouter leurs propres modes de jeux via un plugin addon.
- **Challenges** : Craft, mine, kill avec récompenses (DeathSwap)
- **Commandes Configurables** : Téléportation et Reset de monde 100% configurables (TP async natif Paper / moteur intégré par défaut, support Vanilla/autres plugins)
- **Localisation** : Messages en Français et Anglais

### 📊 Statistiques

- Kills, morts, victoires, temps de survie, parties jouées
- Leaderboards par catégorie (`/ds top`)
- Sauvegarde auto dans un fichier YAML unique (`plugins/DeathSwap/stats.yml`)

---

## 📥 Installation

### Prérequis

| Composant       | Version | Requis                                                                |
| --------------- | ------- | --------------------------------------------------------------------- |
| Java            | 17+     | ✅ (Java 17 / 21 / 25)                                                |
| Paper (ou fork) | 1.18.2 – 26.4.1+ | ✅ Paper, Purpur, etc. — **pas** Spigot/Bukkit               |
| Multiverse-Core | 4.x/5.x | ⬜ Optionnel (gestion des mondes/TP native Paper intégrée)            |
| CyberWorldReset | —       | ✅ Intégré directement dans le plugin (aucun plugin externe requis)   |

### Installation

```bash
# 1. Build le plugin
mvn clean package

# 2. Copie le JAR dans le serveur
cp target/DeathSwap-3.0.0.jar /chemin/serveur/plugins/

# 3. Redémarre le serveur
# Les fichiers config.yml et arenas/example.yml seront générés automatiquement
```

### Configuration rapide

1. Place `DeathSwap-3.0.0.jar` dans `plugins/` et redémarre ton serveur **Paper 1.18.2 – 26.4.1+**
2. `config.yml` et `arenas/default.yml` (migrée automatiquement depuis `config.yml`) sont générés en **mode solo-monde** (`world` uniquement — aucun Multiverse ni CyberWorldReset requis)
3. Les joueurs peuvent lancer `/ds join` immédiatement : un monde de partie éphémère optimisé est créé à la volée et supprimé en fin de partie
4. *(Optionnel)* Personnalise les arènes via `/ds admin`, `/ds settings` ou `plugins/DeathSwap/arenas/<id>.yml` (ou passe `single-world-mode: false` pour des mondes dédiés persistants)

---

## 📋 Commandes

### Joueur

| Commande                      | Description                                | Permission         |
| ----------------------------- | ------------------------------------------ | ------------------ |
| `/ds join [arène]`         | Rejoindre une arène (défaut: `default` ; clone dynamique auto si occupée et `dynamic-instances.enabled: true`) | `deathswap.play` |
| `/ds leave`                 | Quitter la partie en cours                 | `deathswap.play` |
| `/ds stats [joueur]`        | Voir les statistiques                      | `deathswap.play` |
| `/ds top [catégorie]`      | Classement (wins/kills/deaths/time/games)  | `deathswap.play` |
| `/ds vote <arène> <choix>` | Voter pour un seed                         | `deathswap.play` |
| `/ds help`                  | Affiche les commandes principales en chat  | `deathswap.play` |
| `/ds help gui`              | Ouvrir le menu d'aide visuel               | `deathswap.play` |
| `/ds list`                  | Liste des arènes, statut et mondes éphémères actifs | `deathswap.play` |
| `/ds tp <joueur>`           | TP vers un joueur (spectateur uniquement)  | `deathswap.play` |

### Admin

| Commande                                         | Description                                        | Permission          |
| ------------------------------------------------ | -------------------------------------------------- | ------------------- |
| `/ds start [debug]`                             | Lancer le jeu (debug = 1 joueur min)               | `deathswap.admin` |
| `/ds stop [arène]`                             | Arrêter une arène                                | `deathswap.admin` |
| `/ds swapnow`                                   | Forcer un swap immédiat                           | `deathswap.admin` |
| `/ds reload`                                    | Recharger la configuration                         | `deathswap.admin` |
| `/ds language <lang>`                           | Changer la langue du plugin (`fr` / `en`)          | `deathswap.admin` |
| `/ds settings`                                  | Ouvrir le GUI Settings de l'arène courante        | `deathswap.admin` |
| `/ds help commands`                             | Affiche les commandes admin en chat                | `deathswap.admin` |
| `/ds admin`                                     | Ouvrir le Dashboard Admin (`ArenaListGUI`)         | `deathswap.admin` |
| `/ds admin list`                                | Lister les arènes (`ArenaListGUI`)                 | `deathswap.admin` |
| `/ds admin create <nom>`                        | Créer une nouvelle arène                          | `deathswap.admin` |
| `/ds admin edit <arène>`                       | Ouvrir le GUI Settings d'une arène               | `deathswap.admin` |
| `/ds admin delete <nom>`                        | Supprimer une arène (avec confirmation)           | `deathswap.admin` |
| `/ds admin clone <src> <dst>`                   | Cloner une arène                                  | `deathswap.admin` |
| `/ds admin save`                                | Sauvegarder la configuration globale               | `deathswap.admin` |
| `/ds admin set <arène> <prop> <val>`           | Modifier une propriété d'arène                   | `deathswap.admin` |
| `/ds admin gamerule <arène> set/remove <r> [v]` | Modifier les gamerules                             | `deathswap.admin` |
| `/ds admin command <arène> tp/reset <val>`      | Configurer TP (`default`/`none`/cmd) ou Reset (`builtin`/`internal`/`cwr`, `mv`, `none`, ou cmds `;`) | `deathswap.admin` |

> **Alias :** `/deathswap` fonctionne aussi à la place de `/ds`

---

## ⚙️ Configuration

### Structure des fichiers

```
plugins/DeathSwap/
├── config.yml              # Config globale (hub, world-reset, dynamic-instances, world-optimization, sons, stats, votes, challenges)
├── messages_fr.yml         # Messages en français (Lang)
├── messages_en.yml         # Messages en anglais (Lang)
├── seeds.yml               # Pool global de seeds prédéfinies
├── stats.yml               # Statistiques joueurs (fichier YAML unique)
├── arenas/
│   ├── example.yml         # Arène de référence (ignorée par le plugin)
│   ├── default.yml         # Arène "default" (migrée automatiquement au premier lancement)
│   └── arena2.yml          # Autres arènes...
└── modes/
    ├── blockshuffle.yml    # Blocs/items configurables pour BlockShuffle
    └── deathshuffle.yml    # Causes de mort configurables pour DeathShuffle
```

### `config.yml` (Configuration globale)

<details>
<summary><b>📂 Voir la configuration globale commentée</b></summary>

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

### Fichier arène (`arenas/<id>.yml`)

  <details>
  <summary><b>📂 Voir la configuration d'arène commentée (example.yml)</b></summary>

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

### Seeds Globaux (`seeds.yml`)

Les arènes peuvent utiliser leurs propres seeds (comme montré ci-dessus) ou piocher dans le fichier global `seeds.yml`. 
Ce fichier contient une grande collection de seeds par défaut (Villages, Temples, etc.) pour éviter d'avoir la même map à chaque partie.

```yaml
seeds:
  - seed: '8214184745'
    name: Portail en ruine & Temple Jungle 001
  - seed: '8554217320'
    name: Bateau & Portail 001
```

### 🏟️ Ajouter une arène

**Méthode 1 : Via fichier** — Copiez `arenas/example.yml` → `arenas/monarene.yml`, modifiez les valeurs, puis `/ds reload`.

**Méthode 2 : Via commande** — `/ds admin create monarene` puis éditez via le GUI Settings.

**Méthode 3 : Via clonage** — `/ds admin clone default monarene` pour dupliquer une arène existante.

---

## 🔐 Permissions

| Permission          | Description          | Défaut         |
| ------------------- | -------------------- | --------------- |
| `deathswap.play`  | Jouer au DeathSwap   | `true` (tous) |
| `deathswap.admin` | Accès admin complet | `op`          |

---

## 🎨 Modes d'Interface (UI Modes)

### RICH (défaut)

- **BossBar** pour le timer de swap/round
- **ActionBar** pour les infos en temps réel
- Titres visuels pour les events

### CLEAN

- Informations uniquement en **chat**
- Idéal pour les serveurs légers ou les joueurs qui préfèrent moins de HUD

Modifiable via :

- Fichier arène → `ui-mode: RICH` ou `CLEAN`
- In-game → GUI Settings (`/ds settings` ou `/ds admin edit <arène>`)

---

## 📊 Statistiques & Leaderboards

### Catégories trackées

| Stat            | Commande           |
| --------------- | ------------------ |
| Victoires       | `/ds top wins`   |
| Kills           | `/ds top kills`  |
| Morts           | `/ds top deaths` |
| Temps de jeu    | `/ds top time`   |
| Parties jouées | `/ds top games`  |

### Stockage

- Fichier YAML unique : `plugins/DeathSwap/stats.yml`
- Sauvegarde auto configurable (`stats.auto-save-minutes`) et à l'arrêt du plugin

---

## 🎯 Challenges (DeathSwap uniquement)

Types disponibles :

- **CRAFT** – Fabriquer un objet
- **MINE** – Miner un bloc
- **KILL** – Tuer un mob

Récompenses = effets de potion (`SPEED`, `STRENGTH`, `NIGHT_VISION`, etc.)

Active-les dans `config.yml` → `challenges.enabled: true`

---

## 🗳️ Système de Vote

Quand activé, les joueurs votent pour un seed avant le début de la partie :

1. Le système propose `X` seeds aléatoires (configurable)
2. Les joueurs cliquent sur les **boutons interactifs dans le chat** (`/ds vote <arène> <choix>`)
3. Le seed gagnant est utilisé pour la génération du monde

---

## 🔊 Sons Personnalisés

Chaque événement sonore est configurable dans `config.yml` → `sounds.*`

| Événement             | Clé config            |
| ----------------------- | ---------------------- |
| Début de partie        | `game-start`         |
| Tick countdown          | `countdown-tick`     |
| Go !                    | `countdown-go`       |
| Swap                    | `swap`               |
| Shuffle (nouveau round) | `shuffle`            |
| Mort                    | `death`              |
| Victoire                | `win`                |
| Round réussi           | `round-success`      |
| Round échoué          | `round-fail`         |
| Challenge complété    | `challenge-complete` |
| Vote enregistré        | `vote-cast`          |

Désactive tous les sons : `sounds.enabled: false`

---

## 🛠️ Dashboard Admin

Accessible via `/ds admin` ou `/ds admin list` (permission `deathswap.admin`), qui ouvre **`ArenaListGUI`**.

### Navigation

```
📋 Liste des Arènes (ArenaListGUI)
├── 🏟️ [Arène] (clic gauche → Détails, Shift+clic gauche → TP lobby, clic droit → Supprimer ⚠)
│   ├── ⚔️ Démarrer (clic gauche / Shift+gauche force / clic droit debug) ou 🛑 Arrêter
│   ├── 🔮 Swap forcé (si RUNNING) / 💥 Régénérer Monde (si WAITING/DISABLED → ⚠ Confirmation)
│   ├── ⚙️ Paramètres (SettingsGUI — Comparator)
│   └── 👥 Gérer Joueurs (PlayerListGUI)
│       └── 👤 Actions Joueur (PlayerActionGUI)
│           ├── 🔮 Téléporter
│           ├── 📦 Voir Inventaire
│           ├── 👢 Kick de l'Arène
│           └── ⛔ Bannir du Serveur → ⚠ Confirmation
├── 📘 Infos nombre d'arènes (Book)
├── 🟢 Créer une arène (Emerald → crée arena_N et ouvre SettingsGUI)
└── ❌ Fermer (Barrier)
```

> 💡 Les actions destructives (**Régénérer Monde**, **Supprimer Arène** et **Bannir**) passent par `ConfirmationGUI` ("Êtes-vous sûr ?"). Pour recharger la config, utilisez `/ds reload`.

---

## 🏗️ Architecture du Projet

```
src/main/java/be/dualsfwshield/deathswap/
├── DeathSwapPlugin.java      # Classe principale
├── GameInstance.java          # Logique de jeu (base)
├── GameState.java             # États (WAITING/STARTING/RUNNING/ENDED/DISABLED)
├── GameType.java              # Classe extensible de modes de jeu (API)
├── DifficultyMode.java        # Enum difficulté (PROGRESSIVE/THEMATIC/RANDOM/BALANCED)
├── SwapMode.java              # Enum FIXED/RANDOM
├── UIMode.java                # Enum RICH/CLEAN
├── SeedEntry.java             # Record seed prédéfini
├── ArenaManager.java          # Gestion multi-arènes & instances dynamiques à la volée
├── ConfigManager.java         # Configuration YAML
├── TeamManager.java           # Gestion des équipes (couleurs, auto-balance, pénalités)
├── api/
│   └── DeathSwapAPI.java      # API publique pour modes customs
├── commands/
│   └── DeathSwapCommand.java  # Toutes les commandes /ds
├── gui/
│   ├── AdminGUI.java          # Dashboard admin
│   ├── ArenaListGUI.java      # Liste des arènes
│   ├── ArenaDetailsGUI.java   # Détails arène
│   ├── SettingsGUI.java       # Settings par arène
│   ├── GamerulesGUI.java      # Gamerules en jeu
│   ├── SwapTimerGUI.java      # Timer de swap
│   ├── BlockShuffleGUI.java   # Config blocs BlockShuffle
│   ├── DeathShuffleGUI.java   # Config causes DeathShuffle
│   ├── PlayerConfigGUI.java   # Config joueur au lobby (Hopper)
│   ├── TeamSelectGUI.java     # Sélection d'équipe (Boussole)
│   ├── PlayerListGUI.java     # Liste joueurs
│   ├── PlayerActionGUI.java   # Actions joueur
│   ├── ConfirmationGUI.java   # Confirmation actions destructives
│   ├── HelpGUI.java           # Menu d'aide visuel
│   └── GuiUtils.java          # Utilitaires GUI
├── listeners/
│   ├── GameListener.java      # Events Bukkit (mort, dégâts, etc.)
│   ├── LobbyListener.java     # Events lobby
│   ├── ReadyListener.java     # Toggle prêt dans le lobby
│   ├── ChatInputListener.java # Saisie texte via chat
│   └── SpectatorListener.java # Events spectateurs
├── modes/
│   ├── DeathShuffleInstance.java
│   ├── DeathShuffleListener.java
│   ├── BlockShuffleInstance.java
│   └── BlockShuffleListener.java
├── world/
│   ├── WorldResetManager.java  # Moteur de reset intégré (solo-monde éphémère, pool de slots, optimisations RAM)
│   └── WorldResetListener.java # Routage portails & protection respawn des mondes éphémères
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
    ├── Compat.java            # Rétrocompatibilité Paper 1.18.2 → 26.4.1+
    └── Lang.java              # Gestion i18n (FR/EN)
```

---

## 📄 Documentation Complète

📖 Voir [WIKI.md](WIKI.md) pour la documentation technique complète.

---

## 🏗️ Diagrammes

### Architecture Simplifiée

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

### Diagramme de Classes Complet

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

## 💻 API Développeurs (Custom Modes)

DeathSwap expose une API simple permettant aux développeurs tiers d'enregistrer leurs propres modes de jeux !
Vous avez besoin de créer une classe qui hérite de `GameInstance` et d'appeler `DeathSwapAPI.registerMode()`.

```java
import be.dualsfwshield.deathswap.api.DeathSwapAPI;

// Dans le onEnable() de votre plugin addon:
DeathSwapAPI.registerMode(
    "MY_CUSTOM_MODE",            // ID Interne
    "My Custom Mode",            // Nom d'affichage
    "&8[&aMyMode&8]",            // Préfixe Chat (format &)
    MyCustomGameInstance::new    // Factory (Constructor Reference)
);
```

Vous pourrez alors écrire `game-type: MY_CUSTOM_MODE` dans vos arènes `/plugins/DeathSwap/arenas/arena1.yml`.

---

## 👤 Auteur

- **DualsFWShield** — [dualsfwshield.be](https://dualsfwshield.be) — [GitHub](https://github.com/DualsFWShield)

---

## 📝 Licence

Ce projet est sous licence personnalisée.

- **Utilisation et modification** : Libres (privé ou public).
- **Redistribution** : Autorisée avec crédit obligatoire.
- **Usage commercial** : Strictement interdit sans accord (voir [LICENSE.md](LICENSE.md)).
