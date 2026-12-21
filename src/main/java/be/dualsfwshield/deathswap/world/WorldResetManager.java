package be.dualsfwshield.deathswap.world;

import be.dualsfwshield.deathswap.ConfigManager;
import be.dualsfwshield.deathswap.DeathSwapPlugin;
import be.dualsfwshield.deathswap.util.Compat;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.boss.DragonBattle;
import org.bukkit.entity.Player;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Integrated high-speed world reset engine inspired by CyberWorldReset.
 * <p>
 * Supports two modes without requiring external CyberWorldReset or Multiverse plugins:
 * <ul>
 *     <li><b>Single-world mode (default):</b> Keeps only the server's default world loaded at rest.
 *     During a match, creates a lightweight ephemeral dimension via {@link WorldCreator#ofKey(NamespacedKey)}
 *     using bounded ping-pong slots ({@code _a}/{@code _b}) with {@code autoSave=false}. On match end,
 *     players are synchronously evacuated and the ephemeral dimension is unloaded and deleted asynchronously.</li>
 *     <li><b>Dedicated multi-world mode:</b> Unloads, preserves {@code paper-world.yml}, atomically moves
 *     the world folder to a trash directory for background deletion, and recreates the world in place.</li>
 * </ul>
 */
public class WorldResetManager {

    private static final int[] DELETE_BACKOFF_MS = { 25, 50, 100, 200, 300, 300, 300, 300 };
    private static final String DIMENSION_NAMESPACE = "deathswap";
    private static final int MAX_SLOT_SCAN = 512;
    private static final int MAX_UNLOADS_PER_SWEEP = 64;
    private static final Pattern PAPER_VERSION_PATTERN = Pattern.compile("^\\s*_version\\s*:\\s*(\\d+)\\s*$", Pattern.MULTILINE);

    private final DeathSwapPlugin plugin;
    private final String defaultLevelName;
    private final Integer paperWorldConfigVersion;
    private final Set<String> resettingWorlds = ConcurrentHashMap.newKeySet();
    private final Set<NamespacedKey> resettingKeys = ConcurrentHashMap.newKeySet();
    private final Map<String, NamespacedKey> activeEphemeralKeys = new ConcurrentHashMap<>();
    private final Set<Integer> inUseSlots = ConcurrentHashMap.newKeySet();
    private final Map<String, Integer> arenaActiveSlot = new ConcurrentHashMap<>();
    private final Set<Path> pendingDeletions = ConcurrentHashMap.newKeySet();
    private final Path trashRoot;
    private final ExecutorService ioExecutor;
    private BukkitTask chunkSweepTask;

    // Optional Multiverse-Core reflection hook
    private final boolean multiverseEnabled;
    private final Object multiverseCore;
    // true on Minecraft 26.1+ (namespaced dimensions folder), false on 1.18.2 - 1.21.11
    private final boolean usesNamespacedDimensionLayout;

    public WorldResetManager(DeathSwapPlugin plugin) {
        this.plugin = plugin;
        this.defaultLevelName = resolveDefaultLevelName();
        this.paperWorldConfigVersion = detectPaperWorldConfigVersion();
        this.trashRoot = plugin.getDataFolder().toPath().resolve(".world_trash");
        World defWorld = getDefaultWorld();
        this.usesNamespacedDimensionLayout = Compat.hasWorldCreatorOfKey()
                && defWorld != null
                && Files.isDirectory(defWorld.getWorldFolder().toPath().resolve("dimensions"));

        AtomicInteger threadCounter = new AtomicInteger(1);
        this.ioExecutor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "DeathSwap-WorldIO-" + threadCounter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });

        boolean mvEnabled = plugin.getServer().getPluginManager().isPluginEnabled("Multiverse-Core");
        Object mvPlugin = mvEnabled ? plugin.getServer().getPluginManager().getPlugin("Multiverse-Core") : null;
        this.multiverseEnabled = mvEnabled && mvPlugin != null;
        this.multiverseCore = mvPlugin;

        if (this.multiverseEnabled) {
            plugin.getLogger().info("Multiverse-Core detected — optional portal/spawn sync hook enabled.");
        }

        cleanupOrphansOnStartup();
        startChunkSweeper();
    }

    private Integer detectPaperWorldConfigVersion() {
        Path defaultsFile = Path.of("config", "paper-world-defaults.yml");
        if (!Files.isRegularFile(defaultsFile)) {
            return null;
        }
        try {
            String content = Files.readString(defaultsFile, StandardCharsets.UTF_8);
            Matcher matcher = PAPER_VERSION_PATTERN.matcher(content);
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }
        } catch (IOException | NumberFormatException e) {
            plugin.getLogger().log(Level.FINE, "Could not parse _version from config/paper-world-defaults.yml", e);
        }
        return null;
    }

    private String resolveDefaultLevelName() {
        List<World> worlds = Bukkit.getWorlds();
        if (!worlds.isEmpty()) {
            return worlds.get(0).getName();
        }
        File propsFile = new File("server.properties");
        if (propsFile.isFile()) {
            Properties props = new Properties();
            try (FileInputStream in = new FileInputStream(propsFile)) {
                props.load(in);
                String levelName = props.getProperty("level-name");
                if (levelName != null && !levelName.isBlank()) {
                    return levelName.trim();
                }
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not read level-name from server.properties", e);
            }
        }
        return "world";
    }

    private void cleanupOrphansOnStartup() {
        World defaultWorld = getDefaultWorld();
        Path orphanDimensionsDir = defaultWorld != null
                ? defaultWorld.getWorldFolder().toPath().resolve("dimensions").resolve(DIMENSION_NAMESPACE)
                : null;

        Set<String> loadedKeys = new HashSet<>();
        for (World w : Bukkit.getWorlds()) {
            loadedKeys.add(w.getName());
            if (DIMENSION_NAMESPACE.equals(w.getKey().getNamespace())) {
                loadedKeys.add(w.getKey().getKey());
            }
        }
        Path worldContainer = Bukkit.getWorldContainer().toPath();

        ioExecutor.execute(() -> {
            if (Files.exists(trashRoot)) {
                deleteDirectoryQuietly(trashRoot);
            }
            if (orphanDimensionsDir != null && Files.isDirectory(orphanDimensionsDir)) {
                try (Stream<Path> children = Files.list(orphanDimensionsDir)) {
                    for (Path child : children.toList()) {
                        String folderName = child.getFileName().toString();
                        if (!loadedKeys.contains(folderName) && Files.isDirectory(child)) {
                            deleteDirectoryQuietly(child);
                        }
                    }
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to scan orphan DeathSwap dimensions", e);
                }
            }
            // Legacy layout (Paper 1.18.2 - 1.21.11): ds_slot_* directly in world container
            if (Files.isDirectory(worldContainer)) {
                try (Stream<Path> children = Files.list(worldContainer)) {
                    for (Path child : children.toList()) {
                        String folderName = child.getFileName().toString();
                        if (folderName.startsWith("ds_slot_")
                                && !loadedKeys.contains(folderName)
                                && Files.isDirectory(child)) {
                            deleteDirectoryQuietly(child);
                        }
                    }
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to scan orphan legacy ds_slot_* worlds", e);
                }
            }
        });
    }

    // =========================================
    // STATE & WORLD QUERIES
    // =========================================

    public World getDefaultWorld() {
        List<World> worlds = Bukkit.getWorlds();
        return worlds.isEmpty() ? null : worlds.get(0);
    }

    public boolean isDefaultWorld(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return true;
        }
        if (worldName.equalsIgnoreCase(defaultLevelName) || worldName.equalsIgnoreCase("minecraft:overworld")) {
            return true;
        }
        World def = getDefaultWorld();
        return def != null && worldName.equalsIgnoreCase(def.getName());
    }

    public boolean isResetting(String worldName) {
        return worldName != null && resettingWorlds.contains(worldName);
    }

    public boolean isResettingKey(NamespacedKey key) {
        return key != null && resettingKeys.contains(key);
    }

    public boolean isEphemeralWorld(World world) {
        return world != null && (DIMENSION_NAMESPACE.equals(world.getKey().getNamespace())
                || world.getName().startsWith("ds_slot_"));
    }

    public boolean isMultiverseEnabled() {
        return multiverseEnabled;
    }

    public NamespacedKey getActiveEphemeralKey(String arenaId) {
        return arenaId == null ? null : activeEphemeralKeys.get(arenaId);
    }

    public int getActiveEphemeralWorldCount() {
        return activeEphemeralKeys.size();
    }

    public long parseSeed(String rawSeed, Long fallbackSeed) {
        if (rawSeed == null) {
            return ThreadLocalRandom.current().nextLong();
        }
        String trimmed = rawSeed.trim();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("random") || trimmed.equals("0")) {
            return ThreadLocalRandom.current().nextLong();
        }
        if (trimmed.equalsIgnoreCase("default")) {
            return fallbackSeed != null ? fallbackSeed : ThreadLocalRandom.current().nextLong();
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {
            return trimmed.hashCode();
        }
    }

    // =========================================
    // SINGLE-WORLD EPHEMERAL DIMENSION RESET
    // =========================================

    /**
     * Prepare a fresh ephemeral Overworld dimension for an arena using the global reusable
     * slot pool ({@code deathswap:ds_slot_<N>}). Supports unlimited concurrent on-the-fly
     * worlds while keeping NamespacedKey count bounded by peak concurrency.
     */
    public CompletableFuture<World> prepareSingleWorldAsync(String arenaId, String seedString, World safeFallbackWorld) {
        return prepareSingleWorldAsync(arenaId, seedString, safeFallbackWorld, 100, -1);
    }

    public CompletableFuture<World> prepareSingleWorldAsync(String arenaId, String seedString,
            World safeFallbackWorld, int spawnRadius, int worldBorderSizeOverride) {
        CompletableFuture<World> future = new CompletableFuture<>();
        runOnMainThread(() -> prepareSingleWorldOnMain(arenaId, seedString, safeFallbackWorld,
                spawnRadius, worldBorderSizeOverride, future));
        return future;
    }

    private void prepareSingleWorldOnMain(String arenaId, String seedString, World safeFallbackWorld,
            int spawnRadius, int worldBorderSizeOverride, CompletableFuture<World> future) {
        try {
            World fallback = safeFallbackWorld != null ? safeFallbackWorld : getDefaultWorld();

            // Tear down any previous ephemeral world owned by this arena asynchronously
            if (activeEphemeralKeys.containsKey(arenaId)) {
                destroyEphemeralWorld(arenaId, fallback);
            }

            // Acquire the lowest free reusable slot across the entire server
            int chosenSlot = -1;
            NamespacedKey chosenKey = null;
            Path chosenFolder = null;
            for (int slot = 0; slot < MAX_SLOT_SCAN; slot++) {
                if (inUseSlots.contains(slot)) {
                    continue;
                }
                NamespacedKey candidateKey = new NamespacedKey(plugin, "ds_slot_" + slot);
                if (resettingKeys.contains(candidateKey) || Compat.getWorld(candidateKey) != null) {
                    continue;
                }
                Path candidateFolder = resolveDimensionFolder(candidateKey);
                if (candidateFolder == null
                        || (!pendingDeletions.contains(candidateFolder) && !Files.exists(candidateFolder))) {
                    chosenSlot = slot;
                    chosenKey = candidateKey;
                    chosenFolder = candidateFolder;
                    break;
                }
            }

            if (chosenSlot == -1) {
                for (int slot = 0; slot < Integer.MAX_VALUE; slot++) {
                    if (inUseSlots.contains(slot)) {
                        continue;
                    }
                    NamespacedKey candidateKey = new NamespacedKey(plugin, "ds_slot_" + slot);
                    if (!resettingKeys.contains(candidateKey)) {
                        chosenSlot = slot;
                        chosenKey = candidateKey;
                        chosenFolder = resolveDimensionFolder(candidateKey);
                        break;
                    }
                }
            }

            if (chosenKey == null) {
                future.completeExceptionally(new IllegalStateException("No ephemeral world slot available."));
                return;
            }

            inUseSlots.add(chosenSlot);
            arenaActiveSlot.put(arenaId, chosenSlot);
            final int finalSlot = chosenSlot;
            final NamespacedKey finalKey = chosenKey;
            final Path finalFolder = chosenFolder;
            long parsedSeed = parseSeed(seedString, null);

            // Safety: if somehow still loaded in this slot, unload it first
            World loadedInSlot = Compat.getWorld(finalKey);
            if (loadedInSlot != null) {
                evacuatePlayersSync(loadedInSlot, fallback);
                clearDragonBossBar(loadedInSlot);
                loadedInSlot.setAutoSave(false);
                Bukkit.unloadWorld(loadedInSlot, false);
            }

            // Fast path: folder absent on disk — inject optimized paper-world.yml (if enabled) and create immediately
            if (finalFolder == null || (!Files.exists(finalFolder) && !pendingDeletions.contains(finalFolder))) {
                injectOptimizedPaperWorldYml(finalFolder);
                World created = createFreshWorld(finalKey, null, World.Environment.NORMAL, parsedSeed, null);
                if (created == null) {
                    inUseSlots.remove(finalSlot);
                    arenaActiveSlot.remove(arenaId, finalSlot);
                    future.completeExceptionally(new IllegalStateException(
                            "Failed to create ephemeral world " + finalKey));
                    return;
                }
                applyWorldOptimizations(created, spawnRadius, worldBorderSizeOverride);
                activeEphemeralKeys.put(arenaId, finalKey);
                future.complete(created);
                return;
            }

            // Fallback path: evict leftover folder on I/O thread, then create on main thread
            pendingDeletions.add(finalFolder);
            resettingKeys.add(finalKey);

            ioExecutor.execute(() -> {
                try {
                    if (Files.exists(finalFolder)) {
                        evictDirectoryFast(finalFolder);
                    }
                    injectOptimizedPaperWorldYml(finalFolder);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to evict leftover slot " + finalFolder, e);
                } finally {
                    pendingDeletions.remove(finalFolder);
                }

                runOnMainThread(() -> {
                    try {
                        World created = createFreshWorld(finalKey, null, World.Environment.NORMAL, parsedSeed, null);
                        if (created == null) {
                            inUseSlots.remove(finalSlot);
                            arenaActiveSlot.remove(arenaId, finalSlot);
                            future.completeExceptionally(new IllegalStateException(
                                    "Failed to create ephemeral world " + finalKey));
                            return;
                        }
                        applyWorldOptimizations(created, spawnRadius, worldBorderSizeOverride);
                        activeEphemeralKeys.put(arenaId, finalKey);
                        future.complete(created);
                    } catch (Throwable t) {
                        resettingKeys.remove(finalKey);
                        inUseSlots.remove(finalSlot);
                        arenaActiveSlot.remove(arenaId, finalSlot);
                        future.completeExceptionally(t);
                    }
                });
            });
        } catch (Throwable t) {
            future.completeExceptionally(t);
        }
    }

    // =========================================
    // DEDICATED MULTI-WORLD RESET (BACKWARD COMPAT)
    // =========================================

    /**
     * Reset a non-default dedicated world in place: evacuate players synchronously,
     * unload without saving, preserve {@code paper-world.yml}, atomically move folder
     * to trash for background deletion, and recreate the world.
     */
    public CompletableFuture<World> resetDedicatedWorldAsync(String worldName, World.Environment environment,
            String seedString, World safeFallbackWorld) {
        return resetDedicatedWorldAsync(worldName, environment, seedString, safeFallbackWorld, 100, -1);
    }

    public CompletableFuture<World> resetDedicatedWorldAsync(String worldName, World.Environment environment,
            String seedString, World safeFallbackWorld, int spawnRadius, int worldBorderSizeOverride) {
        if (isDefaultWorld(worldName)) {
            return prepareSingleWorldAsync(worldName, seedString, safeFallbackWorld, spawnRadius, worldBorderSizeOverride);
        }

        CompletableFuture<World> future = new CompletableFuture<>();
        runOnMainThread(() -> resetDedicatedWorldOnMain(worldName, environment, seedString, safeFallbackWorld,
                spawnRadius, worldBorderSizeOverride, future));
        return future;
    }

    private void resetDedicatedWorldOnMain(String worldName, World.Environment environment,
            String seedString, World safeFallbackWorld, int spawnRadius, int worldBorderSizeOverride,
            CompletableFuture<World> future) {
        if (!resettingWorlds.add(worldName)) {
            future.completeExceptionally(new IllegalStateException("World '" + worldName + "' is already resetting."));
            return;
        }

        World existing = Bukkit.getWorld(worldName);
        NamespacedKey existingKey = existing != null ? existing.getKey() : null;
        World.Environment effectiveEnv = existing != null
                ? existing.getEnvironment()
                : (environment != null ? environment : World.Environment.NORMAL);
        Long previousSeed = existing != null ? existing.getSeed() : null;
        File targetFolder = existing != null ? existing.getWorldFolder() : resolveDedicatedWorldFolder(worldName);

        if (existing != null) {
            World fallback = safeFallbackWorld != null ? safeFallbackWorld : getDefaultWorld();
            evacuatePlayersSync(existing, fallback);
            clearDragonBossBar(existing);
            existing.setAutoSave(false);
            if (!Bukkit.unloadWorld(existing, false)) {
                resettingWorlds.remove(worldName);
                future.completeExceptionally(new IllegalStateException("Failed to unload world '" + worldName + "'."));
                return;
            }
        }

        if (existingKey != null) {
            resettingKeys.add(existingKey);
        }

        long parsedSeed = parseSeed(seedString, previousSeed);
        Path targetPath = targetFolder != null ? targetFolder.toPath() : null;

        ioExecutor.execute(() -> {
            String cachedPaperWorldYml = null;
            if (targetPath != null && Files.exists(targetPath)) {
                cachedPaperWorldYml = readPaperWorldYml(targetPath);
                try {
                    evictDirectoryFast(targetPath);
                } catch (Exception e) {
                    final NamespacedKey cleanupKey = existingKey;
                    resettingWorlds.remove(worldName);
                    if (cleanupKey != null) {
                        resettingKeys.remove(cleanupKey);
                    }
                    future.completeExceptionally(new IOException("Failed to wipe world folder: " + targetPath, e));
                    return;
                }
            }

            if (cachedPaperWorldYml != null && targetPath != null) {
                writePaperWorldYml(targetPath, cachedPaperWorldYml);
            }

            final NamespacedKey finalKey = existingKey;
            runOnMainThread(() -> {
                try {
                    World fresh = createFreshWorld(finalKey, worldName, effectiveEnv, parsedSeed, null);
                    if (fresh == null) {
                        future.completeExceptionally(new IllegalStateException(
                                "Failed to recreate world '" + worldName + "'."));
                        return;
                    }
                    applyWorldOptimizations(fresh, spawnRadius, worldBorderSizeOverride);
                    syncMultiverseAfterReset(fresh);
                    future.complete(fresh);
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                } finally {
                    resettingWorlds.remove(worldName);
                    if (finalKey != null) {
                        resettingKeys.remove(finalKey);
                    }
                }
            });
        });
    }

    private World createFreshWorld(NamespacedKey key, String legacyName, World.Environment env,
            long seed, String generator) {
        if (key != null) {
            resettingKeys.add(key);
        }
        try {
            WorldCreator creator = Compat.createWorldCreator(key, legacyName, usesNamespacedDimensionLayout);
            creator.environment(env != null ? env : World.Environment.NORMAL);
            creator.seed(seed);
            creator.generateStructures(true);
            if (generator != null && !generator.isBlank() && !generator.equalsIgnoreCase("default")) {
                creator.generator(generator);
            }

            World created = creator.createWorld();
            if (created != null) {
                created.setAutoSave(plugin.getConfigManager().isWorldResetAutoSave());
            }
            return created;
        } finally {
            if (key != null) {
                resettingKeys.remove(key);
            }
        }
    }

    // =========================================
    // WORLD DESTRUCTION & CLEANUP
    // =========================================

    public void destroyEphemeralWorld(String arenaId, World safeFallbackWorld) {
        NamespacedKey key = activeEphemeralKeys.remove(arenaId);
        Integer slot = arenaActiveSlot.remove(arenaId);
        if (key == null) {
            if (slot != null) {
                inUseSlots.remove(slot);
            }
            return;
        }
        World world = Compat.getWorld(key);
        if (world != null) {
            if (isDefaultWorld(world.getName())) {
                if (slot != null) {
                    inUseSlots.remove(slot);
                }
                return;
            }
            World fallback = safeFallbackWorld != null ? safeFallbackWorld : getDefaultWorld();
            evacuatePlayersSync(world, fallback);
            clearDragonBossBar(world);

            Path folder = world.getWorldFolder().toPath();
            world.setAutoSave(false);
            boolean unloaded = Bukkit.unloadWorld(world, false);
            if (unloaded) {
                pendingDeletions.add(folder);
                ioExecutor.execute(() -> {
                    try {
                        evictDirectoryFast(folder);
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING, "Failed to delete unloaded world folder " + folder, e);
                    } finally {
                        pendingDeletions.remove(folder);
                        if (slot != null) {
                            inUseSlots.remove(slot);
                        }
                    }
                });
            } else {
                plugin.getLogger().warning("Could not unload world '" + world.getName() + "' (players remaining: "
                        + world.getPlayers().size() + ").");
            }
        } else {
            Path folder = resolveDimensionFolder(key);
            if (folder != null && Files.exists(folder)) {
                pendingDeletions.add(folder);
                ioExecutor.execute(() -> {
                    try {
                        evictDirectoryFast(folder);
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING, "Failed to delete slot folder " + folder, e);
                    } finally {
                        pendingDeletions.remove(folder);
                        if (slot != null) {
                            inUseSlots.remove(slot);
                        }
                    }
                });
            } else if (slot != null) {
                inUseSlots.remove(slot);
            }
        }
    }

    public void destroyWorldAsync(World world, World safeFallbackWorld) {
        if (world == null || isDefaultWorld(world.getName())) {
            return;
        }
        World fallback = safeFallbackWorld != null ? safeFallbackWorld : getDefaultWorld();
        evacuatePlayersSync(world, fallback);
        clearDragonBossBar(world);

        Path folder = world.getWorldFolder().toPath();
        world.setAutoSave(false);
        boolean unloaded = Bukkit.unloadWorld(world, false);
        if (unloaded) {
            pendingDeletions.add(folder);
            ioExecutor.execute(() -> {
                try {
                    evictDirectoryFast(folder);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to delete unloaded world folder " + folder, e);
                } finally {
                    pendingDeletions.remove(folder);
                }
            });
        } else {
            plugin.getLogger().warning("Could not unload world '" + world.getName() + "' (players remaining: "
                    + world.getPlayers().size() + ").");
        }
    }

    /**
     * Synchronously evacuate all players from a world before calling {@link Bukkit#unloadWorld(World, boolean)}.
     */
    private void evacuatePlayersSync(World world, World fallbackWorld) {
        if (world == null || fallbackWorld == null || world.equals(fallbackWorld)) {
            return;
        }
        Location safeSpawn = fallbackWorld.getSpawnLocation();
        for (Player player : new ArrayList<>(world.getPlayers())) {
            if (!player.isOnline()) {
                continue;
            }
            if (player.isInsideVehicle()) {
                player.leaveVehicle();
            }
            player.teleport(safeSpawn);
        }
    }

    private void clearDragonBossBar(World world) {
        if (world.getEnvironment() == World.Environment.THE_END) {
            DragonBattle battle = world.getEnderDragonBattle();
            if (battle != null) {
                battle.getBossBar().removeAll();
            }
        }
    }

    // =========================================
    // PARALLEL ASYNC SPAWN FINDING & PRELOADING
    // =========================================

    /**
     * Find safe distance-separated spawn locations in parallel using Paper's urgent async
     * chunk loading, then preload the tight chunk neighborhood around every confirmed spawn.
     * Completes on the main server thread.
     */
    public CompletableFuture<List<Location>> prepareSpawnsAndPreloadAsync(World world, int playerCount,
            int spawnRadius, int minPlayerDistance, int maxRetries, int preloadRadius) {
        if (world == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        int targetCount = Math.max(0, playerCount);
        if (targetCount == 0) {
            return preloadAreaAsync(world, List.of(world.getSpawnLocation()), preloadRadius)
                    .thenApply(v -> List.of());
        }

        int safeRadius = Math.max(16, spawnRadius);
        int safeMinDist = Math.max(0, minPlayerDistance);
        int safeRetries = Math.max(1, maxRetries);

        List<Location> confirmedSpawns = new ArrayList<>(targetCount);
        List<CompletableFuture<Void>> slotFutures = new ArrayList<>(targetCount);

        // Generate initial distance-separated candidates upfront
        List<int[]> initialCandidates = generateInitialCandidates(targetCount, safeRadius, safeMinDist);
        for (int i = 0; i < targetCount; i++) {
            int[] candidate = initialCandidates.get(i);
            CompletableFuture<Void> slotFuture = new CompletableFuture<>();
            slotFutures.add(slotFuture);
            findSingleSpawnAsync(world, candidate[0], candidate[1], safeRadius, safeRetries,
                    confirmedSpawns, safeMinDist, slotFuture);
        }

        CompletableFuture<List<Location>> resultFuture = new CompletableFuture<>();
        CompletableFuture.allOf(slotFutures.toArray(new CompletableFuture[0]))
                .orTimeout(30, TimeUnit.SECONDS)
                .exceptionally(ex -> null)
                .thenRun(() -> runOnMainThread(() -> {
                    while (confirmedSpawns.size() < targetCount) {
                        confirmedSpawns.add(safeFallbackSpawn(world));
                    }
                    preloadAreaAsync(world, confirmedSpawns, Math.max(0, preloadRadius))
                            .orTimeout(15, TimeUnit.SECONDS)
                            .exceptionally(ex -> null)
                            .thenRun(() -> runOnMainThread(() -> resultFuture.complete(confirmedSpawns)));
                }));
        return resultFuture;
    }

    private List<int[]> generateInitialCandidates(int count, int radius, int minDistance) {
        List<int[]> candidates = new ArrayList<>(count);
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double minDistSq = (double) minDistance * minDistance;

        for (int i = 0; i < count; i++) {
            int chosenX = rng.nextInt(-radius, radius + 1);
            int chosenZ = rng.nextInt(-radius, radius + 1);
            if (minDistance > 0) {
                for (int attempt = 0; attempt < 24; attempt++) {
                    int cx = rng.nextInt(-radius, radius + 1);
                    int cz = rng.nextInt(-radius, radius + 1);
                    boolean farEnough = true;
                    for (int[] other : candidates) {
                        double dx = cx - other[0];
                        double dz = cz - other[1];
                        if (dx * dx + dz * dz < minDistSq) {
                            farEnough = false;
                            break;
                        }
                    }
                    if (farEnough) {
                        chosenX = cx;
                        chosenZ = cz;
                        break;
                    }
                }
            }
            candidates.add(new int[] { chosenX, chosenZ });
        }
        return candidates;
    }

    private void findSingleSpawnAsync(World world, int x, int z, int radius, int attemptsLeft,
            List<Location> confirmedSpawns, int minDistance, CompletableFuture<Void> done) {
        if (attemptsLeft <= 0) {
            runOnMainThread(() -> {
                confirmedSpawns.add(safeFallbackSpawn(world));
                done.complete(null);
            });
            return;
        }

        world.getChunkAtAsync(x >> 4, z >> 4, true, true).whenComplete((chunk, ex) -> {
            if (ex != null || chunk == null) {
                int nextX = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
                int nextZ = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
                findSingleSpawnAsync(world, nextX, nextZ, radius, attemptsLeft - 1, confirmedSpawns, minDistance, done);
                return;
            }

            runOnMainThread(() -> {
                int y = world.getEnvironment() == World.Environment.NETHER
                        ? findNetherSafeY(chunk, x, z)
                        : world.getHighestBlockYAt(x, z);

                if (y != -1) {
                    Location candidate = new Location(world, x + 0.5, y + 1.0, z + 0.5);
                    Block below = candidate.getBlock().getRelative(BlockFace.DOWN);
                    if (isSafeGround(below.getType()) && isDistanceSafe(candidate, confirmedSpawns, minDistance)) {
                        confirmedSpawns.add(candidate);
                        done.complete(null);
                        return;
                    }
                }

                int nextX = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
                int nextZ = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
                findSingleSpawnAsync(world, nextX, nextZ, radius, attemptsLeft - 1, confirmedSpawns, minDistance, done);
            });
        });
    }

    private CompletableFuture<Void> preloadAreaAsync(World world, List<Location> centers, int preloadRadius) {
        if (world == null || centers.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }

        Set<Long> uniqueChunks = new HashSet<>();
        for (Location center : centers) {
            int baseCx = center.getBlockX() >> 4;
            int baseCz = center.getBlockZ() >> 4;
            for (int dx = -preloadRadius; dx <= preloadRadius; dx++) {
                for (int dz = -preloadRadius; dz <= preloadRadius; dz++) {
                    uniqueChunks.add(packChunkKey(baseCx + dx, baseCz + dz));
                }
            }
        }

        List<CompletableFuture<Chunk>> futures = new ArrayList<>(uniqueChunks.size());
        for (long packed : uniqueChunks) {
            int cx = (int) (packed >> 32);
            int cz = (int) packed;
            futures.add(world.getChunkAtAsync(cx, cz, true, true));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    private static long packChunkKey(int cx, int cz) {
        return (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
    }

    private Location safeFallbackSpawn(World world) {
        Location spawn = world.getSpawnLocation();
        if (world.getEnvironment() != World.Environment.NETHER) {
            int y = world.getHighestBlockYAt(spawn.getBlockX(), spawn.getBlockZ());
            return new Location(world, spawn.getBlockX() + 0.5, y + 1.0, spawn.getBlockZ() + 0.5);
        }
        return spawn;
    }

    private int findNetherSafeY(Chunk chunk, int x, int z) {
        int lx = x & 15;
        int lz = z & 15;
        for (int y = 118; y > 31; y--) {
            if (isSafeGround(chunk.getBlock(lx, y, lz).getType())) {
                Material above1 = chunk.getBlock(lx, y + 1, lz).getType();
                Material above2 = chunk.getBlock(lx, y + 2, lz).getType();
                if (above1.isAir() && above2.isAir()) {
                    return y;
                }
            }
        }
        return -1;
    }

    private boolean isDistanceSafe(Location loc, List<Location> existing, int minDistance) {
        if (minDistance <= 0 || existing.isEmpty()) {
            return true;
        }
        double minDistSq = (double) minDistance * minDistance;
        for (Location other : existing) {
            double dx = loc.getX() - other.getX();
            double dz = loc.getZ() - other.getZ();
            if (dx * dx + dz * dz < minDistSq) {
                return false;
            }
        }
        return true;
    }

    private boolean isSafeGround(Material mat) {
        if (mat == Material.LAVA || mat == Material.WATER || mat == Material.CACTUS || mat == Material.MAGMA_BLOCK) {
            return false;
        }
        return !mat.isAir() && mat.isSolid();
    }

    // =========================================
    // INVISIBLE RAM & PERFORMANCE OPTIMIZATIONS
    // =========================================

    /**
     * Apply invisible-to-player memory and tick optimizations to a created game world:
     * world border size cap, decoupled view/simulation distances, ambient mob cap trimming,
     * and zero spawn-chunk radius.
     */
    @SuppressWarnings("unchecked")
    public void applyWorldOptimizations(World world, int spawnRadius, int arenaBorderOverride) {
        if (world == null) {
            return;
        }
        ConfigManager.WorldOptimizationConfig opt = plugin.getConfigManager().getWorldOptimizationConfig();
        if (opt == null || !opt.enabled) {
            return;
        }

        // 1. World border cap (prevents runaway terrain generation & disk/RAM growth)
        int configuredBorder = arenaBorderOverride >= 0 ? arenaBorderOverride : opt.worldBorderSize;
        if (configuredBorder > 0) {
            double minSafeDiameter = (Math.max(50, spawnRadius) * 2.0) + 200.0;
            double effectiveDiameter = Math.max(configuredBorder, minSafeDiameter);
            WorldBorder border = world.getWorldBorder();
            border.setCenter(0.0, 0.0);
            border.setSize(effectiveDiameter);
            border.setWarningDistance(16);
            border.setDamageBuffer(5.0);
            border.setDamageAmount(0.5);
        }

        // 2. Decoupled view & simulation distance (simulation-distance <= view-distance)
        int effectiveView = opt.viewDistance;
        if (effectiveView >= 2) {
            int clampedView = Math.min(32, effectiveView);
            try {
                world.setViewDistance(clampedView);
            } catch (Throwable ignored) {
            }
            effectiveView = clampedView;
        } else {
            effectiveView = world.getViewDistance();
        }

        if (opt.simulationDistance >= 2) {
            int clampedSim = Math.min(32, Math.min(opt.simulationDistance, effectiveView));
            try {
                world.setSimulationDistance(clampedSim);
            } catch (Throwable ignored) {
            }
        }

        // 3. Ambient mob cap trimming (huge RAM/CPU reduction with negligible gameplay impact)
        if (opt.mobCapsEnabled) {
            setSpawnCapSafely(world, SpawnCategory.MONSTER, opt.monsterLimit, opt.monsterSpawnTicks);
            setSpawnCapSafely(world, SpawnCategory.ANIMAL, opt.animalLimit, -1);
            setSpawnCapSafely(world, SpawnCategory.AMBIENT, opt.ambientLimit, opt.ambientLimit == 0 ? 400 : -1);
            setSpawnCapSafely(world, SpawnCategory.WATER_ANIMAL, opt.waterAnimalLimit, 40);
            setSpawnCapSafely(world, SpawnCategory.WATER_AMBIENT, opt.waterAmbientLimit, 40);
            setSpawnCapSafely(world, SpawnCategory.WATER_UNDERGROUND_CREATURE, opt.waterUndergroundLimit, 80);
            setSpawnCapSafely(world, SpawnCategory.AXOLOTL, opt.axolotlLimit, 80);
        }

        // 4. Disable spawn chunks (gamerule on 1.20.5+, setKeepSpawnInMemory on 1.18.2 - 1.20.4)
        Compat.disableSpawnChunks(world);
    }

    private void setSpawnCapSafely(World world, SpawnCategory category, int limit, int ticksPerSpawn) {
        try {
            world.setSpawnLimit(category, Math.max(0, limit));
            if (ticksPerSpawn >= 0) {
                world.setTicksPerSpawns(category, ticksPerSpawn);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Inject a minimal optimized {@code paper-world.yml} using the server's detected
     * {@code _version} before {@link WorldCreator#createWorld()} runs.
     */
    private void injectOptimizedPaperWorldYml(Path worldFolder) {
        ConfigManager.WorldOptimizationConfig opt = plugin.getConfigManager().getWorldOptimizationConfig();
        if (worldFolder == null || opt == null || !opt.enabled || !opt.injectPaperWorldYml
                || paperWorldConfigVersion == null) {
            return;
        }
        String yml = "_version: " + paperWorldConfigVersion + "\n"
                + "chunks:\n"
                + "  auto-save-interval: -1\n"
                + "  delay-chunk-unloads-by: 2s\n"
                + "  max-auto-save-chunks-per-tick: 0\n"
                + "  prevent-moving-into-unloaded-chunks: true\n"
                + "collisions:\n"
                + "  max-entity-collisions: 4\n"
                + "environment:\n"
                + "  optimize-explosions: true\n"
                + "hopper:\n"
                + "  disable-move-event: true\n"
                + "entities:\n"
                + "  spawning:\n"
                + "    alt-item-despawn-rate:\n"
                + "      enabled: true\n"
                + "      items:\n"
                + "        cobblestone: 600\n"
                + "        netherrack: 600\n"
                + "        dirt: 600\n"
                + "        gravel: 600\n"
                + "        sand: 600\n"
                + "        rotten_flesh: 600\n";
        writePaperWorldYml(worldFolder, yml);
    }

    /**
     * Periodically queue unload requests for idle chunks outside every player's
     * {@code viewDistance + 2} radius inside active ephemeral worlds.
     */
    private void startChunkSweeper() {
        ConfigManager.WorldOptimizationConfig opt = plugin.getConfigManager().getWorldOptimizationConfig();
        if (opt == null || !opt.enabled || opt.chunkSweepIntervalSeconds <= 0) {
            return;
        }
        long periodTicks = opt.chunkSweepIntervalSeconds * 20L;
        this.chunkSweepTask = Bukkit.getScheduler().runTaskTimer(plugin, this::sweepIdleChunks, periodTicks, periodTicks);
    }

    private void sweepIdleChunks() {
        if (activeEphemeralKeys.isEmpty()) {
            return;
        }
        for (NamespacedKey key : activeEphemeralKeys.values()) {
            World world = Compat.getWorld(key);
            if (world == null) {
                continue;
            }
            List<Player> players = world.getPlayers();
            int keepRadius = world.getViewDistance() + 2;
            int[] playerCx = new int[players.size()];
            int[] playerCz = new int[players.size()];
            for (int i = 0; i < players.size(); i++) {
                Location loc = players.get(i).getLocation();
                playerCx[i] = loc.getBlockX() >> 4;
                playerCz[i] = loc.getBlockZ() >> 4;
            }

            int unloaded = 0;
            for (Chunk chunk : world.getLoadedChunks()) {
                if (unloaded >= MAX_UNLOADS_PER_SWEEP) {
                    break;
                }
                if (chunk.isForceLoaded()) {
                    continue;
                }
                int cx = chunk.getX();
                int cz = chunk.getZ();
                boolean nearPlayer = false;
                for (int i = 0; i < playerCx.length; i++) {
                    if (Math.abs(cx - playerCx[i]) <= keepRadius && Math.abs(cz - playerCz[i]) <= keepRadius) {
                        nearPlayer = true;
                        break;
                    }
                }
                if (!nearPlayer && world.unloadChunkRequest(cx, cz)) {
                    unloaded++;
                }
            }
        }
    }

    // =========================================
    // FAST FILE I/O HELPERS
    // =========================================

    private Path resolveDimensionFolder(NamespacedKey key) {
        if (key == null) {
            return null;
        }
        if (usesNamespacedDimensionLayout) {
            World defaultWorld = getDefaultWorld();
            if (defaultWorld == null) {
                return null;
            }
            return defaultWorld.getWorldFolder().toPath()
                    .resolve("dimensions")
                    .resolve(key.getNamespace())
                    .resolve(key.getKey());
        }
        return Bukkit.getWorldContainer().toPath().resolve(key.getKey());
    }

    private File resolveDedicatedWorldFolder(String worldName) {
        World defaultWorld = getDefaultWorld();
        if (defaultWorld != null) {
            Path dimensionPath = defaultWorld.getWorldFolder().toPath()
                    .resolve("dimensions")
                    .resolve("minecraft")
                    .resolve(worldName.toLowerCase(Locale.ROOT));
            if (Files.exists(dimensionPath)) {
                return dimensionPath.toFile();
            }
        }
        return new File(Bukkit.getWorldContainer(), worldName);
    }

    /**
     * Move a world directory atomically to trash in O(1) when possible, then delete
     * asynchronously. Falls back to recursive deletion with retry if atomic move fails.
     */
    private void evictDirectoryFast(Path source) throws IOException {
        if (!Files.exists(source)) {
            return;
        }
        Files.createDirectories(trashRoot);
        Path trashDest = trashRoot.resolve(source.getFileName().toString() + "_" + UUID.randomUUID());

        IOException lastError = null;
        for (int attempt = 0; attempt <= DELETE_BACKOFF_MS.length; attempt++) {
            try {
                Files.move(source, trashDest, StandardCopyOption.ATOMIC_MOVE);
                ioExecutor.execute(() -> deleteDirectoryQuietly(trashDest));
                return;
            } catch (AtomicMoveNotSupportedException ex) {
                deleteDirectoryWithRetry(source);
                return;
            } catch (IOException ex) {
                lastError = ex;
                if (attempt < DELETE_BACKOFF_MS.length) {
                    sleepQuietly(DELETE_BACKOFF_MS[attempt]);
                }
            }
        }

        // Last resort: try recursive deletion directly
        try {
            deleteDirectoryWithRetry(source);
        } catch (RuntimeException ex) {
            if (lastError != null) {
                throw lastError;
            }
            throw ex;
        }
    }

    private void deleteDirectoryWithRetry(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }
        for (int attempt = 0; attempt <= DELETE_BACKOFF_MS.length; attempt++) {
            try (Stream<Path> walk = Files.walk(dir)) {
                List<Path> entries = walk.sorted(Comparator.reverseOrder()).toList();
                for (Path entry : entries) {
                    Files.deleteIfExists(entry);
                }
                return;
            } catch (IOException ex) {
                if (attempt == DELETE_BACKOFF_MS.length) {
                    plugin.getLogger().log(Level.WARNING, "Failed to delete directory after retries: " + dir, ex);
                    return;
                }
                sleepQuietly(DELETE_BACKOFF_MS[attempt]);
            }
        }
    }

    private void deleteDirectoryQuietly(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            List<Path> entries = walk.sorted(Comparator.reverseOrder()).toList();
            for (Path entry : entries) {
                try {
                    Files.deleteIfExists(entry);
                } catch (IOException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }

    private String readPaperWorldYml(Path worldFolder) {
        Path file = worldFolder.resolve("paper-world.yml");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not preserve paper-world.yml for " + worldFolder.getFileName());
            return null;
        }
    }

    private void writePaperWorldYml(Path worldFolder, String content) {
        try {
            Files.createDirectories(worldFolder);
            Files.writeString(worldFolder.resolve("paper-world.yml"), content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not restore paper-world.yml for " + worldFolder.getFileName());
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void runOnMainThread(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    // =========================================
    // OPTIONAL MULTIVERSE HOOK (REFLECTION ONLY)
    // =========================================

    private void syncMultiverseAfterReset(World world) {
        if (!multiverseEnabled || multiverseCore == null || world == null) {
            return;
        }
        try {
            Method getManager = multiverseCore.getClass().getMethod("getMVWorldManager");
            Object manager = getManager.invoke(multiverseCore);
            if (manager != null) {
                Object mvWorld;
                try {
                    mvWorld = manager.getClass().getMethod("getMVWorld", World.class).invoke(manager, world);
                } catch (NoSuchMethodException ex) {
                    mvWorld = manager.getClass().getMethod("getMVWorld", String.class).invoke(manager, world.getName());
                }
                if (mvWorld != null) {
                    mvWorld.getClass().getMethod("setSpawnLocation", Location.class)
                            .invoke(mvWorld, world.getSpawnLocation());
                }
            }
        } catch (Exception ignored) {
        }

        try {
            var portals = Bukkit.getPluginManager().getPlugin("Multiverse-Portals");
            if (portals != null && portals.isEnabled()) {
                portals.getClass().getMethod("reloadConfigs").invoke(portals);
            }
            var netherPortals = Bukkit.getPluginManager().getPlugin("Multiverse-NetherPortals");
            if (netherPortals != null && netherPortals.isEnabled()) {
                netherPortals.getClass().getMethod("loadConfig").invoke(netherPortals);
            }
        } catch (Exception ignored) {
        }
    }

    // =========================================
    // SHUTDOWN
    // =========================================

    public void shutdown() {
        if (chunkSweepTask != null) {
            chunkSweepTask.cancel();
            chunkSweepTask = null;
        }
        World fallback = getDefaultWorld();
        for (Map.Entry<String, NamespacedKey> entry : new ArrayList<>(activeEphemeralKeys.entrySet())) {
            activeEphemeralKeys.remove(entry.getKey());
            World world = Compat.getWorld(entry.getValue());
            if (world != null) {
                evacuatePlayersSync(world, fallback);
                clearDragonBossBar(world);
                Path folder = world.getWorldFolder().toPath();
                world.setAutoSave(false);
                if (Bukkit.unloadWorld(world, false)) {
                    deleteDirectoryQuietly(folder);
                }
            }
        }
        arenaActiveSlot.clear();
        inUseSlots.clear();
        ioExecutor.shutdownNow();
    }
}
