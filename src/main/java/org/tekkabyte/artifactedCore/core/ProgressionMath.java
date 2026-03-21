package org.tekkabyte.artifactedCore.core;

import org.tekkabyte.artifactedCore.data.PlayerState;

public final class ProgressionMath {
    private ProgressionMath() {
    }

    public static long levelCostForPurchase(int purchaseIndex, PlayerState st, BalanceConfig cfg) {
        int l = Math.max(1, purchaseIndex);
        SkillTreeEffects fx = SkillTreeService.effects(st, cfg);

        double raw = manualLevelCostOverride(l, cfg);
        if (!Double.isFinite(raw) || raw <= 0.0d) {
            double base = cfg.levelCostBase;
            double growthBase = Math.max(1.0001d, cfg.levelCostMultiplierPerLevel);
            double growthExponentScale = Math.max(0.01d, 1.0d + fx.reduceCostExponentDelta);
            raw = base * Math.pow(growthBase, (l - 1) * growthExponentScale);
        }

        if (l <= cfg.earlyLevelWindow) {
            raw *= Math.max(0.01d, 1.0d - fx.firstNLevelsCostReductionPercent);
        }

        double minRatio = Math.max(1.0001d, cfg.levelCostToIncomeFloorMultiplier);
        double minCost = Math.max(1.0d, incomePerSecond(l, st, cfg) * minRatio);
        raw = Math.max(raw, minCost);

        return clampCurrencyFloor(raw);
    }

    public static long incomePerSecond(int level, PlayerState st, BalanceConfig cfg) {
        int lv = Math.max(1, level);
        SkillTreeEffects fx = SkillTreeService.effects(st, cfg);

        double income = manualLevelIncomeOverride(lv, cfg);
        if (!Double.isFinite(income) || income <= 0.0d) {
            double baseIncome = Math.max(0.01d, cfg.baseIncomePerSecond);
            baseIncome *= (1.0d + fx.startingIncomeBonusPercent);

            double levelMultiplier = Math.max(1.0d, cfg.incomeMultiplierPerLevel + fx.increaseIncomeMultiplierPerLevelDelta);
            income = baseIncome * Math.pow(levelMultiplier, lv - 1);
        } else {
            income *= (1.0d + fx.startingIncomeBonusPercent);
        }

        if (lv <= cfg.earlyLevelWindow) {
            income *= (1.0d + fx.earlyIncomeBoostPercent);
        }

        int prestigeLevel = Math.max(0, st == null ? 0 : st.prestigeLevel);
        double perPrestigeBonus = manualPrestigeIncomeBonusPerPrestigeOverride(prestigeLevel, cfg);
        if (!Double.isFinite(perPrestigeBonus) || perPrestigeBonus < 0.0d) {
            perPrestigeBonus = Math.max(0.0d, cfg.baseIncomeBonusPerPrestige);
        }
        perPrestigeBonus += Math.max(0, st == null ? 0 : st.prestigeIncomePerPrestigeUpgradeLevel)
                * Math.max(0.0d, cfg.prestigeIncomeBonusPerShopLevel);
        perPrestigeBonus += SkillTreeService.prestigeIncomeBonusPerPrestigeFromShopLevels(st, cfg);
        double prestigeMultiplier = Math.pow(Math.max(1.0d, 1.0d + perPrestigeBonus), prestigeLevel);
        income *= Math.max(1.0d, prestigeMultiplier);

        return clampCurrencyFloor(income);
    }

    public static double prestigeMultiplier(int prestigeCount, BalanceConfig cfg) {
        int p = Math.max(0, prestigeCount);
        return Math.pow(Math.max(1.0d, cfg.prestigeMultiplierBase), p);
    }

