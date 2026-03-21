package org.tekkabyte.artifactedCore.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChatEvent;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.gui.GuiManager;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ResetConfirmListener implements Listener {
    private final Plugin plugin;
    private final GuiManager gui;
    private final Set<UUID> interceptedChatInputs = ConcurrentHashMap.newKeySet();

    public ResetConfirmListener(Plugin plugin, GuiManager gui) {
        this.plugin = plugin;
        this.gui = gui;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        if (handleChatInput(e.getPlayer(), e.getMessage())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message());
        if (handleChatInput(e.getPlayer(), msg)) {
            e.setCancelled(true);
        }
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(PlayerChatEvent e) {
        if (handleChatInput(e.getPlayer(), e.getMessage())) {
            e.setCancelled(true);
        }
    }

    private boolean handleChatInput(Player player, String message) {
        UUID playerId = player.getUniqueId();
        if (!gui.hasPendingTextInput(playerId)) {
            return false;
        }
        if (!interceptedChatInputs.add(playerId)) {
            return true;
        }

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            try {
                gui.consumePendingTextInput(player, message);
            } finally {
                interceptedChatInputs.remove(playerId);
            }
        });
        return true;
    }
}
