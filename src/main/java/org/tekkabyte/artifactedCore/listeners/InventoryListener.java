package org.tekkabyte.artifactedCore.listeners;

import io.papermc.paper.event.player.PlayerOpenSignEvent;
import io.papermc.paper.event.packet.UncheckedSignChangeEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class InventoryListener implements Listener {
    private final GuiManager gui;
    private final DevModeService devMode;

    public InventoryListener(GuiManager gui, DevModeService devMode) {
        this.gui = gui;
        this.devMode = devMode;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;

        if (gui.isPluginGui(e.getView().getTopInventory())) {
            gui.handleClick(p, e);
        }
    }

    @EventHandler
    public void onCreativeClick(InventoryCreativeEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (gui.isPluginGui(e.getView().getTopInventory()) && !gui.isExpectedSession(p, e.getView().getTopInventory())) {
            e.setCancelled(true);
            p.closeInventory();
            return;
        }
        if (gui.shouldLockPlayerInventory(e.getView().getTopInventory())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;

        if (gui.isPluginGui(e.getView().getTopInventory())) {
            if (!gui.isExpectedSession(p, e.getView().getTopInventory())) {
                e.setCancelled(true);
                p.closeInventory();
                return;
            }
            int topSize = e.getView().getTopInventory().getSize();
            java.util.List<Integer> topRawSlots = new java.util.ArrayList<>();
            for (int raw : e.getRawSlots()) {
                if (raw < topSize) {
                    topRawSlots.add(raw);
                }
            }
            if (!topRawSlots.isEmpty() && gui.shouldCancelDrag(e.getView().getTopInventory(), new GuiManager.InventoryDragContext(topRawSlots, e.getOldCursor(), e.getNewItems()))) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (gui.shouldLockPlayerInventory(e.getPlayer().getOpenInventory().getTopInventory())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        if (gui.shouldLockPlayerInventory(e.getPlayer().getOpenInventory().getTopInventory())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        gui.onClose(p, e.getView().getTopInventory());
    }

    @EventHandler
    public void onSignChange(UncheckedSignChangeEvent e) {
        gui.onSignInput(e);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerOpenSign(PlayerOpenSignEvent event) {
        if (devMode.isEnabled(event.getPlayer())) {
            return;
        }
        if (event.getCause() != PlayerOpenSignEvent.Cause.PLUGIN) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockSignChange(SignChangeEvent event) {
        if (devMode.isEnabled(event.getPlayer())) {
            return;
        }
        event.setCancelled(true);
    }

}
