package org.tekkabyte.artifactedCore.core;

import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.function.IntUnaryOperator;

public final class PrestigeService {
    private static volatile BalanceConfig balanceConfig = BalanceConfig.defaults();
    private static final int CORE_LEVEL_CAP_BASE = 50;
    private static final int CORE_LEVEL_CAP_PER_PRESTIGE = 10;
    private static final int CORE_LEVEL_CAP_HARD_MAX = 500;

    public static final int BASE_RELIC_LOADOUT_SLOTS = 4;
    public static final int MAX_EXTRA_RELIC_LOADOUT_SLOTS = 3;
    public static final int MAX_STARTING_BOOST_UPGRADES = 5;
    public static final int MAX_ORB_FINDER_UPGRADES = 5;
    public static final int MAX_DEATH_LOSS_GUARD_UPGRADES = 5;
    public static final int MAX_FLAG_LOSS_GUARD_UPGRADES = 5;
    public static final int MAX_NO_FALL_DAMAGE_UPGRADES = 1;
    public static final int MAX_HEAL_POOL_UPGRADES = 1;
    public static final int STARTING_BOOST_LEVELS_PER_UPGRADE = 10;
    private static final int RELIC_SLOT_UPGRADE_COUNT = 3;
    private static final int RELIC_SLOT_MASK_ALL = (1 << RELIC_SLOT_UPGRADE_COUNT) - 1;
    private static final double[] ORB_FINDER_EXPECTED_ORBS_PER_HOUR_BY_LEVEL = {
            0.0d,
            1.0d,
            2.0d,
            3.0d,
            5.0d,
            8.0d
    };
    private static final double[] DEATH_LOSS_REDUCTION_BY_LEVEL = {
            0.0d,
            0.05d,
            0.10d,
            0.15d,
            0.20d,
            0.25d
    };
    private static final double[] FLAG_LOSS_REDUCTION_BY_LEVEL = {
            0.0d,
            0.05d,
            0.10d,
            0.15d,
            0.20d,
            0.25d
    };

    public static final double BASE_INCOME_BONUS_PER_PRESTIGE = 0.25d;
    public static final double INCOME_BONUS_PER_PRESTIGE_UPGRADE_STEP = 0.025d;
    public static final double WARMUP_REDUCTION_SECONDS_PER_LEVEL = 0.0d;
    public static final int MAX_WARMUP_REDUCTION_UPGRADES = 1;
    public static final int MAX_INCOME_BONUS_PER_PRESTIGE_UPGRADES = 10;

    private PrestigeService() {
    }

    public static BalanceConfig balanceConfig() {
        return balanceConfig;
    }

    public static void setBalanceConfig(BalanceConfig cfg) {
        if (cfg == null) return;
        balanceConfig = cfg;
    }

    public static SkillTreeEffects skillEffects(PlayerState st) {
        return SkillTreeService.effects(st, balanceConfig);
    }

    public static double incomeBonusPerPrestige(PlayerState st) {
        BalanceConfig cfg = balanceConfig;
        double bonus = Math.max(0.0d, cfg.baseIncomeBonusPerPrestige);
        if (cfg.manualPrestigeIncomeBonusPerPrestigeTable != null) {
            int prestige = Math.max(0, st == null ? 0 : st.prestigeLevel);
            if (prestige < cfg.manualPrestigeIncomeBonusPerPrestigeTable.length) {
                bonus = Math.max(0.0d, cfg.manualPrestigeIncomeBonusPerPrestigeTable[prestige]);
            }
        }
        bonus += SkillTreeService.prestigeIncomeBonusPerPrestigeFromShopLevels(st, cfg);
        bonus += Math.max(0, st == null ? 0 : st.prestigeIncomePerPrestigeUpgradeLevel) * INCOME_BONUS_PER_PRESTIGE_UPGRADE_STEP;
        return bonus;
    }

