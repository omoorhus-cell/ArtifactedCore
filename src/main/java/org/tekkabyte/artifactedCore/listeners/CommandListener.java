package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.RespawnService;

public final class CommandListener implements Listener {
    private final RespawnService respawn;
    private final DevModeService devMode;

    public CommandListener(RespawnService respawn, DevModeService devMode) {
        this.respawn = respawn;
        this.devMode = devMode;
    }

    @EventHandler
    public void onCmd(PlayerCommandPreprocessEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        String msg = e.getMessage().toLowerCase();
        if (msg.equals("/suicide") || msg.startsWith("/suicide ")) {
            respawn.markNextRespawnAtCore(e.getPlayer().getUniqueId());
        }
        if (msg.startsWith("/devmode")) return;
        Player sender = e.getPlayer();
        if (respawn.isGhost(sender.getUniqueId())) {
            e.setCancelled(true);
        }
    }
}
