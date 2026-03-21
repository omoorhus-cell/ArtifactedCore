package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GlobalMultiplierService {
    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("&?#([A-Fa-f0-9]{6})");

    private final Plugin plugin;

    private volatile double incomeMultiplier;
    private volatile long incomeMultiplierEndsAtMs;
    private volatile long incomeMultiplierDurationMs;

    private BossBar incomeBossBar;
    private BukkitTask bossBarTask;
    private Runnable persistCallback = () -> {};

    public GlobalMultiplierService(Plugin plugin, double incomeMultiplier, long incomeMultiplierEndsAtMs) {
        this.plugin = plugin;
        this.incomeMultiplier = sanitizeMultiplier(incomeMultiplier);
        this.incomeMultiplierEndsAtMs = Math.max(0L, incomeMultiplierEndsAtMs);
        this.incomeMultiplierDurationMs = Math.max(1000L, this.incomeMultiplierEndsAtMs - System.currentTimeMillis());
        if (!hasActiveIncomeMultiplier()) {
            this.incomeMultiplier = 1.0d;
            this.incomeMultiplierEndsAtMs = 0L;
            this.incomeMultiplierDurationMs = 0L;
        }
    }

    public void setPersistCallback(Runnable persistCallback) {
        this.persistCallback = persistCallback == null ? () -> {} : persistCallback;
    }

    public double incomeMultiplier() {
        return incomeMultiplier;
    }

    public long incomeMultiplierEndsAtMs() {
        return incomeMultiplierEndsAtMs;
    }

    public long remainingIncomeMultiplierMs() {
        return Math.max(0L, incomeMultiplierEndsAtMs - System.currentTimeMillis());
    }

    public boolean hasActiveIncomeMultiplier() {
        return Math.abs(incomeMultiplier - 1.0d) > 1.0e-9d && remainingIncomeMultiplierMs() > 0L;
    }

    public synchronized boolean tryActivateIncomeMultiplier(double multiplier, long durationMs) {
        if (hasActiveIncomeMultiplier()) {
            return false;
        }
        activateIncomeMultiplier(multiplier, durationMs);
        return true;
    }

    public void activateIncomeMultiplier(double multiplier, long durationMs) {
        this.incomeMultiplier = sanitizeMultiplier(multiplier);
        this.incomeMultiplierDurationMs = Math.max(1000L, durationMs);
        this.incomeMultiplierEndsAtMs = System.currentTimeMillis() + incomeMultiplierDurationMs;
        start();
        persistCallback.run();
    }

    public void deactivateIncomeMultiplier() {
        this.incomeMultiplier = 1.0d;
        this.incomeMultiplierEndsAtMs = 0L;
        this.incomeMultiplierDurationMs = 0L;
        stop();
        persistCallback.run();
    }

    public void start() {
        stopBossBarTask();
        if (!hasActiveIncomeMultiplier()) {
            removeBossBar();
            return;
        }

        ensureBossBar();
        syncBossBar();
        bossBarTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!hasActiveIncomeMultiplier()) {
                this.incomeMultiplier = 1.0d;
                this.incomeMultiplierEndsAtMs = 0L;
                removeBossBar();
                stopBossBarTask();
                persistCallback.run();
                return;
            }
            syncBossBar();
        }, 0L, 20L);
    }

    public void stop() {
        stopBossBarTask();
        removeBossBar();
    }

    public long applyIncomeMultiplier(long baseIncome) {
        long safeIncome = Math.max(0L, baseIncome);
        if (safeIncome <= 0L) return 0L;

        double scaled = safeIncome * effectiveMultiplier();
        if (!Double.isFinite(scaled) || scaled <= 0.0d) return 0L;
        if (scaled >= Long.MAX_VALUE) return Long.MAX_VALUE;
        return (long) Math.floor(scaled);
    }

    public static String formatMultiplier(double multiplier) {
        double safe = sanitizeMultiplier(multiplier);
        String formatted = String.format(Locale.ROOT, "%.2f", safe)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
        return formatted + "x";
    }

    public static String formatDuration(long millis) {
        long totalSeconds = Math.max(0L, millis / 1000L);
        long days = totalSeconds / 86_400L;
        long hours = (totalSeconds % 86_400L) / 3_600L;
        long minutes = (totalSeconds % 3_600L) / 60L;
        long seconds = totalSeconds % 60L;

        StringBuilder out = new StringBuilder();
        appendPart(out, days, "d");
        appendPart(out, hours, "h");
        appendPart(out, minutes, "m");
        if (out.isEmpty() || seconds > 0L) {
            appendPart(out, seconds, "s");
        }
        return out.toString();
    }

    private void syncBossBar() {
        ensureBossBar();
        if (incomeBossBar == null) {
            return;
        }

        long remainingMs = remainingIncomeMultiplierMs();
        incomeBossBar.setTitle(legacyBossBarTitle(
                "&#ffac11\uD83D\uDCB0&f Global Multiplier &8⋆ &#ffd857" + formatMultiplier(incomeMultiplier) + " ⛃ &8⋆ &8(&#ffd857" + formatDuration(remainingMs) + "&8)"
        ));
        long totalDuration = Math.max(1000L, incomeMultiplierDurationMs);
        double progress = Math.max(0.0d, Math.min(1.0d, remainingMs / (double) totalDuration));
        incomeBossBar.setProgress(progress);
        for (Player player : Bukkit.getOnlinePlayers()) {
            incomeBossBar.addPlayer(player);
        }
    }

    private void ensureBossBar() {
        if (incomeBossBar != null) {
            return;
        }
        incomeBossBar = Bukkit.createBossBar("Income Multiplier", BarColor.YELLOW, BarStyle.SOLID);
        incomeBossBar.setVisible(true);
    }

    private void removeBossBar() {
        if (incomeBossBar == null) {
            return;
        }
        incomeBossBar.removeAll();
        incomeBossBar.setVisible(false);
        incomeBossBar = null;
    }

    private void stopBossBarTask() {
        if (bossBarTask != null) {
            bossBarTask.cancel();
        }
        bossBarTask = null;
    }

    private double effectiveMultiplier() {
        return hasActiveIncomeMultiplier() ? incomeMultiplier : 1.0d;
    }

    private static void appendPart(StringBuilder builder, long value, String suffix) {
        if (value <= 0L) {
            return;
        }
        if (!builder.isEmpty()) {
            builder.append(' ');
        }
        builder.append(value).append(suffix);
    }

    private static String legacyBossBarTitle(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        Matcher matcher = HEX_COLOR_PATTERN.matcher(input);
        StringBuilder formatted = new StringBuilder(input.length() + 32);
        int lastEnd = 0;
        while (matcher.find()) {
            formatted.append(translateLegacyColors(input.substring(lastEnd, matcher.start())));
            formatted.append(toSectionHex(matcher.group(1)));
            lastEnd = matcher.end();
        }
        formatted.append(translateLegacyColors(input.substring(lastEnd)));
        return formatted.toString();
    }

    private static String translateLegacyColors(String input) {
        StringBuilder formatted = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char current = input.charAt(i);
            if (current == '&' && i + 1 < input.length()) {
                char next = input.charAt(i + 1);
                if (isLegacyColorCode(next)) {
                    formatted.append('\u00A7').append(Character.toLowerCase(next));
                    i++;
                    continue;
                }
            }
            formatted.append(current);
        }
        return formatted.toString();
    }

    private static boolean isLegacyColorCode(char value) {
        char normalized = Character.toLowerCase(value);
        return (normalized >= '0' && normalized <= '9')
                || (normalized >= 'a' && normalized <= 'f')
                || (normalized >= 'k' && normalized <= 'o')
                || normalized == 'r'
                || normalized == 'x';
    }

    private static String toSectionHex(String hex) {
        StringBuilder builder = new StringBuilder(14);
        builder.append('\u00A7').append('x');
        for (int i = 0; i < hex.length(); i++) {
            builder.append('\u00A7').append(Character.toLowerCase(hex.charAt(i)));
        }
        return builder.toString();
    }

    private static double sanitizeMultiplier(double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier <= 0.0d) {
            return 1.0d;
        }
        return multiplier;
    }
}
