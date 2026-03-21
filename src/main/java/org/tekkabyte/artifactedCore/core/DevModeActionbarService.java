package org.tekkabyte.artifactedCore.core;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class DevModeActionbarService implements Listener {
    private static final Component MESSAGE = Component.text("Dev Mode Active", NamedTextColor.RED);

    private final Plugin plugin;
    private final DevModeService devMode;
    private BukkitTask task;

    public DevModeActionbarService(Plugin plugin, DevModeService devMode) {
        this.plugin = plugin;
        this.devMode = devMode;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (devMode.isEnabled(player)) {
                    player.sendActionBar(MESSAGE);
                }
            }
        }, 0L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!devMode.isEnabled(event.getPlayer())) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> event.getPlayer().sendActionBar(MESSAGE), 10L);
    }
}
