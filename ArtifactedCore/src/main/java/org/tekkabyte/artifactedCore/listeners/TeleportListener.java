package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.RespawnService;

public final class TeleportListener implements Listener {
    private final RespawnService respawn;
    private final DevModeService devMode;

    public TeleportListener(RespawnService respawn, DevModeService devMode) {
        this.respawn = respawn;
        this.devMode = devMode;
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (respawn.shouldBlockTeleport(e)) {
            e.setCancelled(true);
        }
    }
}
