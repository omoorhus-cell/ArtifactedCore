package org.tekkabyte.artifactedCore.core;

import java.util.Arrays;

public final class BalanceConfig {
    public final double baseIncomePerSecond;
    public final long levelCostBase;
    public final double levelCurveOffsetB;
    public final double levelCurveExponentP;
    public final double levelCostMultiplierPerLevel;
    public final int levelCostLinearStartLevel;
    public final double levelCostLinearStepMultiplier;
    public final double levelCostToIncomeFloorMultiplier;
    public final double incomeMultiplierPerLevel;
    public final long[] manualLevelCostTable;
    public final long[] manualLevelIncomePerSecondTable;
    public final double baseIncomeBonusPerPrestige;
    public final double prestigeIncomeBonusPerShopLevel;

    public final double prestigeMultiplierBase;
    public final long prestigeCostBase;
    public final double[] prestigeCostMultiplierTable;
    public final long[] manualPrestigeCostTable;
    public final double[] manualPrestigeIncomeBonusPerPrestigeTable;
    public final double prestigeCostPostTableGrowth;
    public final int skillPointsPerPrestige;

    public final int earlyLevelWindow;

    public final double earlyStartingIncomeBonusMax;
    public final double earlyStartingIncomeBonusHalfSaturation;
    public final double firstNLevelsCostReductionMax;
    public final double firstNLevelsCostReductionHalfSaturation;
    public final double earlyIncomeBoostMax;
    public final double earlyIncomeBoostHalfSaturation;

    public final double reduceCostExponentDeltaMaxMagnitude;
    public final double reduceCostExponentDeltaHalfSaturation;
    public final double increaseIncomeMultiplierPerLevelDeltaMax;
    public final double increaseIncomeMultiplierPerLevelDeltaHalfSaturation;

    public final double reducePrestigeCostPercentMax;
    public final double reducePrestigeCostPercentHalfSaturation;
    public final double bonusIncomeAfterPrestigePercentMax;
    public final double bonusIncomeAfterPrestigePercentHalfSaturation;

    private BalanceConfig(Builder b) {
        this.baseIncomePerSecond = b.baseIncomePerSecond;
        this.levelCostBase = b.levelCostBase;
        this.levelCurveOffsetB = b.levelCurveOffsetB;
        this.levelCurveExponentP = b.levelCurveExponentP;
        this.levelCostMultiplierPerLevel = b.levelCostMultiplierPerLevel;
        this.levelCostLinearStartLevel = b.levelCostLinearStartLevel;
        this.levelCostLinearStepMultiplier = b.levelCostLinearStepMultiplier;
        this.levelCostToIncomeFloorMultiplier = b.levelCostToIncomeFloorMultiplier;
        this.incomeMultiplierPerLevel = b.incomeMultiplierPerLevel;
        this.manualLevelCostTable = b.manualLevelCostTable == null ? null : Arrays.copyOf(b.manualLevelCostTable, b.manualLevelCostTable.length);
        this.manualLevelIncomePerSecondTable = b.manualLevelIncomePerSecondTable == null ? null : Arrays.copyOf(b.manualLevelIncomePerSecondTable, b.manualLevelIncomePerSecondTable.length);
        this.baseIncomeBonusPerPrestige = b.baseIncomeBonusPerPrestige;
        this.prestigeIncomeBonusPerShopLevel = b.prestigeIncomeBonusPerShopLevel;
        this.prestigeMultiplierBase = b.prestigeMultiplierBase;
        this.prestigeCostBase = b.prestigeCostBase;
        this.prestigeCostMultiplierTable = Arrays.copyOf(b.prestigeCostMultiplierTable, b.prestigeCostMultiplierTable.length);
        this.manualPrestigeCostTable = b.manualPrestigeCostTable == null ? null : Arrays.copyOf(b.manualPrestigeCostTable, b.manualPrestigeCostTable.length);
        this.manualPrestigeIncomeBonusPerPrestigeTable = b.manualPrestigeIncomeBonusPerPrestigeTable == null ? null : Arrays.copyOf(b.manualPrestigeIncomeBonusPerPrestigeTable, b.manualPrestigeIncomeBonusPerPrestigeTable.length);
        this.prestigeCostPostTableGrowth = b.prestigeCostPostTableGrowth;
        this.skillPointsPerPrestige = b.skillPointsPerPrestige;
        this.earlyLevelWindow = b.earlyLevelWindow;
        this.earlyStartingIncomeBonusMax = b.earlyStartingIncomeBonusMax;
        this.earlyStartingIncomeBonusHalfSaturation = b.earlyStartingIncomeBonusHalfSaturation;
        this.firstNLevelsCostReductionMax = b.firstNLevelsCostReductionMax;
        this.firstNLevelsCostReductionHalfSaturation = b.firstNLevelsCostReductionHalfSaturation;
        this.earlyIncomeBoostMax = b.earlyIncomeBoostMax;
        this.earlyIncomeBoostHalfSaturation = b.earlyIncomeBoostHalfSaturation;
        this.reduceCostExponentDeltaMaxMagnitude = b.reduceCostExponentDeltaMaxMagnitude;
        this.reduceCostExponentDeltaHalfSaturation = b.reduceCostExponentDeltaHalfSaturation;
        this.increaseIncomeMultiplierPerLevelDeltaMax = b.increaseIncomeMultiplierPerLevelDeltaMax;
        this.increaseIncomeMultiplierPerLevelDeltaHalfSaturation = b.increaseIncomeMultiplierPerLevelDeltaHalfSaturation;
        this.reducePrestigeCostPercentMax = b.reducePrestigeCostPercentMax;
        this.reducePrestigeCostPercentHalfSaturation = b.reducePrestigeCostPercentHalfSaturation;
        this.bonusIncomeAfterPrestigePercentMax = b.bonusIncomeAfterPrestigePercentMax;
        this.bonusIncomeAfterPrestigePercentHalfSaturation = b.bonusIncomeAfterPrestigePercentHalfSaturation;
    }

