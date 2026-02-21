package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class InventoryListener implements Listener {
    private final GuiManager gui;

    public InventoryListener(GuiManager gui) {
        this.gui = gui;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;


        if (gui.isPluginGui(e.getView().getTopInventory())) {
            int raw = e.getRawSlot();
            int topSize = e.getView().getTopInventory().getSize();
            if (raw >= 0 && raw < topSize) {
                gui.handleClick(p, e);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;

        if (gui.isPluginGui(e.getView().getTopInventory())) {
            int topSize = e.getView().getTopInventory().getSize();
            for (int raw : e.getRawSlots()) {
                if (raw < topSize) {
                    e.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        gui.onClose(p, e.getView().getTopInventory());
    }

}
