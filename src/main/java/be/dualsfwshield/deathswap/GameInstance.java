package be.dualsfwshield.deathswap;

import be.dualsfwshield.deathswap.util.Compat;
import be.dualsfwshield.deathswap.util.Lang;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Represents a single DeathSwap game instance (one arena).
 * Manages its own state, players, timers, bossbar, and game loop.
 * Subclassed by DeathShuffleInstance and BlockShuffleInstance.
 */
public class GameInstance {

    private final DeathSwapPlugin plugin;
    private final String arenaId;
    private final ConfigManager.ArenaConfig config;

    private GameState state = GameState.WAITING;
    private boolean testMode = false;

    // Player sets
    private final Set<Player> lobbyPlayers = new HashSet<>();
    private final Set<Player> readyPlayers = new HashSet<>();
    private final Set<Player> gamePlayers = new HashSet<>(); // All in-game (alive + dead)
    private final Set<Player> alivePlayers = new HashSet<>();
    private final Set<Player> spectators = new HashSet<>();

    // Timers
    protected int globalTimer;
    private int swapTimer;
    private int currentSwapInterval;

    // BossBar
    private BossBar bossBar;

    // Game loop task
    private BukkitTask gameLoopTask;

    // Track game start time for survival time stats
    private long gameStartEpoch;
    private long gracePeriodEndTime = 0;
    protected int currentRound = 1;

    // Force Start
    private BukkitTask forceStartTask;
    private int forceStartCountdown;
    private BukkitTask startTask;
    private BukkitTask countdownTask;

    // Active game world (ephemeral dimension in single-world mode, or dedicated world)
    private World activeGameWorld;
    private CompletableFuture<PreparedGameStart> pendingWorldPrep;

    // On-the-fly dynamic instance metadata
    private boolean dynamicInstance = false;
    private String templateArenaId = null;

    private record PreparedGameStart(World world, List<Location> spawns) {
    }

    // Pre-game player state, captured on lobby join and restored on leave
    // (see restore-player-state in config.yml). Keyed by UUID so it survives
    // the player object being recreated on reconnect.
    private final Map<UUID, PlayerSnapshot> playerSnapshots = new HashMap<>();

    private record PlayerSnapshot(ItemStack[] contents, ItemStack[] armor, ItemStack offhand,
            GameMode gameMode, double health, int foodLevel, float saturation,
            int level, float exp, Collection<PotionEffect> potionEffects) {
    }

