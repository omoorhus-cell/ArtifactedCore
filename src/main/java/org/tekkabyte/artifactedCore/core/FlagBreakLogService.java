package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.economy.EconomyService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

public final class FlagBreakLogService {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.ROOT);

    private final Plugin plugin;
    private final Path logFile;

    public FlagBreakLogService(Plugin plugin) {
        this.plugin = plugin;
        Path pluginsDir = plugin.getDataFolder().toPath().getParent();
        this.logFile = (pluginsDir == null ? plugin.getDataFolder().toPath() : pluginsDir).resolve("artifactedcore-flag-breaks.log");
    }

    public void logFlagBreak(UUID breakerId,
                             UUID ownerId,
                             long gained,
                             long lost,
                             long breakerBalanceAfter,
                             long ownerBalanceAfter,
                             Location location) {
        String breakerName = playerName(breakerId);
        String ownerName = playerName(ownerId);
        String line = String.format(Locale.ROOT,
                "[%s] breaker=%s (%s), owner=%s (%s), gained=%s, lost=%s, breaker_balance_after=%s, owner_balance_after=%s, location=%s%n",
                TIMESTAMP_FORMAT.format(ZonedDateTime.now()),
                breakerName,
                breakerId,
                ownerName,
                ownerId,
                EconomyService.formatMoney(gained),
                EconomyService.formatMoney(lost),
                EconomyService.formatMoney(breakerBalanceAfter),
                EconomyService.formatMoney(ownerBalanceAfter),
                formatLocation(location)
        );
        append(line);
    }

    private String playerName(UUID uuid) {
        if (uuid == null) {
            return "unknown";
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
        if (player.getName() != null && !player.getName().isBlank()) {
            return player.getName();
        }
        return "unknown";
    }

    private String formatLocation(Location location) {
        if (location == null || location.getWorld() == null) {
            return "unknown";
        }
        return location.getWorld().getName()
                + " " + location.getBlockX()
                + " " + location.getBlockY()
                + " " + location.getBlockZ();
    }

    private void append(String line) {
        try {
            Path parent = logFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(logFile, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to write flag break log: " + ex.getMessage());
        }
    }
}
