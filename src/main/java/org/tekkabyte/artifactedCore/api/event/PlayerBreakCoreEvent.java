package org.tekkabyte.artifactedCore.api.event;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public final class PlayerBreakCoreEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID ownerId;
    private final long gainedAmount;
    private final long lostAmount;
    private final Location coreLocation;

    public PlayerBreakCoreEvent(@NotNull Player breaker, @NotNull UUID ownerId, long gainedAmount, long lostAmount, @NotNull Location coreLocation) {
        super(breaker);
        this.ownerId = ownerId;
        this.gainedAmount = Math.max(0L, gainedAmount);
        this.lostAmount = Math.max(0L, lostAmount);
        this.coreLocation = coreLocation.clone();
    }

    public @NotNull UUID getOwnerId() {
        return ownerId;
    }

    public @NotNull Player getBreaker() {
        return getPlayer();
    }

    public @NotNull OfflinePlayer getOwner() {
        return Bukkit.getOfflinePlayer(ownerId);
    }

    public @NotNull OfflinePlayer getOwnerPlayer() {
        return getOwner();
    }

    public long getGainedAmount() {
        return gainedAmount;
    }

    public long getGain() {
        return getGainedAmount();
    }

    public long getLostAmount() {
        return lostAmount;
    }

    public long getLoss() {
        return getLostAmount();
    }

    public @NotNull Location getCoreLocation() {
        return coreLocation.clone();
    }

    public @NotNull Location getLocation() {
        return getCoreLocation();
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
