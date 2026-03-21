package org.tekkabyte.artifactedCore.core;

import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ProgressionSimulation {
    private static final int DEFAULT_MAX_LEVEL_PURCHASES = 250_000;
    private static final int DEFAULT_MAX_EVENTS = 2_000_000;
    private static final int CORE_LEVEL_CAP_BASE = 50;
    private static final int CORE_LEVEL_CAP_PER_PRESTIGE = 10;
    private static final int CORE_LEVEL_CAP_HARD_MAX = 500;

    private ProgressionSimulation() {
    }

    public static SimulationReport estimatePrestigeTimesDefault() {
        return estimatePrestigeTimes(BalanceConfig.defaults(), 8);
    }

    public static SimulationReport estimatePrestigeTimes(BalanceConfig cfg, int maxPrestigeIndex) {
        int maxIndex = Math.max(0, maxPrestigeIndex);
        List<PrestigeEstimate> entries = new ArrayList<>(maxIndex + 1);
        for (int n = 0; n <= maxIndex; n++) {
            entries.add(simulateSinglePrestige(n, cfg));
        }
        return new SimulationReport(entries);
    }

    public static PrestigeEstimate simulateSinglePrestige(int prestigeCount, BalanceConfig cfg) {
        PlayerState st = new PlayerState(new UUID(0L, prestigeCount + 1L));
        st.coreLevel = 1;
        st.prestigeLevel = Math.max(0, prestigeCount);
        st.balance = 0L;

        long target = prestigeGateTargetCurrency(st, cfg);
        double seconds = simulateSecondsToPrestigeGate(st, target, cfg);
        return new PrestigeEstimate(prestigeCount, target, seconds);
    }

    public static double simulateSecondsToPrestigeGate(PlayerState st, long targetCurrency, BalanceConfig cfg) {
        if (st == null) return Double.POSITIVE_INFINITY;
        long target = Math.max(1L, targetCurrency);
        int cap = coreLevelCap(st.prestigeLevel);
        if (st.coreLevel >= cap && st.balance >= target) return 0.0d;

        double time = 0.0d;
        double currency = Math.max(0L, st.balance);
        int level = Math.max(1, st.coreLevel);
        int purchases = 0;
        int events = 0;

        while (!(level >= cap && currency + 1.0e-9d >= target)) {
            events++;
            if (events > DEFAULT_MAX_EVENTS) return Double.POSITIVE_INFINITY;
            if (purchases > DEFAULT_MAX_LEVEL_PURCHASES) return Double.POSITIVE_INFINITY;

            long incomePerSec = ProgressionMath.incomePerSecond(level, st, cfg);
            if (incomePerSec <= 0L) return Double.POSITIVE_INFINITY;

            if (level >= cap) {
                double toTarget = Math.max(0.0d, target - currency) / incomePerSec;
                if (!Double.isFinite(toTarget)) return Double.POSITIVE_INFINITY;
                time += toTarget;
                currency = target;
                continue;
            }

            long nextLevelCost = ProgressionMath.nextLevelCostFromCurrentLevel(level, st, cfg);
            while (level < cap && currency + 1.0e-9d >= nextLevelCost) {
                currency -= nextLevelCost;
                level++;
                purchases++;
                if (purchases > DEFAULT_MAX_LEVEL_PURCHASES) return Double.POSITIVE_INFINITY;
                if (level >= cap) break;
                nextLevelCost = ProgressionMath.nextLevelCostFromCurrentLevel(level, st, cfg);
            }

            if (level >= cap) {
                continue;
            }

            double toLevel = Math.max(0.0d, nextLevelCost - currency) / incomePerSec;
            double toTarget = Math.max(0.0d, target - currency) / incomePerSec;
            if (!Double.isFinite(toLevel) || !Double.isFinite(toTarget)) return Double.POSITIVE_INFINITY;

            if (toLevel <= 1.0e-12d) {
                currency = Math.max(currency, nextLevelCost);
                continue;
            }

            if (toTarget <= 1.0e-12d) {
                currency = target;
                continue;
            }

            if (toTarget <= toLevel) {
                time += toTarget;
                currency = target;
                continue;
            }

            time += toLevel;
            currency = nextLevelCost;
        }

        return time;
    }

    public static double simulateSecondsToCurrency(PlayerState st, long targetCurrency, BalanceConfig cfg) {
        if (st == null) return Double.POSITIVE_INFINITY;
        long target = Math.max(1L, targetCurrency);
        if (st.balance >= target) return 0.0d;

        double time = 0.0d;
        double currency = Math.max(0L, st.balance);
        int level = Math.max(1, st.coreLevel);
        int purchases = 0;
        int events = 0;

        while (currency + 1.0e-9d < target) {
            events++;
            if (events > DEFAULT_MAX_EVENTS) {
                return Double.POSITIVE_INFINITY;
            }
            if (purchases > DEFAULT_MAX_LEVEL_PURCHASES) {
                return Double.POSITIVE_INFINITY;
            }

            long nextLevelCost = ProgressionMath.nextLevelCostFromCurrentLevel(level, st, cfg);

            while (currency + 1.0e-9d >= nextLevelCost) {
                currency -= nextLevelCost;
                level++;
                purchases++;
                if (purchases > DEFAULT_MAX_LEVEL_PURCHASES) {
                    return Double.POSITIVE_INFINITY;
                }
                nextLevelCost = ProgressionMath.nextLevelCostFromCurrentLevel(level, st, cfg);
            }

            long incomePerSec = ProgressionMath.incomePerSecond(level, st, cfg);
            if (incomePerSec <= 0L) return Double.POSITIVE_INFINITY;

            double toLevel = Math.max(0.0d, nextLevelCost - currency) / incomePerSec;
            double toTarget = Math.max(0.0d, target - currency) / incomePerSec;
            if (!Double.isFinite(toLevel) || !Double.isFinite(toTarget)) return Double.POSITIVE_INFINITY;

            if (toTarget <= 1.0e-12d) {
                currency = target;
                continue;
            }
            if (toLevel <= 1.0e-12d) {
                currency = Math.max(currency, nextLevelCost);
                continue;
            }

            if (toTarget <= toLevel) {
                currency = target;
                time += toTarget;
                continue;
            }

            currency = nextLevelCost;
            time += toLevel;
        }

        return time;
    }

    private static int coreLevelCap(int prestigeCount) {
        int dynamicCap = CORE_LEVEL_CAP_BASE + (Math.max(0, prestigeCount) * CORE_LEVEL_CAP_PER_PRESTIGE);
        return Math.min(CORE_LEVEL_CAP_HARD_MAX, dynamicCap);
    }

    static long prestigeGateTargetCurrency(PlayerState st, BalanceConfig cfg) {
        if (st == null) return 1L;
        int cap = coreLevelCap(st.prestigeLevel);
        return ProgressionMath.nextLevelCostFromCurrentLevel(cap, st, cfg);
    }

    public record PrestigeEstimate(int prestigeIndex, long prestigeCost, double secondsToAfford) {
        public double hoursToAfford() {
            return secondsToAfford / 3600.0d;
        }
    }

    public record SimulationReport(List<PrestigeEstimate> entries) {
        public String toDebugString() {
            StringBuilder sb = new StringBuilder();
            for (PrestigeEstimate e : entries) {
                sb.append("P").append(e.prestigeIndex())
                        .append(": cost=").append(e.prestigeCost())
                        .append(", time=")
                        .append(String.format("%.2fh", e.hoursToAfford()))
                        .append(System.lineSeparator());
            }
            return sb.toString();
        }
    }
}
