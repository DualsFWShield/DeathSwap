package be.dualsfwshield.deathswap;

import be.dualsfwshield.deathswap.modes.BlockShuffleInstance;
import be.dualsfwshield.deathswap.modes.DeathShuffleInstance;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of all active GameInstance objects.
 * Maps arena IDs to their game instances and tracks which arena each player is
 * in.
 * Supports on-the-fly dynamic arena instances cloned from configured templates.
 */
public class ArenaManager {

    private final DeathSwapPlugin plugin;
    private final Map<String, GameInstance> arenas = new LinkedHashMap<>();
    private final Map<Player, String> playerArenaMap = new HashMap<>();
    private final Map<String, Integer> dynamicSequence = new HashMap<>();

    public ArenaManager(DeathSwapPlugin plugin) {
        this.plugin = plugin;
        initArenas();
    }

    /**
     * Initialize all arenas from config.
     */
    private void initArenas() {
        arenas.clear();
        for (String arenaId : plugin.getConfigManager().getArenaIds()) {
            ConfigManager.ArenaConfig config = plugin.getConfigManager().getArenaConfig(arenaId);
            GameInstance instance = createInstanceForArena(arenaId, config);
            arenas.put(arenaId, instance);
        }
        plugin.getLogger().info("Initialized " + arenas.size() + " arena(s).");
    }

    /**
     * Stop all running or starting games without re-creating instances.
     * Iterates over a snapshot so dynamic instances can safely unregister themselves.
     */
    public void shutdown() {
        for (GameInstance instance : new ArrayList<>(arenas.values())) {
            if (instance.getState() == GameState.RUNNING || instance.getState() == GameState.STARTING) {
                instance.stopGame();
            }
        }
        playerArenaMap.clear();
        dynamicSequence.clear();
    }

    /**
     * Reload all arenas from config. Stops running games first.
     */
    public void reload() {
        shutdown();
        initArenas();
    }

    /**
     * Reload a specific arena. Stops the running game if any, kicks players,
     * re-instantiates the correct GameInstance subclass based on config,
     * and updates the arena map.
     */
    public void reloadArena(String arenaId) {
        GameInstance existing = arenas.get(arenaId);
        if (existing != null) {
            if (existing.getState() == GameState.RUNNING || existing.getState() == GameState.STARTING) {
                existing.stopGame();
            }
            // Kick all players in lobby too from map
            for (Player p : existing.getAllPlayers()) {
                playerArenaMap.remove(p);
            }
        }

        ConfigManager.ArenaConfig config = plugin.getConfigManager().getArenaConfig(arenaId);
        if (config == null) {
            arenas.remove(arenaId);
            return; // Arena was deleted
        }

        GameInstance instance = createInstanceForArena(arenaId, config);
        arenas.put(arenaId, instance);
        plugin.getLogger().info("Reloaded arena " + arenaId + ".");
    }

    /**
     * Resolve a joinable arena for the requested ID. When dynamic instances are enabled
     * and the requested arena is busy or full, reuses an open dynamic lobby for the same
     * template or spawns a new in-memory instance on the fly.
     *
     * @return the joinable instance, or {@code null} if the base arena does not exist
     *         or {@code dynamic-instances.max-concurrent-worlds} has been reached.
     */
    public GameInstance resolveJoinableArena(String requestedArenaId) {
        GameInstance base = arenas.get(requestedArenaId);
        if (base == null) {
            return null;
        }
        if (base.getState() == GameState.WAITING
                && base.getLobbyPlayers().size() < base.getConfig().maxPlayers) {
            return base;
        }
        if (!plugin.getConfigManager().isDynamicInstancesEnabled()) {
            return base;
        }

        String templateId = base.isDynamicInstance() && base.getTemplateArenaId() != null
                ? base.getTemplateArenaId()
                : base.getArenaId();

        // Reuse an already-open dynamic lobby for the same template first
        for (GameInstance inst : arenas.values()) {
            if (inst.isDynamicInstance()
                    && templateId.equals(inst.getTemplateArenaId())
                    && inst.getState() == GameState.WAITING
                    && inst.getLobbyPlayers().size() < inst.getConfig().maxPlayers) {
                return inst;
            }
        }

        // Enforce optional max concurrent match-world cap (0 = unlimited)
        int maxWorlds = plugin.getConfigManager().getMaxConcurrentWorlds();
        if (maxWorlds > 0 && countActiveMatches() >= maxWorlds) {
            return null;
        }

        ConfigManager.ArenaConfig templateConfig = plugin.getConfigManager().getArenaConfig(templateId);
        if (templateConfig == null) {
            templateConfig = base.getConfig();
        }

        int nextNum = dynamicSequence.getOrDefault(templateId, 2);
        String dynamicId;
        do {
            dynamicId = templateId + "_" + nextNum++;
        } while (arenas.containsKey(dynamicId));
        dynamicSequence.put(templateId, nextNum);

        ConfigManager.ArenaConfig copy = templateConfig.copyForDynamicInstance(dynamicId);
        GameInstance dynamicInstance = createInstanceForArena(dynamicId, copy);
        dynamicInstance.markAsDynamicInstance(templateId);
        arenas.put(dynamicId, dynamicInstance);
        plugin.getLogger().info("Spawned dynamic arena instance '" + dynamicId + "' (template: " + templateId + ").");
        return dynamicInstance;
    }

