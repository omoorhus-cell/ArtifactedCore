package org.tekkabyte.artifactedCore.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public final class PlayerIncomeTickEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final long balanceBefore;
    private final long incomeAmount;
    private long mutableIncomeAmount;

    public PlayerIncomeTickEvent(@NotNull Player player, long balanceBefore, long incomeAmount) {
        super(player);
        this.balanceBefore = Math.max(0L, balanceBefore);
        this.incomeAmount = Math.max(0L, incomeAmount);
        this.mutableIncomeAmount = this.incomeAmount;
    }

    public long getBalanceBefore() {
        return balanceBefore;
    }

    public long getIncomeAmount() {
        return mutableIncomeAmount;
    }

    public long getOriginalIncomeAmount() {
        return incomeAmount;
    }

    public void setIncomeAmount(long incomeAmount) {
        this.mutableIncomeAmount = Math.max(0L, incomeAmount);
    }

    public long getNewBalance() {
        return Math.max(0L, balanceBefore + mutableIncomeAmount);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
