package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class RangedListener implements Listener {
    private final DevModeService devMode;
    private final NamespacedKey shopFireworkBonusDamageKey;

    public RangedListener(GuiManager gui, DevModeService devMode) {
        this.devMode = devMode;
        this.shopFireworkBonusDamageKey = new NamespacedKey(gui.effects().plugin(), "shop_firework_bonus_damage");
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof AbstractArrow arrow)) return;
        if (arrow instanceof Trident) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;
        if (devMode.isEnabled(shooter)) return;

        if (e.getHitBlock() != null) {
            arrow.remove();
        }

    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFireworkDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Firework firework)) return;
        Integer bonusDamage = firework.getFireworkMeta()
                .getPersistentDataContainer()
                .get(shopFireworkBonusDamageKey, PersistentDataType.INTEGER);
        if (bonusDamage == null || bonusDamage <= 0) return;

        event.setDamage(event.getDamage() + bonusDamage);
    }
}
