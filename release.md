# 🚀 Release Notes - DeathSwap v3.0.0

Mise à jour majeure centrée sur l'autonomie complète du plugin (zéro dépendance externe pour les mondes et le reset), le support natif mono-monde, la création de mondes *on-the-fly* en nombre illimité et la réduction drastique de la consommation RAM/CPU.

## 🔥 Nouveautés majeures de la v3.0.0

### ♻️ Moteur CyberWorldReset intégré directement
* Plus besoin d'installer **CyberWorldReset** ni **Multiverse-Core** : le moteur de réinitialisation est embarqué dans `be.dualsfwshield.deathswap.world` (`WorldResetManager` & `WorldResetListener`).
* Déplacement atomique O(1) des dossiers vers `.world_trash/` et suppression asynchrone sur un pool I/O dédié (zéro blocage du main thread).
* Conservation de `paper-world.yml` en mode multi-mondes dédié.
* Recherche de spawns RTP parallèle (`getChunkAtAsync` urgent) + préchargement ciblé autour de chaque spawn superposés au compte à rebours.
* Téléportations natives Paper (`teleportAsync` en partie, synchrone à l'évacuation avant déchargement) et `setRespawnLocation`.
* Hook Multiverse-Core 4/5 conservé en optionnel par réflexion uniquement.

### 🌍 Support natif mono-monde (`world`) & mondes *on-the-fly*
* **Mode mono-monde par défaut (`single-world-mode: true`)** : seul le monde principal du serveur (`world`) reste chargé au repos (lobby + hub).
* **Instances d'arènes dynamiques (`dynamic-instances`)** : quand des joueurs rejoignent une arène déjà pleine ou en cours via `/ds join`, un nouveau lobby et une nouvelle dimension éphémère (`deathswap:ds_slot_<N>`) sont créés automatiquement *on-the-fly* (sans limite par défaut, `max-concurrent-worlds: 0`).
* **Nettoyage automatique** : en fin de partie (ou dès qu'un lobby dynamique se vide), les joueurs sont évacués, la dimension est déchargée (`autoSave=false`), supprimée en arrière-plan et le slot est libéré pour réutilisation.
* **Isolation multi-parties** : challenges (`clearPlayers`) et votes (`cancelVote`) strictement isolés par arène.

### 🧠 Optimisations RAM & CPU invisibles (`world-optimization`)
* **WorldBorder automatique** (`world-border-size: 1500` par défaut, surchargeable par arène via `/ds admin set <arena> worldborder <size>`), garanti `>= spawnRadius * 2 + 200`.
* **Distances découplées** : `simulation-distance: 4` et `view-distance: 7`.
* **Mob caps ambiants réduits** (`SpawnCategory`) : chauves-souris désactivées (`ambient: 0`), limites réduites pour les entités aquatiques et ambiantes.
* **GameRules RAM** : `spawn_chunk_radius: 0` et `max_entity_cramming: 16` (si non surchargé).
* **Injection `paper-world.yml` dynamique** : détecte automatiquement `_version` depuis `config/paper-world-defaults.yml` et applique `auto-save-interval: -1`, `delay-chunk-unloads-by: 2s`, `max-auto-save-chunks-per-tick: 0`, `prevent-moving-into-unloaded-chunks: true`, `max-entity-collisions: 4`, `optimize-explosions: true`, `hopper.disable-move-event: true` et despawn accéléré des items courants (30s).
* **Balayeur de chunks inactifs** : décharge périodiquement (`chunk-sweep-interval-seconds: 30`) jusqu'à 64 chunks inactifs par monde hors `viewDistance + 2` des joueurs.

## 🧹 Nettoyage v3.0.0
* Suppression des dossiers/fichiers obsolètes : `CyberWorldReset-main/`, `modes/` (racine v1.0), `target/` (artefacts 2.1.0), `functionnality.md`.
* Mise à jour de `.gitignore` pour ignorer intégralement `target/`.
* Retrait de `CyberWorldReset` des `softdepend` de `plugin.yml`.

## ⚙️ Prérequis
* **Java 25+**
* **Paper 26.4.1** (ou fork compatible)
