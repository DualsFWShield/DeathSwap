package be.dualsfwshield.deathswap.world;

import be.dualsfwshield.deathswap.DeathSwapPlugin;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.WorldInitEvent;

/**
 * Protects worlds during integrated reset and ensures ephemeral dimensions never
 * trigger unnecessary auto-saves or trap reconnecting players.
 */
public class WorldResetListener implements Listener {

    private final DeathSwapPlugin plugin;
    private final WorldResetManager worldResetManager;

    public WorldResetListener(DeathSwapPlugin plugin, WorldResetManager worldResetManager) {
        this.plugin = plugin;
        this.worldResetManager = worldResetManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onWorldInit(WorldInitEvent event) {
        World world = event.getWorld();
        if (worldResetManager.isResettingKey(world.getKey())
                || worldResetManager.isEphemeralWorld(world)
                || worldResetManager.isResetting(world.getName())) {
            world.setAutoSave(plugin.getConfigManager().isWorldResetAutoSave());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null || event.getTo().getWorld() == null) {
            return;
        }
        if (worldResetManager.isResetting(event.getTo().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        World current = player.getWorld();
        boolean inResetting = worldResetManager.isResetting(current.getName());
        boolean orphanedInEphemeral = worldResetManager.isEphemeralWorld(current)
                && plugin.getArenaManager().getPlayerArena(player) == null;

        if (!inResetting && !orphanedInEphemeral) {
            return;
        }

        World fallback = worldResetManager.getDefaultWorld();
        if (fallback == null) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                player.teleportAsync(fallback.getSpawnLocation());
            }
        });
    }
}
