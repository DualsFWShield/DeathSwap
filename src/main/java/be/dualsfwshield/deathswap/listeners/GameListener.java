package be.dualsfwshield.deathswap.listeners;

import be.dualsfwshield.deathswap.DeathSwapPlugin;
import be.dualsfwshield.deathswap.GameInstance;
import be.dualsfwshield.deathswap.GameState;
import be.dualsfwshield.deathswap.GameType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import be.dualsfwshield.deathswap.util.Compat;
import be.dualsfwshield.deathswap.util.Lang;

/**
 * Handles in-game events: death, portal redirection, PvP control, fall
 * protection,
 * spectator restrictions.
 */
public class GameListener implements Listener {

    private final DeathSwapPlugin plugin;

    public GameListener(DeathSwapPlugin plugin) {
        this.plugin = plugin;
    }

    private GameInstance resolveGameArena(Player player) {
        GameInstance arena = plugin.getArenaManager().getPlayerArena(player);
        if (arena != null) {
            return arena;
        }
        return plugin.getArenaManager().findByAnyGameWorld(player.getWorld().getName());
    }

    /**
     * Handle player death in a game world (including dedicated nether/end).
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        GameInstance arena = resolveGameArena(player);
        if (arena == null || arena.getState() != GameState.RUNNING)
            return;

        // Suppress default death message (we handle our own)
        event.deathMessage(null);

        // Double check grace period (should not happen with listeners, but safety
        // first)
        if (arena.isGracePeriod()) {
            event.setCancelled(true);
            return;
        }

        // Shuffle modes have their own death listeners — skip generic handleDeath
        if (arena.getConfig().gameType == GameType.DEATHSHUFFLE
                || arena.getConfig().gameType == GameType.BLOCKSHUFFLE) {
            return;
        }

        arena.handleDeath(player);
    }

    /**
     * Handle global respawns to provide temporary fall damage immunity.
     * Helpful when players spawn mid-air.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GameInstance arena = resolveGameArena(player);
        // If they are respawning, we check if they are part of a running game
        if (arena == null || arena.getState() != GameState.RUNNING || !arena.getAlivePlayers().contains(player)) {
            return;
        }

        // Apply Slow Falling and Resistance to prevent dying from fall damage when
        // respawning mid-air
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 200, 0, false, false));
                PotionEffectType resistance = Compat.getResistanceEffect();
                if (resistance != null) {
                    player.addPotionEffect(new PotionEffect(resistance, 100, 4, false, false));
                }
            }
        }, 5L); // Slight delay to ensure player is fully spawned
    }

    /**
     * Handle portal events: redirect to dedicated dimension worlds or block if
     * disabled.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPortal(PlayerPortalEvent event) {
        Player player = event.getPlayer();
        GameInstance arena = resolveGameArena(player);
        if (arena == null || arena.getState() != GameState.RUNNING)
            return;

        String currentWorld = player.getWorld().getName();
        String gameWorld = arena.getActiveGameWorldName();
        TeleportCause cause = event.getCause();

        if (cause == TeleportCause.NETHER_PORTAL) {
            if (!arena.isNetherActive()) {
                event.setCancelled(true);
                Lang.send(player, "portal-nether-disabled");
                return;
            }

            // Determine target world: overworld ↔ nether
            String targetWorldName;
            // Allow entering custom nether
            if (currentWorld.equals(arena.getConfig().gameWorldNether)) {
                // If in custom nether, go back to overworld
                targetWorldName = gameWorld; // Nether → Overworld
            } else if (currentWorld.equals(gameWorld)) {
                // If in overworld, go to custom nether
                targetWorldName = arena.getConfig().gameWorldNether; // Overworld → Nether
            } else {
                // If player is in neither the overworld nor the custom nether,
                // e.g., in the end, or another world, prevent portal use.
                event.setCancelled(true);
                Lang.send(player, "portal-nether-invalid-location");
                return;
            }

            World target = Bukkit.getWorld(targetWorldName);
            if (target != null && event.getTo() != null) {
                Location to = event.getTo();
                event.setTo(new Location(target, to.getX(), to.getY(), to.getZ(),
                        to.getYaw(), to.getPitch()));
            } else {
                event.setCancelled(true);
                Lang.send(player, "portal-nether-not-loaded");
            }

        } else if (cause == TeleportCause.END_PORTAL) {
            if (!arena.isEndActive()) {
                event.setCancelled(true);
                Lang.send(player, "portal-end-disabled");
                return;
            }

            // Determine target world: overworld ↔ end
            String targetWorldName;
            if (currentWorld.equals(arena.getConfig().gameWorldEnd)) {
                targetWorldName = gameWorld; // End → Overworld (spawn)
            } else if (currentWorld.equals(gameWorld)) {
                targetWorldName = arena.getConfig().gameWorldEnd; // Overworld → End
            } else {
                // If player is in neither the overworld nor the custom end,
                // e.g., in the nether, or another world, prevent portal use.
                event.setCancelled(true);
                Lang.send(player, "portal-end-invalid-location");
                return;
            }

            World target = Bukkit.getWorld(targetWorldName);
            if (target != null) {
                if (currentWorld.equals(arena.getConfig().gameWorldEnd)) {
                    // Returning from End → spawn at overworld spawn
                    event.setTo(target.getSpawnLocation());
                } else if (event.getTo() != null) {
                    Location to = event.getTo();
                    event.setTo(new Location(target, to.getX(), to.getY(), to.getZ(),
                            to.getYaw(), to.getPitch()));
                }
            } else {
                event.setCancelled(true);
                Lang.send(player, "portal-end-not-loaded");
            }
        }
    }

    /**
     * PvP control: if pvp-enabled is false, cancel player-vs-player damage but
     * allow player-vs-mob.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Only care about player attackers
        if (!(event.getDamager() instanceof Player attacker))
            return;
        if (!(event.getEntity() instanceof Player victim))
            return;

        GameInstance arena = resolveGameArena(attacker);
        if (arena == null || arena.getState() != GameState.RUNNING)
            return;

        // If PvP is disabled, cancel player-vs-player only
        if (!arena.getConfig().pvpEnabled) {
            event.setCancelled(true);
            return;
        }

        // Grace period check (no PvP during spawn protection)
        if (arena.isGracePeriod()) {
            event.setCancelled(true);
        }
    }

    /**
     * Fall damage protection at the start of the game (first N seconds).
     */
    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player))
            return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL)
            return;

        GameInstance arena = resolveGameArena(player);
        if (arena == null || arena.getState() != GameState.RUNNING)
            return;

        // Resistance potion handles this, but as a backup safety net
        // (player has resistance 255 for spawn-protection seconds)
        if (arena.isGracePeriod()) {
            event.setCancelled(true);
        }
    }

    /**
     * Prevent spectators from dropping items in game world.
     */
    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        GameInstance arena = resolveGameArena(player);
        if (arena == null)
            return;

        if (player.getGameMode() == GameMode.SPECTATOR) {
            event.setCancelled(true);
        }
    }

    /**
     * Prevent spectators from losing hunger in game world.
     */
    @EventHandler
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player))
            return;

        GameInstance arena = resolveGameArena(player);
        if (arena == null)
            return;

        if (player.getGameMode() == GameMode.SPECTATOR) {
            event.setCancelled(true);
        }
    }

    /**
     * Handle when a player leaves the active arena worlds via commands like /lobby or /hub.
     * State-aware so single-world mode (where lobby == default world) still detects forfeits.
     */
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        GameInstance arena = plugin.getArenaManager().getPlayerArena(player);
        if (arena == null)
            return;

        String newWorld = player.getWorld().getName();
        String activeGameWorld = arena.getActiveGameWorldName();
        World lobbyWorldObj = arena.resolveLobbyWorld();
        String lobbyWorldName = lobbyWorldObj != null ? lobbyWorldObj.getName() : arena.getConfig().lobbyWorld;

        boolean allowed;
        if (arena.getState() == GameState.RUNNING) {
            allowed = newWorld.equals(activeGameWorld)
                    || (arena.isNetherActive() && newWorld.equals(arena.getConfig().gameWorldNether))
                    || (arena.isEndActive() && newWorld.equals(arena.getConfig().gameWorldEnd));
        } else if (arena.getState() == GameState.STARTING) {
            allowed = newWorld.equals(lobbyWorldName)
                    || newWorld.equals(activeGameWorld)
                    || (arena.isNetherActive() && newWorld.equals(arena.getConfig().gameWorldNether))
                    || (arena.isEndActive() && newWorld.equals(arena.getConfig().gameWorldEnd));
        } else {
            allowed = newWorld.equals(lobbyWorldName);
        }

        if (!allowed) {
            arena.handleDisconnectForfeit(player);
        }
    }
}
