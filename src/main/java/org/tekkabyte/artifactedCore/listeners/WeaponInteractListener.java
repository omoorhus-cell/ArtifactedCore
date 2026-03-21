package org.tekkabyte.artifactedCore.listeners;

import io.papermc.paper.event.player.PlayerArmSwingEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.BreezeWindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.tekkabyte.artifactedCore.core.DevModeService;

public final class WeaponInteractListener implements Listener {
    private static final String WIND_BURST_SPEAR_UPGRADE_ID = "upgrade:diamond_spear:wind_burst_spear";
    private static final double WIND_BURST_UPWARD_VELOCITY = 0.45d;
    private static final double WIND_BURST_FORWARD_VELOCITY = 0.12d;

    private final Plugin plugin;
    private final DevModeService devMode;
    private final NamespacedKey upgradeItemIdKey;

    public WeaponInteractListener(Plugin plugin, DevModeService devMode) {
        this.plugin = plugin;
        this.devMode = devMode;
        this.upgradeItemIdKey = new NamespacedKey(plugin, "upgrade_item_id");
    }

    @EventHandler
    public void onArmSwing(PlayerArmSwingEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Player player = event.getPlayer();
        if (devMode.isEnabled(player)) {
            return;
        }
        if (player.getCooledAttackStrength(0.0f) < 1.0f) {
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (!isWindBurstSpear(item)) {
            return;
        }

        Location burstLocation = player.getLocation().clone().subtract(0.0d, 0.6d, 0.0d);
        spawnBurstEffect(player, burstLocation);
        BreezeWindCharge charge = player.getWorld().spawn(burstLocation, BreezeWindCharge.class, spawned -> {
            spawned.setShooter(player);
            spawned.setVelocity(new Vector());
        });
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!charge.isValid()) {
                return;
            }
            applyWindBurstLaunch(player, burstLocation);
            charge.setShooter(player);
            charge.setVelocity(new Vector());
            charge.explode();
        });
    }

    private void spawnBurstEffect(Player player, Location burstLocation) {
        if (player == null || burstLocation == null || burstLocation.getWorld() == null) {
            return;
        }
        var world = burstLocation.getWorld();
        world.spawnParticle(Particle.GUST_EMITTER_SMALL, burstLocation, 2, 0.15d, 0.1d, 0.15d, 0.0d);
        world.spawnParticle(Particle.GUST, burstLocation, 8, 0.2d, 0.1d, 0.2d, 0.0d);
        world.playSound(burstLocation, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.0f, 1.0f);
    }

    private void applyWindBurstLaunch(Player player, Location burstLocation) {
        if (player == null || !player.isOnline() || burstLocation == null) {
            return;
        }

        Vector forward = player.getLocation().getDirection().setY(0.0d);
        if (forward.lengthSquared() > 0.0001d) {
            forward.normalize().multiply(WIND_BURST_FORWARD_VELOCITY);
        } else {
            forward.zero();
        }

        Vector launch = new Vector(forward.getX(), WIND_BURST_UPWARD_VELOCITY, forward.getZ());
        player.setVelocity(player.getVelocity().add(launch));
        player.setFallDistance(0.0f);
    }

    private boolean isWindBurstSpear(ItemStack item) {
        if (item == null || item.getType() != Material.DIAMOND_SPEAR) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        String upgradeId = meta.getPersistentDataContainer().get(upgradeItemIdKey, PersistentDataType.STRING);
        return WIND_BURST_SPEAR_UPGRADE_ID.equals(upgradeId);
    }
}