    public static double incomeMultiplier(PlayerState st) {
        int prestige = Math.max(0, st == null ? 0 : st.prestigeLevel);
        return Math.max(1.0d, Math.pow(Math.max(1.0d, 1.0d + incomeBonusPerPrestige(st)), prestige));
    }

    public static long applyGlobalCostDiscount(long rawCost, PlayerState st) {
        return Math.max(1L, rawCost);
    }

    public static double globalCostMultiplier(PlayerState st) {
        return 1.0d;
    }

    public static double applyWarmupReduction(double baseSeconds, PlayerState st) {
        double safeBase = Math.max(0.0d, baseSeconds);
        if (st == null) return safeBase;
        int level = Math.min(MAX_WARMUP_REDUCTION_UPGRADES, Math.max(0, st.prestigeWarmupReductionUpgradeLevel));
        return level >= 1 ? 0.0d : safeBase;
    }

    public static int startingBoostUpgradeLevel(PlayerState st) {
        return Math.min(MAX_STARTING_BOOST_UPGRADES, Math.max(0, st == null ? 0 : st.prestigeGlobalCostReductionUpgradeLevel));
    }

    public static int startingCoreLevel(PlayerState st) {
        return 1 + (startingBoostUpgradeLevel(st) * STARTING_BOOST_LEVELS_PER_UPGRADE);
    }

    public static int unlockedRelicLoadoutSlots(PlayerState st) {
        return BASE_RELIC_LOADOUT_SLOTS + relicSlotUpgradeCount(st);
    }

    public static int relicSlotUpgradeLevel(PlayerState st) {
        return relicSlotUpgradeCount(st);
    }

    public static int relicSlotUpgradeCount(PlayerState st) {
        return Integer.bitCount(relicSlotUpgradeMask(st));
    }

