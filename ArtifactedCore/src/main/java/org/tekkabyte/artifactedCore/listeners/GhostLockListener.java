package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.RespawnService;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GhostLockListener implements Listener {
    private static final float GHOST_FLY_SPEED = 0.01f;
    private final RespawnService respawn;
    private final DevModeService devMode;
    private final Map<UUID, Location> lastSafeGhostLocation = new HashMap<>();

    public GhostLockListener(RespawnService respawn, DevModeService devMode) {
        this.respawn = respawn;
        this.devMode = devMode;
    }

    private boolean ghost(Player p) {
        return respawn.isGhost(p.getUniqueId());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (ghost(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (ghost(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (devMode.isEnabled(p)) return;
        if (ghost(p)) e.setCancelled(true);
    }

    @EventHandler
    public void onPortal(PlayerPortalEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (ghost(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (ghost(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onHeldSlotChange(PlayerItemHeldEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (ghost(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (devMode.isEnabled(p)) return;
        if (!ghost(p)) {
            lastSafeGhostLocation.remove(p.getUniqueId());
            return;
        }
        if (e.getTo() == null) return;
        if (p.getGameMode() != GameMode.SPECTATOR) {
            p.setGameMode(GameMode.SPECTATOR);
        }
        p.setSpectatorTarget(null);
        if (Math.abs(p.getFlySpeed() - GHOST_FLY_SPEED) > 0.0001f) {
            p.setFlySpeed(GHOST_FLY_SPEED);
        }
        if (p.isSprinting()) {
            p.setSprinting(false);
        }
        if (!isInsideSolid(e.getTo())) {
            lastSafeGhostLocation.put(p.getUniqueId(), e.getTo().clone());
            return;
        }

        Location safe = lastSafeGhostLocation.get(p.getUniqueId());
        if (safe == null && e.getFrom() != null && !isInsideSolid(e.getFrom())) {
            safe = e.getFrom().clone();
        }
        if (safe != null) {
            safe.setYaw(e.getTo().getYaw());
            safe.setPitch(e.getTo().getPitch());
            e.setTo(safe);
        } else if (e.getFrom() != null) {
            e.setTo(e.getFrom());
        }
    }

    @EventHandler
    public void onSprint(PlayerToggleSprintEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (!ghost(e.getPlayer())) return;
        e.setCancelled(true);
        e.getPlayer().setSprinting(false);
    }

    @EventHandler
    public void onInvClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (devMode.isEnabled(p)) return;
        if (!ghost(p)) return;
        if (e.getClickedInventory() instanceof PlayerInventory) return;
        e.setCancelled(true);
    }

    private boolean isInsideSolid(Location loc) {
        var world = loc.getWorld();
        if (world == null) return false;
        double[] ySamples = new double[]{0.10D, 0.90D, 1.62D};
        double[] offsets = new double[]{0.0D, 0.29D, -0.29D};
        for (double y : ySamples) {
            for (double ox : offsets) {
                for (double oz : offsets) {
                    int bx = (int) Math.floor(loc.getX() + ox);
                    int by = (int) Math.floor(loc.getY() + y);
                    int bz = (int) Math.floor(loc.getZ() + oz);
                    if (!world.getBlockAt(bx, by, bz).isPassable()) return true;
                }
            }
        }
        return false;
    }
}