    public static BalanceConfig defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private double baseIncomePerSecond = 10.0d;
        private long levelCostBase = 200L;
        private double levelCurveOffsetB = 20.0d;
        private double levelCurveExponentP = 4.15d;
        private double levelCostMultiplierPerLevel = 1.30d;
        private int levelCostLinearStartLevel = 50;
        private double levelCostLinearStepMultiplier = 0.80d;
        private double levelCostToIncomeFloorMultiplier = 1.10d;
        private double incomeMultiplierPerLevel = 1.25d;
        private long[] manualLevelCostTable = null;
        private long[] manualLevelIncomePerSecondTable = null;
        private double baseIncomeBonusPerPrestige = 0.25d;
        private double prestigeIncomeBonusPerShopLevel = 0.025d;

        private double prestigeMultiplierBase = 1.2d;
        private long prestigeCostBase = 1_000_000L;
        private double[] prestigeCostMultiplierTable = new double[]{
                1.000000d, 1.000000d, 0.960000d, 1.008000d, 1.382400d, 1.866240d, 2.488320d,
                3.284582d, 4.299817d, 6.019744d, 7.739671d, 9.906778d, 13.374151d
        };
        private long[] manualPrestigeCostTable = null;
        private double[] manualPrestigeIncomeBonusPerPrestigeTable = null;
        private double prestigeCostPostTableGrowth = 1.20d;
        private int skillPointsPerPrestige = 1;

        private int earlyLevelWindow = 25;

        private double earlyStartingIncomeBonusMax = 0.50d;
        private double earlyStartingIncomeBonusHalfSaturation = 3.0d;
        private double firstNLevelsCostReductionMax = 0.35d;
        private double firstNLevelsCostReductionHalfSaturation = 3.0d;
        private double earlyIncomeBoostMax = 0.30d;
        private double earlyIncomeBoostHalfSaturation = 3.0d;

        private double reduceCostExponentDeltaMaxMagnitude = 0.10d;
        private double reduceCostExponentDeltaHalfSaturation = 4.0d;
        private double increaseIncomeMultiplierPerLevelDeltaMax = 0.01d;
        private double increaseIncomeMultiplierPerLevelDeltaHalfSaturation = 4.0d;

        private double reducePrestigeCostPercentMax = 0.20d;
        private double reducePrestigeCostPercentHalfSaturation = 4.0d;
        private double bonusIncomeAfterPrestigePercentMax = 0.20d;
        private double bonusIncomeAfterPrestigePercentHalfSaturation = 4.0d;

        public Builder baseIncomePerSecond(double value) {
            this.baseIncomePerSecond = value;
            return this;
        }

        public Builder levelCostBase(long value) {
            this.levelCostBase = value;
            return this;
        }

        public Builder levelCurveOffsetB(double value) {
            this.levelCurveOffsetB = value;
            return this;
        }

        public Builder levelCurveExponentP(double value) {
            this.levelCurveExponentP = value;
            return this;
        }

        public Builder levelCostMultiplierPerLevel(double value) {
            this.levelCostMultiplierPerLevel = value;
            return this;
        }

        public Builder levelCostLinearStartLevel(int value) {
            this.levelCostLinearStartLevel = value;
            return this;
        }

        public Builder levelCostLinearStepMultiplier(double value) {
            this.levelCostLinearStepMultiplier = value;
            return this;
        }

