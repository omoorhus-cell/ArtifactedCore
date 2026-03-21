package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.RespawnService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService;

public final class PlayerListener implements Listener {
    private final Plugin plugin;
    private final FlagItemService flags;
    private final RespawnService respawn;
    private final DataService data;
    private final DevModeService devMode;
    private final UpgradeService upgrades;

    public PlayerListener(Plugin plugin, FlagItemService flags, RespawnService respawn, DataService data, DevModeService devMode, UpgradeService upgrades) {
        this.plugin = plugin;
        this.flags = flags;
        this.respawn = respawn;
        this.data = data;
        this.devMode = devMode;
        this.upgrades = upgrades;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        var player = e.getPlayer();
        data.get(player.getUniqueId());
        if (!devMode.isEnabled(player) && !player.hasPlayedBefore()) {
            upgrades.ensureStarterLoadout(player);
            Bukkit.getScheduler().runTask(plugin, () -> {
                upgrades.syncPlayerInventory(player, flags);
                var maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null) {
                    player.setHealth(maxHealth.getValue());
                }
                var firstSpawn = respawn.computeFirstJoinSpawn(player.getLocation());
                player.teleport(firstSpawn);
            });
        } else if (!devMode.isEnabled(player)) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                upgrades.syncPlayerInventory(player, flags);
                var anchor = respawn.computeGhostAnchor(player.getUniqueId(), player.getLocation());
                if (!respawn.hasActiveCoreFlag(player.getUniqueId())) {
                    respawn.stopGhost(player);
                    player.teleport(respawn.computePostGhostRespawn(player.getUniqueId(), anchor));
                    return;
                }
                respawn.startGhost(player, anchor, 5);
            });
        } else {
            Bukkit.getScheduler().runTask(plugin, () -> upgrades.syncPlayerInventory(player, flags));
        }
        respawn.syncGhostVisibilityFor(player);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        var p = e.getPlayer();
        if (devMode.isEnabled(p)) {
            respawn.stopGhost(p);
            Bukkit.getScheduler().runTask(plugin, () -> {
                upgrades.syncPlayerInventory(p, flags);
                respawn.grantRespawnInvulnerability(p);
            });
            return;
        }

        var anchor = respawn.computeGhostAnchor(p.getUniqueId(), e.getRespawnLocation());
        e.setRespawnLocation(anchor);

        Bukkit.getScheduler().runTask(plugin, () -> {
            upgrades.syncPlayerInventory(p, flags);
            respawn.startGhost(p, anchor);
        });
    }
}
