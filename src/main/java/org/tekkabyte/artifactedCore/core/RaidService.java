package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.tekkabyte.artifactedCore.api.event.PlayerBreakCoreEvent;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RaidService {
    private final Plugin plugin;
    private final DataService data;
    private final EconomyService economy;
    private final FlagItemService flags;
    private final Effects effects;
    private final CoreService cores;
    private final FlagBreakLogService flagBreakLog;

    private static final long REPEAT_BREAK_WINDOW_MS = 3L * 60L * 1000L;
    private static final long REPEAT_BREAK_COOLDOWN_MS = 1L * 60L * 1000L;
    private static final long PVP_DEATH_LOSS_DIVISOR = 10L;
    private final Map<UUID, Map<UUID, Long>> lastCoreBreakTimes = new HashMap<>();

    public RaidService(Plugin plugin, DataService data, EconomyService economy, FlagItemService flags, Effects effects, CoreService cores, FlagBreakLogService flagBreakLog) {
        this.plugin = plugin;
        this.data = data;
        this.economy = economy;
        this.flags = flags;
        this.effects = effects;
        this.cores = cores;
        this.flagBreakLog = flagBreakLog;
    }

    public boolean canBreak(UUID attacker, UUID victim) {
        PlayerState a = data.get(attacker);
        long now = System.currentTimeMillis();
        Long until = a.raidCooldownUntil.get(victim);
        if (until == null) return true;
        if (until <= now) {
            a.raidCooldownUntil.remove(victim);
            return true;
        }
        return false;
    }

    public long cooldownRemainingMs(UUID attacker, UUID victim) {
        Long until = data.get(attacker).raidCooldownUntil.get(victim);
        if (until == null) return 0L;
        return Math.max(0L, until - System.currentTimeMillis());
    }

    public void recordCooldown(UUID attacker, UUID victim) {
        long now = System.currentTimeMillis();
        Long lastBreakAt = lastBreakAt(attacker, victim);

        if (lastBreakAt != null && (now - lastBreakAt) <= REPEAT_BREAK_WINDOW_MS) {
            data.get(attacker).raidCooldownUntil.put(victim, now + REPEAT_BREAK_COOLDOWN_MS);
        } else {
            data.get(attacker).raidCooldownUntil.remove(victim);
        }

        lastCoreBreakTimes
                .computeIfAbsent(attacker, ignored -> new HashMap<>())
                .put(victim, now);
    }

    public void handleCoreBroken(Player breaker, Block coreBlock, UUID owner) {
        UUID attacker = breaker.getUniqueId();
        UUID victim = owner;

        PlayerState vState = data.get(victim);
        long victimBal = vState.balance;
        long baseLost = victimBal / 2L;
        long lost = PrestigeService.reducedFlagLoss(baseLost, vState);
        vState.balance = Math.max(0L, victimBal - lost);

        PlayerState aState = data.get(attacker);
        long gain = scaledGain(aState, vState, baseLost);

        aState.balance = Math.max(0L, aState.balance + gain);
        if (flagBreakLog != null) {
            flagBreakLog.logFlagBreak(attacker, victim, gain, lost, aState.balance, vState.balance, coreBlock.getLocation());
        }
        Bukkit.getPluginManager().callEvent(new PlayerBreakCoreEvent(breaker, victim, gain, lost, coreBlock.getLocation()));

        Location loc = coreBlock.getLocation().add(0.5, 0.5, 0.5);
        var brokenData = coreBlock.getBlockData();
        cores.removeCoreAndRestore(victim);
        loc.getWorld().playSound(loc, Sound.BLOCK_GLASS_BREAK, 1.0f, 0.7f);
        loc.getWorld().spawnParticle(org.bukkit.Particle.BLOCK, loc, 40, 0.3, 0.4, 0.3, brokenData);

        breaker.playSound(breaker.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 0.9f);
        effects.actionbarRaidMoney(breaker, "&#ffd857+" + EconomyService.formatMoney(gain) + " &#ffac11⛃", 2500L);

        Player victimPlayer = Bukkit.getPlayer(victim);
        if (victimPlayer != null && victimPlayer.isOnline()) {
            victimPlayer.playSound(victimPlayer.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
            effects.title(victimPlayer, Effects.ERR + "Flag Destroyed", "");
        effects.actionbarRaidMoney(victimPlayer, "&c-" + EconomyService.formatMoney(lost) + " ⛃", 3000L);
            victimPlayer.closeInventory();
        }

        recordCooldown(attacker, victim);

        new BukkitRunnable() {
            @Override
            public void run() {
                Player vp = Bukkit.getPlayer(victim);
                if (vp != null && vp.isOnline()) {
                    flags.ensureFlagPinned(vp);
                }
            }
        }.runTaskLater(plugin, 20L * 10L);
    }

    public void handlePlayerKill(Player killer, Player victimPlayer) {
        if (killer == null || victimPlayer == null) return;
        UUID attacker = killer.getUniqueId();
        UUID victim = victimPlayer.getUniqueId();
        if (attacker.equals(victim)) return;

        PlayerState vState = data.get(victim);
        long victimBal = vState.balance;
        long baseLost = victimBal / PVP_DEATH_LOSS_DIVISOR;
        long lost = PrestigeService.reducedDeathLoss(baseLost, vState);
        if (baseLost <= 0L) return;
        vState.balance = Math.max(0L, victimBal - lost);

        PlayerState aState = data.get(attacker);
        long gain = scaledGain(aState, vState, baseLost);
        if (gain > 0L) {
            aState.balance = Math.max(0L, aState.balance + gain);
        }

        effects.actionbarRaidMoney(killer, "&#ffd857+" + EconomyService.formatMoney(gain) + " &#ffac11⛃", 2500L);
        effects.actionbarRaidMoney(victimPlayer, "&c-" + EconomyService.formatMoney(lost) + " ⛃", 3000L);
    }

    private long scaledGain(PlayerState attackerState, PlayerState victimState, long requestedGain) {
        if (requestedGain <= 0L) return 0L;

        int levelDelta = victimState.coreLevel - attackerState.coreLevel;
        long divisor = Math.max(1L, levelDelta);

        double scaled = requestedGain / (double) divisor;
        long gain = (long) Math.floor(scaled);
        gain = Math.max(1L, gain);

        long nextUpgradeCost = PrestigeService.applyGlobalCostDiscount(
                IncomeTicker.nextLevelCost(attackerState.coreLevel, attackerState),
                attackerState
        );
        long hardCap = multiplyAndFloor(nextUpgradeCost, 2.5d);

        return Math.max(1L, Math.min(gain, hardCap));
    }

    private long multiplyAndFloor(long value, double factor) {
        long safe = Math.max(0L, value);
        if (safe == 0L || factor <= 0.0d) return 0L;
        double out = safe * factor;
        if (!Double.isFinite(out) || out >= Long.MAX_VALUE) return Long.MAX_VALUE;
        return (long) Math.floor(out);
    }

    private Long lastBreakAt(UUID attacker, UUID victim) {
        Map<UUID, Long> perVictim = lastCoreBreakTimes.get(attacker);
        if (perVictim == null) return null;
        return perVictim.get(victim);
    }
}

