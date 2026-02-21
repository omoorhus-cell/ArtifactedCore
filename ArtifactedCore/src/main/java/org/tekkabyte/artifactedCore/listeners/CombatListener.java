package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PlayerVitalsService;
import org.tekkabyte.artifactedCore.core.RaidService;
import org.tekkabyte.artifactedCore.core.RespawnService;

public final class CombatListener implements Listener {
    private final RaidService raids;
    private final DevModeService devMode;
    private final RespawnService respawn;
    private final PlayerVitalsService vitals;

    public CombatListener(RaidService raids, DevModeService devMode, RespawnService respawn, PlayerVitalsService vitals) {
        this.raids = raids;
        this.devMode = devMode;
        this.respawn = respawn;
        this.vitals = vitals;
    }

    @EventHandler
    public void onFall(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (e.isCancelled()) return;
        if (devMode.isEnabled(p)) return;

        if (e.getCause() == EntityDamageEvent.DamageCause.FALL) {
            vitals.cancelFocus(p);
        }
    }

    @EventHandler
    public void onPlayerHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        if (e.isCancelled()) return;
        if (devMode.isEnabled(victim)) return;

        if (e.getDamager() instanceof Player) {
            vitals.cancelFocus(victim);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player victim = e.getPlayer();
        if (devMode.isEnabled(victim)) return;

        vitals.cancelFocus(victim);
        respawn.rememberDeathLocation(victim);

        Player killer = victim.getKiller();
        if (killer == null) return;
        if (devMode.isEnabled(killer)) return;

        raids.handlePlayerKill(killer, victim);
    }
}