    private static ItemStack[] cloneContents(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copy[i] = items[i] == null ? null : items[i].clone();
        }
        return copy;
    }

    /**
     * Capture a player's pre-game state. No-op when restore-player-state is
     * disabled or a snapshot already exists (post-game rejoin keeps the
     * original snapshot instead of capturing lobby items).
     */
    private void capturePlayerSnapshot(Player player) {
        if (!plugin.getConfigManager().isRestorePlayerState()
                || playerSnapshots.containsKey(player.getUniqueId())) {
            return;
        }
        playerSnapshots.put(player.getUniqueId(), new PlayerSnapshot(
                cloneContents(player.getInventory().getContents()),
                cloneContents(player.getInventory().getArmorContents()),
                player.getInventory().getItemInOffHand().clone(),
                player.getGameMode(),
                player.getHealth(),
                player.getFoodLevel(),
                player.getSaturation(),
                player.getLevel(),
                player.getExp(),
                new ArrayList<>(player.getActivePotionEffects())));
    }

    /**
     * Restore a player's pre-game state and drop the snapshot.
     *
     * @return true if a snapshot existed and was restored
     */
    private boolean restorePlayerSnapshot(Player player) {
        PlayerSnapshot snapshot = playerSnapshots.remove(player.getUniqueId());
        if (snapshot == null) {
            return false;
        }
        player.getInventory().setContents(cloneContents(snapshot.contents()));
        player.getInventory().setArmorContents(cloneContents(snapshot.armor()));
        player.getInventory().setItemInOffHand(
                snapshot.offhand() == null ? null : snapshot.offhand().clone());
        player.setGameMode(snapshot.gameMode());
        Attribute maxHealthAttr = Compat.getMaxHealthAttribute();
        AttributeInstance healthAttr = maxHealthAttr != null ? player.getAttribute(maxHealthAttr) : null;
        double maxHealth = healthAttr != null ? healthAttr.getValue() : 20.0;
        player.setHealth(Math.max(0.5, Math.min(snapshot.health(), maxHealth)));
        player.setFoodLevel(snapshot.foodLevel());
        player.setSaturation(snapshot.saturation());
        player.setLevel(snapshot.level());
        player.setExp(snapshot.exp());
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        for (PotionEffect effect : snapshot.potionEffects()) {
            player.addPotionEffect(effect);
        }
        player.setFireTicks(0);
        return true;
    }

    // Team Manager (null if teams disabled)
    private TeamManager teamManager;

    public boolean isGracePeriod() {
        return System.currentTimeMillis() < gracePeriodEndTime;
    }

    public GameInstance(DeathSwapPlugin plugin, String arenaId, ConfigManager.ArenaConfig config) {
        this.plugin = plugin;
        this.arenaId = arenaId;
        this.config = config;

        // Initialize team manager if teams are enabled
        if (config.teamsEnabled) {
            this.teamManager = new TeamManager(config);
        }
    }

    // =========================================
    // LOBBY MANAGEMENT
    // =========================================

    /**
     * Add a player to this arena's lobby.
     */
    public void joinLobby(Player player) {
        // Check if game is starting or full
        if (state == GameState.STARTING) {
            sendMessage(player, Lang.get("game-start-countdown"));
            return;
        }
        if (state == GameState.RUNNING) {
            sendMessage(player, Lang.get("game-started"));
            return;
        }
        if (lobbyPlayers.size() >= config.maxPlayers) {
            sendMessage(player, Lang.get("game-join-full"));
            return;
        }

        capturePlayerSnapshot(player);
        lobbyPlayers.add(player);
        readyPlayers.remove(player);
        plugin.getArenaManager().addPlayerToArena(player, arenaId);

        // Teleport to lobby world using native Paper async teleport (falls back to default world)
        World lobbyWorld = resolveLobbyWorld();
        if (lobbyWorld != null) {
            teleportPlayer(player, lobbyWorld, lobbyWorld.getSpawnLocation(), false);
        } else {
            sendMessage(player, Lang.get("error-lobby-world-not-found", "%world%",
                    config.lobbyWorld));
        }

        setupLobbyPlayer(player);
        broadcastLobby(Lang.get("game-join", "%player%", player.getName(), "%count%",
                String.valueOf(lobbyPlayers.size()), "%max%", String.valueOf(config.maxPlayers)));
    }

    /**
     * Setup a player's state for the lobby.
     */
    public void setupLobbyPlayer(Player player) {
        player.setGameMode(GameMode.ADVENTURE);
        player.getInventory().clear();
        player.setHealth(20);
        player.setFoodLevel(20);
        player.setSaturation(20);
        player.setFireTicks(0);

        // Remove all potion effects
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }

        // Give ready items (delayed by 2 ticks for safety)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            giveLobbyItems(player);
        }, 2L);
    }

    /**
     * Give the lobby items (ready toggle + hub return).
     */
    public void giveLobbyItems(Player player) {
        player.getInventory().clear();

        // Slot 0: Team Selector (Compass) — only if teams enabled
        if (config.teamsEnabled) {
            ItemStack compass = new ItemStack(Material.COMPASS);
            ItemMeta compassMeta = compass.getItemMeta();
            compassMeta.displayName(Lang.getComponent("item-team-select")
                    .decoration(TextDecoration.ITALIC, false));
            compass.setItemMeta(compassMeta);
            player.getInventory().setItem(0, compass);
        }

        // Slot 4: Not Ready
        ItemStack notReady = new ItemStack(Material.RED_CONCRETE);
        ItemMeta notReadyMeta = notReady.getItemMeta();
        notReadyMeta.displayName(Lang.getComponent("item-not-ready")
                .decoration(TextDecoration.ITALIC, false));
        notReady.setItemMeta(notReadyMeta);
        player.getInventory().setItem(4, notReady);

        // Slot 6: Player Config (Hopper)
        ItemStack configItem = new ItemStack(Material.HOPPER);
        ItemMeta configMeta = configItem.getItemMeta();
        configMeta.displayName(Lang.getComponent("item-player-config")
                .decoration(TextDecoration.ITALIC, false));
        configItem.setItemMeta(configMeta);
        player.getInventory().setItem(6, configItem);

        // Slot 8: Return to Hub
        ItemStack hubReturn = new ItemStack(Material.RED_BED);
        ItemMeta hubMeta = hubReturn.getItemMeta();
        hubMeta.displayName(Lang.getComponent("item-hub-return")
                .decoration(TextDecoration.ITALIC, false));
        hubReturn.setItemMeta(hubMeta);
        player.getInventory().setItem(8, hubReturn);
    }

    /**
     * Toggle a player's ready state.
     */
    public void toggleReady(Player player) {
        if (!lobbyPlayers.contains(player))
            return;

        // Prevent unready during countdown if configured
        if (state == GameState.STARTING && config.preventCancelAfterCountdown) {
            sendMessage(player, Lang.get("lobby-already-starting"));
            return;
        }

        if (readyPlayers.contains(player)) {
            // Unready
            readyPlayers.remove(player);
            broadcastLobby(Lang.get("lobby-unready", "%player%", player.getName()));

            // Update item to Not Ready
            ItemStack notReady = new ItemStack(Material.RED_CONCRETE);
            ItemMeta meta = notReady.getItemMeta();
            meta.displayName(Lang.getComponent("emoji-not-ready")
                    .color(NamedTextColor.RED)
                    .append(Lang.getComponent("item-click-right")
                            .color(NamedTextColor.GRAY))
                    .decoration(TextDecoration.ITALIC, false));
            notReady.setItemMeta(meta);
            player.getInventory().setItem(4, notReady);

            checkAllReady(); // Re-evaluate logic (cancels timer if needed)

        } else {
            // Ready
            readyPlayers.add(player);
            broadcastLobby(Lang.get("lobby-ready", "%player%", player.getName()));
            Compat.playSound(player, "entity.experience_orb.pickup", 1f, 1f);

            // Update item to Ready
            ItemStack ready = new ItemStack(Material.LIME_CONCRETE);
            ItemMeta meta = ready.getItemMeta();
            meta.displayName(Lang.getComponent("emoji-ready")
                    .color(NamedTextColor.GREEN)
                    .append(Lang.getComponent("item-click-cancel")
                            .color(NamedTextColor.GRAY))
                    .decoration(TextDecoration.ITALIC, false));
            ready.setItemMeta(meta);
            player.getInventory().setItem(4, ready);

            // Check if all ready
            checkAllReady();
        }
    }

    /**
     * Remove a player from this arena.
     */
    public void removePlayer(Player player) {
        // Already out of this arena (e.g. /ds leave after stopGame() sent
        // the player back to the main lobby and consumed their snapshot):
        // do nothing, and above all do not clear the restored inventory.
        boolean wasMember = lobbyPlayers.contains(player) || gamePlayers.contains(player)
                || alivePlayers.contains(player) || spectators.contains(player)
                || playerSnapshots.containsKey(player.getUniqueId());
        if (!wasMember) {
            plugin.getArenaManager().removePlayer(player);
            return;
        }
        lobbyPlayers.remove(player);
        readyPlayers.remove(player);
        gamePlayers.remove(player);
        alivePlayers.remove(player);
        spectators.remove(player);
        plugin.getArenaManager().removePlayer(player);

        // Remove from team
        if (teamManager != null) {
            teamManager.removeFromTeam(player);
        }

        if (bossBar != null) {
            player.hideBossBar(bossBar);
        }

        // Restore max health if modified by team penalty
        Attribute maxHealthAttr = Compat.getMaxHealthAttribute();
        AttributeInstance healthAttr = maxHealthAttr != null ? player.getAttribute(maxHealthAttr) : null;
        if (healthAttr != null && healthAttr.getBaseValue() < 20.0) {
            healthAttr.setBaseValue(20.0);
        }

        // Restore the pre-game state captured on join; without a snapshot
        // (restore-player-state disabled), clear inventory and effects.
        if (!restorePlayerSnapshot(player)) {
            player.getInventory().clear();
            for (org.bukkit.potion.PotionEffect effect : player.getActivePotionEffects()) {
                player.removePotionEffect(effect.getType());
            }
        }

        if (state == GameState.RUNNING) {
            checkWinCondition();
        } else if (dynamicInstance
                && state == GameState.WAITING
                && lobbyPlayers.isEmpty()
                && gamePlayers.isEmpty()
                && plugin.getConfigManager().isAutoCleanupEmptyDynamic()) {
            cancelStart();
            plugin.getArenaManager().unregisterDynamicArena(arenaId);
        }
    }

    /**
     * Handles the logic of a player disconnecting or leaving the game voluntarily.
     */
    public void handleDisconnectForfeit(Player player) {
        if (state == GameState.RUNNING && alivePlayers.contains(player)) {
            broadcastGame(Lang.get("game-quit-forfeit", "%player%", player.getName()));
        }
        removePlayer(player);
    }

    /**
     * Send a player back to the hub.
     */
    public void sendToHub(Player player) {
        boolean hadSnapshot = playerSnapshots.containsKey(player.getUniqueId());
        removePlayer(player);
        if (!hadSnapshot) {
            // Legacy hub behaviour when restore-player-state is disabled
            player.setGameMode(GameMode.ADVENTURE);
        }

        World hub = resolveHubWorld();
        if (hub != null) {
            teleportPlayer(player, hub, hub.getSpawnLocation(), false);
        }
    }

    /**
     * Teleport a player using native Paper teleport (sync or async), or an explicit
     * custom command override when configured. Legacy {@code mvtp} commands are skipped
     * automatically if Multiverse-Core is not installed.
     */
    private void teleportPlayer(Player player, World targetWorld, Location loc, boolean sync) {
        String cmd = config.teleportCommand;
        if (cmd == null || cmd.isBlank()) {
            cmd = plugin.getConfigManager().getTeleportCommand();
        }
        boolean hasCustomCmd = cmd != null && !cmd.isBlank();
        if (hasCustomCmd && cmd.trim().toLowerCase().startsWith("mvtp")
                && !plugin.getWorldResetManager().isMultiverseEnabled()) {
            hasCustomCmd = false;
        }

        if (hasCustomCmd) {
            String worldName = targetWorld != null ? targetWorld.getName() : "";
            String finalCmd = cmd.replace("%player%", player.getName())
                    .replace("%world%", worldName)
                    .replace("%x%", String.valueOf(loc.getX()))
                    .replace("%y%", String.valueOf(loc.getY()))
                    .replace("%z%", String.valueOf(loc.getZ()))
                    .replace("%yaw%", String.valueOf(loc.getYaw()))
                    .replace("%pitch%", String.valueOf(loc.getPitch()));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCmd);
            return;
        }

        if (sync) {
            if (player.isInsideVehicle()) {
                player.leaveVehicle();
            }
            player.teleport(loc);
        } else {
            player.teleportAsync(loc);
        }
    }

    /**
     * Resolve the lobby world without creating new worlds (falls back to server default world).
     */
    public World resolveLobbyWorld() {
        if (config.lobbyWorld != null && !config.lobbyWorld.isBlank()) {
            World configured = Bukkit.getWorld(config.lobbyWorld);
            if (configured != null) {
                return configured;
            }
        }
        return plugin.getWorldResetManager().getDefaultWorld();
    }

    /**
     * Resolve the hub world without creating new worlds (falls back to server default world).
     */
    public World resolveHubWorld() {
        String hubName = plugin.getConfigManager().getHubWorld();
        if (hubName != null && !hubName.isBlank()) {
            World configured = Bukkit.getWorld(hubName);
            if (configured != null) {
                return configured;
            }
        }
        return plugin.getWorldResetManager().getDefaultWorld();
    }

    /**
     * Returns true when this arena uses single-world mode (either configured explicitly
     * or because its game-world points to the server's default world).
     */
    public boolean isSingleWorldEffective() {
        return config.singleWorldMode || plugin.getWorldResetManager().isDefaultWorld(config.gameWorld);
    }

    public boolean isNetherActive() {
        return !isSingleWorldEffective() && config.netherEnabled;
    }

    public boolean isEndActive() {
        return !isSingleWorldEffective() && config.endEnabled;
    }

    public void markAsDynamicInstance(String templateArenaId) {
        this.dynamicInstance = true;
        this.templateArenaId = templateArenaId;
    }

    public boolean isDynamicInstance() {
        return dynamicInstance;
    }

    public String getTemplateArenaId() {
        return templateArenaId;
    }

    public World getActiveGameWorld() {
        return activeGameWorld;
    }

    public String getActiveGameWorldName() {
        return activeGameWorld != null ? activeGameWorld.getName() : config.gameWorld;
    }

    // =========================================
    // GAME START SEQUENCE
    // =========================================

    /**
     * Check if all lobby players are ready and enough to start.
     */
    private void checkAllReady() {
        if (state != GameState.WAITING && state != GameState.STARTING)
            return;

        int readyCount = readyPlayers.size();
        int totalPlayers = lobbyPlayers.size();
        int minPlayers = config.minPlayers;
        int maxPlayers = config.maxPlayers;

        // Global Constraint: players >= 2 (unless debug)
        if (totalPlayers < 2 && !config.debugMode) {
            cancelStart(); // Cancel everything
            return;
        }

        boolean shouldStart = false;
        boolean antiAfkTrigger = false;

        if (config.launchMode == ConfigManager.LaunchMode.MAXIMUM) {
            // MAX Logic: Wait for full lobby
            if (totalPlayers < maxPlayers) {
                // Not full - do nothing (wait)
            } else {
                // Full
                if (readyCount == totalPlayers) {
                    shouldStart = true;
                } else if (readyCount == totalPlayers - 1) {
                    antiAfkTrigger = true;
                }
            }
        } else {
            // MINIMUM Logic
            if (totalPlayers >= minPlayers) {
                if (readyCount == totalPlayers) {
                    shouldStart = true;
                } else if (readyCount == totalPlayers - 1) {
                    antiAfkTrigger = true;
                }
            }
        }

        if (shouldStart) {
            // If already starting, do nothing
            if (state == GameState.STARTING && startTask != null) {
                return;
            }

            cancelForceStartTimer(); // Stop AFK timer if running
            broadcastLobby(Lang.get("lobby-all-ready"));
            state = GameState.STARTING; // Lock ready status

            // Schedule actual start
            startTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                startTask = null; // Clear task ref
                startGame(false);
            }, 60L); // 3s

        } else if (antiAfkTrigger) {
            // Cancel pending start if we fell back to AFK trigger (e.g. someone unreadied)
            if (state == GameState.STARTING) {
                cancelStart();
                // We fall through to startForceStartTimer below immediately
            }

            if (forceStartTask == null) {
                startForceStartTimer();
            }
        } else {
            // Conditions not met, cancel everything
            cancelStart();
        }
    }

    private void startForceStartTimer() {
        // ... (Existing logic, but ensure we don't double start)
        if (forceStartTask != null)
            return;

        int delay = config.forceStartDelay > 0 ? config.forceStartDelay : 30;
        forceStartCountdown = delay;
        broadcastLobby(Lang.get("lobby-forcestart-countdown", "%time%", String.valueOf(forceStartCountdown)));

        forceStartTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (state != GameState.WAITING) {
                cancelForceStartTimer();
                return;
            }

            forceStartCountdown--;
            if (forceStartCountdown <= 0) {
                cancelForceStartTimer();
                forceAllReadyAndStart();
                return;
            }

            if (forceStartCountdown <= 5 || forceStartCountdown == 10 || forceStartCountdown == 20) {
                broadcastLobby(Lang.get("lobby-forcestart-countdown", "%time%", String.valueOf(forceStartCountdown)));
            }
        }, 20L, 20L);
    }

    /**
     * Cancels ONLY the AFK/Force Start timer.
     */
    private void cancelForceStartTimer() {
        if (forceStartTask != null) {
            forceStartTask.cancel();
            forceStartTask = null;
            // No broadcast here to avoid spam, usually handled by cancelStart or
            // checkAllReady logic
        }
    }

    /**
     * Cancels ALL start timers (AFK and Final Countdown) and resets state.
     */
    private void cancelStart() {
        boolean wasStarting = (state == GameState.STARTING);
        boolean wasForceTimer = (forceStartTask != null);

        cancelForceStartTimer();

        if (startTask != null) {
            startTask.cancel();
            startTask = null;
        }

        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }

        if (pendingWorldPrep != null) {
            pendingWorldPrep.cancel(false);
            pendingWorldPrep = null;
        }

        if (plugin.getVoteManager() != null) {
            plugin.getVoteManager().cancelVote(arenaId);
        }

        if (isSingleWorldEffective() && activeGameWorld != null) {
            plugin.getWorldResetManager().destroyEphemeralWorld(arenaId, resolveHubWorld());
            activeGameWorld = null;
        }

        if (wasStarting || wasForceTimer) {
            state = GameState.WAITING;
            broadcastLobby(Lang.get("lobby-cancel-not-enough")); // Or generic cancel message
        }
    }

    private void forceAllReadyAndStart() {
        for (Player p : lobbyPlayers) {
            if (!readyPlayers.contains(p)) {
                readyPlayers.add(p);
                // Update item visual
                ItemStack ready = new ItemStack(Material.LIME_CONCRETE);
                ItemMeta meta = ready.getItemMeta();
                meta.displayName(Lang.getComponent("emoji-ready")
                        .color(NamedTextColor.GREEN)
                        .append(Lang.getComponent("item-click-cancel")
                                .color(NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false));
                ready.setItemMeta(meta);
                p.getInventory().setItem(4, ready);
            }
        }
        broadcastLobby(Lang.get("lobby-all-ready")); // Broadcast that everyone is now ready
        Bukkit.getScheduler().runTaskLater(plugin, () -> startGame(false), 60L); // 3 seconds
    }

    /**
     * Start the game sequence.
     *
     * @param debug if true, bypasses minimum player checks
     */
    public void startGame(boolean debug) {
        if (state == GameState.RUNNING) {
            return;
        }
        if (state != GameState.WAITING && state != GameState.STARTING)
            return;

        this.testMode = debug;

        // Verify player count if not debug
        if (!this.testMode && !config.debugMode && lobbyPlayers.size() < 2) {
            state = GameState.WAITING;
            broadcastLobby(
                    Lang.get("game-not-enough-players", "%count%", String.valueOf(lobbyPlayers.size()), "%min%", "2"));
            return;
        }

        state = GameState.STARTING;

        // --- Seed Voting or Random Pick ---
        List<SeedEntry> viableSeeds = config.customArenaSeedOnly ? config.seeds
                : plugin.getConfigManager().getGlobalSeeds();

        if (!config.lightningStart && config.votingEnabled && plugin.getConfigManager().isVotingEnabled()
                && plugin.getVoteManager() != null
                && !viableSeeds.isEmpty() && lobbyPlayers.size() >= 2) {
            // Start a vote, then continue with the winner
            int voteTime = config.voteTime > 0 ? config.voteTime : plugin.getConfigManager().getVoteTime();
            plugin.getVoteManager().startVote(this, viableSeeds, lobbyPlayers, voteTime, (seed) -> {
                broadcastLobby(Lang.get("vote-result", "%seed%", seed.name()));
                continueStartWithSeed(seed);
            });
        } else {
            // No voting — pick random seed
            SeedEntry seed;
            if (viableSeeds.isEmpty()) {
                seed = new SeedEntry("random", "Random World");
            } else {
                seed = viableSeeds.get(ThreadLocalRandom.current().nextInt(viableSeeds.size()));
            }
            broadcastLobby(Lang.get("vote-random", "%seed%", seed.name()));
            continueStartWithSeed(seed);
        }
    }

    /**
     * Continue the start sequence after seed selection.
     * Uses the integrated WorldResetManager by default, overlapping world creation,
     * parallel async spawn finding, and spawn chunk preloading with the lobby countdown.
     */
    private void continueStartWithSeed(SeedEntry seed) {
        List<String> commands = config.worldResetCommands;
        if (commands == null) {
            commands = plugin.getConfigManager().getWorldResetCommands();
        }

        boolean useBuiltin = plugin.getConfigManager().isBuiltinReset(commands);
        final int expectedPlayers = Math.max(1, lobbyPlayers.size());
        final int preloadRadius = plugin.getConfigManager().getWorldResetPreloadRadius();
        final long startMs = System.currentTimeMillis();

        if (useBuiltin) {
            World fallback = resolveHubWorld();
            CompletableFuture<World> worldFuture;

            if (isSingleWorldEffective()) {
                worldFuture = plugin.getWorldResetManager()
                        .prepareSingleWorldAsync(arenaId, seed.seed(), fallback,
                                config.spawnRadius, config.worldBorderSize);
            } else {
                CompletableFuture<World> overworldFuture = plugin.getWorldResetManager()
                        .resetDedicatedWorldAsync(config.gameWorld, World.Environment.NORMAL, seed.seed(), fallback,
                                config.spawnRadius, config.worldBorderSize);

                List<CompletableFuture<?>> extras = new ArrayList<>();
                extras.add(overworldFuture);
                if (isNetherActive()) {
                    extras.add(plugin.getWorldResetManager()
                            .resetDedicatedWorldAsync(config.gameWorldNether, World.Environment.NETHER, seed.seed(),
                                    fallback, config.spawnRadius, config.worldBorderSize));
                }
                if (isEndActive()) {
                    extras.add(plugin.getWorldResetManager()
                            .resetDedicatedWorldAsync(config.gameWorldEnd, World.Environment.THE_END, seed.seed(),
                                    fallback, config.spawnRadius, config.worldBorderSize));
                }
                worldFuture = CompletableFuture.allOf(extras.toArray(new CompletableFuture[0]))
                        .thenCompose(v -> overworldFuture);
            }

            CompletableFuture<PreparedGameStart> prepFuture = new CompletableFuture<>();
            this.pendingWorldPrep = prepFuture;

            worldFuture.whenComplete((world, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
                if (ex != null || world == null) {
                    prepFuture.completeExceptionally(ex != null ? ex
                            : new IllegalStateException("World reset returned null for arena " + arenaId));
                    return;
                }
                if (state != GameState.STARTING || prepFuture.isCancelled()) {
                    if (isSingleWorldEffective()) {
                        plugin.getWorldResetManager().destroyEphemeralWorld(arenaId, resolveHubWorld());
                    }
                    activeGameWorld = null;
                    prepFuture.cancel(false);
                    return;
                }

                this.activeGameWorld = world;
                setGameRules();

                plugin.getWorldResetManager()
                        .prepareSpawnsAndPreloadAsync(world, expectedPlayers,
                                config.spawnRadius, config.minPlayerDistance, config.rtpMaxRetries, preloadRadius)
                        .whenComplete((spawns, spawnEx) -> {
                            if (spawnEx != null) {
                                prepFuture.completeExceptionally(spawnEx);
                                return;
                            }
                            long elapsed = System.currentTimeMillis() - startMs;
                            plugin.getLogger().info("Arena '" + arenaId + "' world '" + world.getName()
                                    + "' ready in " + elapsed + "ms (" + spawns.size() + " spawn(s) preloaded).");
                            prepFuture.complete(new PreparedGameStart(world, spawns));
                        });
            }));

            startCountdown(prepFuture);
            return;
        }

        // Legacy external reset commands (or disabled reset when commands list is empty)
        boolean mvEnabled = plugin.getWorldResetManager().isMultiverseEnabled();
        if (config.worldLoadEnabled && config.worldLoadCommand != null && !config.worldLoadCommand.isBlank()
                && (!config.worldLoadCommand.trim().toLowerCase().startsWith("mv ") || mvEnabled)) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    config.worldLoadCommand.replace("%world%", config.gameWorld));
            if (isNetherActive()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                        config.worldLoadCommand.replace("%world%", config.gameWorldNether));
            }
            if (isEndActive()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                        config.worldLoadCommand.replace("%world%", config.gameWorldEnd));
            }
        }

        if (commands != null && !commands.isEmpty()) {
            for (String cmd : commands) {
                if (cmd != null && (!cmd.trim().toLowerCase().startsWith("mv ") || mvEnabled)) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            cmd.replace("%world%", config.gameWorld).replace("%seed%", seed.seed()));
                }
            }
            if (isNetherActive()) {
                for (String cmd : commands) {
                    if (cmd != null && (!cmd.trim().toLowerCase().startsWith("mv ") || mvEnabled)) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                                cmd.replace("%world%", config.gameWorldNether).replace("%seed%", seed.seed()));
                    }
                }
            }
            if (isEndActive()) {
                for (String cmd : commands) {
                    if (cmd != null && (!cmd.trim().toLowerCase().startsWith("mv ") || mvEnabled)) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                                cmd.replace("%world%", config.gameWorldEnd).replace("%seed%", seed.seed()));
                    }
                }
            }
        }

        CompletableFuture<PreparedGameStart> prepFuture = new CompletableFuture<>();
        this.pendingWorldPrep = prepFuture;
        long postResetDelay = config.lightningStart ? 1L : 10L;

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (state != GameState.STARTING || prepFuture.isCancelled()) {
                return;
            }
            World world = Bukkit.getWorld(config.gameWorld);
            if (world == null) {
                world = plugin.getWorldResetManager().getDefaultWorld();
            }
            if (world == null) {
                prepFuture.completeExceptionally(new IllegalStateException(
                        "Game world '" + config.gameWorld + "' is not loaded."));
                return;
            }
            this.activeGameWorld = world;
            setGameRules();

            final World finalWorld = world;
            plugin.getWorldResetManager()
                    .prepareSpawnsAndPreloadAsync(finalWorld, expectedPlayers,
                            config.spawnRadius, config.minPlayerDistance, config.rtpMaxRetries, preloadRadius)
                    .whenComplete((spawns, spawnEx) -> {
                        if (spawnEx != null) {
                            prepFuture.completeExceptionally(spawnEx);
                        } else {
                            prepFuture.complete(new PreparedGameStart(finalWorld, spawns));
                        }
                    });
        }, postResetDelay);

        startCountdown(prepFuture);
    }

    /**
     * Countdown sequence overlapped concurrently with world reset and chunk preloading.
     */
    private void startCountdown(CompletableFuture<PreparedGameStart> prepFuture) {
        final int waitTime = config.lightningStart ? 0 : Math.max(0, config.loadTime);
        if (waitTime <= 0) {
            if (plugin.getSoundManager() != null) {
                for (Player p : lobbyPlayers) {
                    plugin.getSoundManager().playSound("countdown-go", p);
                }
            }
            awaitPreparedAndLaunch(prepFuture);
            return;
        }

        broadcastLobby(Lang.get("game-generating", "%time%", String.valueOf(waitTime)));

        countdownTask = new BukkitRunnable() {
            int remaining = waitTime;

            @Override
            public void run() {
                if (state != GameState.STARTING) {
                    cancel();
                    countdownTask = null;
                    return;
                }

                if (!testMode && !config.debugMode && lobbyPlayers.size() < 2) {
                    cancel();
                    countdownTask = null;
                    cancelStart();
                    return;
                }

                if (remaining <= 5 && remaining > 0) {
                    broadcastLobby(Lang.get("game-teleporting", "%time%",
                            String.valueOf(remaining)));
                    if (plugin.getSoundManager() != null) {
                        for (Player p : lobbyPlayers) {
                            plugin.getSoundManager().playSound("countdown-tick", p);
                        }
                    }
                }

                if (remaining <= 0) {
                    cancel();
                    countdownTask = null;
                    if (plugin.getSoundManager() != null) {
                        for (Player p : lobbyPlayers) {
                            plugin.getSoundManager().playSound("countdown-go", p);
                        }
                    }
                    awaitPreparedAndLaunch(prepFuture);
                    return;
                }

                remaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    /**
     * Launch immediately if the prepared world & spawn chunks are already ready;
     * otherwise wait directly on the completion future with a 60s timeout.
     */
    private void awaitPreparedAndLaunch(CompletableFuture<PreparedGameStart> prepFuture) {
        if (prepFuture == null) {
            state = GameState.WAITING;
            broadcastLobby(Lang.get("game-world-load-timeout"));
            return;
        }

        if (prepFuture.isDone()) {
            finishPreparedLaunch(prepFuture);
            return;
        }

        broadcastLobby(Lang.get("game-waiting-world"));
        prepFuture.orTimeout(60, TimeUnit.SECONDS).whenComplete((ignored, ex) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (state != GameState.STARTING) {
                        return;
                    }
                    if (ex != null) {
                        plugin.getLogger().severe("World failed to prepare for arena " + arenaId + ": " + ex.getMessage());
                        if (isSingleWorldEffective() && activeGameWorld != null) {
                            plugin.getWorldResetManager().destroyEphemeralWorld(arenaId, resolveHubWorld());
                            activeGameWorld = null;
                        }
                        pendingWorldPrep = null;
                        broadcastLobby(Lang.get("game-world-load-timeout"));
                        state = GameState.WAITING;
                        return;
                    }
                    finishPreparedLaunch(prepFuture);
                }));
    }

    private void finishPreparedLaunch(CompletableFuture<PreparedGameStart> prepFuture) {
        if (state != GameState.STARTING) {
            return;
        }
        PreparedGameStart prepared;
        try {
            prepared = prepFuture.join();
        } catch (Exception ex) {
            plugin.getLogger().severe("World preparation failed for arena " + arenaId + ": " + ex.getMessage());
            pendingWorldPrep = null;
            if (isSingleWorldEffective() && activeGameWorld != null) {
                plugin.getWorldResetManager().destroyEphemeralWorld(arenaId, resolveHubWorld());
                activeGameWorld = null;
            }
            broadcastLobby(Lang.get("game-world-load-timeout"));
            state = GameState.WAITING;
            return;
        }
        pendingWorldPrep = null;

        // Initialize boss bar
        currentSwapInterval = config.getNextSwapInterval();
        if (config.uiMode == UIMode.RICH) {
            bossBar = BossBar.bossBar(
                    Lang.getComponent("bossbar-next-swap")
                            .color(NamedTextColor.GOLD),
                    1.0f,
                    BossBar.Color.YELLOW,
                    BossBar.Overlay.NOTCHED_10);
        }

        // Initialize grace period BEFORE teleport to ensure coverage
        long protectionMillis = config.spawnProtection * 1000L;
        gracePeriodEndTime = System.currentTimeMillis() + protectionMillis + config.gracePeriodBuffer * 1000L;

        teleportPlayersToGame(prepared.world(), prepared.spawns());
    }

    /**
     * Set game rules on the active game world via Bukkit API.
     */
    private void setGameRules() {
        World world = getActiveGameWorld();
        if (world != null) {
            applyGameRulesToWorld(world);
            setPortalGameRule(world, "allow_entering_nether_using_portals", isNetherActive());
        }

        if (isNetherActive()) {
            World nether = Bukkit.getWorld(config.gameWorldNether);
            if (nether != null) {
                applyGameRulesToWorld(nether);
            }
        }
        if (isEndActive()) {
            World end = Bukkit.getWorld(config.gameWorldEnd);
            if (end != null) {
                applyGameRulesToWorld(end);
            }
        }
    }

    /**
     * Set a portal-related boolean gamerule on a world (if it exists in this MC version).
     */
    private void setPortalGameRule(World world, String snakeCaseName, boolean value) {
        Compat.setBooleanGameRule(world, snakeCaseName, value);
    }

    /**
     * Apply all configured gamerules and PvP setting to a specific world.
     */
    private void applyGameRulesToWorld(World world) {
        // Apply specialized settings
        world.setPVP(config.pvpEnabled);

        // Apply gamerules dynamically (supports both snake_case and camelCase across MC 1.18.2 - 26.4+)
        for (Map.Entry<String, String> entry : config.gamerules.entrySet()) {
            boolean applied;
            try {
                applied = Compat.setGameRule(world, entry.getKey(), entry.getValue());
            } catch (NumberFormatException e) {
                plugin.getLogger()
                        .warning("Invalid integer for gamerule " + entry.getKey() + ": " + entry.getValue());
                continue;
            }
            if (!applied) {
                // Fallback to Multiverse command only if installed
                if (plugin.getWorldResetManager().isMultiverseEnabled()) {
                    plugin.getLogger().warning("Unknown GameRule '" + entry.getKey() + "', trying via Multiverse...");
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "mv gamerule set " + entry.getKey() + " " + entry.getValue() + " " + world.getName());
                } else {
                    plugin.getLogger().warning("Unknown GameRule '" + entry.getKey() + "' skipped.");
                }
            }
        }

        // Invisible RAM safeguard: lower max_entity_cramming when optimization is active
        if (!config.gamerules.containsKey("max_entity_cramming")
                && !config.gamerules.containsKey("maxEntityCramming")
                && plugin.getConfigManager().getWorldOptimizationConfig().enabled) {
            Compat.setIntGameRule(world, "max_entity_cramming", 16);
        }
    }

    /**
     * Teleport all ready lobby players into the prepared game world using precomputed,
     * preloaded spawn locations for near-instant launch.
     */
    private void teleportPlayersToGame(World gameWorld, List<Location> precomputedSpawns) {
        if (gameWorld == null) {
            plugin.getLogger().severe("Game world is not loaded for arena '" + arenaId + "'!");
            state = GameState.WAITING;
            return;
        }

        List<Player> playersToTeleport = new ArrayList<>(lobbyPlayers);
        final int totalPlayers = playersToTeleport.size();
        if (totalPlayers == 0) {
            state = GameState.WAITING;
            return;
        }
        final AtomicInteger teleportedCount = new AtomicInteger(0);

        lobbyPlayers.clear();
        readyPlayers.clear();

        List<Location> assignedSpawns = new ArrayList<>(precomputedSpawns);

        for (int i = 0; i < totalPlayers; i++) {
            Player player = playersToTeleport.get(i);

            player.getInventory().clear();
            player.setHealth(20);
            player.setFoodLevel(20);
            player.setSaturation(20);

            gamePlayers.add(player);
            alivePlayers.add(player);

            if (i < precomputedSpawns.size()) {
                Location targetLoc = precomputedSpawns.get(i);
                player.teleportAsync(targetLoc).thenAccept(success -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) {
                        if (teleportedCount.incrementAndGet() == totalPlayers) {
                            onAllPlayersTeleported();
                        }
                        return;
                    }
                    finalizePlayerArrival(player, targetLoc);
                    if (teleportedCount.incrementAndGet() == totalPlayers) {
                        onAllPlayersTeleported();
                    }
                }));
            } else {
                // Extra player joined during countdown: find spawn asynchronously
                teleportRandomlyAsync(player, gameWorld, assignedSpawns, config.minPlayerDistance).thenAccept(success ->
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (success && player.isOnline()) {
                                assignedSpawns.add(player.getLocation().clone());
                                finalizePlayerArrival(player, player.getLocation());
                            } else if (!success) {
                                plugin.getLogger().warning("Failed to RTP player " + player.getName());
                            }
                            if (teleportedCount.incrementAndGet() == totalPlayers) {
                                onAllPlayersTeleported();
                            }
                        }));
            }
        }
    }

    private void finalizePlayerArrival(Player player, Location targetLoc) {
        Compat.setRespawnLocation(player, targetLoc, true);
        player.setGameMode(GameMode.SURVIVAL);
        if (config.uiMode == UIMode.RICH && bossBar != null) {
            player.showBossBar(bossBar);
        }

        int prot = config.spawnProtection;
        if (prot > 0) {
            PotionEffectType resistance = Compat.getResistanceEffect();
            if (resistance != null) {
                player.addPotionEffect(
                        new PotionEffect(resistance, prot * 20, 255, false, false));
            }
            player.addPotionEffect(
                    new PotionEffect(PotionEffectType.SLOW_FALLING, prot * 20, 0, false, false));
            player.addPotionEffect(
                    new PotionEffect(PotionEffectType.FIRE_RESISTANCE, prot * 20, 0, false, false));
            player.addPotionEffect(
                    new PotionEffect(PotionEffectType.SATURATION, prot * 20, 255, false, false));
        }
    }

    private void onAllPlayersTeleported() {
        // Verify player count
        if (!testMode) {
            if (alivePlayers.size() < config.minPlayers) {
                plugin.getLogger()
                        .warning("Not enough players to start (" + alivePlayers.size() + "/" + config.minPlayers + ")");
                broadcastLobby(Lang.get("game-not-enough-players", "%count%",
                        String.valueOf(alivePlayers.size()), "%min%", String.valueOf(config.minPlayers)));
                state = GameState.WAITING;
                cleanup();
                return;
            }
        }

        // Auto-balance teams before starting
        if (teamManager != null && config.teamAutoAssign) {
            teamManager.autoBalanceTeams(alivePlayers);
            // Announce teams
            broadcastGame(Lang.get("team-game-start"));
            for (TeamManager.Team team : teamManager.getAllTeams()) {
                if (!team.getMembers().isEmpty()) {
                    StringBuilder members = new StringBuilder();
                    for (Player p : team.getAlivePlayers(alivePlayers)) {
                        if (members.length() > 0) members.append(", ");
                        members.append(p.getName());
                    }
                    broadcastGame("&" + getTeamColorCode(team) + "&l" + team.getDisplayName()
                            + " &7: &f" + members);
                }
            }
        }

        // Start!
        state = GameState.RUNNING;
        globalTimer = config.maxGameTime;
        swapTimer = currentSwapInterval;
        gameStartEpoch = System.currentTimeMillis();

        // Record games played for stats
        if (plugin.getConfigManager().isStatsEnabled() && plugin.getStatsManager() != null) {
            for (Player p : alivePlayers) {
                plugin.getStatsManager().addGamePlayed(p.getUniqueId(), p.getName());
            }
        }

        broadcastGame(Lang.get("game-started"));

        if (plugin.getSoundManager() != null) {
            plugin.getSoundManager().playSoundAll("game-start", gamePlayers);
        }

        if (config.gameType == GameType.DEATHSWAP) {
            if (config.pvpEnabled) {
                broadcastGame(Lang.get("game-pvp-on", "%time%",
                        String.valueOf(config.spawnProtection)));
            } else {
                broadcastGame(Lang.get("game-pvp-off", "%time%",
                        String.valueOf(config.spawnProtection)));
            }
            if (!isNetherActive() || !isEndActive()) {
                broadcastGame(Lang.get("game-nether-end-disabled"));
            }
        }

        // Starter kit / setup commands, now that everyone is in the game world
        runGameStartCommands();

        startGameLoop();
    }

    /**
     * Run the configured game-start commands from the console.
     * <p>
     * Commands come from the arena's {@code game-start-commands} list, or the
     * global list in config.yml when the arena does not define its own.
     * A command containing {@code %player%} (or {@code %uuid%}) is executed
     * once per alive player; any other command is executed once.
     * Placeholders: {@code %player%}, {@code %uuid%}, {@code %arena%},
     * {@code %world%}, {@code %players%} (comma-separated names) and
     * {@code %player_count%}. A leading {@code /} is optional.
     * Example starter kit:
     * <pre>
     * game-start-commands:
     *   - "give %player% minecraft:water_bucket"
     *   - "give %player% minecraft:bread 8"
     * </pre>
     * A failing command is logged and never blocks the game start.
     */
    private void runGameStartCommands() {
        List<String> commands = config.gameStartCommands;
        if (commands == null) {
            commands = plugin.getConfigManager().getGameStartCommands();
        }
        if (commands == null || commands.isEmpty()) {
            return;
        }

        String playerNames = alivePlayers.stream()
                .map(Player::getName)
                .collect(Collectors.joining(","));

        for (String rawCommand : commands) {
            if (rawCommand == null) {
                continue;
            }
            String command = rawCommand.trim();
            if (command.startsWith("/")) {
                command = command.substring(1).trim();
            }
            if (command.isEmpty() || command.startsWith("#")) {
                continue;
            }

            String base = command
                    .replace("%arena%", arenaId)
                    .replace("%world%", getActiveGameWorldName())
                    .replace("%players%", playerNames)
                    .replace("%player_count%", String.valueOf(alivePlayers.size()));

            if (base.contains("%player%") || base.contains("%uuid%")) {
                for (Player player : alivePlayers) {
                    dispatchGameStartCommand(base
                            .replace("%player%", player.getName())
                            .replace("%uuid%", player.getUniqueId().toString()));
                }
            } else {
                dispatchGameStartCommand(base);
            }
        }
    }

    private void dispatchGameStartCommand(String command) {
        try {
            if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command)) {
                plugin.getLogger().warning(
                        "Game-start command failed for arena " + arenaId + ": " + command);
            }
        } catch (Exception e) {
            plugin.getLogger().warning(
                    "Game-start command errored for arena " + arenaId + ": " + command
                            + " (" + e.getMessage() + ")");
        }
    }

    /**
     * Async random teleport logic with smart scatter support.
     */
    private CompletableFuture<Boolean> teleportRandomlyAsync(Player player, World world,
            List<Location> existingSpawns, int minDistance) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();

        findSafeLocationAsync(world, config.spawnRadius, existingSpawns, minDistance).thenAccept(loc -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (loc != null) {
                    player.teleportAsync(loc);
                    Compat.setRespawnLocation(player, loc, true);

                    // Temporary fall damage immunity
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 200, 0, false, false));
                    PotionEffectType resistance = Compat.getResistanceEffect();
                    if (resistance != null) {
                        player.addPotionEffect(new PotionEffect(resistance, 100, 4, false, false));
                    }

                    future.complete(true);
                } else {
                    future.complete(false);
                }
            });
        });

        return future;
    }

    private CompletableFuture<Location> findSafeLocationAsync(World world, int radius,
            List<Location> existingSpawns, int minDistance) {
        CompletableFuture<Location> future = new CompletableFuture<>();
        findSafeLocationRecursive(world, radius, config.rtpMaxRetries, existingSpawns, minDistance, future);
        return future;
    }

    private void findSafeLocationRecursive(World world, int radius, int attempts,
            List<Location> existingSpawns, int minDistance,
            CompletableFuture<Location> future) {
        if (attempts <= 0) {
            plugin.getLogger().warning("Could not find safe RTP location after retries.");
            future.complete(world.getSpawnLocation()); // Fallback
            return;
        }

        int x = ThreadLocalRandom.current().nextInt(-radius, radius);
        int z = ThreadLocalRandom.current().nextInt(-radius, radius);

        // Load chunk async
        world.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk -> {
            int y;
            if (world.getEnvironment() == World.Environment.NETHER) {
                y = getNetherSafeY(chunk, x, z);
            } else {
                y = world.getHighestBlockYAt(x, z);
            }

            if (y == -1) {
                findSafeLocationRecursive(world, radius, attempts - 1, existingSpawns, minDistance, future);
                return;
            }

            Location loc = new Location(world, x + 0.5, y + 1, z + 0.5);
            Material block = loc.getBlock().getRelative(org.bukkit.block.BlockFace.DOWN).getType();

            if (isSafeBlock(block) && isDistanceSafe(loc, existingSpawns, minDistance)) {
                future.complete(loc);
            } else {
                // Retry
                findSafeLocationRecursive(world, radius, attempts - 1, existingSpawns, minDistance, future);
            }
        }).exceptionally(ex -> {
            ex.printStackTrace();
            future.complete(world.getSpawnLocation());
            return null;
        });
    }

    private int getNetherSafeY(org.bukkit.Chunk chunk, int x, int z) {
        int lx = x & 15;
        int lz = z & 15;
        for (int y = 118; y > 31; y--) {
            Material block = chunk.getBlock(lx, y, lz).getType();
            if (isSafeBlock(block)) {
                Material above1 = chunk.getBlock(lx, y + 1, lz).getType();
                Material above2 = chunk.getBlock(lx, y + 2, lz).getType();
                if ((above1 == Material.AIR || above1 == Material.CAVE_AIR) &&
                        (above2 == Material.AIR || above2 == Material.CAVE_AIR)) {
                    return y;
                }
            }
        }
        return -1;
    }

    /**
     * Check if a location is far enough from all existing spawn points.
     */
    private boolean isDistanceSafe(Location loc, List<Location> existingSpawns, int minDistance) {
        if (minDistance <= 0 || existingSpawns.isEmpty())
            return true;
        double minDistSq = (double) minDistance * minDistance;
        for (Location spawn : existingSpawns) {
            double dx = loc.getX() - spawn.getX();
            double dz = loc.getZ() - spawn.getZ();
            if (dx * dx + dz * dz < minDistSq) {
                return false;
            }
        }
        return true;
    }

    private boolean isSafeBlock(Material mat) {
        if (mat == Material.LAVA || mat == Material.WATER || mat == Material.CACTUS || mat == Material.MAGMA_BLOCK)
            return false;
        if (mat.isAir())
            return false;
        // Avoid leaves/trees for now?
        return mat.isSolid();
    }

    // Removed spreadPlayers() as it is replaced by RTP logic

    // =========================================
    // GAME LOOP
    // =========================================

    /**
     * Start the main game loop (ticks every second).
     * Protected so subclasses can override with their own loop.
     */
    protected void startGameLoop() {
        gameLoopTask = new BukkitRunnable() {
            @Override
            public void run() {
                // plugin.getLogger().info("[Debug] GameLoop tick. State: " + state + ", Timer:
                // " + swapTimer);
                if (state != GameState.RUNNING) {
                    plugin.getLogger().warning("[Debug] Game loop running but state is " + state + ". Cancelling.");
                    cancel();
                    return;
                }

                globalTimer--;
                swapTimer--;

                // Update UI based on mode
                if (config.uiMode == UIMode.RICH) {
                    updateBossBar();
                    updateActionBar();
                } else {
                    updateCleanUI();
                }

                // Swap check
                if (swapTimer <= 0) {
                    performSwap(); // This initiates the teleport logic

                    // Assign challenges after swap
                    if (plugin.getConfigManager().isChallengesEnabled() && plugin.getChallengeManager() != null) {
                        plugin.getChallengeManager().assignChallenges(GameInstance.this);
                    }

                    // Get next interval (random or fixed)
                    currentSwapInterval = config.getNextSwapInterval();
                    swapTimer = currentSwapInterval;

                    if (config.gameEndMode == ConfigManager.GameEndMode.ROUNDS && currentRound >= config.maxRounds) {
                        broadcastGame(Lang.get("game-timeout"));
                        stopGame();
                        return;
                    }
                    currentRound++;
                }

                // Global time check
                if (config.gameEndMode == ConfigManager.GameEndMode.TIME && globalTimer <= 0) {
                    broadcastGame(Lang.get("game-timeout"));
                    stopGame();
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    /**
     * Update the boss bar display.
     */
    private void updateBossBar() {
        if (bossBar == null)
            return;

        int minutes = swapTimer / 60;
        int seconds = swapTimer % 60;
        String timeText = String.format("%d:%02d", minutes, seconds);

        bossBar.name(Lang.getComponent("bossbar-next-swap")
                .color(NamedTextColor.GOLD)
                .append(Component.text(timeText, NamedTextColor.YELLOW)));

        float progress = Math.max(0, Math.min(1, (float) swapTimer / currentSwapInterval));
        bossBar.progress(progress);

        if (swapTimer <= 10) {
            bossBar.color(BossBar.Color.RED);
        } else {
            bossBar.color(BossBar.Color.YELLOW);
        }
    }

    /**
     * Update action bar for all alive players.
     */
    private void updateActionBar() {
        for (Player p : alivePlayers) {
            if (swapTimer <= 10) {
                p.sendActionBar(Lang.getComponent("actionbar-swap")
                        .replaceText(b -> b.matchLiteral("%time%").replacement(String.valueOf(swapTimer)))
                        .color(NamedTextColor.RED).decoration(TextDecoration.BOLD, true));
                if (swapTimer <= 5) {
                    if (plugin.getSoundManager() != null) {
                        plugin.getSoundManager().playSound("countdown-tick", p);
                    } else {
                        Compat.playSound(p, "block.note_block.hat", 1f, 2f);
                    }
                }
            } else {
                p.sendActionBar(Lang.getComponent("actionbar-survivors")
                        .color(NamedTextColor.GRAY)
                        .append(Component.text(String.valueOf(alivePlayers.size()), NamedTextColor.WHITE)));
            }
        }
    }

    // =========================================
    // SWAP MECHANIC
    // =========================================

    /**
     * Perform the swap: circular rotation of all alive players' positions.
     */
    public void performSwap() {
        broadcastGame(Lang.get("swap-blindness"));

        List<Player> survivors = new ArrayList<>(alivePlayers);
        int count = survivors.size();

        if (count < 2) {
            if (testMode) {
                broadcastGame("&7(Mode Test: Pas de swap en solo)");
            }
            return;
        }

        if (teamManager != null && config.teamsEnabled) {
            // TEAM SWAP: swap entire teams' positions
            performTeamSwap(survivors);
        } else {
            // SOLO SWAP: circular rotation (original behavior)
            performSoloSwap(survivors, count);
        }

        // Sync team inventories after swap
        if (teamManager != null && config.teamsEnabled) {
            for (TeamManager.Team team : teamManager.getAllTeams()) {
                if (team.hasAlivePlayers(alivePlayers)) {
                    teamManager.syncTeamInventories(team, alivePlayers);
                }
            }
        }
    }

    /**
     * Original solo circular swap.
     */
    private void performSoloSwap(List<Player> survivors, int count) {
        Location[] locations = new Location[count];
        for (int i = 0; i < count; i++) {
            Player p = survivors.get(i);
            p.leaveVehicle();
            locations[i] = p.getLocation().clone();
            if (plugin.getSoundManager() != null) {
                plugin.getSoundManager().playSound("swap", p);
            } else {
                Compat.playSound(p, "entity.enderman.teleport", 1f, 1f);
            }
            p.addPotionEffect(
                    new PotionEffect(PotionEffectType.BLINDNESS, config.swapBlindnessDuration * 20, 0, false, false));
        }

        for (int i = 0; i < count; i++) {
            Player current = survivors.get(i);
            int nextIndex = (i + 1) % count;
            Location targetLoc = locations[nextIndex];
            Player swappedWith = survivors.get(nextIndex);

            current.teleport(targetLoc);

            current.showTitle(Title.title(
                    Lang.getComponent("title-swap")
                            .color(NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true),
                    Lang.getComponent("subtitle-swap")
                            .replaceText(b -> b.matchLiteral("%player%").replacement(swappedWith.getName()))
                            .color(NamedTextColor.YELLOW),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500))));
        }
    }

    /**
     * Team-based swap: each team swaps with the next team.
     * All players on team A go to team B's average position (centroid) and vice versa.
     */
    private void performTeamSwap(List<Player> survivors) {
        // Get alive teams
        List<TeamManager.Team> aliveTeams = new ArrayList<>();
        for (TeamManager.Team t : teamManager.getAllTeams()) {
            if (t.hasAlivePlayers(alivePlayers)) {
                aliveTeams.add(t);
            }
        }

        if (aliveTeams.size() < 2) return;

        // Calculate centroid for each team
        Map<TeamManager.Team, Location> centroids = new HashMap<>();
        for (TeamManager.Team team : aliveTeams) {
            List<Player> teamPlayers = team.getAlivePlayers(alivePlayers);
            double x = 0, y = 0, z = 0;
            float yaw = 0, pitch = 0;
            org.bukkit.World world = teamPlayers.get(0).getWorld();
            for (Player p : teamPlayers) {
                x += p.getLocation().getX();
                y += p.getLocation().getY();
                z += p.getLocation().getZ();
                yaw += p.getLocation().getYaw();
                pitch += p.getLocation().getPitch();
            }
            int n = teamPlayers.size();
            centroids.put(team, new Location(world, x / n, y / n, z / n, yaw / n, pitch / n));
        }

        // Apply blindness and sound to ALL survivors
        for (Player p : survivors) {
            p.leaveVehicle();
            if (plugin.getSoundManager() != null) {
                plugin.getSoundManager().playSound("swap", p);
            } else {
                Compat.playSound(p, "entity.enderman.teleport", 1f, 1f);
            }
            p.addPotionEffect(
                    new PotionEffect(PotionEffectType.BLINDNESS, config.swapBlindnessDuration * 20, 0, false, false));
        }

        // Circular swap: team[i] goes to team[(i+1) % n]'s centroid
        for (int i = 0; i < aliveTeams.size(); i++) {
            TeamManager.Team currentTeam = aliveTeams.get(i);
            int nextIdx = (i + 1) % aliveTeams.size();
            TeamManager.Team nextTeam = aliveTeams.get(nextIdx);
            Location targetCentroid = centroids.get(nextTeam);

            List<Player> teamPlayers = currentTeam.getAlivePlayers(alivePlayers);
            for (int j = 0; j < teamPlayers.size(); j++) {
                Player p = teamPlayers.get(j);
                // Offset each player slightly from centroid to prevent stacking
                Location target = targetCentroid.clone().add(j * 2, 0, j * 2);
                p.teleport(target);

                p.showTitle(Title.title(
                        Lang.getComponent("title-swap")
                                .color(NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true),
                        Lang.getComponent("subtitle-swap-team")
                                .replaceText(b -> b.matchLiteral("%team%").replacement(nextTeam.getDisplayName()))
                                .color(NamedTextColor.YELLOW),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500))));
            }
        }
    }

    // =========================================
    // DEATH & SPECTATOR
    // =========================================

    /**
     * Handle a player death in-game.
     */
    public void handleDeath(Player player) {
        if (!alivePlayers.contains(player))
            return;

        alivePlayers.remove(player);
        spectators.add(player);

        // Record stats
        if (plugin.getConfigManager().isStatsEnabled() && plugin.getStatsManager() != null) {
            plugin.getStatsManager().addDeath(player.getUniqueId(), player.getName());

            // Track killer for kill stats
            Player killer = player.getKiller();
            if (killer != null && alivePlayers.contains(killer)) {
                plugin.getStatsManager().addKill(killer.getUniqueId(), killer.getName());
            }

            // Survival time
            long survivalSeconds = (System.currentTimeMillis() - gameStartEpoch) / 1000;
            plugin.getStatsManager().addSurvivalTime(player.getUniqueId(), survivalSeconds);
        }

        // Team death penalties
        if (teamManager != null && config.teamsEnabled) {
            TeamManager.Team team = teamManager.getPlayerTeam(player);
            if (team != null) {
                // Penalty 1: Teammates lose 50% max health
                teamManager.applyDeathPenalty(team, player, alivePlayers);

                // Penalty 2: Remove 1/N items from team
                int originalTeamSize = team.getMembers().size(); // includes dead player still
                teamManager.removeItemsOnDeath(team, alivePlayers, originalTeamSize);

                broadcastGame(Lang.get("team-death-penalty",
                        "%player%", player.getName(),
                        "%team%", team.getDisplayName()));
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            player.setGameMode(GameMode.SPECTATOR);
            broadcastGame(Lang.get("game-death", "%player%", player.getName()));

            if (plugin.getSoundManager() != null) {
                plugin.getSoundManager().playSoundAll("death", gamePlayers);
            } else {
                for (Player p : gamePlayers) {
                    Compat.playSound(p, "entity.wither.death", 0.5f, 1f);
                }
            }

            giveSpectatorTools(player);
            checkWinCondition();
        }, 1L);
    }

    /**
     * Give spectator compass and send clickable TP menu.
     */
    public void giveSpectatorTools(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            player.getInventory().clear();

            ItemStack compass = new ItemStack(Material.COMPASS);
            ItemMeta meta = compass.getItemMeta();
            meta.displayName(Lang.getComponent("spectator-item-teleport")
                    .append(Lang.getComponent("item-click-right")
                            .color(NamedTextColor.GRAY))
                    .decoration(TextDecoration.ITALIC, false));
            compass.setItemMeta(meta);
            player.getInventory().setItem(0, compass);

            sendSpectatorMenu(player);
        }, 2L);
    }

    /**
     * Eliminate a player.
     */
    protected void eliminatePlayer(Player player) {
        getAlivePlayers().remove(player);
        getSpectators().add(player);
        player.setGameMode(GameMode.SPECTATOR);
        giveSpectatorTools(player);

        if (getPlugin().getSoundManager() != null) {
            getPlugin().getSoundManager().playSound("death", player);
        }

        if (getPlugin().getConfigManager().isStatsEnabled() && getPlugin().getStatsManager() != null) {
            getPlugin().getStatsManager().addDeath(player.getUniqueId(), player.getName());
        }
    }

    /**
     * Get difficulty stars display.
     */
    protected String getDifficultyStars(int difficulty) {
        return switch (difficulty) {
            case 1 -> "&a★&7☆☆☆";
            case 2 -> "&e★★&7☆☆";
            case 3 -> "&c★★★&7☆";
            case 4 -> "&4★★★★";
            default -> "&7☆☆☆☆";
        };
    }

    /**
     * Send clickable teleport menu to a spectator.
     */
    public void sendSpectatorMenu(Player player) {
        player.sendMessage(Component.empty());
        player.sendMessage(Component.text("------------------------------", NamedTextColor.DARK_GRAY,
                TextDecoration.STRIKETHROUGH));
        player.sendMessage(Component.text("MODE SPECTATEUR", NamedTextColor.GOLD, TextDecoration.BOLD));
        player.sendMessage(Component.text("Cliquez sur un joueur pour vous téléporter :", NamedTextColor.GRAY));

        for (Player alive : alivePlayers) {
            Component tpButton = Component.text("[TP -> " + alive.getName() + "]", NamedTextColor.GREEN)
                    .clickEvent(ClickEvent.runCommand("/ds tp " + alive.getName()))
                    .hoverEvent(HoverEvent.showText(
                            Lang.getComponent("spectator-tp-hover", "%player%",
                                    alive.getName())));
            player.sendMessage(tpButton);
        }

        player.sendMessage(Component.text("------------------------------", NamedTextColor.DARK_GRAY,
                TextDecoration.STRIKETHROUGH));
    }

    // =========================================
    // WIN CONDITION
    // =========================================

    /**
     * Check if the game should end (1 or 0 survivors).
     */
    public void checkWinCondition() {
        if (state != GameState.RUNNING)
            return;

        if ((this.testMode || config.debugMode) && alivePlayers.size() == 1) {
            return; // Debug mode, don't end
        }

        // Team mode win condition
        if (teamManager != null && config.teamsEnabled) {
            int aliveTeamCount = teamManager.getAliveTeamCount(alivePlayers);

            if ((this.testMode || config.debugMode) && aliveTeamCount == 1) {
                return; // Debug mode
            }

            if (aliveTeamCount <= 1) {
                state = GameState.ENDED;
                broadcastGame(Lang.get("game-ended"));

                TeamManager.Team winnerTeam = teamManager.getLastAliveTeam(alivePlayers);
                if (winnerTeam != null) {
                    StringBuilder memberNames = new StringBuilder();
                    for (Player p : winnerTeam.getAlivePlayers(alivePlayers)) {
                        if (memberNames.length() > 0) memberNames.append(", ");
                        memberNames.append(p.getName());
                    }
                    broadcastGame(Lang.get("team-winner",
                            "%team%", winnerTeam.getDisplayName(),
                            "%members%", memberNames.toString()));

                    for (Player p : winnerTeam.getAlivePlayers(alivePlayers)) {
                        p.showTitle(Title.title(
                                Lang.getComponent("title-victory")
                                        .color(NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true),
                                Lang.getComponent("subtitle-victory")
                                        .color(NamedTextColor.YELLOW),
                                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(5), Duration.ofMillis(500))));
                        if (plugin.getSoundManager() != null) {
                            plugin.getSoundManager().playSound("win", p);
                        }
                        if (plugin.getConfigManager().isStatsEnabled() && plugin.getStatsManager() != null) {
                            plugin.getStatsManager().addWin(p.getUniqueId(), p.getName());
                            long survivalSeconds = (System.currentTimeMillis() - gameStartEpoch) / 1000;
                            plugin.getStatsManager().addSurvivalTime(p.getUniqueId(), survivalSeconds);
                        }
                    }
                } else {
                    broadcastGame(Lang.get("game-draw"));
                }

                Bukkit.getScheduler().runTaskLater(plugin, this::stopGame, config.endGameDelay * 20L);
            }
            return; // Team mode: don't fall through to solo check
        }

        // Solo mode win condition (original)
        if (alivePlayers.size() <= 1) {
            state = GameState.ENDED;

            broadcastGame(Lang.get("game-ended"));

            if (alivePlayers.size() == 1) {
                Player winner = alivePlayers.iterator().next();
                broadcastGame(Lang.get("game-winner", "%winner%", winner.getName()));
                winner.showTitle(Title.title(
                        Lang.getComponent("title-victory")
                                .color(NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true),
                        Lang.getComponent("subtitle-victory")
                                .color(NamedTextColor.YELLOW),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(5), Duration.ofMillis(500))));

                if (plugin.getSoundManager() != null) {
                    plugin.getSoundManager().playSound("win", winner);
                }

                // Record win stat
                if (plugin.getConfigManager().isStatsEnabled() && plugin.getStatsManager() != null) {
                    plugin.getStatsManager().addWin(winner.getUniqueId(), winner.getName());
                    long survivalSeconds = (System.currentTimeMillis() - gameStartEpoch) / 1000;
                    plugin.getStatsManager().addSurvivalTime(winner.getUniqueId(), survivalSeconds);
                }
            } else {
                broadcastGame(Lang.get("game-draw"));
            }

            Bukkit.getScheduler().runTaskLater(plugin, this::stopGame, config.endGameDelay * 20L);
        }
    }

    // =========================================
    // GAME STOP & CLEANUP
    // =========================================

    /**
     * Stop the game, synchronously evacuate players to the hub/lobby, and destroy
     * the ephemeral single-world dimension so only the default world stays loaded at rest.
     */
    public void stopGame() {
        state = GameState.ENDED;

        // Cancel pending start/countdown/prep tasks
        if (forceStartTask != null) {
            forceStartTask.cancel();
            forceStartTask = null;
        }
        if (startTask != null) {
            startTask.cancel();
            startTask = null;
        }
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
        if (pendingWorldPrep != null) {
            pendingWorldPrep.cancel(false);
            pendingWorldPrep = null;
        }
        if (plugin.getVoteManager() != null) {
            plugin.getVoteManager().cancelVote(arenaId);
        }

        // Cancel game loop
        if (gameLoopTask != null) {
            gameLoopTask.cancel();
            gameLoopTask = null;
        }

        // Clear challenges ONLY for players in this match (safe for concurrent matches)
        if (plugin.getChallengeManager() != null) {
            plugin.getChallengeManager().clearPlayers(gamePlayers);
        }

        // Remove bossbar
        if (bossBar != null) {
            for (Player p : gamePlayers) {
                p.hideBossBar(bossBar);
            }
            bossBar = null;
        }

        // Save users to return before clearing state
        Set<Player> playersToReturn = new HashSet<>(gamePlayers);
        playersToReturn.addAll(lobbyPlayers);

        boolean destroyEphemeral = isSingleWorldEffective();
        World hubWorld = resolveHubWorld();
        World lobbyWorld = resolveLobbyWorld();

        cleanup();
        activeGameWorld = null;
        state = GameState.WAITING;

        // Teleport all players out SYNCHRONOUSLY before unloading any world
        for (Player p : playersToReturn) {
            if (config.postGameAction == ConfigManager.PostGameAction.REJOIN) {
                if (!p.isOnline()) {
                    continue;
                }
                // Snapshot is kept: rejoining the lobby must not capture
                // lobby items as the pre-game state.
                p.setGameMode(GameMode.ADVENTURE);
                p.getInventory().clear();
                if (lobbyWorld != null) {
                    teleportPlayer(p, lobbyWorld, lobbyWorld.getSpawnLocation(), true);
                }
                if (dynamicInstance && templateArenaId != null) {
                    GameInstance rejoinTarget = plugin.getArenaManager().resolveJoinableArena(templateArenaId);
                    if (rejoinTarget != null && !rejoinTarget.equals(this)) {
                        // Hand the snapshot over so the new instance does not
                        // capture the cleared lobby state as pre-game state.
                        PlayerSnapshot snapshot = playerSnapshots.remove(p.getUniqueId());
                        if (snapshot != null) {
                            rejoinTarget.playerSnapshots.putIfAbsent(p.getUniqueId(), snapshot);
                        }
                        rejoinTarget.joinLobby(p);
                    }
                } else {
                    joinLobby(p);
                }
            } else {
                if (p.isOnline() && hubWorld != null) {
                    teleportPlayer(p, hubWorld, hubWorld.getSpawnLocation(), true);
                }
                // Restore pre-game inventory/gamemode (also for offline
                // players, so their saved data is not left wiped).
                if (!restorePlayerSnapshot(p) && p.isOnline()) {
                    p.setGameMode(GameMode.ADVENTURE);
                    p.getInventory().clear();
                }
                if (p.isOnline() && config.postGameCommand != null
                        && !config.postGameCommand.isEmpty()) {
                    String cmd = config.postGameCommand.replace("%player%", p.getName());
                    p.performCommand(cmd);
                }
                // The player has left the room: unregister them so a later
                // /ds leave does not run removePlayer() a second time and
                // wipe the inventory that was just restored.
                plugin.getArenaManager().removePlayer(p);
            }
        }

        // Unload & delete ephemeral dimension asynchronously (single-world mode)
        if (destroyEphemeral) {
            plugin.getWorldResetManager().destroyEphemeralWorld(arenaId, hubWorld);
        } else if (config.worldUnloadEnabled) {
            boolean mvEnabled = plugin.getWorldResetManager().isMultiverseEnabled();
            if (isNetherActive()) {
                unloadDedicatedWorld(config.gameWorldNether, mvEnabled);
            }
            if (isEndActive()) {
                unloadDedicatedWorld(config.gameWorldEnd, mvEnabled);
            }
        }

        // Unregister on-the-fly dynamic arena instances to avoid memory leaks
        if (dynamicInstance) {
            plugin.getArenaManager().unregisterDynamicArena(arenaId);
        }
    }

    private void unloadDedicatedWorld(String worldName, boolean mvEnabled) {
        if (config.worldUnloadCommand != null && !config.worldUnloadCommand.isBlank()
                && (!config.worldUnloadCommand.trim().toLowerCase().startsWith("mv ") || mvEnabled)) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    config.worldUnloadCommand.replace("%world%", worldName));
        } else {
            World w = Bukkit.getWorld(worldName);
            if (w != null) {
                Bukkit.unloadWorld(w, false);
            }
        }
    }

    /**
     * Cleanup all internal state.
     */
    private void cleanup() {
        lobbyPlayers.clear();
        readyPlayers.clear();
        gamePlayers.clear();
        alivePlayers.clear();
        spectators.clear();
        testMode = false;

        // Cleanup team data and restore health
        if (teamManager != null) {
            teamManager.cleanup();
        }
    }

    // =========================================
    // UTILITY
    // =========================================

    /**
     * Send a prefixed message to a specific player.
     */
    protected void sendMessage(Player player, String message) {
        String prefix = plugin.getConfigManager().getPrefix(getGameType());
        player.sendMessage(colorize(prefix + " " + message));
    }

    /**
     * Broadcast a message to all lobby players.
     */
    public void broadcastLobby(String message) {
        String prefix = plugin.getConfigManager().getPrefix(getGameType());
        Component msg = colorize(prefix + " " + message);
        for (Player p : lobbyPlayers) {
            p.sendMessage(msg);
        }
    }

    /**
     * Broadcast a message to all game players (alive + spectators).
     */
    public void broadcastGame(String message) {
        String prefix = plugin.getConfigManager().getPrefix(getGameType());
        Component msg = colorize(prefix + " " + message);
        for (Player p : gamePlayers) {
            p.sendMessage(msg);
        }
    }

    /**
     * Convert legacy color codes (&) to a Component.
     */
    protected Component colorize(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }

    // --- Getters (protected for subclass access) ---

    public GameType getGameType() {
        return config.gameType;
    }

    public DeathSwapPlugin getPlugin() {
        return plugin;
    }

    public String getArenaId() {
        return arenaId;
    }

    public GameState getState() {
        return state;
    }

    protected void setState(GameState state) {
        this.state = state;
    }

    public ConfigManager.ArenaConfig getConfig() {
        return config;
    }

    /**
     * @apiNote This collection is returned mutably by design. Use caution when modifying it directly.
     */
    public Set<Player> getLobbyPlayers() {
        return lobbyPlayers;
    }

    /**
     * @apiNote This collection is returned mutably by design. Use caution when modifying it directly.
     */
    public Set<Player> getReadyPlayers() {
        return readyPlayers;
    }

    /**
     * @apiNote This collection is returned mutably by design. Use caution when modifying it directly.
     */
    public Set<Player> getGamePlayers() {
        return gamePlayers;
    }

    /**
     * @apiNote This collection is returned mutably by design. Use caution when modifying it directly.
     */
    public Set<Player> getAlivePlayers() {
        return alivePlayers;
    }

    /**
     * @apiNote This collection is returned mutably by design. Use caution when modifying it directly.
     */
    public Set<Player> getSpectators() {
        return spectators;
    }

    public Set<Player> getAllPlayers() {
        Set<Player> all = new HashSet<>();
        all.addAll(lobbyPlayers);
        all.addAll(gamePlayers);
        // spectators are usually in gamePlayers too if they died, but if joined as
        // spec...
        all.addAll(spectators);
        return all;
    }

    public Location getLobbyLocation() {
        World w = resolveLobbyWorld();
        return w != null ? w.getSpawnLocation() : null;
    }

    public boolean isTestMode() {
        return testMode;
    }

    public BossBar getBossBar() {
        return bossBar;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    /**
     * Update chat notifications for CLEAN mode.
     */
    protected void updateCleanUI() {
        // Critical swap warnings
        if (swapTimer == 60 || swapTimer == 30 || swapTimer == 10 || (swapTimer <= 5 && swapTimer > 0)) {
            broadcastGame(
                    Lang.get("swap-warning", "%time%", String.valueOf(swapTimer)));

            // Play sound even in CLEAN mode (user only asked for UI cleanup)
            if (swapTimer <= 5) {
                if (plugin.getSoundManager() != null) {
                    plugin.getSoundManager().playSoundAll("countdown-tick", gamePlayers);
                }
            }
        }
    }

    /**
     * Get the legacy color code for a team's text color.
     */
    protected String getTeamColorCode(TeamManager.Team team) {
        net.kyori.adventure.text.format.NamedTextColor color = team.getTextColor();
        return TEAM_COLOR_CODES.getOrDefault(color, "7");
    }

    private static final Map<NamedTextColor, String> TEAM_COLOR_CODES = Map.ofEntries(
            Map.entry(NamedTextColor.RED, "c"),
            Map.entry(NamedTextColor.BLUE, "9"),
            Map.entry(NamedTextColor.GREEN, "a"),
            Map.entry(NamedTextColor.YELLOW, "e"),
            Map.entry(NamedTextColor.GOLD, "6"),
            Map.entry(NamedTextColor.DARK_PURPLE, "5"),
            Map.entry(NamedTextColor.AQUA, "b"),
            Map.entry(NamedTextColor.LIGHT_PURPLE, "d"),
            Map.entry(NamedTextColor.WHITE, "f")
    );

}
