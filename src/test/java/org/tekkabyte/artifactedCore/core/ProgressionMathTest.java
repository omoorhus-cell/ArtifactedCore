package org.tekkabyte.artifactedCore.core;

import org.junit.jupiter.api.Test;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ProgressionMathTest {
    private static BalanceConfig formulaOnlyConfig() {
        return BalanceConfig.builder()
                .manualLevelCostTable(null)
                .manualLevelIncomePerSecondTable(null)
                .manualPrestigeCostTable(null)
                .manualPrestigeIncomeBonusPerPrestigeTable(null)
                .build();
    }

    private static PlayerState newState() {
        return new PlayerState(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    }

    @Test
    void levelCostIsMonotonicIncreasing() {
        BalanceConfig cfg = formulaOnlyConfig();
        PlayerState st = newState();

        long prev = 0L;
        for (int levelPurchase = 1; levelPurchase <= 500; levelPurchase++) {
            long cost = ProgressionMath.levelCostForPurchase(levelPurchase, st, cfg);
            assertTrue(cost >= prev, "Cost decreased at purchase " + levelPurchase);
            prev = cost;
        }
    }

    @Test
    void incomeFormulaMatchesConfiguredBaselineAndGrowth() {
        BalanceConfig cfg = formulaOnlyConfig();
        PlayerState st = newState();

        long level1 = ProgressionMath.incomePerSecond(1, st, cfg);
        long level2 = ProgressionMath.incomePerSecond(2, st, cfg);

        assertEquals(10L, level1);
        assertEquals((long) Math.floor(10.0d * cfg.incomeMultiplierPerLevel), level2);
    }

    @Test
    void prestigeCostUsesTableThenExtrapolates() {
        BalanceConfig cfg = BalanceConfig.defaults();
        PlayerState st = newState();

        long p0 = ProgressionMath.prestigeCost(0, st, cfg);
        int last = cfg.prestigeCostMultiplierTable.length - 1;
        long plast = ProgressionMath.prestigeCost(last, st, cfg);
        long pnext = ProgressionMath.prestigeCost(last + 1, st, cfg);

        assertEquals(cfg.prestigeCostBase, p0);
        assertEquals(
                (long) Math.floor(cfg.prestigeCostBase * cfg.prestigeCostMultiplierTable[last]),
                plast
        );
        assertEquals(
                (long) Math.floor(cfg.prestigeCostBase * cfg.prestigeCostMultiplierTable[last] * cfg.prestigeCostPostTableGrowth),
                pnext
        );
    }

    @Test
    void prestigeServiceCostUsesFirstPostCapLevelCost() {
        BalanceConfig cfg = BalanceConfig.defaults();
        PrestigeService.setBalanceConfig(cfg);

        PlayerState p0 = newState();
        p0.prestigeLevel = 0;
        long expectedP1Cost = ProgressionMath.nextLevelCostFromCurrentLevel(50, p0, cfg);
        assertEquals(expectedP1Cost, PrestigeService.prestigeCost(p0));

        PlayerState p1 = newState();
        p1.prestigeLevel = 1;
        long expectedP2Cost = ProgressionMath.nextLevelCostFromCurrentLevel(60, p1, cfg);
        assertEquals(expectedP2Cost, PrestigeService.prestigeCost(p1));
    }

    @Test
    void skillEffectsSaturateAndRespectCaps() {
        BalanceConfig cfg = BalanceConfig.defaults();
        PlayerState st = newState();
        st.skillEarlyStartingIncomePoints = 1_000;
        st.skillScalingReduceCostExponentPoints = 1_000;
        st.skillPrestigeReduceCostPoints = 1_000;

        SkillTreeEffects fx = SkillTreeService.effects(st, cfg);

        assertTrue(fx.startingIncomeBonusPercent <= cfg.earlyStartingIncomeBonusMax + 1.0e-9d);
        assertTrue(Math.abs(fx.reduceCostExponentDelta) <= cfg.reduceCostExponentDeltaMaxMagnitude + 1.0e-9d);
        assertTrue(fx.reducePrestigeCostPercent <= cfg.reducePrestigeCostPercentMax + 1.0e-9d);
    }

    @Test
    void simulationIsDeterministic() {
        BalanceConfig cfg = BalanceConfig.defaults();
        ProgressionSimulation.SimulationReport a = ProgressionSimulation.estimatePrestigeTimes(cfg, 8);
        ProgressionSimulation.SimulationReport b = ProgressionSimulation.estimatePrestigeTimes(cfg, 8);

        assertEquals(a.entries().size(), b.entries().size());
        for (int i = 0; i < a.entries().size(); i++) {
            var ea = a.entries().get(i);
            var eb = b.entries().get(i);
            assertEquals(ea.prestigeIndex(), eb.prestigeIndex());
            assertEquals(ea.prestigeCost(), eb.prestigeCost());
            assertEquals(ea.secondsToAfford(), eb.secondsToAfford(), 0.0d);
        }
    }

    @Test
    void manualLevelCostAndIncomeOverridesTakeEffect() {
        BalanceConfig cfg = BalanceConfig.builder()
                .manualLevelCostTable(new long[]{123L, 456L, 789L})
                .manualLevelIncomePerSecondTable(new long[]{11L, 22L, 33L})
                .build();
        PlayerState st = newState();

        assertEquals(123L, ProgressionMath.levelCostForPurchase(1, st, cfg));
        assertEquals(456L, ProgressionMath.levelCostForPurchase(2, st, cfg));
        assertEquals(11L, ProgressionMath.incomePerSecond(1, st, cfg));
        assertEquals(22L, ProgressionMath.incomePerSecond(2, st, cfg));
    }

    @Test
    void manualPrestigeCostAndIncomeBonusOverridesTakeEffect() {
        BalanceConfig cfg = BalanceConfig.builder()
                .manualPrestigeCostTable(new long[]{1_000L, 2_000L, 3_000L})
                .manualPrestigeIncomeBonusPerPrestigeTable(new double[]{0.20d, 0.35d, 0.50d})
                .build();
        PlayerState st = newState();

        assertEquals(1_000L, ProgressionMath.prestigeCost(0, st, cfg));
        assertEquals(3_000L, ProgressionMath.prestigeCost(2, st, cfg));

        st.prestigeLevel = 1;
        long income = ProgressionMath.incomePerSecond(1, st, cfg);
        assertEquals((long) Math.floor(10.0d * Math.pow(1.35d, 1)), income);
    }

    @Test
    void incomePerPrestigeUpgradeAppliesRetroactivelyToExistingPrestiges() {
        BalanceConfig cfg = BalanceConfig.builder()
                .manualLevelIncomePerSecondTable(new long[]{10L})
                .manualPrestigeIncomeBonusPerPrestigeTable(new double[]{0.20d, 0.20d, 0.20d, 0.20d})
                .build();
        PlayerState st = newState();
        st.prestigeLevel = 3;

        long before = ProgressionMath.incomePerSecond(1, st, cfg);

        st.prestigeIncomePerPrestigeUpgradeLevel = 1; // +5% per prestige
        long after = ProgressionMath.incomePerSecond(1, st, cfg);

        assertEquals((long) Math.floor(10.0d * Math.pow(1.20d, 3)), before);
        assertEquals((long) Math.floor(10.0d * Math.pow(1.225d, 3)), after);
        assertTrue(after > before, "Income-per-prestige upgrade should affect all existing prestiges retroactively");
    }

    @Test
    void prestigeResetsLevelSoComputedIncomeDropsImmediately() {
        BalanceConfig cfg = formulaOnlyConfig();
        PlayerState st = newState();
        st.coreLevel = 50;

        long before = ProgressionMath.incomePerSecond(st.coreLevel, st, cfg);

        ProgressionMath.applyPrestige(st, cfg);

        long after = ProgressionMath.incomePerSecond(st.coreLevel, st, cfg);

        assertEquals(1, st.coreLevel);
        assertEquals(1, st.prestigeLevel);
        assertTrue(after < before, "Prestiging should lower the current run income after the core level reset");
    }

    @Test
    void prestigeStartingBoostRaisesResetLevel() {
        BalanceConfig cfg = formulaOnlyConfig();
        PlayerState st = newState();
        st.prestigeGlobalCostReductionUpgradeLevel = 2;

        ProgressionMath.applyPrestige(st, cfg);

        assertEquals(1, st.prestigeLevel);
        assertEquals(21, st.coreLevel);
    }

    @Test
    void relicSlotUnlocksSupportLegacyCountsAndDistinctNodes() {
        PlayerState legacy = newState();
        legacy.prestigeRelicSlotUpgradeLevel = 2;
        assertEquals(PrestigeService.BASE_RELIC_LOADOUT_SLOTS + 2, PrestigeService.unlockedRelicLoadoutSlots(legacy));
        assertTrue(PrestigeService.hasRelicSlotUpgrade(legacy, 0));
        assertTrue(PrestigeService.hasRelicSlotUpgrade(legacy, 1));
        assertFalse(PrestigeService.hasRelicSlotUpgrade(legacy, 2));

        PlayerState split = newState();
        assertTrue(PrestigeService.unlockRelicSlotUpgrade(split, 0));
        assertTrue(PrestigeService.unlockRelicSlotUpgrade(split, 2));
        assertFalse(PrestigeService.unlockRelicSlotUpgrade(split, 2));
        assertEquals(PrestigeService.BASE_RELIC_LOADOUT_SLOTS + 2, PrestigeService.unlockedRelicLoadoutSlots(split));
    }
}
