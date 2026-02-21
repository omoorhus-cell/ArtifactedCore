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
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class PlayerListener implements Listener {
    private final Plugin plugin;
    private final FlagItemService flags;
    private final RespawnService respawn;
    private final DataService data;
    private final GuiManager gui;
    private final DevModeService devMode;

    public PlayerListener(Plugin plugin, FlagItemService flags, RespawnService respawn, DataService data, GuiManager gui, DevModeService devMode) {
        this.plugin = plugin;
        this.flags = flags;
        this.respawn = respawn;
        this.data = data;
        this.gui = gui;
        this.devMode = devMode;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        data.get(e.getPlayer().getUniqueId());
        if (!devMode.isEnabled(e.getPlayer()) && !e.getPlayer().hasPlayedBefore()) {
            gui.upgrades().ensureStarterLoadout(e.getPlayer());
            Bukkit.getScheduler().runTask(plugin, () -> {
                var maxHealth = e.getPlayer().getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null) {
                    e.getPlayer().setHealth(maxHealth.getValue());
                }
                var firstSpawn = respawn.computeFirstJoinSpawn(e.getPlayer().getLocation());
                e.getPlayer().teleport(firstSpawn);
            });
        }
        flags.ensureFlagPinned(e.getPlayer());
        respawn.syncGhostVisibilityFor(e.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        var p = e.getPlayer();
        if (devMode.isEnabled(p)) {
            respawn.stopGhost(p);
            flags.ensureFlagPinned(p);
            return;
        }

        var anchor = respawn.computeGhostAnchor(p.getUniqueId(), e.getRespawnLocation());
        e.setRespawnLocation(anchor);

        Bukkit.getScheduler().runTask(plugin, () -> {
            flags.ensureFlagPinned(p);
            respawn.startGhost(p, anchor);
        });
    }
}