    public static boolean hasRelicSlotUpgrade(PlayerState st, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= RELIC_SLOT_UPGRADE_COUNT) return false;
        return (relicSlotUpgradeMask(st) & (1 << slotIndex)) != 0;
    }

    public static boolean unlockRelicSlotUpgrade(PlayerState st, int slotIndex) {
        if (st == null || slotIndex < 0 || slotIndex >= RELIC_SLOT_UPGRADE_COUNT) return false;
        int bit = 1 << slotIndex;
        int mask = relicSlotUpgradeMask(st);
        if ((mask & bit) != 0) return false;
        st.prestigeRelicSlotUpgradeLevel = mask | bit;
        return true;
    }

    public static boolean upgradeRelicSlot(PlayerState st) {
        if (st == null) return false;
        int current = relicSlotUpgradeCount(st);
        if (current >= MAX_EXTRA_RELIC_LOADOUT_SLOTS) return false;
        st.prestigeRelicSlotUpgradeLevel = current + 1;
        return true;
    }

    public static long prestigeCost(PlayerState st) {
        BalanceConfig cfg = balanceConfig;
        if (st == null) {
            PlayerState tmp = new PlayerState(new java.util.UUID(0L, 0L));
            return prestigeCostFromPostCapLevel(tmp, cfg);
        }
        return prestigeCostFromPostCapLevel(st, cfg);
    }

    public static boolean canPrestige(PlayerState st) {
        if (st == null) return false;
        return st.balance >= prestigeCost(st);
    }

    public static void applyPrestige(PlayerState st) {
        ProgressionMath.applyPrestige(st, balanceConfig);
    }

    public static long nextLevelCost(int currentLevel, PlayerState st) {
        return ProgressionMath.nextLevelCostFromCurrentLevel(currentLevel, st, balanceConfig);
    }

    public static long incomePerSecond(int level, PlayerState st) {
        return ProgressionMath.incomePerSecond(level, st, balanceConfig);
    }

    private static long prestigeCostFromPostCapLevel(PlayerState st, BalanceConfig cfg) {
        int cap = coreLevelCap(st);
        long raw = ProgressionMath.nextLevelCostFromCurrentLevel(cap, st, cfg);
        SkillTreeEffects fx = SkillTreeService.effects(st, cfg);
        double discounted = raw * Math.max(0.01d, 1.0d - fx.reducePrestigeCostPercent);
        if (!Double.isFinite(discounted) || discounted <= 1.0d) return 1L;
        if (discounted >= Long.MAX_VALUE) return Long.MAX_VALUE;
        return (long) Math.floor(discounted);
    }

    private static int coreLevelCap(PlayerState st) {
        int prestigeLevel = st == null ? 0 : Math.max(0, st.prestigeLevel);
        int dynamicCap = CORE_LEVEL_CAP_BASE + (prestigeLevel * CORE_LEVEL_CAP_PER_PRESTIGE);
        return Math.min(CORE_LEVEL_CAP_HARD_MAX, dynamicCap);
    }

    public static int prestigeShopCostIncomeBonusUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostStartingBoostUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostWarmupReductionUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostOrbFinderUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostDeathLossGuardUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostFlagLossGuardUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostNoFallDamageUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostHealPoolUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopCostRelicSlotUpgrade(int currentLevel) {
        return 1;
    }

    public static int prestigeShopRefundPoints(PlayerState st) {
        if (st == null) return 0;

        int refund = 0;
        refund += cumulativeUpgradeCost(st.prestigeIncomePerPrestigeUpgradeLevel, PrestigeService::prestigeShopCostIncomeBonusUpgrade);
        refund += cumulativeUpgradeCost(startingBoostUpgradeLevel(st), PrestigeService::prestigeShopCostStartingBoostUpgrade);
        refund += cumulativeUpgradeCost(st.prestigeWarmupReductionUpgradeLevel, PrestigeService::prestigeShopCostWarmupReductionUpgrade);
        refund += cumulativeUpgradeCost(relicSlotUpgradeLevel(st), PrestigeService::prestigeShopCostRelicSlotUpgrade);
        refund += cumulativeUpgradeCost(orbFinderUpgradeLevel(st), PrestigeService::prestigeShopCostOrbFinderUpgrade);
        refund += cumulativeUpgradeCost(deathLossGuardUpgradeLevel(st), PrestigeService::prestigeShopCostDeathLossGuardUpgrade);
        refund += cumulativeUpgradeCost(flagLossGuardUpgradeLevel(st), PrestigeService::prestigeShopCostFlagLossGuardUpgrade);
        refund += cumulativeUpgradeCost(noFallDamageUpgradeLevel(st), PrestigeService::prestigeShopCostNoFallDamageUpgrade);
        refund += cumulativeUpgradeCost(healPoolUpgradeLevel(st), PrestigeService::prestigeShopCostHealPoolUpgrade);
        return Math.max(0, refund);
    }

    public static int resetPrestigeShop(PlayerState st) {
        if (st == null) return 0;

        int refund = prestigeShopRefundPoints(st);
        st.prestigePoints = Math.max(0, st.prestigePoints) + refund;
        st.prestigeIncomePerPrestigeUpgradeLevel = 0;
        st.prestigeGlobalCostReductionUpgradeLevel = 0;
        st.prestigeWarmupReductionUpgradeLevel = 0;
        st.prestigeRelicSlotUpgradeLevel = 0;
        st.prestigeOrbFinderUpgradeLevel = 0;
        st.prestigeDeathLossGuardUpgradeLevel = 0;
        st.prestigeFlagLossGuardUpgradeLevel = 0;
        st.prestigeNoFallDamageUpgradeLevel = 0;
        st.prestigeHealPoolUpgradeLevel = 0;
        return refund;
    }

    public static int orbFinderUpgradeLevel(PlayerState st) {
        return Math.min(MAX_ORB_FINDER_UPGRADES, Math.max(0, st == null ? 0 : st.prestigeOrbFinderUpgradeLevel));
    }

    public static double orbFinderChancePerIncomeTick(PlayerState st) {
        return orbFinderExpectedOrbsPerHour(st) / 3600.0d;
    }

    public static double orbFinderChancePercentPerIncomeTick(PlayerState st) {
        return orbFinderChancePerIncomeTick(st) * 100.0d;
    }

    public static double orbFinderExpectedOrbsPerHour(PlayerState st) {
        int level = orbFinderUpgradeLevel(st);
        return ORB_FINDER_EXPECTED_ORBS_PER_HOUR_BY_LEVEL[Math.min(level, ORB_FINDER_EXPECTED_ORBS_PER_HOUR_BY_LEVEL.length - 1)];
    }

    public static double orbFinderOrbsPerHour(PlayerState st) {
        return orbFinderExpectedOrbsPerHour(st);
    }

    public static double orbFinderOrbsPerIncomeTick(PlayerState st) {
        return orbFinderChancePerIncomeTick(st);
    }

    public static int deathLossGuardUpgradeLevel(PlayerState st) {
        return Math.min(MAX_DEATH_LOSS_GUARD_UPGRADES, Math.max(0, st == null ? 0 : st.prestigeDeathLossGuardUpgradeLevel));
    }

    public static int flagLossGuardUpgradeLevel(PlayerState st) {
        return Math.min(MAX_FLAG_LOSS_GUARD_UPGRADES, Math.max(0, st == null ? 0 : st.prestigeFlagLossGuardUpgradeLevel));
    }

    public static int noFallDamageUpgradeLevel(PlayerState st) {
        return Math.min(MAX_NO_FALL_DAMAGE_UPGRADES, Math.max(0, st == null ? 0 : st.prestigeNoFallDamageUpgradeLevel));
    }

    public static boolean hasNoFallDamage(PlayerState st) {
        return noFallDamageUpgradeLevel(st) >= 1;
    }

    public static int healPoolUpgradeLevel(PlayerState st) {
        return Math.min(MAX_HEAL_POOL_UPGRADES, Math.max(0, st == null ? 0 : st.prestigeHealPoolUpgradeLevel));
    }

    public static boolean hasHealPool(PlayerState st) {
        return healPoolUpgradeLevel(st) >= 1;
    }

    public static double deathLossReductionPercent(PlayerState st) {
        int level = deathLossGuardUpgradeLevel(st);
        return DEATH_LOSS_REDUCTION_BY_LEVEL[Math.min(level, DEATH_LOSS_REDUCTION_BY_LEVEL.length - 1)];
    }

    public static double flagLossReductionPercent(PlayerState st) {
        int level = flagLossGuardUpgradeLevel(st);
        return FLAG_LOSS_REDUCTION_BY_LEVEL[Math.min(level, FLAG_LOSS_REDUCTION_BY_LEVEL.length - 1)];
    }

    public static long reducedDeathLoss(long baseLoss, PlayerState st) {
        return reducedLoss(baseLoss, deathLossReductionPercent(st));
    }

    public static long reducedFlagLoss(long baseLoss, PlayerState st) {
        return reducedLoss(baseLoss, flagLossReductionPercent(st));
    }

    private static long reducedLoss(long baseLoss, double reductionPercent) {
        long safeBase = Math.max(0L, baseLoss);
        if (safeBase <= 0L) return 0L;
        double factor = Math.max(0.0d, 1.0d - Math.max(0.0d, reductionPercent));
        long reduced = (long) Math.floor(safeBase * factor);
        return Math.max(0L, Math.min(safeBase, reduced));
    }

    private static int cumulativeUpgradeCost(int levels, IntUnaryOperator costFunction) {
        int safeLevels = Math.max(0, levels);
        int total = 0;
        for (int level = 0; level < safeLevels; level++) {
            total += Math.max(0, costFunction.applyAsInt(level));
        }
        return total;
    }

    private static int relicSlotUpgradeMask(PlayerState st) {
        int raw = Math.max(0, st == null ? 0 : st.prestigeRelicSlotUpgradeLevel);
        if (raw <= MAX_EXTRA_RELIC_LOADOUT_SLOTS) return raw <= 0 ? 0 : (1 << raw) - 1;
        return raw & RELIC_SLOT_MASK_ALL;
    }
}
