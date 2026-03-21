package org.tekkabyte.artifactedCore.data;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerState {
    public final UUID uuid;

    public long balance = 0L;
    public long currentIncomePerSecond = 0L;
    public int coreLevel = 1;
    public int prestigeLevel = 0;
    public int prestigePoints = 0;
    public int prestigeIncomePerPrestigeUpgradeLevel = 0;
    public int prestigeGlobalCostReductionUpgradeLevel = 0;
    public int prestigeWarmupReductionUpgradeLevel = 0;
    public int prestigeRelicSlotUpgradeLevel = 0;
    public int prestigeOrbFinderUpgradeLevel = 0;
    public int prestigeDeathLossGuardUpgradeLevel = 0;
    public int prestigeFlagLossGuardUpgradeLevel = 0;
    public int prestigeNoFallDamageUpgradeLevel = 0;
    public int prestigeHealPoolUpgradeLevel = 0;
    public int skillPoints = 0;
    public int skillEarlyStartingIncomePoints = 0;
    public int skillEarlyFirstNLevelsCostReductionPoints = 0;
    public int skillEarlyIncomeBoostPoints = 0;
    public int skillScalingReduceCostExponentPoints = 0;
    public int skillScalingIncomeMultiplierPoints = 0;
    public int skillPrestigeReduceCostPoints = 0;
    public int skillPrestigeBonusIncomeAfterPrestigePoints = 0;

    public Location coreLocation = null;
    public String coreSupportWorld = null;
    public int coreSupportX = 0;
    public int coreSupportY = 0;
    public int coreSupportZ = 0;
    public String coreSupportBlockData = null;
    public String bannerColor = "WHITE";
    public String bannerPatterns = "";
    public String selectedKillEffect = "NONE";
    public String selectedDeathEffect = "NONE";
    public String selectedArmorTrim = "NONE";
    public String selectedArmorTrimPattern = "NONE";
    public String selectedArmorTrimMaterial = "IRON";
    public String selectedCoreAuraStyle = "HELIX";
    public String selectedCoreAuraColor = "WHITE";
    public ItemStack[] extraEnderChestItems = new ItemStack[9];


    public final Map<UUID, Long> raidCooldownUntil = new HashMap<>();



    public SwordTier swordTier = SwordTier.WOOD;
    public AxeTier axeTier = AxeTier.NONE;
    public SpearTier spearTier = SpearTier.NONE;
    public TridentChoice tridentChoice = TridentChoice.NONE;
    public boolean upgradedStoneAxeUnlocked = false;
    public boolean maceUnlocked = false;


    public boolean baseCrossbowUnlocked = false;
    public QuickCrossbowTier quickCrossbowTier = QuickCrossbowTier.NONE;
    public BowPunchTier bowPunchTier = BowPunchTier.NONE;
    public PowerCrossbowTier powerCrossbowTier = PowerCrossbowTier.NONE;
    public RangedSpecialTier rangedSpecialTier = RangedSpecialTier.NONE;


    public PickTier pickTier = PickTier.NONE;
    public ShovelTier shovelTier = ShovelTier.NONE;
    public boolean upgradedDiamondPickUnlocked = false;
    public boolean dynamiteUnlocked = false;
    public boolean toolAxeBranchActive = false;
    public AxeTier toolAxeTier = AxeTier.NONE;
    public boolean toolUpgradedStoneAxeUnlocked = false;
    public boolean toolMaceUnlocked = false;


    public ArmorTier helmetTier = ArmorTier.NONE;
    public ArmorTier chestTier = ArmorTier.NONE;
    public ArmorTier legsTier = ArmorTier.NONE;
    public ArmorTier bootsTier = ArmorTier.NONE;

    public PlayerState(UUID uuid) {
        this.uuid = uuid;
    }

    public enum SwordTier { WOOD, STONE, IRON, COPPER, DIAMOND }
    public enum AxeTier { NONE, WOOD, STONE, IRON }
    public enum SpearTier { NONE, COMBAT }
    public enum TridentChoice { NONE, A, B }

    public enum QuickCrossbowTier { NONE, QC1, QC2, QC3 }
    public enum BowPunchTier { NONE, BOW, PUNCH1, PUNCH2, WIND_BURST }
    public enum PowerCrossbowTier { NONE, POWER, MULTISHOT }
    public enum RangedSpecialTier { NONE, SNOWBALL_CANNON, WHITE_BUNDLE, GRAY_BUNDLE, LIME_BUNDLE }

    public enum PickTier { NONE, WOOD, STONE, IRON, DIAMOND, GOLD }
    public enum ShovelTier { NONE, WOOD, STONE, IRON, DIAMOND, GOLD }

    public enum ArmorTier {
        NONE,
        LEATHER,
        CHAIN,
        IRON,
        DIAMOND,
        TURTLE_HELMET,
        GREEN_HARNESS,
        GOLD,
        SWIFT_PANTS_I,
        SWIFT_PANTS_II,
        GOLD_BOOTS_SPEED_I,
        GOLD_BOOTS_SPEED_II,
        LEATHER_BOOTS_REINFORCED
    }
}
