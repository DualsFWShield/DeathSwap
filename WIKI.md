# 📚 DeathSwap — Wiki Technique (Français)

> **[English Wiki](WIKI_EN.md)**
>
> Documentation technique complète du plugin DeathSwap pour **Paper 1.18.2 – 26.4.1+** (et forks compatibles : Purpur, etc.). Compilé pour **Java 17+** (`api-version: '1.18'`).
>
> ⚠️ **Non compatible Spigot/Bukkit** — Le plugin utilise l'API Adventure native de Paper.

---

## 📋 Table des Matières

- [Commandes Complètes](#-commandes-complètes)
- [Configuration Détaillée](#️-configuration-détaillée)
- [Système de Permissions](#-permissions)
- [Modes d'Interface (UI)](#-modes-dinterface)
- [Gamerules](#-gamerules)
- [Seeds & Vote](#-seeds--vote)
- [Statistiques](#-statistiques)
- [Challenges](#-challenges)
- [Système d'Équipes](#-système-déquipes)
- [Configuration du Joueur (Lobby)](#️-configuration-du-joueur-lobby)
- [Sons Personnalisés](#-sons-personnalisés)
- [Dashboard Admin](#️-dashboard-admin)
- [Multi-Arènes](#️-multi-arènes)
- [Propriétés Admin Set](#-propriétés-admin-set)
- [Moteur de Mondes, Instances Dynamiques & Dépendances](#-moteur-de-mondes-instances-dynamiques--dépendances)
- [FAQ et Dépannage](#-faq-et-dépannage)
- [Configuration de Référence](#-fichiers-de-configuration-de-référence)
- [Protection Anti-Solo](#️-protection-anti-solo)
- [API Développeur](#️-api-développeur-deathswapapi)
- [Notes de Version](#-notes-de-version)
- [Licence](#-licence)

---

## 📋 Commandes Complètes

### Commandes Joueur

| Commande                      | Description                                     | Permission         |
| ----------------------------- | ----------------------------------------------- | ------------------ |
| `/ds join [arène]`         | Rejoint une arène (`default` par défaut ; clone dynamique auto si occupée et `dynamic-instances.enabled: true`) | `deathswap.play` |
| `/ds leave`                 | Quitte la partie en cours                       | `deathswap.play` |
| `/ds stats [joueur]`        | Affiche les statistiques                        | `deathswap.play` |
| `/ds top [catégorie]`      | Classement (wins/kills/deaths/time/games)       | `deathswap.play` |
| `/ds vote <arène> <choix>` | Vote pour un seed                               | `deathswap.play` |
| `/ds help`                  | Aide principale en chat                         | `deathswap.play` |
| `/ds help gui`              | Ouvre le menu d'aide visuel (GUI)               | `deathswap.play` |
| `/ds list`                  | Liste les arènes, leur statut et le nombre de mondes éphémères actifs | `deathswap.play` |
| `/ds tp <joueur>`           | TP vers un joueur (spectateur uniquement)       | `deathswap.play` |

### Commandes Admin

| Commande                                         | Description                                   | Permission          |
| ------------------------------------------------ | --------------------------------------------- | ------------------- |
| `/ds start [debug]`                             | Lance la partie (debug = 1 joueur min)        | `deathswap.admin` |
| `/ds stop [arène]`                             | Arrête une arène                             | `deathswap.admin` |
| `/ds swapnow`                                   | Force un swap immédiat                       | `deathswap.admin` |
| `/ds reload`                                    | Recharge la configuration complète            | `deathswap.admin` |
| `/ds language <lang>`                           | Change la langue du plugin (`fr` / `en`)      | `deathswap.admin` |
| `/ds settings`                                  | Ouvre le GUI Settings de l'arène courante    | `deathswap.admin` |
| `/ds help commands`                             | Affiche les commandes admin en chat           | `deathswap.admin` |
| `/ds admin`                                     | Ouvre le Dashboard Admin (`ArenaListGUI`)     | `deathswap.admin` |
| `/ds admin list`                                | Liste les arènes (`ArenaListGUI`)             | `deathswap.admin` |
| `/ds admin create <nom>`                        | Crée une arène                               | `deathswap.admin` |
| `/ds admin edit <arène>`                       | Ouvre le GUI Settings d'une arène            | `deathswap.admin` |
| `/ds admin delete <nom>`                        | Supprime une arène (confirmation requise)     | `deathswap.admin` |
| `/ds admin clone <src> <dst>`                   | Clone une arène                               | `deathswap.admin` |
| `/ds admin save`                                | Sauvegarde la configuration globale            | `deathswap.admin` |
| `/ds admin set <arène> <prop> <val>`           | Modifie une propriété d'arène               | `deathswap.admin` |
| `/ds admin gamerule <arène> set <r> <v>`       | Ajouter/modifier une gamerule                 | `deathswap.admin` |
| `/ds admin gamerule <arène> remove <r>`        | Supprimer une gamerule                        | `deathswap.admin` |
| `/ds admin command <arène> tp <commande>`      | Changer la commande de TP (ou `default`/`none`) | `deathswap.admin` |
| `/ds admin command <arène> reset <preset>`     | Changer le reset : `builtin`, `internal`, `cwr` (moteur intégré), `mv`, `none` ou custom (séparées par `;`) | `deathswap.admin` |

> **Alias :** `/deathswap` fonctionne aussi.

---

## ⚙️ Configuration Détaillée

### Fichier `config.yml` (Global)

Le `config.yml` stocke les paramètres globaux. Au premier démarrage, toute section `arenas.*` présente dans le `config.yml` par défaut (notamment `default`) est automatiquement migrée dans `plugins/DeathSwap/arenas/<id>.yml` puis retirée de `config.yml`.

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

### Structure des arènes

```
plugins/DeathSwap/arenas/
├── example.yml     ← Référence uniquement (ignoré par le plugin)
├── default.yml     ← Arène "default"
├── arena2.yml      ← Autre arène...
└── ...
```

Chaque fichier `.yml` contient la configuration **complète** d'une arène :

```yaml
game-type: DEATHSWAP          # DEATHSWAP, DEATHSHUFFLE, BLOCKSHUFFLE
single-world-mode: true       # true = dimension éphémère à la volée, false = monde dédié persistant
world-border-size: -1         # -1 = valeur globale config.yml, 0 = désactivé
game-world: "world"           # Monde de jeu
game-world-nether: "world_nether"
game-world-end: "world_the_end"
lobby-world: "world"          # Monde de lobby
min-players: 2
max-players: 20
ui-mode: RICH                 # RICH ou CLEAN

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
  # Options avancées (optionnelles) :
  # lightning-start: false
  # teams-enabled: false
  # team-size: 0
  # debug-mode: false

# Options de lancement (optionnelles) :
# launch-mode: MINIMUM # MINIMUM ou MAXIMUM
# force-start-delay: 30
# prevent-cancel-after-countdown: false

# Surcharges par arène (optionnelles) :
# teleport-command: ""
# world-reset-commands: ["builtin"]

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

# Commandes console exécutées au lancement de la partie, après la
# téléportation des joueurs. %player% = exécutée pour chaque joueur,
# sinon exécutée une seule fois. Placeholders : %player%, %uuid%,
# %arena%, %world%, %players%, %player_count%. Sans cette clé, la liste
# globale game-start-commands de config.yml est utilisée ; [] la désactive
# pour cette arène. Kit de départ, par exemple :
# game-start-commands:
#   - "give %player% minecraft:water_bucket"
#   - "give %player% minecraft:bread 8"

# ==========================================
#           STRUCTURES (SEEDS)
# ==========================================
seeds:
  - seed: "-123456789"
    name: "Village Côtier"
  - seed: "987654321"
    name: "Montagnes Enneigées"
```

---

## 🔐 Permissions

| Permission          | Description          | Défaut         |
| ------------------- | -------------------- | --------------- |
| `deathswap.play`  | Jouer au DeathSwap   | `true` (tous) |
| `deathswap.admin` | Accès admin complet | `op`          |

### Détails

- **`deathswap.play`** : Donne accès à `join`, `leave`, `stats`, `top`, `vote`, `help`, `help gui`, `list`, `tp`.
- **`deathswap.admin`** : Donne accès à **tout** : `start`, `stop`, `swapnow`, `reload`, `language`, `settings`, `help commands`, `admin` et tous ses sous-commandes.

---

## 🎨 Modes d'Interface

| Mode        | BossBar | ActionBar | Chat | Titres |
| ----------- | ------- | --------- | ---- | ------ |
| **RICH**  | ✅       | ✅         | ✅    | ✅      |
| **CLEAN** | ❌       | ❌         | ✅    | ❌      |

- **RICH** (défaut) : Expérience immersive avec BossBar pour les timers, ActionBar pour les infos, et Titres pour les événements (swap, mort, victoire).
- **CLEAN** : Tout en chat. Idéal pour les serveurs légers.

Modifiable via :
- Fichier arène : `ui-mode: RICH`
- GUI Settings : `/ds settings` ou `/ds admin edit <arène>`
- Commande : `/ds admin set <arène> uimode CLEAN`

---

## 🎮 Gamerules

Les gamerules Minecraft sont configurables **par arène** — les formats **snake_case** (1.21.11+/26.x) et **camelCase** (1.18.2–1.21.10) sont automatiquement traduits par `util/Compat.java`.

### Gamerules par défaut

| Gamerule | Valeur | Description |
| --- | --- | --- |
| `keep_inventory` | `false` | Garder l'inventaire à la mort |
| `natural_health_regeneration` | `false` | Régénération naturelle de la vie |
| `mob_griefing` | `true` | Griefing des mobs |
| `show_death_messages` | `true` | Affichage des messages de mort |
| `show_advancement_messages` | `true` | Annonce des progrès |
| `immediate_respawn` | `true` | Réapparition immédiate |
| `respawn_radius` | `0` | Rayon de respawn |
| `random_tick_speed` | `3` | Vitesse de random tick |
| `advance_time` | `true` | Cycle jour/nuit |
| `advance_weather` | `true` | Cycle météo |
| `send_command_feedback` | `false` | Retour des commandes |
| `log_admin_commands` | `false` | Logs des commandes admin |
| `reduced_debug_info` | `false` | Infos F3 réduites |
| `locatorBar` | `false` | Barre de localisation |

> Les règles de spawn (`spawn_mobs`, `spawn_monsters`, `spawn_phantoms`, `spawn_wandering_traders`, `spawn_wardens`, `spawner_blocks_work`), de drops (`entity_drops`, `mob_drops`, `block_drops`) et de dégâts (`drowning_damage`, `fall_damage`, `fire_damage`, `freeze_damage`) sont toutes à `true` par défaut.

### Modifier en jeu

1. **GUI** : `/ds settings` → Section Gamerules → Cliquer pour toggle
2. **Commande Set** : `/ds admin gamerule <arène> set <règle> <valeur>`
3. **Commande Remove** : `/ds admin gamerule <arène> remove <règle>`

> **Info :** Les clés en `snake_case` (ex: `keep_inventory`) et `camelCase` (ex: `keepInventory`) sont toutes deux reconnues et converties automatiquement selon la version du serveur.

---

## 🌱 Seeds & Vote

### Seeds prédéfinis

Chaque arène peut contenir une liste de seeds dans son fichier de configuration :

```yaml
seeds:
  - { seed: "-3542283819777", name: "Temple & Village" }
  - { seed: "8490605437877207559", name: "Village & Ice Spikes" }
  - { seed: "-13377777", name: "Désert & Pyramide" }
```

### Seeds Globaux (`seeds.yml`)

Si une arène n'a pas de seeds ou pour enrichir vos parties, vous pouvez configurer une grande liste de seeds globaux dans `seeds.yml`.
Ceux-ci seront ajoutés au pool de choix au démarrage.

```yaml
seeds:
  - seed: "8214184745"
    name: "Portail en ruine & Temple Jungle 001"
  - seed: "8554217320"
    name: "Bateau & Portail 001"
```

### Système de vote

Quand `voting.enabled: true` dans `config.yml` :

1. Au lancement, le système choisit aléatoirement `options-count` seeds
2. Les joueurs votent via des **boutons cliquables dans le chat** (`/ds vote <arène> <choix>`) pendant `vote-time` secondes
3. Le seed gagnant est utilisé pour la génération du monde

Si aucun seed n'est défini dans l'arène ou en global (ou si désactivé), un seed aléatoire classique est généré.

> **Note :** Il est possible d'isoler une arène pour qu'elle n'utilise **que** ses propres seeds locaux en activant l'option `custom-arena-seed-only` dans `/ds settings`.

---

## 📊 Statistiques

### Catégories

| Statistique (`/ds top`) | Clé YAML | Description |
| --- | --- | --- |
| `wins` | `wins` | Nombre de victoires |
| `kills` | `kills` | Nombre de kills |
| `deaths` | `deaths` | Nombre de morts |
| `games` / `games_played` | `games-played` | Nombre de parties jouées |
| `time` / `survival_time` | `survival-time` | Temps de survie total (secondes) |

### Commandes

- `/ds stats` — Voir ses propres stats
- `/ds stats <joueur>` — Voir les stats d'un autre joueur
- `/ds top [catégorie]` — Classement global

### Stockage

- Fichier YAML **unique** : `plugins/DeathSwap/stats.yml`
- Sauvegarde automatique toutes les `stats.auto-save-minutes` minutes et à l'arrêt du plugin

---

## 🎯 Challenges

> Mode **DeathSwap uniquement**

### Types de challenges

| Type    | Description          | Exemple target           |
| ------- | -------------------- | ------------------------ |
| `CRAFT` | Fabriquer un objet   | `DIAMOND_PICKAXE`       |
| `MINE`  | Miner un bloc        | `DIAMOND_ORE`           |
| `KILL`  | Tuer un mob          | `ENDERMAN`              |

### Récompenses (effets de potion)

| Effet          | Nom config         |
| -------------- | ------------------- |
| Vitesse        | `SPEED`           |
| Force          | `STRENGTH`        |
| Vision Nocturne | `NIGHT_VISION`    |
| Résistance    | `RESISTANCE`      |
| Célérité     | `FASTER_DIGGING`  |

### Exemple config

```yaml
challenges:
  enabled: true
  list:
    - { type: CRAFT, target: DIAMOND_PICKAXE, amount: 1, reward: STRENGTH, description: "Craft une pioche en diamant" }
    - { type: MINE, target: DIAMOND_ORE, amount: 5, reward: SPEED, description: "Mine 5 diamants" }
    - { type: KILL, target: ENDERMAN, amount: 3, reward: NIGHT_VISION, description: "Tue 3 endermen" }
```

---

## 🤝 Système d'Équipes

Une gestion d'équipe complète est intégrée pour tous les modes de jeu (DeathSwap, BlockShuffle, DeathShuffle).

### Rejoindre une équipe

- Lorsque `game.teams-enabled: true` (configurable dans l'arène ou via le Hopper `PlayerConfigGUI` dans le lobby), les joueurs reçoivent une **Boussole**. Un clic ouvre `TeamSelectGUI` pour rejoindre une équipe de couleur.
- Les joueurs sans équipe lors du démarrage sont répartis via le `TeamManager` **automatiquement et équitablement**.

### Mécaniques de jeu en Équipe

- **DeathSwap :** Le swap s'effectue par équipe (l'équipe A et l'équipe B échangent). À chaque swap, l'inventaire principal des membres est fusionné et redistribué équitablement (round-robin, hors armure et main secondaire).
  - **Pénalité de Mort :** Si un joueur meurt, `1/N` des objets combinés de l'équipe disparaît *et* la vie maximale des survivants baisse définitivement de moitié (min. 1 cœur).
- **Block & Death Shuffle :** Le score est collectif. Le premier membre atteignant la cible valide le point global de l'équipe (BlockShuffle marque toute l'équipe comme complétée ; DeathShuffle ajoute +1 point à l'équipe).

---

## ⚙️ Configuration du Joueur (Lobby)

Outre les réglages du `/ds settings` de l'arène, les joueurs reçoivent un **Hopper** dans leur inventaire dans le lobby. Il ouvre `PlayerConfigGUI` pour ajuster dynamiquement la partie :
- **Timer de Swap** (`±30s`), **PvP** (toggle), **Protection au Spawn** (`±5s`), **Rayon de Spawn** (`±50`)
- **Durée de Cécité au Swap** (`±1s`)
- **Équipes** (toggle) et **Taille d'équipe** (`±1` ou dynamique)
- **Dimensions :** Activer/désactiver le **Nether** et l'**End**

---

## 🔊 Sons Personnalisés

Chaque événement du jeu peut avoir un son personnalisé. La liste complète des sons Bukkit est disponible sur la [documentation Spigot](https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/Sound.html).

### Événements sonores

| Son config            | Événement                |
| ---------------------- | ----------------------- |
| `game-start`         | Début de partie         |
| `countdown-tick`     | Tick du countdown       |
| `countdown-go`       | Go ! (début)           |
| `swap`               | Swap entre joueurs      |
| `shuffle`            | Nouveau round           |
| `death`              | Mort d'un joueur       |
| `win`                | Victoire                |
| `round-success`      | Round réussi           |
| `round-fail`         | Round échoué          |
| `challenge-complete` | Challenge complété    |
| `vote-cast`          | Vote enregistré        |

### Format de personnalisation

```yaml
sounds:
  swap: { type: "entity.ghast.scream", volume: 0.5, pitch: 1.5 }
```

- **`type`** : notation pointée Paper recommandée (ex: `entity.ghast.scream`). Les anciens noms enum (ex: `ENTITY_GHAST_SCREAM`) sont automatiquement normalisés par `SoundManager`.
- **`volume`** : de `0.0` (silencieux) à `2.0` (fort)
- **`pitch`** : de `0.5` (grave) à `2.0` (aigu). `1.0` = normal

---

## 🛠️ Dashboard Admin

Le Dashboard Admin est un système de GUI accessible via `/ds admin`. Il fournit une interface graphique complète pour gérer les arènes et les joueurs.

### Accès

- **Commande :** `/ds admin`
- **Permission requise :** `deathswap.admin`
- **Joueur uniquement** (pas console)

### Pages du Dashboard

#### 1. Page Principale (`ArenaListGUI`)

Accessible via `/ds admin` ou `/ds admin list`.

| Élément | Action |
|---------|--------|
| **Item arène** (béton coloré : Vert = `RUNNING`/`STARTING`, Jaune = `WAITING`, Cyan = inactive/non chargée) | Affiche statut, mode et nombre de joueurs |
| **Clic gauche** sur arène | → Ouvre `ArenaDetailsGUI` |
| **Shift+Clic gauche** sur arène | → Téléporte au lobby de l'arène |
| **Clic droit** sur arène | → Supprime l'arène → **⚠ Confirmation requise** |
| **Livre (`Book`)** | Affiche le nombre total d'arènes |
| **Émeraude (`Emerald`)** | Crée une arène (`arena_N`) et ouvre `SettingsGUI` |
| **Barrier** | Fermer le GUI |

> **Note :** Pour recharger la configuration globale, utilisez `/ds reload`.

### 🛠️ Configuration en jeu (`SettingsGUI`)

Accessible via le bouton **Comparator** dans `ArenaDetailsGUI`, ou via `/ds settings` / `/ds admin edit <arène>`.
Ce menu permet de modifier l'arène sans toucher aux fichiers :

- **Base :** Mode de jeu, mondes (lobby/jeu via saisie chat), gamerules, UI mode (`RICH`/`CLEAN`)
- **Timers & Joueurs :** Temps de vote, timer de swap/round, durée max, `load-time`, PvP, min/max joueurs, protection/rayon/distance min de spawn, durée de cécité
- **Dimensions & Avancé :** Nether, End, seeds, `lightning-start`, commandes TP/Reset, mode de lancement (`MINIMUM`/`MAXIMUM`), `debug-mode`, configuration des pools Shuffle

**Couleurs de statut (`ArenaDetailsGUI`) :**

| Couleur | État |
|---------|------|
| 🟡 Jaune | `WAITING` — En attente de joueurs |
| 🟢 Vert clair | `STARTING` — Le monde charge & les joueurs sont invulnérables |
| 🟩 Vert | `RUNNING` — Partie en cours |
| 🔴 Rouge | `ENDED` — Partie terminée |
| ⬛ Barrier | `DISABLED` — Arène désactivée / non chargée |

#### 2. Détails de l'Arène (`ArenaDetailsGUI`)

| Bouton | Action |
|--------|--------|
| ⚔️ **Démarrer** (Émeraude, si WAITING/DISABLED) | Clic gauche : normal / Shift+gauche : force / Clic droit : debug solo |
| 🛑 **Arrêter** (Barrier, si RUNNING/STARTING) | Arrête la partie |
| 🔮 **Swap forcé** (Ender Pearl, si RUNNING) | Déclenche un swap immédiat |
| 💥 **Régénérer Monde** (TNT, si WAITING/DISABLED) | Reset via `WorldResetManager` ou commandes configurées → **⚠ Confirmation requise** |
| 👥 **Gérer Joueurs** | → Ouvre `PlayerListGUI` |
| ⚙️ **Paramètres** (Comparator) | → Ouvre `SettingsGUI` |
| ⬅️ **Retour** | → Retour à `ArenaListGUI` |

#### 3. Liste des Joueurs (`PlayerListGUI`)

Affiche tous les joueurs dans l'arène avec leur **tête**, leur **vie** (❤) et leur **faim** (🍗).

| Action | Résultat |
|--------|----------|
| **Clic gauche** sur un joueur | → Ouvre `PlayerActionGUI` |
| **⬅️ Retour** | → Retour à `ArenaDetailsGUI` |

#### 4. Actions Joueur (`PlayerActionGUI`)

| Bouton | Action | Description |
|--------|--------|-------------|
| 🔮 **Téléporter** | TP l'admin vers le joueur | Téléportation directe |
| 📦 **Voir Inventaire** | Ouvre l'inventaire du joueur | Voir/modifier l'inventaire |
| 👢 **Kick de l'Arène** | Renvoie au hub | Retire de l'arène |
| ⛔ **Bannir** | Kick + `/ban` | → **⚠ Confirmation requise** |
| ⬅️ **Retour** | — | Retour à `PlayerListGUI` |

#### 5. Écran de Confirmation (`ConfirmationGUI`)

Les actions destructives (**Régénérer Monde**, **Supprimer Arène** et **Bannir**) passent par un écran de confirmation.

| Slot | Item | Action |
|------|------|--------|
| 11 | 🟩 **Laine verte** | **Annuler** — retour |
| 13 | 💥 **TNT** | Info : description + ⚠ "Cette action est irréversible !" |
| 15 | 🟥 **Laine rouge** | **Confirmer** — exécute l'action |

---

## 🏟️ Multi-Arènes

### Concept

Chaque arène est une **instance indépendante** avec :
- Son propre monde de jeu et lobby (y compris dimensions Nether et End configurables)
- Sa propre configuration complète
- Ses propres joueurs et partie

### Ajouter une arène

**Méthode 1 : Via fichier**

1. Copier `plugins/DeathSwap/arenas/example.yml` → `plugins/DeathSwap/arenas/monarene.yml`
2. Éditer les valeurs (mondes, timers, mode, etc.)
3. `/ds reload`
4. Rejoindre : `/ds join monarene`

**Méthode 2 : Via commande**

1. `/ds admin create monarene` — Crée avec les valeurs par défaut
2. `/ds admin edit monarene` — Ouvre le GUI pour configurer
3. Ou via `/ds admin set monarene <prop> <val>`

**Méthode 3 : Via clonage**

1. `/ds admin clone default monarene` — Copie une arène existante
2. Modifier si nécessaire via GUI ou commandes

### Supprimer une arène

- **Commande :** `/ds admin delete monarene` (avec confirmation)
- **Manuellement :** Supprimer le fichier `arenas/monarene.yml` puis `/ds reload`

---

## 📝 Propriétés Admin Set

La commande `/ds admin set <arène> <propriété> <valeur>` supporte les propriétés suivantes :

| Propriété | Type | Description | Exemple |
| --- | --- | --- | --- |
| `lobby` | String | Monde lobby | `/ds admin set default lobby world` |
| `game` | String | Monde de jeu | `/ds admin set default game world` |
| `singleworld` | Boolean | Mode solo-monde éphémère | `/ds admin set default singleworld true` |
| `worldborder` | Int | Diamètre du WorldBorder (`-1` = global, `0` = désactivé) | `/ds admin set default worldborder 1500` |
| `gametype` | Enum | Mode de jeu | `DEATHSWAP`, `DEATHSHUFFLE`, `BLOCKSHUFFLE` |
| `minplayers` | Int | Minimum de joueurs | `2` |
| `maxplayers` | Int | Maximum de joueurs | `20` |
| `uimode` | Enum | Mode d'interface | `RICH` ou `CLEAN` |
| `loadtime` | Int | Compte à rebours avant TP (sec) | `/ds admin set arene2 loadtime 5` |
| `swapmode` | Enum | Mode de swap (`FIXED` ou `RANDOM`) | `/ds admin set arene2 swapmode random` |
| `swapinterval` | Int | Temps entre les swaps (`FIXED`, en sec) | `/ds admin set arene2 swapinterval 300` |
| `swapmin` / `swapmax` | Int | Plage de temps (`RANDOM`, en sec) | `/ds admin set arene2 swapmin 120` |
| `maxgametime` | Int | Durée maximum de la partie (sec) | `/ds admin set arene2 maxgametime 1800` |
| `spawnprotection` | Int | Durée de protection au spawn (sec) | `/ds admin set arene2 spawnprotection 30` |
| `swapblindnessduration` | Int | Durée de cécité après swap (sec, `0` = off) | `/ds admin set arene2 swapblindnessduration 3` |
| `roundtimeeasy` | Int | [Death/BlockShuffle] Temps Facile (sec) | `/ds admin set arene2 roundtimeeasy 300` |
| `roundtimemedium` | Int | [Death/BlockShuffle] Temps Moyen (sec) | `/ds admin set arene2 roundtimemedium 600` |
| `roundtimehard` | Int | [Death/BlockShuffle] Temps Difficile (sec) | `/ds admin set arene2 roundtimehard 900` |
| `roundtimeextreme` | Int | [Death/BlockShuffle] Temps Extrême (sec) | `/ds admin set arene2 roundtimeextreme 1200` |
| `pvp` | Boolean | PvP activé | `true` / `false` |
| `nether` | Boolean | Nether activé | `true` / `false` |
| `end` | Boolean | End activé | `true` / `false` |
| `forcestart` | Int | Délai de lancement forcé une fois `min-players` atteint (sec) | `/ds admin set arene2 forcestart 30` |
| `preventcancel` | Boolean | Empêcher l'annulation du compte à rebours | `/ds admin set arene2 preventcancel true` |
| `difficultymode` | Enum | [BlockShuffle] `PROGRESSIVE`, `THEMATIC_EASY`, `THEMATIC_MEDIUM`, `THEMATIC_HARD`, `THEMATIC_EXTREME`, `RANDOM`, `BALANCED` | `/ds admin set arene2 difficultymode random` |
| `maxitems` | Int | [BlockShuffle] Nombre max de blocs/items dans la partie | `/ds admin set arene2 maxitems 10` |

---

## 🌍 Moteur de Mondes, Instances Dynamiques & Dépendances

### Zéro dépendance externe requise

Depuis la **v3.0.0**, DeathSwap embarque directement son propre moteur de reset rapide (`WorldResetManager`, inspiré de CyberWorldReset) ainsi que la gestion native Paper (téléportation asynchrone, préchargement asynchrone des chunks). **Aucun plugin externe (ni CyberWorldReset, ni Multiverse-Core) n'est requis.**

### Mode solo-monde (défaut : `single-world-mode: true`)

- Au repos, **seul le monde principal du serveur (`world`)** reste chargé en RAM.
- Au lancement d'une partie, une dimension éphémère dédiée (`deathswap:ds_slot_<N>`, plus Nether/End si activés) est créée avec `autoSave = false`.
- Les chunks de spawn sont préchargés en asynchrone pendant le compte à rebours (`load-time: 5`, rayon `world-reset.preload-radius`).
- En fin de partie, les joueurs sont renvoyés au hub puis la dimension est déchargée et supprimée en arrière-plan. Un nettoyage des éventuels mondes orphelins est exécuté au démarrage du serveur.

### Instances dynamiques à la volée (`dynamic-instances`)

```yaml
dynamic-instances:
  enabled: true              # Crée autant de mondes de partie que nécessaire
  max-concurrent-worlds: 0   # 0 = illimité
  auto-cleanup-empty: true   # Supprime immédiatement les lobbies dynamiques vides
```

Lorsqu'un joueur fait `/ds join <arène>` et que l'arène modèle est occupée ou pleine, `ArenaManager.resolveJoinableArena()` crée ou réutilise automatiquement un clone dynamique (`<arène>_2`, `<arène>_3`, ...) adossé à un slot global réutilisable (`ds_slot_1`, `ds_slot_2`, ...).

### Optimisations RAM & CPU invisibles (`world-optimization`)

```yaml
world-optimization:
  enabled: true
  world-border-size: 1500            # Diamètre en blocs (0 = désactivé ; élargi auto si spawn-radius l'exige)
  view-distance: 7                   # Distance de vue (2-32, -1 = serveur)
  simulation-distance: 4             # Distance de simulation (2-32, <= view-distance)
  inject-paper-world-yml: true       # Injecte paper-world.yml optimisé (_version auto-détecté)
  chunk-sweep-interval-seconds: 30   # Décharge les chunks inactifs sans joueur (max 64/sweep, 0 = off)
  mob-caps:
    enabled: true
    monster: 45
    animal: 8
    ambient: 0                       # Pas de chauves-souris
    water-animal: 3
    water-ambient: 4
    water-underground: 2
    axolotl: 2
    monster-spawn-ticks: 2
```

- Chaque arène peut surcharger le diamètre de la bordure via `world-border-size` (`-1` = valeur globale, `0` = désactivé).
- `inject-paper-world-yml` lit automatiquement `_version` dans `config/paper-world-defaults.yml` afin de désactiver la persistance des spawn-chunks, limiter la génération de cartes au trésor et réduire la pression des entités/hoppers.

### Mode multi-mondes dédié & Multiverse-Core (optionnel)

- Pour utiliser des mondes persistants dédiés, passez `single-world-mode: false` dans `arenas/<id>.yml` :
  - `world-reset-commands: ["builtin"]` : reset atomique sur place (préserve `paper-world.yml`, déplace l'ancien dossier dans `.world_trash` pour suppression asynchrone).
  - `world-reset-commands: []` : carte statique (aucun reset).
  - Commandes personnalisées ou preset `mv` (séparées par `;`).
- **Multiverse-Core (4.x/5.x)** reste un `softdepend` purement optionnel (détecté via réflexion pour la synchronisation des portails/spawns si présent).

---

## ❓ FAQ et Dépannage

### Le plugin ne démarre pas

- Vérifiez que Java 17+ est installé (`java -version`)
- Vérifiez que **Paper 1.18.2 – 26.4.1+** (ou un fork comme Purpur) est utilisé — Spigot/Bukkit ne sont **pas** supportés
- Vérifiez les logs de la console pour les erreurs

### Les mondes ne se chargent pas

- En mode solo-monde (`single-world-mode: true`, défaut), aucun Multiverse n'est requis : la dimension éphémère est créée automatiquement
- En mode multi-mondes dédié (`single-world-mode: false`), vérifiez que les noms de mondes dans `arenas/*.yml` correspondent et que le plugin dispose des droits d'écriture pour les créer/réinitialiser

### Le swap ne fonctionne pas

- Vérifiez que `timers.swap-mode` est bien `FIXED` ou `RANDOM`
- En mode `RANDOM`, vérifiez que `swap-min` < `swap-max`
- Vérifiez qu'il y a au moins 2 joueurs vivants

### Les stats ne s'enregistrent pas

- Vérifiez que `stats.enabled: true` dans `config.yml`
- Vérifiez les permissions d'écriture du fichier `plugins/DeathSwap/stats.yml`

### La régénération ne fonctionne pas

- Vérifiez que `world-reset-commands` contient `"builtin"` dans `config.yml` (moteur intégré — aucun CyberWorldReset externe n'est requis)
- Vérifiez les permissions d'écriture du dossier `plugins/DeathSwap/.world_trash` et les logs console
- La régénération ne fonctionne pas si une partie est en cours (`RUNNING`)

### Les sons ne jouent pas

- Vérifiez que `sounds.enabled: true`
- Utilisez la notation pointée Paper (`entity.enderman.teleport`) ; les anciens noms enum sont normalisés automatiquement
- Le volume du client Minecraft doit être activé

### Je ne peux pas rejoindre une arène

- Si `dynamic-instances.max-concurrent-worlds` > 0, la limite de mondes éphémères simultanés est peut-être atteinte
- Si `dynamic-instances.enabled: false`, l'arène est peut-être pleine (`max-players` atteint)
- Vous êtes peut-être déjà dans une arène (`/ds leave` d'abord)
- L'arène n'existe pas (vérifiez le nom avec `/ds list`)

### Les gamerules ne s'appliquent pas

- Les clés `snake_case` et `camelCase` sont traduites automatiquement ; vérifiez que la gamerule existe dans votre version de Minecraft
- Les gamerules ne s'appliquent qu'au début de la partie

---

## 📂 Fichiers de Configuration de Référence

### `config.yml` par défaut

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

### Arène exemple (`arenas/example.yml`)

> **Note :** Copiez ce fichier pour créer de nouvelles arènes (ex: `default.yml`). Le plugin ignore `example.yml`.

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
# game-start-commands:
#   - "give %player% minecraft:water_bucket"
#   - "give %player% minecraft:bread 8"

# ==========================================
#           STRUCTURES (SEEDS)
# ==========================================
seeds:
  - seed: "-123456789"
    name: "Village Côtier"
  - seed: "987654321"
    name: "Montagnes Enneigées"
```

### Modes de jeu

#### `modes/deathshuffle.yml`

Contient uniquement la section `causes:` (auto-découverte à partir de Bukkit `EntityDamageEvent.DamageCause`, 30+ causes configurables) :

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

Contient uniquement la section `blocks:` (auto-découverte à partir de Bukkit `Material`, 1000+ entrées configurables). Le champ `type` vaut `STAND` ou `CRAFT` :

```yaml
blocks:
  # difficulty: 1 (Easy), 2 (Medium), 3 (Hard), 4 (Extreme)
  # type: STAND (défaut) ou CRAFT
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

### ⚙️ Interfaces de Configuration (GUIs)

Les modes *Shuffles* disposent d'options avancées accessibles via le bouton **"Configure Mode"** dans le GUI `/ds settings` :

1. **Course d'Item (Item Race)** : (BlockShuffle uniquement) Le premier joueur à trouver/crafter l'item gagne la manche (les autres perdent).
2. **Death Run** : (DeathShuffle uniquement) Le premier joueur à mourir de la bonne cause gagne la manche (les autres perdent).
3. **Cibles/Morts Uniques** : Donne une cible/cause différente à chaque joueur pour ce round.
4. **Configuration du Pool** : Éditez les cibles (Blocks/Causes) directement en jeu grâce au menu paginé (clic gauche pour activer/désactiver, clic droit pour changer la difficulté).

---

## 🛡️ Protection Anti-Solo

Pour éviter qu'une partie ne tourne indéfiniment lorsqu'un joueur se retrouve seul (abandon de l'adversaire ou déconnexion), une protection logicielle a été implémentée :

1. Au démarrage, si l'arène contient **moins de 2 joueurs**, le compte à rebours est annulé automatiquement.
2. En cours de partie, si le nombre de joueurs en vie tombe à `1`, le joueur restant remporte instantanément la victoire et la partie s'achève proprement pour retourner au Hub.
3. *Exception :* L'activation du **`debug-mode`** dans les paramètres de l'arène (GUI `/ds settings`) permet de contourner cette sécurité et de lancer ou jouer à une partie tout seul (pratique pour tester les blocs du Shuffle).

---

## 🛠️ API Développeur (DeathSwapAPI)

DeathSwap offre une API accessible via la classe `be.dualsfwshield.deathswap.api.DeathSwapAPI` pour étendre les fonctionnalités du plugin.

### 1. Comment enregistrer un nouveau mode de jeu ?

1. Assurez-vous d'avoir `DeathSwap` comme dépendance (`depend` ou `softdepend`) dans votre `plugin.yml`.
2. Créez une classe étendant `GameInstance` contenant la logique de votre jeu.
3. Enregistrez votre Factory auprès de l'API au démarrage du serveur :

```java
import be.dualsfwshield.deathswap.api.DeathSwapAPI;
import org.bukkit.plugin.java.JavaPlugin;

public class MonPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        // Enregistrement du nouveau mode de jeu
        DeathSwapAPI.registerMode(
            "MON_MODE",             // ID Interne
            "Mon Super Mode",       // Nom d'affichage GUI
            "&8[&aMonMode&8]",      // Préfixe de chat par défaut
            MonSuperModeInstance::new // Factory
        );
    }
}
```

Une fois enregistré, votre mode est sélectionnable via la valeur `game-type: MON_MODE` dans les configurations d'arène.

### 2. Accéder aux Managers & Événements

L'instance principale `DeathSwapPlugin` permet d'accéder au cœur logique du plugin :

```java
import be.dualsfwshield.deathswap.ArenaManager;
import be.dualsfwshield.deathswap.DeathSwapPlugin;
import be.dualsfwshield.deathswap.GameInstance;
import be.dualsfwshield.deathswap.GameState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

DeathSwapPlugin plugin = (DeathSwapPlugin) Bukkit.getPluginManager().getPlugin("DeathSwap");
if (plugin == null) return;

// Récupérer une arène existante ou en créer une dynamiquement si occupée
ArenaManager arenaManager = plugin.getArenaManager();
GameInstance instance = arenaManager.resolveJoinableArena("default");
if (instance != null && instance.getState() == GameState.WAITING) {
    instance.startGame(false); // true = mode debug (solo autorisé)
}

// Enregistrer une victoire dans les statistiques persistantes (stats.yml)
plugin.getStatsManager().addWin(player.getUniqueId(), player.getName());

// Consulter le nombre de mondes éphémères actifs
int activeWorlds = plugin.getWorldResetManager().getActiveEphemeralWorldCount();
```

---

## 📝 Notes de Version

### v3.0.0
- ⚡ Moteur de reset rapide intégré (`WorldResetManager`, inspiré de CyberWorldReset) — zéro dépendance externe requise
- 🌍 Mode solo-monde par défaut (`world` uniquement au repos, dimensions éphémères `deathswap:ds_slot_<N>` créées au lancement et supprimées à la fin)
- ♾️ Instances dynamiques à la volée illimitées (`dynamic-instances`) avec pool global de slots réutilisables
- 🧠 Optimisations RAM & CPU invisibles (`world-optimization`) : WorldBorder, view/simulation distance, mob caps (sans chauves-souris), injection `paper-world.yml`, sweep périodique des chunks inactifs
- 🚀 Rétrocompatibilité complète **Paper 1.18.2 – 26.4.1+** / Java 17+ via `util/Compat.java` (téléportation et préchargement async natifs, `load-time: 5`)
- 🛠️ Nouvelles propriétés admin (`singleworld`, `worldborder`, `swapblindnessduration`, `forcestart`, `preventcancel`) et commandes `game-start-commands`

### v1.0.0
- 🎮 3 modes de jeu (DeathSwap, DeathShuffle, BlockShuffle)
- 🏟️ Support multi-arènes (fichiers individuels dans `arenas/`)
- 🎛️ Dashboard Admin complet avec GUI
- 📊 Statistiques et leaderboards
- 🗳️ Système de vote de seed
- 🎯 Challenges avec récompenses
- 🔊 Sons personnalisables
- 🎨 Deux modes UI (RICH / CLEAN)
- ⚙️ Gamerules configurables en jeu (snake_case)
- 🌍 Régénération de monde configurable
- ⚠️ Écran de confirmation pour les actions destructives
- 🌐 Support Français et Anglais

---

*Documentation pour DeathSwap v3.0.0 — Plugin par [DualsFWShield](https://dualsfwshield.be)*

---

## 📜 Licence

Ce projet est sous **licence personnalisée**.
Voir le fichier [LICENSE.md](LICENSE.md) pour les détails complets.

* **Utilisation et modification** : Libres (privé ou public).
* **Redistribution** : Autorisée avec crédit obligatoire.
* **Usage commercial** : Strictement interdit sans accord préalable.
