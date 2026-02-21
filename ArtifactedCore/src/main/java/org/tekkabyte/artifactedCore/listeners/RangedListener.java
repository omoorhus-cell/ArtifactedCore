package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class RangedListener implements Listener {
    private final GuiManager gui;
    private final DevModeService devMode;

    public RangedListener(GuiManager gui, DevModeService devMode) {
        this.gui = gui;
        this.devMode = devMode;
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;
        if (devMode.isEnabled(shooter)) return;

        if (e.getHitBlock() != null) {
            arrow.remove();
        }

        gui.upgrades().ensureArrowSupply(shooter);
    }
}