    /**
     * Unregister an in-memory dynamic arena instance once its game ends or lobby empties.
     */
    public void unregisterDynamicArena(String arenaId) {
        GameInstance inst = arenas.get(arenaId);
        if (inst != null && inst.isDynamicInstance()) {
            arenas.remove(arenaId);
            plugin.getLogger().info("Removed dynamic arena instance '" + arenaId + "'.");
        }
    }

    public int getDynamicArenaCount() {
        int count = 0;
        for (GameInstance inst : arenas.values()) {
            if (inst.isDynamicInstance()) {
                count++;
            }
        }
        return count;
    }

    public int countActiveMatches() {
        int count = 0;
        for (GameInstance inst : arenas.values()) {
            if (inst.isDynamicInstance()
                    || inst.getState() == GameState.STARTING
                    || inst.getState() == GameState.RUNNING) {
                count++;
            }
        }
        return count;
    }

    /**
     * Get a game instance by arena ID.
     */
    public GameInstance getArena(String arenaId) {
        return arenas.get(arenaId);
    }

    /**
     * Get all arena IDs.
     */
    public Collection<String> getArenaIds() {
        return arenas.keySet();
    }

    /**
     * Get all game instances.
     */
    public Collection<GameInstance> getAllArenas() {
        return arenas.values();
    }

    /**
     * Find the arena a player is currently in (lobby or game).
     */
    public GameInstance getPlayerArena(Player player) {
        String arenaId = playerArenaMap.get(player);
        if (arenaId == null)
            return null;
        return arenas.get(arenaId);
    }

    /**
     * Get the arena ID a player is currently in.
     */
    public String getPlayerArenaId(Player player) {
        return playerArenaMap.get(player);
    }

    /**
     * Register a player as being in an arena.
     */
    public void addPlayerToArena(Player player, String arenaId) {
        playerArenaMap.put(player, arenaId);
    }

    /**
     * Remove a player from their current arena.
     */
    public void removePlayer(Player player) {
        playerArenaMap.remove(player);
    }

    /**
     * Find an arena by its lobby world name.
     */
    public GameInstance findByLobbyWorld(String worldName) {
        for (GameInstance instance : arenas.values()) {
            if (instance.getConfig().lobbyWorld.equals(worldName)) {
                return instance;
            }
        }
        return null;
    }

    /**
     * Find an arena by its game world name.
     */
    public GameInstance findByGameWorld(String worldName) {
        for (GameInstance instance : arenas.values()) {
            if (instance.getActiveGameWorld() != null && instance.getActiveGameWorld().getName().equals(worldName)) {
                return instance;
            }
            if (!instance.isSingleWorldEffective() && instance.getConfig().gameWorld.equals(worldName)) {
                return instance;
            }
        }
        return null;
    }

    /**
     * Find an arena by a dedicated dimension world name (nether/end).
     */
    public GameInstance findByDimensionWorld(String worldName) {
        // Matches active game world first, then dedicated configured worlds when not in single-world mode
        for (GameInstance instance : arenas.values()) {
            if (instance.getActiveGameWorld() != null && instance.getActiveGameWorld().getName().equals(worldName)) {
                return instance;
            }
            if (!instance.isSingleWorldEffective()) {
                String base = instance.getConfig().gameWorld;
                String nether = instance.getConfig().gameWorldNether;
                String end = instance.getConfig().gameWorldEnd;
                if (worldName.equals(base) || worldName.equals(nether) || worldName.equals(end)) {
                    return instance;
                }
            }
        }
        return null;
    }

    /**
     * Find an arena by any associated world (game, nether, or end).
     */
    public GameInstance findByAnyGameWorld(String worldName) {
        return findByDimensionWorld(worldName);
    }

    private GameInstance createInstanceForArena(String arenaId, ConfigManager.ArenaConfig config) {
        be.dualsfwshield.deathswap.api.DeathSwapAPI.GameInstanceFactory factory = be.dualsfwshield.deathswap.api.DeathSwapAPI
                .getFactory(config.gameType.name());

        if (factory != null) {
            return factory.create(plugin, arenaId, config);
        } else if (config.gameType.equals(GameType.DEATHSHUFFLE)) {
            return new DeathShuffleInstance(plugin, arenaId, config);
        } else if (config.gameType.equals(GameType.BLOCKSHUFFLE)) {
            return new BlockShuffleInstance(plugin, arenaId, config);
        } else {
            return new GameInstance(plugin, arenaId, config);
        }
    }
}