    public static long prestigeCost(int prestigeCount, PlayerState st, BalanceConfig cfg) {
        int n = Math.max(0, prestigeCount);
        double cost = manualPrestigeCostOverride(n, cfg);
        if (!Double.isFinite(cost) || cost <= 0.0d) {
            double tableMult = prestigeCostMultiplier(n, cfg);
            cost = cfg.prestigeCostBase * tableMult;
        }
        SkillTreeEffects fx = SkillTreeService.effects(st, cfg);
        cost *= Math.max(0.01d, 1.0d - fx.reducePrestigeCostPercent);
        return clampCurrencyFloor(cost);
    }

    public static double prestigeCostMultiplier(int prestigeCount, BalanceConfig cfg) {
        int n = Math.max(0, prestigeCount);
        double[] table = cfg.prestigeCostMultiplierTable;
        if (n < table.length) {
            return Math.max(0.0001d, table[n]);
        }
        int last = table.length - 1;
        double tailGrowth = Math.max(1.0d, cfg.prestigeCostPostTableGrowth);
        return Math.max(0.0001d, table[last]) * Math.pow(tailGrowth, n - last);
    }

    public static long nextLevelCostFromCurrentLevel(int currentLevel, PlayerState st, BalanceConfig cfg) {
        return levelCostForPurchase(Math.max(1, currentLevel), st, cfg);
    }

    public static void applyPrestige(PlayerState st, BalanceConfig cfg) {
        if (st == null) return;
        st.prestigeLevel = Math.max(0, st.prestigeLevel) + 1;
        st.skillPoints = Math.max(0, st.skillPoints) + Math.max(0, cfg.skillPointsPerPrestige);
        st.coreLevel = PrestigeService.startingCoreLevel(st);
        st.balance = 0L;
    }

    public static boolean canAffordPrestige(PlayerState st, BalanceConfig cfg) {
        if (st == null) return false;
        return st.balance >= prestigeCost(st.prestigeLevel, st, cfg);
    }

    private static long clampCurrencyFloor(double value) {
        if (!Double.isFinite(value) || value <= 1.0d) return 1L;
        if (value >= Long.MAX_VALUE) return Long.MAX_VALUE;
        return (long) Math.floor(value);
    }

    private static double manualLevelCostOverride(int purchaseIndex, BalanceConfig cfg) {
        if (cfg == null || cfg.manualLevelCostTable == null) return Double.NaN;
        int idx = purchaseIndex - 1;
        if (idx < 0 || idx >= cfg.manualLevelCostTable.length) return Double.NaN;
        long value = cfg.manualLevelCostTable[idx];
        return value > 0L ? value : Double.NaN;
    }

    private static double manualLevelIncomeOverride(int level, BalanceConfig cfg) {
        if (cfg == null || cfg.manualLevelIncomePerSecondTable == null) return Double.NaN;
        int idx = level - 1;
        if (idx < 0 || idx >= cfg.manualLevelIncomePerSecondTable.length) return Double.NaN;
        long value = cfg.manualLevelIncomePerSecondTable[idx];
        return value > 0L ? value : Double.NaN;
    }

    private static double manualPrestigeCostOverride(int prestigeCount, BalanceConfig cfg) {
        if (cfg == null || cfg.manualPrestigeCostTable == null) return Double.NaN;
        int idx = Math.max(0, prestigeCount);
        if (idx >= cfg.manualPrestigeCostTable.length) return Double.NaN;
        long value = cfg.manualPrestigeCostTable[idx];
        return value > 0L ? value : Double.NaN;
    }

    private static double manualPrestigeIncomeBonusPerPrestigeOverride(int prestigeCount, BalanceConfig cfg) {
        if (cfg == null || cfg.manualPrestigeIncomeBonusPerPrestigeTable == null) return Double.NaN;
        int idx = Math.max(0, prestigeCount);
        if (idx >= cfg.manualPrestigeIncomeBonusPerPrestigeTable.length) return Double.NaN;
        double value = cfg.manualPrestigeIncomeBonusPerPrestigeTable[idx];
        return value >= 0.0d ? value : Double.NaN;
    }
}
