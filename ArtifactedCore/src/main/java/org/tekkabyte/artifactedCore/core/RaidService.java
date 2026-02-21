package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;

import java.util.UUID;

public final class RaidService {
    private final Plugin plugin;
    private final DataService data;
    private final EconomyService economy;
    private final FlagItemService flags;
    private final Effects effects;
    private final CoreService cores;

    private static final long COOLDOWN_MS = 5L * 60L * 1000L;
    private static final long PVP_DEATH_LOSS_DIVISOR = 10L;

    public RaidService(Plugin plugin, DataService data, EconomyService economy, FlagItemService flags, Effects effects, CoreService cores) {
        this.plugin = plugin;
        this.data = data;
        this.economy = economy;
        this.flags = flags;
        this.effects = effects;
        this.cores = cores;
    }

    public boolean canBreak(UUID attacker, UUID victim) {
        PlayerState a = data.get(attacker);
        long now = System.currentTimeMillis();
        Long until = a.raidCooldownUntil.get(victim);
        return until == null || until <= now;
    }

    public long cooldownRemainingMs(UUID attacker, UUID victim) {
        Long until = data.get(attacker).raidCooldownUntil.get(victim);
        if (until == null) return 0L;
        return Math.max(0L, until - System.currentTimeMillis());
    }

    public void recordCooldown(UUID attacker, UUID victim) {
        data.get(attacker).raidCooldownUntil.put(victim, System.currentTimeMillis() + COOLDOWN_MS);
    }

    public void handleCoreBroken(Player breaker, Block coreBlock, UUID owner) {
        UUID attacker = breaker.getUniqueId();
        UUID victim = owner;

        PlayerState vState = data.get(victim);
        long victimBal = vState.balance;
        long lost = victimBal / 2L;
        vState.balance = Math.max(0L, victimBal - lost);

        PlayerState aState = data.get(attacker);
        long gain = cappedGain(aState, lost);

        aState.balance = Math.max(0L, aState.balance + gain);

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
        long lost = victimBal / PVP_DEATH_LOSS_DIVISOR;
        if (lost <= 0L) return;
        vState.balance = Math.max(0L, victimBal - lost);

        PlayerState aState = data.get(attacker);
        long gain = cappedGain(aState, lost);
        if (gain > 0L) {
            aState.balance = Math.max(0L, aState.balance + gain);
        }

        effects.actionbarRaidMoney(killer, "&#ffd857+" + EconomyService.formatMoney(gain) + " &#ffac11⛃", 2500L);
        effects.actionbarRaidMoney(victimPlayer, "&c-" + EconomyService.formatMoney(lost) + " ⛃", 3000L);
    }

    private long cappedGain(PlayerState attackerState, long requestedGain) {
        long cap = (long) Math.floor(IncomeTicker.nextLevelCost(attackerState.coreLevel) * 0.25);
        return Math.min(Math.max(0L, requestedGain), Math.max(0L, cap));
    }
}

