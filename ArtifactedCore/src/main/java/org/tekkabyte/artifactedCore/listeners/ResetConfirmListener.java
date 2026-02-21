package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class ResetConfirmListener implements Listener {
    private final Plugin plugin;
    private final GuiManager gui;

    public ResetConfirmListener(Plugin plugin, GuiManager gui) {
        this.plugin = plugin;
        this.gui = gui;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncPlayerChatEvent e) {
        var player = e.getPlayer();
        if (!gui.hasPendingReset(player.getUniqueId())) return;
        e.setCancelled(true);
        String msg = e.getMessage();
        plugin.getServer().getScheduler().runTask(plugin, () -> gui.consumeResetChat(player, msg));
    }
}
