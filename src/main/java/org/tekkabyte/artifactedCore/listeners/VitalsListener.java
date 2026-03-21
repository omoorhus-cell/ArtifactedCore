package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PlayerVitalsService;

public final class VitalsListener implements Listener {
    private final PlayerVitalsService vitals;
    private final DevModeService devMode;

    public VitalsListener(PlayerVitalsService vitals, DevModeService devMode) {
        this.vitals = vitals;
        this.devMode = devMode;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        vitals.enforce(e.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        vitals.enforce(e.getPlayer());
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (devMode.isEnabled(p)) return;
        e.setCancelled(true);
        vitals.enforce(p);
    }
}