        public Builder levelCostToIncomeFloorMultiplier(double value) {
            this.levelCostToIncomeFloorMultiplier = value;
            return this;
        }

        public Builder incomeMultiplierPerLevel(double value) {
            this.incomeMultiplierPerLevel = value;
            return this;
        }

        public Builder manualLevelCostTable(long[] value) {
            this.manualLevelCostTable = value == null ? null : Arrays.copyOf(value, value.length);
            return this;
        }

        public Builder manualLevelIncomePerSecondTable(long[] value) {
            this.manualLevelIncomePerSecondTable = value == null ? null : Arrays.copyOf(value, value.length);
            return this;
        }

        public Builder baseIncomeBonusPerPrestige(double value) {
            this.baseIncomeBonusPerPrestige = value;
            return this;
        }

        public Builder prestigeIncomeBonusPerShopLevel(double value) {
            this.prestigeIncomeBonusPerShopLevel = value;
            return this;
        }

        public Builder prestigeMultiplierBase(double value) {
            this.prestigeMultiplierBase = value;
            return this;
        }

        public Builder prestigeCostBase(long value) {
            this.prestigeCostBase = value;
            return this;
        }

        public Builder prestigeCostMultiplierTable(double[] value) {
            this.prestigeCostMultiplierTable = value == null ? null : Arrays.copyOf(value, value.length);
            return this;
        }

        public Builder manualPrestigeCostTable(long[] value) {
            this.manualPrestigeCostTable = value == null ? null : Arrays.copyOf(value, value.length);
            return this;
        }

        public Builder manualPrestigeIncomeBonusPerPrestigeTable(double[] value) {
            this.manualPrestigeIncomeBonusPerPrestigeTable = value == null ? null : Arrays.copyOf(value, value.length);
            return this;
        }

        public Builder prestigeCostPostTableGrowth(double value) {
            this.prestigeCostPostTableGrowth = value;
            return this;
        }

        public Builder skillPointsPerPrestige(int value) {
            this.skillPointsPerPrestige = value;
            return this;
        }

        public Builder earlyLevelWindow(int value) {
            this.earlyLevelWindow = value;
            return this;
        }

        public Builder earlyStartingIncomeBonusMax(double value) {
            this.earlyStartingIncomeBonusMax = value;
            return this;
        }

        public Builder earlyStartingIncomeBonusHalfSaturation(double value) {
            this.earlyStartingIncomeBonusHalfSaturation = value;
            return this;
        }

        public Builder firstNLevelsCostReductionMax(double value) {
            this.firstNLevelsCostReductionMax = value;
            return this;
        }

        public Builder firstNLevelsCostReductionHalfSaturation(double value) {
            this.firstNLevelsCostReductionHalfSaturation = value;
            return this;
        }

        public Builder earlyIncomeBoostMax(double value) {
            this.earlyIncomeBoostMax = value;
            return this;
        }

        public Builder earlyIncomeBoostHalfSaturation(double value) {
            this.earlyIncomeBoostHalfSaturation = value;
            return this;
        }

        public Builder reduceCostExponentDeltaMaxMagnitude(double value) {
            this.reduceCostExponentDeltaMaxMagnitude = value;
            return this;
        }

        public Builder reduceCostExponentDeltaHalfSaturation(double value) {
            this.reduceCostExponentDeltaHalfSaturation = value;
            return this;
        }

        public Builder increaseIncomeMultiplierPerLevelDeltaMax(double value) {
            this.increaseIncomeMultiplierPerLevelDeltaMax = value;
            return this;
        }

        public Builder increaseIncomeMultiplierPerLevelDeltaHalfSaturation(double value) {
            this.increaseIncomeMultiplierPerLevelDeltaHalfSaturation = value;
            return this;
        }

        public Builder reducePrestigeCostPercentMax(double value) {
            this.reducePrestigeCostPercentMax = value;
            return this;
        }

        public Builder reducePrestigeCostPercentHalfSaturation(double value) {
            this.reducePrestigeCostPercentHalfSaturation = value;
            return this;
        }

        public Builder bonusIncomeAfterPrestigePercentMax(double value) {
            this.bonusIncomeAfterPrestigePercentMax = value;
            return this;
        }

        public Builder bonusIncomeAfterPrestigePercentHalfSaturation(double value) {
            this.bonusIncomeAfterPrestigePercentHalfSaturation = value;
            return this;
        }

        public BalanceConfig build() {
            if (prestigeCostMultiplierTable == null || prestigeCostMultiplierTable.length < 1) {
                throw new IllegalArgumentException("prestigeCostMultiplierTable must have at least 1 entry");
            }
            return new BalanceConfig(this);
        }
    }
}
