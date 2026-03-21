package org.tekkabyte.artifactedCore.core;

import ch.njol.skript.variables.Variables;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.api.event.PlayerIncomeTickEvent;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;

public final class IncomeTicker {
    private final Plugin plugin;
    private final DataService data;
    private final EconomyService economy;
    private final CoreService cores;
    private final Effects effects;
    private final DevModeService devMode;
    private final GlobalMultiplierService globalMultipliers;
    private BukkitTask task;

    public IncomeTicker(Plugin plugin, DataService data, EconomyService economy, CoreService cores, Effects effects, DevModeService devMode, GlobalMultiplierService globalMultipliers) {
        this.plugin = plugin;
        this.data = data;
        this.economy = economy;
        this.cores = cores;
        this.effects = effects;
        this.devMode = devMode;
        this.globalMultipliers = globalMultipliers;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                PlayerState st = data.get(p.getUniqueId());
                long income = 0L;
                long balance;
                if (cores.isCoreIntact(p.getUniqueId())) {
                    income = incomePerSecond(st.coreLevel, st);
                    income = globalMultipliers.applyIncomeMultiplier(income);
                    if (income > 0L) {
                        long balanceBefore = economy.get(p.getUniqueId());
                        PlayerIncomeTickEvent event = new PlayerIncomeTickEvent(p, balanceBefore, income);
                        Bukkit.getPluginManager().callEvent(event);
                        income = Math.max(0L, event.getIncomeAmount());
                    }

                    if (income > 0L) {
                        economy.add(p.getUniqueId(), income);
                        if (!devMode.isEnabled(p)) {
                            rewardOrbFinder(p, st);
                        }
                    }
                    balance = economy.get(p.getUniqueId());
                } else {
                    balance = economy.get(p.getUniqueId());
                }

                st.currentIncomePerSecond = Math.max(0L, income);

                if (devMode.isEnabled(p)) {
                    continue;
                }

                effects.actionbarIncome(
                        p,
                        "&#ffd857" + EconomyService.formatMoney(balance) + " &#ffac11⛃" + " &8&l| " + "&r&#ffd857+" + EconomyService.formatMoney(income) + "/s"
                );
            }
        }, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    public static long incomePerSecond(int level) {
        return ProgressionMath.incomePerSecond(level, null, PrestigeService.balanceConfig());
    }

    public long incomePerSecond(Number level) {
        if (level == null) return incomePerSecond(1);
        return incomePerSecond(level.intValue());
    }

    public static long incomePerSecond(int level, int prestigeLevel) {
        PlayerState st = new PlayerState(new java.util.UUID(0L, 0L));
        st.prestigeLevel = Math.max(0, prestigeLevel);
        return ProgressionMath.incomePerSecond(level, st, PrestigeService.balanceConfig());
    }

    public static long incomePerSecond(int level, PlayerState st) {
        return ProgressionMath.incomePerSecond(level, st, PrestigeService.balanceConfig());
    }

    public static long nextLevelCost(int level) {
        return ProgressionMath.nextLevelCostFromCurrentLevel(level, null, PrestigeService.balanceConfig());
    }

    public static long nextLevelCost(int level, PlayerState st) {
        return ProgressionMath.nextLevelCostFromCurrentLevel(level, st, PrestigeService.balanceConfig());
    }

    public long getCurrentIncome(Player player) {
        if (player == null) return 0L;
        return getCurrentIncome(player.getUniqueId());
    }

    public long getCurrentIncome(java.util.UUID uuid) {
        if (uuid == null) return 0L;
        PlayerState st = data.get(uuid);
        return globalMultipliers.applyIncomeMultiplier(incomePerSecond(st.coreLevel, st));
    }

    public String getFormattedCurrentIncome(Player player) {
        return EconomyService.formatMoney(getCurrentIncome(player));
    }

    public String getFormattedCurrentIncome(java.util.UUID uuid) {
        return EconomyService.formatMoney(getCurrentIncome(uuid));
    }

    private void rewardOrbFinder(Player p, PlayerState st) {
        if (p == null || !p.isOnline()) return;
        if (st == null) return;

        double chance = PrestigeService.orbFinderChancePerIncomeTick(st);
        if (!Double.isFinite(chance) || chance <= 0.0d) return;
        if (!isSkriptAvailable()) return;
        if (java.util.concurrent.ThreadLocalRandom.current().nextDouble() >= chance) return;

        String variableName = "data::" + st.uuid + "::orbs";
        Object existing = Variables.getVariable(variableName, null, false);
        long current = coerceLong(existing);
        Variables.setVariable(variableName, current + 1L, null, false);
        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.55f, 1.25f);
        effects.actionbarPriority(p, "&#53CFFF+1 ❍", 1400L);
    }

    private boolean isSkriptAvailable() {
        Plugin skript = plugin.getServer().getPluginManager().getPlugin("Skript");
        return skript != null && skript.isEnabled();
    }

    private long coerceLong(Object value) {
        if (value instanceof Number number) {
            return Math.max(0L, number.longValue());
        }
        if (value instanceof String text) {
            try {
                return Math.max(0L, Long.parseLong(text.trim()));
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }
        return 0L;
    }
}
