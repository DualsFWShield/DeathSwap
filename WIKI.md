# 📚 DeathSwap — Wiki Technique (Français)

> **[English Wiki](WIKI_EN.md)**
>
> Documentation technique complète du plugin DeathSwap pour **Paper 26.4.1** (et forks compatibles : Purpur, etc.). Compilé pour 26.4.1.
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
- [Sons Personnalisés](#-sons-personnalisés)
- [Dashboard Admin](#️-dashboard-admin)
- [Multi-Arènes](#️-multi-arènes)
- [Propriétés Admin Set](#-propriétés-admin-set)
- [Dépendances](#-dépendances)
- [Protection Anti-Solo](#️-protection-anti-solo)
- [API Développeur](#️-api-développeur-custom-game-modes)
- [FAQ et Dépannage](#-faq-et-dépannage)
- [Configuration de Référence](#-fichiers-de-configuration-de-référence)
- [Licence](#-licence)

---

## 📋 Commandes Complètes

### Commandes Joueur

| Commande                      | Description                                     | Permission         |
| ----------------------------- | ----------------------------------------------- | ------------------ |
| `/ds join [arène]`         | Rejoint une arène (`default` par défaut)     | `deathswap.play` |
| `/ds leave`                 | Quitte la partie en cours                       | `deathswap.play` |
| `/ds stats [joueur]`        | Affiche les statistiques                        | `deathswap.play` |
| `/ds top [catégorie]`      | Classement (wins/kills/deaths/time/games)       | `deathswap.play` |
| `/ds vote <arène> <choix>` | Vote pour un seed                               | `deathswap.play` |
| `/ds help`                  | Aide principale en chat                         | `deathswap.play` |
| `/ds help gui`              | Ouvre le menu d'aide visuel (GUI)               | `deathswap.play` |
| `/ds list`                  | Liste les arènes et leur statut                | `deathswap.play` |
| `/ds tp <joueur>`           | TP vers un joueur (spectateur uniquement)       | `deathswap.play` |
| `/ds language <lang>`       | Changer la langue du plugin                     | `deathswap.play` |

### Commandes Admin

| Commande                                         | Description                                   | Permission          |
| ------------------------------------------------ | --------------------------------------------- | ------------------- |
| `/ds start [debug]`                             | Lance la partie (debug = 1 joueur min)        | `deathswap.admin` |
| `/ds stop [arène]`                             | Arrête une arène                             | `deathswap.admin` |
| `/ds swapnow`                                   | Force un swap immédiat                       | `deathswap.admin` |
| `/ds reload`                                    | Recharge la configuration complète            | `deathswap.admin` |
| `/ds settings`                                  | Ouvre le GUI Settings de l'arène courante    | `deathswap.admin` |
| `/ds help commands`                             | Affiche les commandes admin en chat           | `deathswap.admin` |
| `/ds admin`                                     | Ouvrir le Dashboard Admin (GUI)               | `deathswap.admin` |
| `/ds admin list`                                | Liste les arènes (GUI)                       | `deathswap.admin` |
| `/ds admin create <nom>`                        | Crée une arène                               | `deathswap.admin` |
| `/ds admin edit <arène>`                       | Ouvre le GUI Settings d'une arène            | `deathswap.admin` |
| `/ds admin delete <nom>`                        | Supprime une arène (confirmation requise)     | `deathswap.admin` |
| `/ds admin clone <src> <dst>`                   | Clone une arène                               | `deathswap.admin` |
| `/ds admin save`                                | Sauvegarde la configuration globale            | `deathswap.admin` |
| `/ds admin set <arène> <prop> <val>`           | Modifie une propriété d'arène               | `deathswap.admin` |
| `/ds admin gamerule <arène> set <r> <v>`       | Ajouter/modifier une gamerule                 | `deathswap.admin` |
| `/ds admin gamerule <arène> remove <r>`        | Supprimer une gamerule                        | `deathswap.admin` |
| `/ds admin command <arène> tp <commande>`      | Changer la commande de TP (ou `default`/`none`) | `deathswap.admin` |
| `/ds admin command <arène> reset <preset>`     | Changer le reset : `cwr`, `mv`, `none` ou custom (séparées par `;`) | `deathswap.admin` |

> **Alias :** `/deathswap` fonctionne aussi.

---

## ⚙️ Configuration Détaillée

### Fichier `config.yml` (Global)

Le `config.yml` contient **uniquement** les paramètres globaux. Les arènes sont dans `arenas/<id>.yml`.

```yaml
# =========================================
#   DeathSwap Configuration
# =========================================

# World players are sent to when leaving / after game ends
hub-world: "MainLobby"

# Default Language
language: "fr"

# Chat prefixes per game mode
prefixes:
  deathswap: "&8[&6DeathSwap&8]"
  deathshuffle: "&8[&dDeathShuffle&8]"
  blockshuffle: "&8[&bBlockShuffle&8]"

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

    # --- Worlds ---
    game-world: "DeathSwap_Game"
    game-world-nether: "DeathSwap_Game_nether"
    game-world-end: "DeathSwap_Game_the_end"
    lobby-world: "DS_WaitingLobby"

    # --- Player Limits ---
    min-players: 2
    max-players: 20

    # --- Timers (seconds) ---
    timers:
      load-time: 40              # Wait time for world generation
      swap-mode: FIXED           # FIXED or RANDOM
      swap-interval: 300         # FIXED mode: exact interval (seconds)
      swap-min: 120              # RANDOM mode: minimum interval
      swap-max: 420              # RANDOM mode: maximum interval
      max-game-time: 1800        # Max game duration (30 min)
      spawn-protection: 30       # Invulnerability at start (seconds)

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
      # World management — load worlds before CWR reset, don't unload after game
      world-load-enabled: true             # Load worlds before reset (CWR needs them loaded)
      world-unload-enabled: false          # Don't unload after game end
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
game-type: DEATHSWAP        # DEATHSWAP, DEATHSHUFFLE, BLOCKSHUFFLE
game-world: "DS_Game"        # Monde de jeu
lobby-world: "DS_Lobby"      # Monde de lobby
min-players: 2
max-players: 20
ui-mode: RICH                # RICH ou CLEAN

# ==========================================
#                 TIMERS
# ==========================================
timers:
  load-time: 40           # Temps d'attente dans le lobby avant TP (secondes)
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
# Liste des seeds disponibles pour la génération du monde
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
- **`deathswap.admin`** : Donne accès à **tout** : `start`, `stop`, `swapnow`, `reload`, `settings`, `help commands`, `admin` et tous ses sous-commandes.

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

Les gamerules Minecraft sont configurables **par arène**, en format **snake_case** (standard Minecraft 26.4.1+).

### Gamerules par défaut

| Gamerule | Valeur | Description |
| --- | --- | --- |
| `keep_inventory` | false | Garder l'inventaire à la mort |
| `natural_health_regeneration` | true | Régénération naturelle |
| `mob_griefing` | true | Griefing des mobs |
| `do_fire_tick` | true | Propagation du feu |
| `show_death_messages` | true | Affichage des messages de mort |
| `announce_advancements` | true | Annonce des progrès |
| `immediate_respawn` | true | Réapparition immédiate |
| `random_tick_speed` | 3 | Vitesse de random tick |
| `advance_time` | true | Cycle jour/nuit (1.21.0+) |
| `advance_weather` | true | Cycle de pluie (1.21.0+) |

### Modifier en jeu

1. **GUI** : `/ds settings` → Section Gamerules → Cliquer pour toggle
2. **Commande Set** : `/ds admin gamerule <arène> set <règle> <valeur>`
3. **Commande Remove** : `/ds admin gamerule <arène> remove <règle>`

> **Important :** Les clés utilisent le format **snake_case** (ex: `keep_inventory`, pas `keepInventory`).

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
2. Les joueurs votent via GUI (clic) pendant `vote-time` secondes
3. Le seed gagnant est utilisé pour la génération du monde

Si aucun seed n'est défini dans l'arène ou en global (ou si désactivé), un seed aléatoire classique est généré.

> **Note :** Il est possible d'isoler une arène pour qu'elle n'utilise **que** ses propres seeds locaux en activant l'option `custom-arena-seed-only` dans `/ds settings`.

---

## 📊 Statistiques

### Catégories

| Statistique     | Description                      |
| --------------- | -------------------------------- |
| `wins`        | Nombre de victoires              |
| `kills`       | Nombre de kills                  |
| `deaths`      | Nombre de morts                  |
| `gamesPlayed` | Nombre de parties jouées        |
| `playTime`    | Temps de jeu total (secondes)    |

### Commandes

- `/ds stats` — Voir ses propres stats
- `/ds stats <joueur>` — Voir les stats d'un autre joueur
- `/ds top [catégorie]` — Classement global

### Stockage

- Fichier YAML par joueur dans `plugins/DeathSwap/stats/`
- Sauvegarde automatique toutes les `stats.auto-save-minutes` minutes
- Sauvegarde à la déconnexion du joueur et à l'arrêt du plugin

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

- Dans le lobby d'attente, les joueurs reçoivent une **Boussole**. Un clic la main ouvre l'interface `TeamSelectGUI` pour rejoindre une équipe de couleur.
- Les joueurs sans équipe lors du démarrage sont répartis via le `TeamManager` **automatiquement et équitablement**.

### Mécaniques de jeu en Équipe

- **DeathSwap :** Le swap s'effectue par équipe (l'équipe A et l'équipe B échangent). Tous les membres d'une même équipe partagent instantanément **un inventaire unifié**. 
  - **Pénalité de Mort :** Si un joueur meurt, il fait perdre à son équipe une fraction du butin partagé, *et* la vie maximale des survivants baisse définitivement de moitié (10 cœurs -> 5 cœurs -> 2.5 cœurs...).
- **Block & Death Shuffle :** Le score est collectif. Le premier membre atteignant la cible valide le point global de l'équipe.

---

## ⚙️ Configuration du Joueur (Lobby)

Outre les réglages du `/ds settings` de l'arène, les joueurs reçoivent un **Hopper** dans leur inventaire s'ils sont dans le lobby. Il permet de configurer dynamiquement la partie qui va se lancer via le `PlayerConfigGUI` :
- **Paramètres :** Timer de Swap, Activation du PvP, Rayon de Spawn, Protection au Spawn, **[Nouveau] Durée de l'effet de Cécité** à chaque swap.
- **Accès Mondes :** Activer/désactiver l'accès au Nether et l'accès à l'End pour la partie.
- **Activer ou Désactiver le système d'Équipes**.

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
  swap: { type: "ENTITY_GHAST_SCREAM", volume: 0.5, pitch: 1.5 }
```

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

#### 1. Page Principale (Liste des Arènes)

| Élément | Action |
|---------|--------|
| **Item arène** (béton coloré) | Affiche le statut et nombre de joueurs |
| **Clic gauche** sur arène | → Ouvre les détails de l'arène |
| **Clic droit** sur arène | → Téléporte au lobby de l'arène |
| **Shift+Clic** sur arène | → Ouvre les Settings GUI |
| **Étoile du Nether** | Recharger toute la configuration |
| **Barrier** | Fermer le GUI |

### 🛠️ Configuration en jeu (Settings GUI)

Accessible via le **Shift+Clic** sur une arène dans le Dashboard, ou via `/ds settings` / `/ds admin edit <arène>`.
Ce menu permet de modifier **tous** les aspects de l'arène sans toucher aux fichiers :

- **Mondes** : Changer le lobby et le monde de jeu (saisie clavier via chat)
- **Mode de jeu** : Changer entre DeathSwap, DeathShuffle, BlockShuffle
- **Gamerules** : (Dés)activer les règles (keep_inventory, etc.)
- **Timers** : Ajuster les timers de swap, max game time, etc.
- **Commandes** : Configurer la commande de TP et de Reset
- **Résilience** : Activer les options de démarrage robuste

**Couleurs de statut :**

| Couleur | État |
|---------|------|
| 🟡 Jaune | `WAITING` — En attente de joueurs |
| 🟢 Vert clair | `STARTING` — Le monde charge & les joueurs sont invulnérables |
| 🟩 Vert | `RUNNING` — Partie en cours |
| 🔴 Rouge | `ENDED` — Partie terminée |
| ⬛ Barrier | `DISABLED` — Arène désactivée |

#### 2. Détails de l'Arène

| Bouton | Action |
|--------|--------|
| ⚔️ **Force Start** | Lance le jeu immédiatement (si WAITING/STARTING) |
| 🛑 **Force Stop** | Arrête le jeu (si RUNNING) |
| 💥 **Régénérer Monde** | Reset le monde → **⚠ Confirmation requise** |
| 👥 **Gérer Joueurs** | → Ouvre la liste des joueurs |
| ⬅️ **Retour** | → Retour à la page principale |

#### 3. Liste des Joueurs

Affiche tous les joueurs dans l'arène avec leur **tête**, leur **vie** (❤) et leur **faim** (🍗).

| Action | Résultat |
|--------|----------|
| **Clic gauche** sur un joueur | → Ouvre les actions pour ce joueur |
| **⬅️ Retour** | → Retour aux détails de l'arène |

#### 4. Actions Joueur

| Bouton | Action | Description |
|--------|--------|-------------|
| 🔮 **Téléporter** | TP l'admin vers le joueur | Téléportation directe |
| 📦 **Voir Inventaire** | Ouvre l'inventaire du joueur | Voir/modifier l'inventaire |
| 👢 **Kick de l'Arène** | Renvoie au hub | Retire de l'arène |
| ⛔ **Bannir** | Kick + `/ban` | → **⚠ Confirmation requise** |
| ⬅️ **Retour** | — | Retour à la liste des joueurs |

#### 5. Écran de Confirmation

Les actions destructives (**Régénérer Monde** et **Bannir**) passent par un écran de confirmation.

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

| Propriété        | Type    | Description                        | Exemple                              |
| ----------------- | ------- | ---------------------------------- | ------------------------------------ |
| `lobby`         | String  | Monde lobby                        | `/ds admin set default lobby DS_Lobby` |
| `game`          | String  | Monde de jeu                       | `/ds admin set default game DS_Game` |
| `gametype`      | Enum    | Mode de jeu                        | `DEATHSWAP`, `DEATHSHUFFLE`, `BLOCKSHUFFLE` |
| `minplayers`    | Int     | Minimum de joueurs                 | `2`                                  |
| `maxplayers`    | Int     | Maximum de joueurs                 | `20`                                 |
| `uimode`        | Enum    | Mode d'interface                   | `RICH` ou `CLEAN`                   |
| `loadtime`       | Modifier le temps de chargement de partie (en sec).                  | `/ds admin set arene2 loadtime 20`       |
| `swapmode`       | Changer le mode de téléportation (AUTO ou RANDOM).                   | `/ds admin set arene2 swapmode random`   |
| `swapinterval`   | Modifier le temps entre les swaps (AUTO) (en sec).                   | `/ds admin set arene2 swapinterval 300`  |
| `swapmin`/`max`  | Modifier la plage de temps (RANDOM) (en sec).                        | `/ds admin set arene2 swapmin 60`        |
| `maxgametime`    | Temps maximum de la partie (en sec).                                 | `/ds admin set arene2 maxgametime 3600`  |
| `roundtimeeasy`  | [BlockShuffle] Temps pour un block Facile (sec)                      | `/ds admin set arene2 roundtimeeasy 300` |
| `roundtimemedium`| [BlockShuffle] Temps pour un block Moyen (sec)                       | `/ds admin set arene2 roundtimemedium 600`|
| `roundtimehard`  | [BlockShuffle] Temps pour un block Difficile (sec)                   | `/ds admin set arene2 roundtimehard 900` |
| `roundtimeextreme` | [BlockShuffle] Temps pour un block Extrême (sec)                 | `/ds admin set arene2 roundtimeextreme 1200`|
| `difficultymode` | [BlockShuffle] Mode: PROGRESSIVE, THEMATIC_EASY, THEMATIC_MEDIUM, THEMATIC_HARD, THEMATIC_EXTREME, RANDOM, BALANCED | `/ds admin set arene2 difficultymode random`|
| `maxitems`       | [Block/DeathShuffle] Modifie la limit de points maximum de la partie | `/ds admin set arene2 maxitems 10`       |
| `spawnprotection`| Durée de la protection au spawn (en sec).                            | `/ds admin set arene2 spawnprotection 10`|
| `pvp`           | Boolean | PvP activé                        | `true` / `false`                    |
| `nether`        | Boolean | Nether activé                     | `true` / `false`                    |
| `end`           | Boolean | End activé                        | `true` / `false`                    |
| `resilience`    | Boolean | Active les deux options robustes   | `true` / `false`                    |

---

## 🔧 Dépendances

### Multiverse-Core (recommandé)

Utilisé pour :
- Créer et charger les mondes (`mv create`, `mv load`)
- Téléporter les joueurs (`mv tp`)
- Gérer les mondes de lobby et de jeu

> Le plugin peut fonctionner sans Multiverse si vous configurez une commande de TP alternative via `teleport-command`.

### CyberWorldReset (optionnel)

Utilisé pour :
- Régénérer les mondes de jeu entre les parties (`cwr reset`)
- Disponible depuis le bouton "Régénérer" dans le Dashboard Admin

> Pas nécessaire pour les maps statiques (mettez `world-reset-commands: []`).

### Configuration CyberWorldReset

1. Installez le plugin CyberWorldReset
2. Ajoutez le monde de jeu et les dimensions avec leurs options.

Voici les fichiers de configuration recommandés pour que CWR fonctionne de manière optimale avec DeathSwap :

**`plugins/CyberWorldReset/config.yml`**
```yaml
config:
  confirmation:
    enabled: false
    seconds: 15
  save-world-before-reset: false
  loading-type: ULTRA-FAST
  loading-radius: 0
  timer-load-delay: 1
  world-reset-delay: 10
  recursive-teleporting:
    enabled: false
    milliseconds: 150
  detailed-messages: false
  fix-suffocation-teleport-1_8-1_9: false
  fix-suffocation-on-join: true
  hooks:
    world-guard-delete: false
    save-cmi-warps: false
    refresh-cmi-portals: false
    refresh-mv-portals: false
  auto-update-configs:
    config: true
    lang: true
  lang: fr
```

**`plugins/CyberWorldReset/worlds.yml`**
```yaml
worlds:
  # Monde Principal
  DeathSwap_Game:
    enabled: true
    last-saved: false
    settings:
      time: []
      message: '&8[&6DeathSwap&8] &aLa map a été régénérée avec succès !'
      seed: RANDOM
      environment: DEFAULT
      generator: DEFAULT
      safe-world:
        enabled: true
        world: MainLobby
        delay: 5 # Petit délai pour laisser le serveur respirer
        spawn: DEFAULT
      warning:
        enabled: true
        message: '&cAttention : reset du monde {world} dans {time}.'
        time: [5, 1]
        title:
          title: Reset en cours
          sub-title: Veuillez patienter...
          fade: [10, 40, 10]

  # Monde Nether
  DeathSwap_Game_nether:
    enabled: true
    last-saved: false
    settings:
      time: []
      message: '&8[&6DeathSwap&8] &cNether réinitialisé !'
      seed: RANDOM
      environment: NETHER
      generator: DEFAULT
      safe-world:
        enabled: true
        world: MainLobby
        delay: 0 # Reset instantané
        spawn: DEFAULT
      warning:
        enabled: false # Le monde principal s'en occupe
      commands: []

  # Monde End
  DeathSwap_Game_the_end:
    enabled: true
    last-saved: false
    settings:
      time: []
      message: '&8[&6DeathSwap&8] &5L''End a été réinitialisé !'
      seed: RANDOM
      environment: THE_END
      generator: DEFAULT
      safe-world:
        enabled: true
        world: MainLobby
        delay: 0 # Reset instantané
        spawn: DEFAULT
      warning:
        enabled: false
      commands: []
```

---

## ❓ FAQ et Dépannage

### Le plugin ne démarre pas

- Vérifiez que Java 25+ est installé (`java -version`)
- Vérifiez que **Paper 26.4.1** (ou un fork comme Purpur) est utilisé — Spigot/Bukkit ne sont **pas** supportés
- Vérifiez les logs de la console pour les erreurs

### Les mondes ne se chargent pas

- Vérifiez que **Multiverse-Core** est installé et actif
- Vérifiez les noms de mondes dans les fichiers `arenas/*.yml` correspondent à ceux créés dans Multiverse
- Utilisez `/mv list` pour voir les mondes disponibles

### Le swap ne fonctionne pas

- Vérifiez que `timers.swap-mode` est bien `FIXED` ou `RANDOM`
- En mode `RANDOM`, vérifiez que `swap-min` < `swap-max`
- Vérifiez qu'il y a au moins 2 joueurs vivants

### Les stats ne s'enregistrent pas

- Vérifiez que `stats.enabled: true` dans `config.yml`
- Vérifiez les permissions d'écriture du dossier `plugins/DeathSwap/stats/`

### La régénération ne fonctionne pas

- Vérifiez que **CyberWorldReset** est installé
- Vérifiez que le monde est ajouté : `/cwr add <nom_monde>`
- La régénération ne fonctionne pas si une partie est en cours

### Les sons ne jouent pas

- Vérifiez que `sounds.enabled: true`
- Vérifiez que les noms de sons sont valides (voir doc Spigot)
- Le volume du client Minecraft doit être activé

### Je ne peux pas rejoindre une arène

- L'arène est peut-être pleine (`max-players` atteint)
- Tu es peut-être déjà dans une arène (`/ds leave` d'abord)
- L'arène n'existe pas (vérifie le nom avec `/ds list`)

### Les gamerules ne s'appliquent pas

- Vérifiez que les clés utilisent le format **snake_case** (`keep_inventory`, pas `keepInventory`)
- Les gamerules ne s'appliquent qu'au début de la partie

---

## 📂 Fichiers de Configuration de Référence

### `config.yml` par défaut

```yaml
# =========================================
#   DeathSwap Configuration
# =========================================

# World players are sent to when leaving / after game ends
hub-world: "MainLobby"

# Default Language
language: "fr"

# Chat prefixes per game mode
prefixes:
  deathswap: "&8[&6DeathSwap&8]"
  deathshuffle: "&8[&dDeathShuffle&8]"
  blockshuffle: "&8[&bBlockShuffle&8]"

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

    # --- Worlds ---
    game-world: "DeathSwap_Game"
    game-world-nether: "DeathSwap_Game_nether"
    game-world-end: "DeathSwap_Game_the_end"
    lobby-world: "DS_WaitingLobby"

    # --- Player Limits ---
    min-players: 2
    max-players: 20

    # --- Timers (seconds) ---
    timers:
      load-time: 40              # Wait time for world generation
      swap-mode: FIXED           # FIXED or RANDOM
      swap-interval: 300         # FIXED mode: exact interval (seconds)
      swap-min: 120              # RANDOM mode: minimum interval
      swap-max: 420              # RANDOM mode: maximum interval
      max-game-time: 1800        # Max game duration (30 min)
      spawn-protection: 30       # Invulnerability at start (seconds)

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
      # World management — load worlds before CWR reset, don't unload after game
      world-load-enabled: true             # Load worlds before reset (CWR needs them loaded)
      world-unload-enabled: false          # Don't unload after game end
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

# Mondes (doivent être gérés par Multiverse)
game-world: "example_Game"
game-world-nether: "example_Game_nether"
game-world-end: "example_Game_the_end"
lobby-world: "example_Lobby"

# Joueurs
min-players: 2
max-players: 20
ui-mode: RICH  # RICH (BossBar + ActionBar) ou CLEAN (Chat uniquement)

# ==========================================
#                 TIMERS
# ==========================================
timers:
  load-time: 40           # Temps d'attente dans le lobby avant TP (secondes)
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
#           STRUCTURES (SEEDS)
# ==========================================
# Liste des seeds disponibles pour la génération du monde
seeds:
  - seed: "-123456789"
    name: "Village Côtier"
  - seed: "987654321"
    name: "Montagnes Enneigées"
```

### Modes de jeu

#### `modes/deathshuffle.yml`

```yaml
name: "Death Shuffle"
description: "Swap positions and try to kill your opponent!"
authors: ["DualsFWShield"]
version: "1.0"

swap-time-min: 30
swap-time-max: 120
health: 20.0
pvp: true
kill-on-swap: false

causes:
  DROWNING:
    enabled: true
    difficulty: 1
  FALL:
    enabled: true
    difficulty: 1
  # ... etc (Jusqu'à 29 causes configurables)
```

#### `modes/blockshuffle.yml`

```yaml
name: "Block Shuffle"
description: "Stand on specific blocks to score points!"
authors: ["DualsFWShield"]
version: "1.0"

swap-time: 300
health: 20.0
pvp: false

blocks:
  STONE:
    enabled: true
    difficulty: 1

  CRAFTING_TABLE:
    enabled: true
    difficulty: 1

  # ... etc (Environ 80 items configurables par défaut)
```

### ⚙️ Interfaces de Configuration (GUIs)

Les modes *Shuffles* disposent désormais d'options avancées accessibles via le bouton **"Configure Mode"** dans le GUI `/ds settings` :

1. **Course d'Item (Item Race)** : (BlockShuffle uniquement) Le premier joueur à trouver/crafter l'item gagne la manche (les autres perdent).
2. **Death Run** : (DeathShuffle uniquement) Le premier joueur à mourir de la bonne cause gagne la manche (les autres perdent).
3. **Cibles/Morts Uniques** : Donne une cible/cause différente à chaque joueur pour ce round.
4. **Configuration du Pool** : Éditez les cibles (Blocks/Causes) directement en jeu grâce au menu paginé (clic gauche pour activer/désactiver, clic droit pour changer la difficulté).
```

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
import be.dualsfwshield.deathswap.DeathSwapPlugin;
import be.dualsfwshield.deathswap.ArenaManager;
import be.dualsfwshield.deathswap.GameInstance;
import org.bukkit.entity.Player;

DeathSwapPlugin plugin = DeathSwapPlugin.getInstance();

// Récupérer et lancer manuellement une arène spécifique
ArenaManager arenaManager = plugin.getArenaManager();
GameInstance instance = arenaManager.getArena("default");
if (instance != null) {
    if (instance.getState() == GameState.WAITING) {
        instance.startGame(); // Force le Game Start via l'API
    }
}

// Ajouter des victoires aux statistiques persistantes d'un joueur
plugin.getStatsManager().getPlayerStats(player.getUniqueId()).addWins(1);
```

---

## 📝 Notes de Version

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

*Documentation pour DeathSwap v1.0.0 — Plugin par [DualsFWShield](https://dualsfwshield.be)*

---

## 📜 Licence

Ce projet est sous **licence personnalisée**.
Voir le fichier [LICENSE.md](LICENSE.md) pour les détails complets.

* **Utilisation et modification** : Libres (privé ou public).
* **Redistribution** : Autorisée avec crédit obligatoire.
* **Usage commercial** : Strictement interdit sans accord préalable.
