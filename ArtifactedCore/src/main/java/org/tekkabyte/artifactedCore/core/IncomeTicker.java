package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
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
    private BukkitTask task;

    private static final long BASE_INCOME_PER_SEC = 5L;
    private static final double INCOME_GROWTH = 1.25;

    public IncomeTicker(Plugin plugin, DataService data, EconomyService economy, CoreService cores, Effects effects, DevModeService devMode) {
        this.plugin = plugin;
        this.data = data;
        this.economy = economy;
        this.cores = cores;
        this.effects = effects;
        this.devMode = devMode;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                PlayerState st = data.get(p.getUniqueId());
                long income = 0L;
                if (st.coreLocation != null) {
                    income = incomePerSecond(st.coreLevel);
                    economy.add(p.getUniqueId(), income);
                }

                if (devMode.isEnabled(p)) {
                    continue;
                }

                long balance = economy.get(p.getUniqueId());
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
        int lv = Math.max(1, level);
        double v = BASE_INCOME_PER_SEC * Math.pow(INCOME_GROWTH, (lv - 1));
        return Math.max(1L, (long) Math.floor(v));
    }

    public static long nextLevelCost(int level) {
        long base = 2000L;
        double growth = 1.35;
        int lv = Math.max(1, level);
        double v = base * Math.pow(growth, (lv - 1));
        return Math.max(1L, (long) Math.floor(v));
    }
}
