package org.tekkabyte.artifactedCore.core;

public final class SkillTreeEffects {
    public final double startingIncomeBonusPercent;
    public final double firstNLevelsCostReductionPercent;
    public final double earlyIncomeBoostPercent;
    public final double reduceCostExponentDelta;
    public final double increaseIncomeMultiplierPerLevelDelta;
    public final double reducePrestigeCostPercent;
    public final double bonusIncomeAfterPrestigePercent;

    public SkillTreeEffects(double startingIncomeBonusPercent,
                            double firstNLevelsCostReductionPercent,
                            double earlyIncomeBoostPercent,
                            double reduceCostExponentDelta,
                            double increaseIncomeMultiplierPerLevelDelta,
                            double reducePrestigeCostPercent,
                            double bonusIncomeAfterPrestigePercent) {
        this.startingIncomeBonusPercent = Math.max(0.0d, startingIncomeBonusPercent);
        this.firstNLevelsCostReductionPercent = Math.max(0.0d, firstNLevelsCostReductionPercent);
        this.earlyIncomeBoostPercent = Math.max(0.0d, earlyIncomeBoostPercent);
        this.reduceCostExponentDelta = reduceCostExponentDelta;
        this.increaseIncomeMultiplierPerLevelDelta = Math.max(0.0d, increaseIncomeMultiplierPerLevelDelta);
        this.reducePrestigeCostPercent = Math.max(0.0d, reducePrestigeCostPercent);
        this.bonusIncomeAfterPrestigePercent = Math.max(0.0d, bonusIncomeAfterPrestigePercent);
    }
}
