package org.tekkabyte.artifactedCore.core;

import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.EnumMap;
import java.util.Map;

public final class SkillTreeService {
    private SkillTreeService() {
    }

    public static int skillPoints(PlayerState st) {
        return st == null ? 0 : Math.max(0, st.skillPoints);
    }

    public static int points(PlayerState st, SkillNodeId node) {
        if (st == null || node == null) return 0;
        return switch (node) {
            case EARLY_STARTING_INCOME_BONUS -> Math.max(0, st.skillEarlyStartingIncomePoints);
            case EARLY_FIRST_N_LEVELS_COST_REDUCTION -> Math.max(0, st.skillEarlyFirstNLevelsCostReductionPoints);
            case EARLY_INCOME_BOOST_FIRST_N_LEVELS -> Math.max(0, st.skillEarlyIncomeBoostPoints);
            case SCALING_REDUCE_COST_EXPONENT -> Math.max(0, st.skillScalingReduceCostExponentPoints);
            case SCALING_INCREASE_INCOME_MULTIPLIER_PER_LEVEL -> Math.max(0, st.skillScalingIncomeMultiplierPoints);
            case PRESTIGE_REDUCE_PRESTIGE_COST -> Math.max(0, st.skillPrestigeReduceCostPoints);
            case PRESTIGE_BONUS_INCOME_AFTER_PRESTIGE -> Math.max(0, st.skillPrestigeBonusIncomeAfterPrestigePoints);
        };
    }

    public static void setPoints(PlayerState st, SkillNodeId node, int value) {
        if (st == null || node == null) return;
        int safe = Math.max(0, value);
        switch (node) {
            case EARLY_STARTING_INCOME_BONUS -> st.skillEarlyStartingIncomePoints = safe;
            case EARLY_FIRST_N_LEVELS_COST_REDUCTION -> st.skillEarlyFirstNLevelsCostReductionPoints = safe;
            case EARLY_INCOME_BOOST_FIRST_N_LEVELS -> st.skillEarlyIncomeBoostPoints = safe;
            case SCALING_REDUCE_COST_EXPONENT -> st.skillScalingReduceCostExponentPoints = safe;
            case SCALING_INCREASE_INCOME_MULTIPLIER_PER_LEVEL -> st.skillScalingIncomeMultiplierPoints = safe;
            case PRESTIGE_REDUCE_PRESTIGE_COST -> st.skillPrestigeReduceCostPoints = safe;
            case PRESTIGE_BONUS_INCOME_AFTER_PRESTIGE -> st.skillPrestigeBonusIncomeAfterPrestigePoints = safe;
        }
    }

    public static SkillTreeEffects effects(PlayerState st, BalanceConfig cfg) {
        return new SkillTreeEffects(
                saturating(points(st, SkillNodeId.EARLY_STARTING_INCOME_BONUS), cfg.earlyStartingIncomeBonusMax, cfg.earlyStartingIncomeBonusHalfSaturation),
                saturating(points(st, SkillNodeId.EARLY_FIRST_N_LEVELS_COST_REDUCTION), cfg.firstNLevelsCostReductionMax, cfg.firstNLevelsCostReductionHalfSaturation),
                saturating(points(st, SkillNodeId.EARLY_INCOME_BOOST_FIRST_N_LEVELS), cfg.earlyIncomeBoostMax, cfg.earlyIncomeBoostHalfSaturation),
                -saturating(points(st, SkillNodeId.SCALING_REDUCE_COST_EXPONENT), cfg.reduceCostExponentDeltaMaxMagnitude, cfg.reduceCostExponentDeltaHalfSaturation),
                saturating(points(st, SkillNodeId.SCALING_INCREASE_INCOME_MULTIPLIER_PER_LEVEL), cfg.increaseIncomeMultiplierPerLevelDeltaMax, cfg.increaseIncomeMultiplierPerLevelDeltaHalfSaturation),
                saturating(points(st, SkillNodeId.PRESTIGE_REDUCE_PRESTIGE_COST), cfg.reducePrestigeCostPercentMax, cfg.reducePrestigeCostPercentHalfSaturation),
                saturating(points(st, SkillNodeId.PRESTIGE_BONUS_INCOME_AFTER_PRESTIGE), cfg.bonusIncomeAfterPrestigePercentMax, cfg.bonusIncomeAfterPrestigePercentHalfSaturation)
        );
    }

    public static double prestigeIncomeBonusPerPrestigeFromShopLevels(PlayerState st, BalanceConfig cfg) {
        int levels = points(st, SkillNodeId.PRESTIGE_BONUS_INCOME_AFTER_PRESTIGE);
        return Math.max(0.0d, levels) * Math.max(0.0d, cfg.prestigeIncomeBonusPerShopLevel);
    }

    public static double saturating(int points, double maxEffect, double halfSaturation) {
        int safePoints = Math.max(0, points);
        double hs = Math.max(1.0e-9d, halfSaturation);
        return maxEffect * safePoints / (safePoints + hs);
    }

    public static int nextNodeCost(PlayerState st, SkillNodeId node) {
        int current = points(st, node);
        return switch (node) {
            case EARLY_STARTING_INCOME_BONUS, EARLY_FIRST_N_LEVELS_COST_REDUCTION, EARLY_INCOME_BOOST_FIRST_N_LEVELS -> 1 + current;
            case SCALING_REDUCE_COST_EXPONENT, SCALING_INCREASE_INCOME_MULTIPLIER_PER_LEVEL -> 2 + current;
            case PRESTIGE_REDUCE_PRESTIGE_COST, PRESTIGE_BONUS_INCOME_AFTER_PRESTIGE -> 2 + current;
        };
    }

    public static boolean meetsPrerequisites(PlayerState st, SkillNodeId node) {
        if (st == null || node == null) return false;
        return switch (node) {
            case EARLY_STARTING_INCOME_BONUS -> true;
            case EARLY_FIRST_N_LEVELS_COST_REDUCTION -> points(st, SkillNodeId.EARLY_STARTING_INCOME_BONUS) >= 1;
            case EARLY_INCOME_BOOST_FIRST_N_LEVELS -> points(st, SkillNodeId.EARLY_STARTING_INCOME_BONUS) >= 1;
            case SCALING_REDUCE_COST_EXPONENT, SCALING_INCREASE_INCOME_MULTIPLIER_PER_LEVEL -> st.prestigeLevel >= 1;
            case PRESTIGE_REDUCE_PRESTIGE_COST, PRESTIGE_BONUS_INCOME_AFTER_PRESTIGE -> st.prestigeLevel >= 2;
        };
    }

    public static boolean canPurchase(PlayerState st, SkillNodeId node) {
        if (st == null || node == null) return false;
        if (!meetsPrerequisites(st, node)) return false;
        int cost = nextNodeCost(st, node);
        return skillPoints(st) >= cost;
    }

    public static boolean purchase(PlayerState st, SkillNodeId node) {
        if (!canPurchase(st, node)) return false;
        int cost = nextNodeCost(st, node);
        st.skillPoints = Math.max(0, st.skillPoints - cost);
        setPoints(st, node, points(st, node) + 1);
        return true;
    }

    public static Map<SkillNodeId, Integer> snapshotPoints(PlayerState st) {
        Map<SkillNodeId, Integer> out = new EnumMap<>(SkillNodeId.class);
        for (SkillNodeId node : SkillNodeId.values()) {
            out.put(node, points(st, node));
        }
        return out;
    }
}
