package org.tekkabyte.artifactedCore.core;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DevModeService {
    private final Set<UUID> enabledPlayers = ConcurrentHashMap.newKeySet();

    public DevModeService() {
    }

    public DevModeService(Collection<UUID> initialEnabledPlayers) {
        if (initialEnabledPlayers != null) {
            enabledPlayers.addAll(initialEnabledPlayers);
        }
    }

    public boolean isEnabled(Player player) {
        return player != null && isEnabled(player.getUniqueId());
    }

    public boolean isEnabled(UUID playerId) {
        return playerId != null && enabledPlayers.contains(playerId);
    }

    public boolean toggle(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        if (enabledPlayers.contains(playerId)) {
            enabledPlayers.remove(playerId);
            return false;
        }
        enabledPlayers.add(playerId);
        return true;
    }

    public void setEnabled(UUID playerId, boolean enabled) {
        if (playerId == null) {
            return;
        }
        if (enabled) {
            enabledPlayers.add(playerId);
        } else {
            enabledPlayers.remove(playerId);
        }
    }

    public Set<UUID> getEnabledPlayers() {
        return Set.copyOf(enabledPlayers);
    }
}
